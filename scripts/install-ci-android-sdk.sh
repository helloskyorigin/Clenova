#!/usr/bin/env bash
set -euo pipefail
sdkmanager=$(command -v sdkmanager || true)
if [[ -z "$sdkmanager" ]]; then
  sdk_root=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}
  if [[ -z "$sdk_root" ]]; then
    echo 'Android SDK tool directory is not configured' >&2
    exit 127
  fi
  sdkmanager="$sdk_root/cmdline-tools/latest/bin/sdkmanager"
fi
if [[ ! -x "$sdkmanager" ]]; then
  echo "Android sdkmanager is not executable: $sdkmanager" >&2
  exit 127
fi
"$sdkmanager" --version
"$sdkmanager" 'platforms;android-35' 'build-tools;35.0.0'
