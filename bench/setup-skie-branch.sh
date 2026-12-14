#!/bin/bash
# 比較用の objc-skie ブランチを作り、bench/worktrees/objc-skie に git worktree として展開する。
#   bench/setup-skie-branch.sh
#
# - kmp_test がまだ git リポジトリでなければ、git init して現状を main ブランチに 1 コミットする
# - main の現在のコミットから objc-skie ブランチを作り、bench/objc-skie-overlay の内容を上書きしてコミットする
#     * Kotlin 2.5.0 → 2.4.21 (SKIE 0.10.16 が Kotlin 2.5.0 に未対応のため)
#     * SKIE 0.10.16 を追加、Swift export をやめて ObjC export (.framework) に
#     * iOS アプリを SKIE 版に (Swift export 専用のデモ画面・swift-demo は削除)
# - main 側の作業ツリーは変更しない
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WT="$ROOT/bench/worktrees/objc-skie"
SKIE_VERSION="${SKIE_VERSION:-0.10.16}"
SKIE_KOTLIN="${SKIE_KOTLIN:-2.4.21}"
GIT_ID=(-c user.name="kmp-bench" -c user.email="kmp-bench@example.invalid")

cd "$ROOT"

if [ -d "$WT" ]; then
    echo "既にあります: $WT"
    exit 0
fi

if [ ! -d .git ]; then
    echo "== git init (main ブランチに現状をコミット) =="
    git init -q -b main
    git add -A
    git "${GIT_ID[@]}" commit -qm "Swift export 版 (Kotlin 2.5.0)"
elif [ -n "$(git status --porcelain -- . ':!bench/results' ':!logs')" ]; then
    # objc-skie は最後のコミットから作るので、未コミットの変更があると古いコードで比較してしまう
    echo "エラー: main に未コミットの変更があります。先にコミットしてから実行してください:"
    echo "  git add -A && git commit -m '...'"
    git status --short -- . ':!bench/results' ':!logs' | head -10
    exit 1
fi

if git show-ref --verify --quiet refs/heads/objc-skie; then
    git worktree add -q "$WT" objc-skie
    echo "既存の objc-skie ブランチを展開しました: $WT"
    exit 0
fi

echo "== objc-skie ブランチを作成 =="
git worktree add -q -b objc-skie "$WT" HEAD

# 1) ブランチ専用のファイルを上書き
cp -R "$ROOT/bench/objc-skie-overlay/." "$WT/"

# 2) バージョンカタログ: Kotlin を下げて SKIE を足す (それ以外は main と同じに保つ)
python3 - "$WT/gradle/libs.versions.toml" "$SKIE_KOTLIN" "$SKIE_VERSION" <<'EOF'
import re, sys
path, kotlin, skie = sys.argv[1:4]
s = open(path, encoding="utf-8").read()
s = re.sub(r'(?m)^kotlin = ".*"$', f'kotlin = "{kotlin}"  # objc-skie: SKIE {skie} の対応範囲に合わせる', s, count=1)
s = s.replace("[libraries]", f'# objc-skie ブランチだけで使う\nskie = "{skie}"\n\n[libraries]', 1)
s = s.rstrip("\n") + '\nskie = { id = "co.touchlab.skie", version.ref = "skie" }\n'
open(path, "w", encoding="utf-8").write(s)
EOF

# 3) ルートの build.gradle.kts に SKIE プラグインを登録 (適用は shared 側でスイッチ)
python3 - "$WT/build.gradle.kts" <<'EOF'
import sys
path = sys.argv[1]
s = open(path, encoding="utf-8").read().rstrip("\n")
assert s.endswith("}")
s = s[:-1] + "    alias(libs.plugins.skie) apply false\n}\n"
open(path, "w", encoding="utf-8").write(s)
EOF

# 4) Swift export 専用のものを削除
(
    cd "$WT"
    git rm -rq --ignore-unmatch \
        iosApp/KmpTestApp/ContentView.swift \
        iosApp/KmpTestApp/FlowObserver.swift \
        swift-demo \
        scripts/export-swift.sh \
        scripts/run-swift-demo.sh \
        scripts/verify-all.sh \
        bench/objc-skie-overlay
    git add -A
    git "${GIT_ID[@]}" commit -qm "比較用: ObjC export + SKIE $SKIE_VERSION (Kotlin $SKIE_KOTLIN)"
)

# 5) git に入っていないローカル設定 (Android SDK の場所) をコピー
[ -f "$ROOT/local.properties" ] && cp "$ROOT/local.properties" "$WT/local.properties"

echo "完了: $WT (ブランチ objc-skie)"
echo "  iOS アプリ: cd $WT/iosApp && xcodegen generate && open KmpTestApp.xcodeproj"
