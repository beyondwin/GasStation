#!/usr/bin/env bash
set -euo pipefail

fail() {
  printf 'governed Gradle launcher violation: %s\n' "$1" >&2
  exit 65
}

root=$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd -P)
: "${JAVA_HOME_17_X64:?JAVA_HOME_17_X64 is required}"
: "${JAVA_HOME_21_X64:?JAVA_HOME_21_X64 is required}"
: "${GRADLE_USER_HOME:?GRADLE_USER_HOME is required}"

[[ ${JAVA_HOME:-} == "$JAVA_HOME_21_X64" ]] || fail "JAVA_HOME must select the verified runtime role"
[[ ${PATH%%:*} == "$JAVA_HOME_21_X64/bin" ]] || fail "PATH must start with the verified runtime bin"
for name in GRADLE_OPTS JAVA_OPTS JAVA_TOOL_OPTIONS JDK_JAVA_OPTIONS _JAVA_OPTIONS; do
  [[ -z ${!name:-} ]] || fail "$name must be absent"
done
while IFS='=' read -r name _; do
  [[ $name != ORG_GRADLE_PROJECT_* ]] || fail "$name must be absent"
done < <(/usr/bin/env)

for argument in "$@"; do
  case "$argument" in
    -[I]|--init-[s]cript|-[Ii]?*|--init-[s]cript=*)
      fail "caller supplied a policy-owned Gradle argument: $argument"
      ;;
  esac
done

command=(
  "$root/gradlew" "$@"
  -Dorg.gradle.java.installations.auto-detect=false
  -Dorg.gradle.java.installations.auto-download=false
  "-Dorg.gradle.java.installations.paths=$JAVA_HOME_17_X64,$JAVA_HOME_21_X64"
)

# plugins.gradle.org and services.gradle.org sometimes do not answer a runner, and one such miss
# fails the whole job. Only a failed download is tried again; any other failure ends the run.
download_failure='at org\.gradle\.wrapper\.Download\.|Could not (GET|HEAD) .https://|Could not download |^Plugin \[id: .* was not found in any of the following sources'
errors=$(mktemp)
trap 'rm -f "$errors"' EXIT
for delay in 10 30 ""; do
  status=0
  # Only stderr goes through tee, so callers that parse stdout still get it unchanged.
  { "${command[@]}" 2>&1 >&3 3>&- | tee "$errors" >&2; } 3>&1 || status=$?
  if ((status == 0)) || [[ -z $delay ]] || ! grep -Eq "$download_failure" "$errors"; then
    exit "$status"
  fi
  printf 'Gradle could not download a file. Trying again in %s seconds.\n' "$delay" >&2
  sleep "$delay"
done
