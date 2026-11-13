#!/usr/bin/env bash
set -euo pipefail
ADB_SERIAL="${ANDROID_SERIAL:-$(adb -d get-serialno)}"
[[ "$ADB_SERIAL" != unknown ]] || { echo '请通过 USB 连接并授权 Pixel。' >&2; exit 1; }
adb_target=(adb -s "$ADB_SERIAL")
[[ "$("${adb_target[@]}" shell getprop ro.product.device | tr -d '\r')" == caiman ]] || { echo '此脚本仅用于 Pixel 9 Pro。' >&2; exit 1; }
PIXEL_APK_PATH="$("${adb_target[@]}" shell pm path com.shihab.diplay.pixeltest)"
[[ "$PIXEL_APK_PATH" == package:* ]] || { echo '请先安装 Pixel CarPlay 定制版。' >&2; exit 1; }
# TCP debugging remains authenticated; explicitly enable it only for the approved Pixel setup.
"${adb_target[@]}" tcpip 5555
"${adb_target[@]}" wait-for-device
"${adb_target[@]}" shell am start -f 0x24000000 \
  -n com.shihab.diplay.pixeltest/com.shilapi.xcertplay.DiPlayActivity \
  -a com.shihab.diplay.pixeltest.AUTHORIZE_LOCAL_ADB --es page home
printf '%s\n' '请在 Pixel 的调试授权窗口允许此应用，然后打开 CarPlay。重启 Pixel 后可能需要重新运行此脚本。'
