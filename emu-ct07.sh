#!/bin/bash
# Видимый эмулятор Android 7.1.2 с параметрами CT07. Реальный телефон не используется.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
APK="${1:-$ROOT/ct07/build/Dashchan-CT07.apk}"
: "${ANDROID_HOME:=$HOME/Library/Android/sdk}"
AVD="CT07_API_25"
SERIAL="emulator-5554"
IMAGE="system-images;android-25;default;arm64-v8a"
mkdir -p "$ROOT/build"

if [ ! -f "$HOME/.android/avd/$AVD.ini" ]; then
    "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-25" "$IMAGE"
    echo no | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd \
        -n "$AVD" -k "$IMAGE" --device medium_phone --force
    python3 - "$HOME/.android/avd/$AVD.avd/config.ini" <<'PY'
import sys
path = sys.argv[1]
with open(path) as f:
    lines = f.readlines()
values = {
    "avd.ini.displayname": "CT07 API 25",
    "hw.lcd.width": "240",
    "hw.lcd.height": "320",
    "hw.lcd.density": "120",
    "hw.ramSize": "512",
    "vm.heapSize": "64",
    "hw.dPad": "yes",
    "hw.keyboard": "yes",
    "hw.mainKeys": "yes",
    "showDeviceFrame": "no",
    "skin.dynamic": "yes",
    "skin.name": "240x320",
    "skin.path": "240x320",
}
with open(path, "w") as f:
    for line in lines:
        key = line.split("=", 1)[0]
        f.write(key + "=" + values.pop(key) + "\n" if key in values else line)
    for key, value in values.items():
        f.write(key + "=" + value + "\n")
PY
fi

if ! adb devices | grep -q "^$SERIAL"; then
    nohup "$ANDROID_HOME/emulator/emulator" -avd "$AVD" \
        -no-audio -no-snapshot-save -no-boot-anim -gpu swiftshader_indirect \
        -skin 240x320 -memory 512 -dpi-device 120 -scale 2 \
        >"$ROOT/build/emulator.log" 2>&1 &
fi

for i in $(seq 1 120); do
    [ "$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
    sleep 2
done
[ "$(adb -s "$SERIAL" shell getprop sys.boot_completed | tr -d '\r')" = "1" ]
adb -s "$SERIAL" shell wm size 240x320
adb -s "$SERIAL" shell wm density 120
adb -s "$SERIAL" install -r "$APK"
adb -s "$SERIAL" shell am start -W -n com.mishiranu.dashchan.ct07/.DashActivity
printf '\nЭмулятор: %s, Android ' "$SERIAL"
adb -s "$SERIAL" shell getprop ro.build.version.release
printf 'Остановка: adb -s %s emu kill\n' "$SERIAL"
