#!/usr/bin/env bash
# 組み込みの phone プロファイル (locale が en-US) をコピーして、日本語表示用のプロファイルを作る。
#   使い方: make-profile.sh [名前=phone-ja] [locale=ja-JP] [元プロファイル=phone]
# 作ったプロファイルは APKSIM_PROFILE=phone-ja のように名前で指定できる。
# 注意: タイムゾーンは UTC 固定で、変える方法は見つかっていない (記事の検証結果)。
set -euo pipefail
name=${1:-phone-ja}
locale=${2:-ja-JP}
base=${3:-phone}

src=$(ls -d "$HOME"/.android/cli/packs/*/apksim/lib/apksim/config/profiles/"$base".json 2>/dev/null | sort | tail -1 || true)
if [ -z "$src" ]; then
  echo "組み込みプロファイル $base.json が見つかりません。先に install-android-cli.sh を実行してください" >&2
  exit 1
fi
dest_dir="$HOME/.config/droidsim/profiles"
mkdir -p "$dest_dir"

python3 - "$src" "$dest_dir/$name.json" "$locale" <<'PY'
import json, sys
src, dest, locale = sys.argv[1:4]
data = json.load(open(src))
count = 0
def walk(node):
    global count
    if isinstance(node, dict):
        for k, v in node.items():
            if k == "locale" and isinstance(v, str):
                node[k] = locale; count += 1
            else:
                walk(v)
    elif isinstance(node, list):
        for v in node: walk(v)
walk(data)
if count == 0:
    sys.exit(f"{src} に locale キーが見つかりません。プロファイルの形式が変わった可能性があります")
json.dump(data, open(dest, "w"), indent=2, ensure_ascii=False)
print(f"{dest} を作成しました (locale={locale})")
PY
