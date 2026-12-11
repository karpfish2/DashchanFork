#!/bin/bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
VERSION_NAME="${VERSION_NAME:-1.0-ct07}" "$ROOT/../../scripts/build.sh" "$ROOT/ct07" 23
cp "$ROOT/ct07/build/app.apk" "$ROOT/ct07/build/Dashchan-CT07.apk"
echo "готово: $ROOT/ct07/build/Dashchan-CT07.apk"
