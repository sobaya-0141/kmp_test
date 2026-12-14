#!/usr/bin/env bash
# apksim の上で instrumented test (Espresso / Compose UI テスト) を実行し、JUnit XML を出す。
# connectedDebugAndroidTest の代わり。AGP 8 系では UTP が `; echo ...` 付きのシェルコマンドを送り、
# 1 回に 1 コマンドしか受け付けない apksim の adbd で失敗するため、am instrument を直接呼ぶ。
#
# 必須の環境変数:
#   APP_APK      アプリの APK
#   TEST_APK     テスト APK (assembleDebugAndroidTest の出力)
#   TEST_RUNNER  <テストパッケージ>/<ランナー> 例: com.example.app.test/androidx.test.runner.AndroidJUnitRunner
# 任意:
#   TEST_ARGS    am instrument に渡す -e 引数 例: "-e notAnnotation com.example.RequiresEmulator"
#   TEST_OUT     出力ディレクトリ (既定: build/apksim/test)
#   RECORD=1     実行中の画面を撮影して demo.mp4 / demo.gif を作る
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/common.sh"
: "${APP_APK:?APP_APK を指定してください}" "${TEST_APK:?TEST_APK を指定してください}" "${TEST_RUNNER:?TEST_RUNNER を指定してください}"
TEST_ARGS=${TEST_ARGS:-}
TEST_OUT=${TEST_OUT:-$APKSIM_WORK/test}
RECORD=${RECORD:-0}

rm -rf "$TEST_OUT"
mkdir -p "$TEST_OUT"
TEST_OUT=$(cd "$TEST_OUT" && pwd)

"$here/start-adbd.sh"
rec_pid=""
cleanup() {
  if [ -n "$rec_pid" ]; then touch "$TEST_OUT/frames/.stop"; wait "$rec_pid" 2>/dev/null || true; fi
  "$here/stop-adbd.sh"
}
trap cleanup EXIT

adb_apksim install -r -t "$APP_APK"
adb_apksim install -r -t "$TEST_APK"

if [ "$RECORD" = 1 ]; then
  "$here/capture-frames.sh" "$TEST_OUT/frames" &
  rec_pid=$!
  sleep 1
fi

# 1 つの文字列として 1 コマンドだけ送る
set +e
adb_apksim shell "am instrument -w -r $TEST_ARGS $TEST_RUNNER" | tee "$TEST_OUT/instrument.txt"
set -e

if [ -n "$rec_pid" ]; then
  sleep 1.5
  touch "$TEST_OUT/frames/.stop"
  wait "$rec_pid" || true
  rec_pid=""
  python3 "$here/make_video.py" "$TEST_OUT/frames" "$TEST_OUT" || echo "動画の作成に失敗しました" >&2
fi

adb_apksim logcat -d > "$TEST_OUT/logcat.txt" 2>/dev/null || true
python3 "$here/instrument_to_junit.py" "$TEST_OUT/instrument.txt" "$TEST_OUT/junit.xml"
