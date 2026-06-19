#!/usr/bin/env bash
# Canonical green gate for CallShield. Agents + the autopilot loop run this
# before closing any bead. Must exit 0.
set -euo pipefail
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
cd "$(dirname "$0")"
./gradlew assembleDebug testDebugUnitTest "$@"
