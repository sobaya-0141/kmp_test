#!/usr/bin/env bash
# Android CLI をインストールし、apksim のパック (API 37 のシステムイメージ相当) を取得する。
# 2 回目以降はインストール済みならスキップ。CI では ~/.android/cli/packs をキャッシュすると速い。
set -euo pipefail

case "$(uname -s)-$(uname -m)" in
  Linux-x86_64) platform=linux_x86_64 ;;
  Darwin-arm64) platform=darwin_arm64 ;;
  *) echo "未対応のプラットフォーム: $(uname -s)-$(uname -m)" >&2; exit 1 ;;
esac

export PATH="$HOME/.local/bin:$PATH"
if ! command -v android >/dev/null 2>&1; then
  curl -fsSL "https://dl.google.com/android/cli/latest/$platform/install.sh" | bash
fi
# GitHub Actions なら後続のステップにも PATH を渡す
if [ -n "${GITHUB_PATH:-}" ]; then echo "$HOME/.local/bin" >> "$GITHUB_PATH"; fi

android --version || true
# 初回実行で apksim のパックがダウンロードされる
ANDROID_CLI_APKSIM=1 android apksim -- version
