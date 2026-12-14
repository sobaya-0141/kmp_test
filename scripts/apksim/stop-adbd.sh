#!/usr/bin/env bash
# start-adbd.sh で起動した apksim を止める
set -uo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/common.sh"

android apksim -- ctl "$APKSIM_INSTANCE" quit >/dev/null 2>&1 || true
if [ -f "$APKSIM_WORK/adbd.pid" ]; then
  pid=$(cat "$APKSIM_WORK/adbd.pid")
  for _ in 1 2 3 4 5; do kill -0 "$pid" 2>/dev/null || break; sleep 1; done
  kill "$pid" 2>/dev/null || true
  rm -f "$APKSIM_WORK/adbd.pid"
fi
