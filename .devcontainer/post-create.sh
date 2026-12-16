#!/usr/bin/env bash
# Installs the Android SDK command-line tools and the components needed to build
# and unit-test Plantad. Run automatically by the devcontainer postCreateCommand.
set -euo pipefail

SDK="$HOME/android-sdk"
CMDLINE_VERSION="11076708"

mkdir -p "$SDK/cmdline-tools"
cd /tmp
curl -fsSLO "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_VERSION}_latest.zip"
unzip -q "commandlinetools-linux-${CMDLINE_VERSION}_latest.zip" -d "$SDK/cmdline-tools"
mv "$SDK/cmdline-tools/cmdline-tools" "$SDK/cmdline-tools/latest"

yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" --licenses
"$SDK/cmdline-tools/latest/bin/sdkmanager" \
  "platforms;android-35" \
  "build-tools;35.0.0" \
  "platform-tools" \
  "emulator" \
  "system-images;android-35;google_apis;x86_64"

echo "Android SDK installed at $SDK"
