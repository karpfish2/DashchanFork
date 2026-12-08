#!/bin/bash
# Установка на физический CT07. Намеренно отказывается работать с эмулятором.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
APK="${1:-$ROOT/ct07/build/Dashchan-CT07.apk}"
SERIAL="${CT07_SERIAL:-0123456789ABCDEF}"
if [ "${CT07_ALLOW_REAL:-}" != "1" ]; then
    echo "Установка на реальный CT07 заблокирована. Для явного подтверждения: CT07_ALLOW_REAL=1 ./install.sh" >&2
    exit 1
fi
MODEL="$(adb -s "$SERIAL" shell getprop ro.product.model 2>/dev/null | tr -d '\r')"
if [ "$MODEL" != "CT07" ]; then
    echo "CT07 не найден: adb $SERIAL, model='$MODEL'. Реальный телефон не изменён." >&2
    exit 1
fi
exec "$ROOT/../../scripts/ct07-install.sh" "$APK"
