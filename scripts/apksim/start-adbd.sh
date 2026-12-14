#!/usr/bin/env bash
# apksim を adbd モードでバックグラウンド起動し、本物の adb から端末として見えるまで待つ。
# 見えるようになれば adb install / am start / am instrument が使える。
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/common.sh"

args=(adbd --instance "$APKSIM_INSTANCE" --headless --port "$APKSIM_ADB_PORT")
if [ -n "$APKSIM_PROFILE" ]; then args+=(--profile "$APKSIM_PROFILE"); fi

adb start-server >/dev/null
rm -f "$APKSIM_WORK/serial"
nohup android apksim -- "${args[@]}" > "$APKSIM_WORK/adbd.log" 2>&1 &
echo $! > "$APKSIM_WORK/adbd.pid"
pid=$(cat "$APKSIM_WORK/adbd.pid")

emu="emulator-$((APKSIM_ADB_PORT - 1))"
tcp="127.0.0.1:$APKSIM_ADB_PORT"
for i in $(seq 1 90); do
  for s in "$emu" "$tcp"; do
    if [ "$(adb -s "$s" get-state 2>/dev/null || true)" = device ]; then
      echo "$s" > "$APKSIM_WORK/serial"
      echo "apksim adbd 起動完了: $s"
      exit 0
    fi
  done
  if ! kill -0 "$pid" 2>/dev/null; then
    echo "apksim adbd が終了しました" >&2; cat "$APKSIM_WORK/adbd.log" >&2; exit 1
  fi
  # 自動で見つからないときは TCP で接続してみる
  if [ "$i" -eq 10 ]; then adb connect "$tcp" >/dev/null 2>&1 || true; fi
  sleep 2
done
echo "apksim adbd が 180 秒以内に見えませんでした" >&2
cat "$APKSIM_WORK/adbd.log" >&2
exit 1
