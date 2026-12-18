#!/usr/bin/env bash
# Retry ONLY explicit dependency-host rate limiting; never swallow compiler/test failures.
set -euo pipefail
mkdir -p visual-evidence
for delay in 25 65 0; do
    set +e
    ./gradlew --no-daemon --max-workers=2 "$@" 2>&1 | tee visual-evidence/gradle.log
    result=${PIPESTATUS[0]}
    set -e
    if [[ "$result" == 0 ]]; then exit 0; fi
    if [[ "$delay" == 0 ]] || ! grep -Eq 'status code 429|Too Many Requests' visual-evidence/gradle.log; then exit "$result"; fi
    echo "Dependency host rate-limited this run; retrying in ${delay}s."
    sleep "$delay"
done
