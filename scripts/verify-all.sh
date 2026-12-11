#!/bin/sh
# Android / Swift export / swift-demo / iOS アプリを順にビルドして、結果を logs/ に保存する。
# 途中で失敗したらそこで止まる。最後の行に何が通ったかを書く。
#   ./scripts/verify-all.sh
cd "$(dirname "$0")/.."
mkdir -p logs
: > logs/summary.txt

step() {
    name="$1"; shift
    echo "== $name ==" | tee -a logs/summary.txt
    if "$@" > "logs/$name.txt" 2>&1; then
        echo "OK   $name" | tee -a logs/summary.txt
    else
        echo "FAIL $name (logs/$name.txt)" | tee -a logs/summary.txt
        exit 1
    fi
}

step 1-android       sh ./gradlew :androidApp:assembleDebug --stacktrace
step 2-swift-export  sh ./gradlew :shared:exportDebugSwiftPackage --stacktrace
step 3-swift-demo    sh -c 'cd swift-demo && env -u TOOLCHAINS xcrun --toolchain default swift run'
step 4-ios           sh -c 'cd iosApp && xcodegen generate && env -u TOOLCHAINS xcodebuild -project KmpTestApp.xcodeproj -scheme KmpTestApp -destination "generic/platform=iOS Simulator" build'

echo "ALL OK" | tee -a logs/summary.txt
