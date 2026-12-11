#!/bin/sh
# Kotlin を Swift Package として書き出す。Kotlin を変更したら毎回実行する。
#   shared/SwiftPackage/Debug  <- iosApp / swift-demo が参照
set -eu
cd "$(dirname "$0")/.."
sh ./gradlew :shared:exportDebugSwiftPackage "$@"
echo "Generated: shared/SwiftPackage/Debug"
