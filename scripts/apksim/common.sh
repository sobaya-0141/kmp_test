# apksim スクリプト共通設定 (source して使う)
#
# apksim は Android CLI の「非公開の実験機能」。ドキュメントやリリースノートに載っておらず、
# 予告なく仕様が変わる可能性がある。ANDROID_CLI_APKSIM=1 を付けたときだけ使える。
#
# 環境変数で変えられる値:
#   APKSIM_INSTANCE  インスタンス名 (データは ~/.apksim/run/<名前>)        既定: ci
#   APKSIM_ADB_PORT  adbd のポート。5555 なら adb からは emulator-5554 に見える 既定: 5555
#   APKSIM_PROFILE   端末プロファイル名 or JSON パス (phone / tablet / phone-ja など) 既定: なし(phone)
#   APKSIM_WORK      ログや pid を置く作業ディレクトリ                       既定: build/apksim

export ANDROID_CLI_APKSIM=1
APKSIM_INSTANCE=${APKSIM_INSTANCE:-ci}
APKSIM_ADB_PORT=${APKSIM_ADB_PORT:-5555}
APKSIM_PROFILE=${APKSIM_PROFILE:-}
APKSIM_WORK=${APKSIM_WORK:-build/apksim}
mkdir -p "$APKSIM_WORK"
APKSIM_WORK=$(cd "$APKSIM_WORK" && pwd)

apksim() { android apksim -- "$@"; }

# start-adbd.sh が見つけた adb のシリアル (emulator-5554 など) を返す
apksim_serial() {
  if [ -f "$APKSIM_WORK/serial" ]; then cat "$APKSIM_WORK/serial"; else echo "emulator-$((APKSIM_ADB_PORT - 1))"; fi
}

# adbd は「1 回に 1 コマンド」しか受け付けない。`;` や `&&` でつなげず、1 コマンドずつ送ること
adb_apksim() { adb -s "$(apksim_serial)" "$@"; }
