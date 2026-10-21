#!/usr/bin/env bash
set -euo pipefail

# Android SDK license acceptance was authorized for this project's CI.
: "${ANDROID_HOME:?Set ANDROID_HOME to the CI Android SDK directory}"
mkdir -p "$ANDROID_HOME/licenses"
license_file="$ANDROID_HOME/licenses/android-sdk-license"
license_hash="24333f8a63b6825ea9c5514f83c2829b004d1fee"
if ! grep -qxF "$license_hash" "$license_file" 2>/dev/null; then
    printf '\n%s\n' "$license_hash" >> "$license_file"
fi
