#!/usr/bin/env bash
set -euo pipefail

# The JDK image supplies Java; install Google's command-line SDK for the app checks.
apt-get update -qq
apt-get install -y --no-install-recommends curl unzip
mkdir -p "$ANDROID_HOME/cmdline-tools"
curl --fail --location --retry 3 \
  https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip \
  --output /tmp/android-commandline-tools.zip
unzip -q /tmp/android-commandline-tools.zip -d "$ANDROID_HOME/cmdline-tools"
mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
# Avoid a SIGPIPE from yes turning successful license acceptance into a failure.
set +o pipefail
yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses >/dev/null
set -o pipefail
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-37.0" "build-tools;36.0.0"
