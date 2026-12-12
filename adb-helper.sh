#!/bin/bash
set -euo pipefail
adb="$HOME/Library/Android/sdk/platform-tools/adb"
if [[ ! -x "$adb" ]]; then adb=$(command -v adb); fi
serial=$("$adb" devices | awk '$2=="device"{print $1}')
[[ "$serial" =~ ^[a-zA-Z0-9._:-]+$ ]] || { echo "Connect exactly one authorised Android device."; exit 1; }
device(){ "$adb" -s "$serial" "$@"; }
pkg=com.oceanlink.wanprobe
apk=$(device shell pm path "$pkg" | tr -d '\r' | sed -n '1s/^package://p')
[[ "$apk" =~ ^/data/app/[a-zA-Z0-9_./=+~-]+/base.apk$ ]] || { echo "Install Pulse WAN Test first."; exit 1; }
uid=$(device shell pm list packages -U "$pkg" | tr -d '\r' | awk '$1=="package:com.oceanlink.wanprobe"{sub(/^uid:/,"",$2);print $2}')
[[ "$uid" =~ ^[0-9]+$ ]] || { echo "Could not verify app UID";exit 1; }
hash=$(device shell sha256sum "$apk" | awk '{print $1}')
expected=BUILD_HASH
[[ "$hash" == "$expected" ]] || { echo "APK mismatch. Use the launcher built with this APK."; exit 1; }
restore=0
cleanup(){
 if [[ "$restore" == 1 ]]; then
   device unroot || echo "Run adb -s $serial unroot to restore ADB."
 fi
}
trap cleanup EXIT
echo "Starting a temporary icon helper on $serial. Press Ctrl+C to stop."
if [[ "$(device shell id -u | tr -d '\r')" != 0 ]]; then
 restore=1
 device root
 device wait-for-device
fi
[[ "$(device shell id -u | tr -d '\r')" == 0 ]] || { echo "This device does not allow adb root.";exit 1; }
device shell -tt "CLASSPATH=$apk /system/bin/app_process /system com.oceanlink.wanprobe.Helper $uid"
