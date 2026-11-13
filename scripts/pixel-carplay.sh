#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION=0.2.22
PACKAGE=com.shihab.diplay
APK="$ROOT/downloads/DiPlay-$VERSION.apk"
SHA256=7d04db263834f22010a86847766928113d3503a273e4d2d3440d21552e173139
ADB=(adb -d)
if [[ -n "${ANDROID_SERIAL:-}" ]]; then ADB=(adb -s "$ANDROID_SERIAL"); fi

fail() { printf '%s\n' "$*" >&2; exit 1; }
check_device() {
  command -v adb >/dev/null || fail '请先安装 Android platform-tools（adb）。'
  [[ "$("${ADB[@]}" get-state)" == device ]] || fail '请连接 Pixel 并允许 USB 调试。'
  local model
  model="$("${ADB[@]}" shell getprop ro.product.model | tr -d '\r')"
  [[ "$model" == Pixel* ]] || fail "当前设备不是 Pixel：$model；已停止。"
  [[ "$("${ADB[@]}" shell am get-current-user | tr -d '\r')" == 0 ]] || fail '请切换到 Pixel 主用户后操作。'
}

case "${1:-status}" in
  install)
    check_device
    mkdir -p "$ROOT/downloads"
    if [[ ! -f "$APK" ]]; then
      curl --fail --location --connect-timeout 15 --max-time 120 \
        --output "$APK.part" \
        "https://github.com/shihabal3amri/DiPlay/releases/download/v$VERSION/DiPlay-$VERSION.apk"
      mv "$APK.part" "$APK"
    fi
    actual="$(shasum -a 256 "$APK" | awk '{print $1}')"
    [[ "$actual" == "$SHA256" ]] || fail 'APK SHA-256 不匹配，已停止安装。'
    "${ADB[@]}" install -r --user 0 "$APK"
    for permission in BLUETOOTH_CONNECT NEARBY_WIFI_DEVICES RECORD_AUDIO POST_NOTIFICATIONS; do
      "${ADB[@]}" shell pm grant --user 0 "$PACKAGE" "android.permission.$permission"
    done
    sdk="$("${ADB[@]}" shell getprop ro.build.version.sdk | tr -d '\r')"
    if (( sdk >= 37 )); then
      "${ADB[@]}" shell pm grant --user 0 "$PACKAGE" android.permission.ACCESS_LOCAL_NETWORK
    fi
    ;;
  open)
    check_device
    "${ADB[@]}" shell am start -n "$PACKAGE/com.shilapi.xcertplay.DiPlayActivity"
    ;;
  status)
    check_device
    "${ADB[@]}" shell getprop ro.product.model
    "${ADB[@]}" shell getprop ro.build.version.release
    "${ADB[@]}" shell dumpsys package "$PACKAGE" | \
      awk '/versionName=|versionCode=|BLUETOOTH_CONNECT:|NEARBY_WIFI_DEVICES:|ACCESS_LOCAL_NETWORK:|RECORD_AUDIO:|POST_NOTIFICATIONS:/'
    ;;
  audio)
    check_device
    printf '%s\n' 'USB 自动路由禁用值（0 表示允许自动路由）：'
    "${ADB[@]}" shell settings get secure usb_audio_automatic_routing_disabled
    printf '%s\n' '当前音频设备/音频路由（需接上 DAC 后查看）：'
    "${ADB[@]}" shell dumpsys audio | \
      awk '/AUDIO_DEVICE_OUT_USB|AUDIO_DEVICE_OUT_WIRED|USB Headset|USB Device|mCurAudioRoutes|mPreferredCommunicationDevice/'
    ;;
  logs)
    check_device
    app_pid="$("${ADB[@]}" shell pidof "$PACKAGE" | tr -d '\r')"
    [[ -n "$app_pid" ]] || fail 'DiPlay 当前未运行，请先 open。'
    mkdir -p "$ROOT/artifacts"
    "${ADB[@]}" logcat -d --pid="$app_pid" -t 500 > "$ROOT/artifacts/diplay-logcat.txt"
    printf '%s\n' "$ROOT/artifacts/diplay-logcat.txt"
    ;;
  *) fail '用法：bash scripts/pixel-carplay.sh {status|install|open|audio|logs}' ;;
esac
