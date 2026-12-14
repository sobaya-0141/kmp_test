#!/usr/bin/env bash
# kmp_test の Android アプリを apksim で動かし、デモシナリオ (UI テスト) の動作を録画する。
# ローカル (Mac) でも CI でも同じコマンドで動く。
#   前提: Android CLI (install-android-cli.sh)、adb、ffmpeg、python3
#   出力: build/apksim/demo/demo.mp4, demo.gif, junit.xml, logcat.txt
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
cd "$root"

if [ "${SKIP_BUILD:-0}" != 1 ]; then
  ./gradlew :androidApp:assembleDebug :androidApp:assembleDebugAndroidTest
fi

# 日本語表示のプロファイルが無ければ作る
if [ ! -f "$HOME/.config/droidsim/profiles/phone-ja.json" ]; then
  scripts/apksim/make-profile.sh phone-ja ja-JP
fi

export APKSIM_PROFILE=${APKSIM_PROFILE:-phone-ja}
export APKSIM_INSTANCE=${APKSIM_INSTANCE:-kmptest-demo}
export APP_APK=androidApp/build/outputs/apk/debug/androidApp-debug.apk
export TEST_APK=androidApp/build/outputs/apk/androidTest/debug/androidApp-debug-androidTest.apk
export TEST_RUNNER=com.example.kmptest.android.test/androidx.test.runner.AndroidJUnitRunner
# @DemoScenario が付いたテストだけを実行する
export TEST_ARGS="-e annotation com.example.kmptest.android.DemoScenario"
export TEST_OUT=${TEST_OUT:-build/apksim/demo}
export RECORD=1

scripts/apksim/run-android-test.sh
