#!/bin/bash
# iOS 向けビルド時間の比較計測。
#   bench/measure.sh
#
# 比べる構成 (CONFIGS):
#   swift-export  main / Kotlin 2.5.0 / Swift export → Swift Package
#   objc-2.5      main / Kotlin 2.5.0 / ObjC export (.framework, SKIE なし)   … swift-export と同じ Kotlin で比べる用
#   objc-skie     objc-skie ブランチ / Kotlin 2.4.21 / ObjC export + SKIE
#   objc-2.4      objc-skie ブランチ / Kotlin 2.4.21 / ObjC export (SKIE なし) … objc-skie と比べて SKIE だけのコストを出す用
#
# 規模 (SIZES): ダミーの公開 API ファイル数 (1 ファイル = data class + enum + sealed 3 ケース + StateFlow/Flow/suspend)
#
# 1 構成・1 規模ごとに:
#   clean       : gradle clean + DerivedData 削除 → Gradle で Kotlin をビルド → Xcode で最小アプリをビルド
#   incremental : Kotlin の関数の中身を 1 行変える → 同じく Gradle → Xcode
# を RUNS 回ずつ測り、bench/results/results.csv に追記する。最後に bench/results/summary.md を作る。
#
# 環境変数で変更できる:
#   SIZES="0 200 600"  RUNS=1  CONFIGS="swift-export objc-2.5 objc-skie objc-2.4"
#
# 時間がかかる (目安: 既定の設定で 30〜90 分) ので、Mac をスリープさせないよう caffeinate の下で動かす。
set -uo pipefail

if [ -z "${KMP_BENCH_CAFFEINATED:-}" ] && command -v caffeinate >/dev/null; then
    KMP_BENCH_CAFFEINATED=1 exec caffeinate -dims "$0" "$@"
fi

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WT="$ROOT/bench/worktrees/objc-skie"
SIZES="${SIZES:-0 200 600}"
RUNS="${RUNS:-1}"
CONFIGS="${CONFIGS:-swift-export objc-2.5 objc-skie objc-2.4}"
RESULTS="$ROOT/bench/results"
LOGS="$RESULTS/logs"
CSV="$RESULTS/results.csv"

mkdir -p "$LOGS"
[ -f "$CSV" ] || echo "timestamp,config,kotlin,size,run,kind,gradle_sec,xcode_sec,total_sec,artifact_kb,status" > "$CSV"

command -v xcodegen >/dev/null || { echo "xcodegen が必要です: brew install xcodegen"; exit 1; }
[ -d "$WT" ] || "$ROOT/bench/setup-skie-branch.sh" || { echo "objc-skie ブランチの準備に失敗しました"; exit 1; }

now() { python3 -c 'import time; print(f"{time.time():.3f}")'; }
diff_sec() { python3 -c "print(f'{$2 - $1:.1f}')"; }

