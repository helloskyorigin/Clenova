#!/usr/bin/env bash
set -euo pipefail
mkdir -p build/compression-evidence
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.clenova.app.test/com.clenova.app.CompressionQaRunner | tee build/compression-evidence/instrumentation.txt
grep -F 'compression_qa=PASS' build/compression-evidence/instrumentation.txt
if grep -Fq 'compression_qa=FAIL' build/compression-evidence/instrumentation.txt; then exit 1; fi
