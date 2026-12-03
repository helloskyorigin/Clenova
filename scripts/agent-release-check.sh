#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
base=app/src/main/java/com/clenova/app
sources=(AgentPersonalizationPolicy SmartSearchPolicy AgentOrbState AgentHybridPolicy DeviceEvidencePolicy AgentActions AgentReplyLanguage AgentIntelligence AgentDevicePolicy AgentSessionPolicy AgentControlPolicy AutopilotPolicy PreviewWork UiPolish SmartSheetPolicy StorageInventoryPolicy CleanupSafety CompressionDraftPolicy)
tests=(AgentPersonalizationPolicyTest SmartSearchPolicyTest AgentOrbStateTest AgentHybridPolicyTest AgentActionsTest AgentIntelligenceTest AgentDevicePolicyTest AgentSessionPolicyTest AgentControlPolicyTest AutopilotPolicyTest PreviewWorkTest UiPolishTest SmartSheetPolicyTest StorageInventoryPolicyTest CleanupSafetyTest CompressionDraftPolicyTest)
files=()
for name in "${sources[@]}"; do files+=("$base/$name.java"); done
for name in "${tests[@]}"; do files+=("tests/$name.java"); done
javac -encoding UTF-8 --release 17 -d "$out" "${files[@]}"
for name in "${tests[@]}"; do
  echo "Running $name"
  java -ea -cp "$out" "com.clenova.app.$name"
done
echo "All Agent and core JVM suites passed."
