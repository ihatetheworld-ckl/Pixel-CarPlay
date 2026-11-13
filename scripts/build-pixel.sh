#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
export ANDROID_HOME="${ANDROID_HOME:-$ROOT/.toolchains/android-sdk}"
export DIPLAY_AUTH_ASSETS_DIR="$ROOT/.private/runtime-assets"
[[ -d "$ANDROID_HOME" ]] || { echo '缺少 Android SDK，请设置 ANDROID_HOME。' >&2; exit 1; }

# Reuse only the two runtime assets in the verified upstream APK for this local experiment.
python3 - "$ROOT" <<'PY'
import hashlib, pathlib, sys, zipfile
root = pathlib.Path(sys.argv[1])
apk = root / 'downloads/DiPlay-0.2.22.apk'
assert hashlib.sha256(apk.read_bytes()).hexdigest() == '7d04db263834f22010a86847766928113d3503a273e4d2d3440d21552e173139', 'Upstream APK checksum mismatch'
private = root / '.private'
private.mkdir(exist_ok=True); private.chmod(0o700)
assets = private / 'runtime-assets/offline-mfi'
assets.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(apk) as archive:
    for name in ('identity.pk8', 'certificate.p7b'):
        file = assets / name
        file.write_bytes(archive.read('assets/offline-mfi/' + name)); file.chmod(0o600)
PY

cd "$ROOT/upstream/DiPlay-0.2.22"
case "${1:-checks}" in
  checks)
    ./gradlew :shared:testDebugUnitTest :common:testDebugUnitTest :home:testDebugUnitTest \
      :mobile:lintDebug :home:lintDebug :maphost:lintDebug \
      :mobile:assembleDebug :home:assembleDebug :maphost:assembleDebug \
      :mobile:assembleStandaloneDebug --console=plain
    ;;
  apk) ./gradlew :mobile:assembleStandaloneDebug --console=plain ;;
  *) echo '用法：bash scripts/build-pixel.sh [checks|apk]' >&2; exit 1 ;;
esac
cp mobile/build/outputs/apk/debug/mobile-debug.apk "$ROOT/downloads/Pixel-CarPlay-0.2.22-pixel.apk"
printf '%s\n' "$ROOT/downloads/Pixel-CarPlay-0.2.22-pixel.apk"
