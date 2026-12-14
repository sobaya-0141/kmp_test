#!/usr/bin/env bash
# apksim の画面を連続でスクリーンショットする (apksim には録画機能も adb screencap も無いため)。
#   使い方: capture-frames.sh <出力ディレクトリ>
# <出力ディレクトリ>/.stop ができたら終了する。撮影時刻は index.txt に書き、
# make_video.py が実際の時間どおりの長さで動画にする。
# 1 枚ごとに CLI を起動するので、撮れるのは毎秒数枚程度。デモ側でゆっくり操作すること。
set -uo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/common.sh"

mkdir -p "$1"
dir=$(cd "$1" && pwd)
now() { perl -MTime::HiRes=time -e 'printf "%.3f\n", time'; }

i=0
while [ ! -f "$dir/.stop" ]; do
  f=$(printf 'f%05d.png' "$i")
  if android apksim -- screenshot "$APKSIM_INSTANCE" "$dir/$f" >>"$APKSIM_WORK/capture.log" 2>&1 && [ -s "$dir/$f" ]; then
    echo "$f $(now)" >> "$dir/index.txt"
    i=$((i + 1))
  else
    sleep 0.3
  fi
done
echo "撮影枚数: $i"