# 構成ごとの設定
configure() {
    CFG="$1"
    case "$CFG" in
        swift-export) TREE="$ROOT"; PROPS="-Pkmptest.iosExport=swift"; TASK=":shared:exportDebugSwiftPackage";
                      CONSUMER="swift-export"; ARTIFACT="shared/SwiftPackage/Debug" ;;
        objc-2.5)     TREE="$ROOT"; PROPS="-Pkmptest.iosExport=objc"; TASK=":shared:linkDebugFrameworkIosSimulatorArm64";
                      CONSUMER="objc"; ARTIFACT="shared/build/bin/iosSimulatorArm64/debugFramework" ;;
        objc-skie)    TREE="$WT"; PROPS="-Pkmptest.skie=true"; TASK=":shared:linkDebugFrameworkIosSimulatorArm64";
                      CONSUMER="objc"; ARTIFACT="shared/build/bin/iosSimulatorArm64/debugFramework" ;;
        objc-2.4)     TREE="$WT"; PROPS="-Pkmptest.skie=false"; TASK=":shared:linkDebugFrameworkIosSimulatorArm64";
                      CONSUMER="objc"; ARTIFACT="shared/build/bin/iosSimulatorArm64/debugFramework" ;;
        *) echo "不明な構成: $CFG"; return 1 ;;
    esac
    KOTLIN="$(sed -n 's/^kotlin = "\([^"]*\)".*/\1/p' "$TREE/gradle/libs.versions.toml" | head -1)"
    CONSUMER_DIR="$TREE/bench/consumers/$CONSUMER"
    DERIVED="$TREE/bench/DerivedData/$CFG"
    TOUCH="$TREE/shared/src/commonMain/kotlin/com/example/kmptest/BenchTouch.kt"
}

gradle() {   # gradle <log> <args...>
    local log="$1"; shift
    (cd "$TREE" && sh ./gradlew $PROPS -Pkmptest.bench=true -Pkmptest.benchSize="$SIZE" \
        --no-build-cache --no-configuration-cache --console=plain "$@") >> "$log" 2>&1
}

xcode() {    # xcode <log>
    (cd "$CONSUMER_DIR" && env -u TOOLCHAINS xcodebuild -project BenchConsumer.xcodeproj -scheme BenchConsumer \
        -destination 'generic/platform=iOS Simulator' -derivedDataPath "$DERIVED" \
        ARCHS=arm64 ONLY_ACTIVE_ARCH=YES build) >> "$1" 2>&1
    # ↑ ARCHS=arm64: Kotlin 側は iosSimulatorArm64 しか作らないので、Swift Package を含む全ターゲットを arm64 に揃える
    #   (generic destination だけだと、Swift export の Package が x86_64 用にも二重にコンパイルされて不公平になる)
}

touch_kotlin() {   # 公開関数の「中身だけ」を変える (= よくある実装の修正)
    cat > "$TOUCH" <<EOF
package com.example.kmptest

// bench/measure.sh が差分ビルドの計測のために書き換えるファイル (git には入れない)
public fun benchTouch(): Int = $1   // :shared は explicitApi() なので public が必要
EOF
}

record() {   # record <run> <kind> <gradle_sec> <xcode_sec> <status>
    local total kb
    total="$(python3 -c "print(f'{$3 + $4:.1f}')")"
    kb="$(du -sk "$TREE/$ARTIFACT" 2>/dev/null | cut -f1)"
    echo "$(date '+%Y-%m-%dT%H:%M:%S'),$CFG,$KOTLIN,$SIZE,$1,$2,$3,$4,$total,${kb:-0},$5" >> "$CSV"
    printf '  %-12s run%-2s gradle %7ss  xcode %7ss  total %7ss  %s\n' "$2" "$1" "$3" "$4" "$total" "$5"
}

measure_once() {   # measure_once <run> <kind> <log>
    local t0 t1 t2 g x status="OK"
    t0="$(now)"
    if ! gradle "$3" "$TASK"; then status="FAIL_GRADLE"; fi
    t1="$(now)"
    if [ "$status" = "OK" ] && ! xcode "$3"; then status="FAIL_XCODE"; fi
    t2="$(now)"
    g="$(diff_sec "$t0" "$t1")"; x="$(diff_sec "$t1" "$t2")"
    record "$1" "$2" "$g" "$x" "$status"
    [ "$status" = "OK" ]
}

for cfg in $CONFIGS; do
    configure "$cfg" || continue
    echo "=== $CFG (Kotlin $KOTLIN) ==="
    (cd "$TREE" && sh ./gradlew --stop) >/dev/null 2>&1

    for SIZE in $SIZES; do
        log="$LOGS/$CFG-size$SIZE.log"
        : > "$log"
        echo " size=$SIZE  (log: ${log#$ROOT/})"
        touch_kotlin 0

        # 準備 (計測しない): デーモン起動・依存のダウンロード・成果物を作ってから Xcode プロジェクト生成
        echo "== warm-up ==" >> "$log"
        # 直前の構成 (SKIE あり/なしなど) の成果物が残っていると混ざるので、最初に必ず消す
        gradle "$log" clean
        rm -rf "$DERIVED"
        if ! gradle "$log" "$TASK"; then
            echo "  warm-up の Gradle ビルドに失敗 → この構成をスキップ"; record 0 warmup 0 0 FAIL_GRADLE; continue
        fi
        (cd "$CONSUMER_DIR" && xcodegen generate) >> "$log" 2>&1 || { echo "  xcodegen に失敗"; continue; }
        xcode "$log" || { echo "  warm-up の Xcode ビルドに失敗 → この構成をスキップ"; record 0 warmup 0 0 FAIL_XCODE; continue; }

        for run in $(seq 1 "$RUNS"); do
            echo "== clean run $run ==" >> "$log"
            gradle "$log" clean
            rm -rf "$DERIVED"
            touch_kotlin 0
            measure_once "$run" clean "$log" || break

            echo "== incremental run $run ==" >> "$log"
            touch_kotlin "$run"
            measure_once "$run" incremental "$log" || break
        done
    done
    rm -f "$TOUCH"
done

python3 "$ROOT/bench/summarize.py" "$CSV" > "$RESULTS/summary.md"
echo
cat "$RESULTS/summary.md"
