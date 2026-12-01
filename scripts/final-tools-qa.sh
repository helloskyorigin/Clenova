#!/usr/bin/env bash
# Execute independent QA suites even if a prior suite fails; preserve overall failure.
set -uo pipefail
mkdir -p build/tools-final-evidence
failed=0
for suite in home-smoke tools-route-qa manual-clean-fixture-qa similar-photo-fixture-qa large-video-fixture-qa screenshot-fixture-qa unused-app-access-qa optimize-swipe-fixture-qa compression-qa autopilot-smoke agent-device-qa agent-smoke clean-smoke home-plan-smoke permissions-live-data-qa; do
  echo "::group::$suite"
  if bash "scripts/$suite.sh"; then
    echo "$suite: PASS" | tee -a build/tools-final-evidence/suites.txt
  else
    echo "$suite: FAIL" | tee -a build/tools-final-evidence/suites.txt
    failed=1
  fi
  echo "::endgroup::"
done
exit "$failed"
