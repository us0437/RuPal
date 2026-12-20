#!/usr/bin/env bash
# Fails if the built APK asks for any network permission. RuPal must stay fully offline.
set -euo pipefail
apk="$1"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
aapt2="$(ls -d "$sdk"/build-tools/*/ | sort -V | tail -1)aapt2"
perms="$("$aapt2" dump permissions "$apk")"
echo "$perms"
if echo "$perms" | grep -E -q "android.permission.(INTERNET|ACCESS_NETWORK_STATE|ACCESS_WIFI_STATE|CHANGE_NETWORK_STATE)"; then
  echo "FAIL: $apk requests a network permission" >&2
  exit 1
fi
echo "OK: no network permissions in $apk"
