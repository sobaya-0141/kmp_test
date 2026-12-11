#!/bin/sh
# Kotlin を Swift Package に書き出してから、Xcode 付属の Swift で swift-demo を実行する。
# (swiftly などの別ツールチェーンだと Swift export の生成コードがコンパイルできないため xcrun を使う)
set -eu
cd "$(dirname "$0")/.."
sh ./gradlew :shared:exportDebugSwiftPackage
cd swift-demo
env -u TOOLCHAINS xcrun --toolchain default swift run "$@"
