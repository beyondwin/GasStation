#!/usr/bin/env bash
# Mutation-test every domain module, or with --base only the modules changed since that commit.
# --capture replaces config/quality/mutation-baseline.json instead of comparing with it.
set -euo pipefail

usage() {
  printf 'usage: %s [--base COMMIT | --capture]\n' "${0##*/}" >&2
  exit 64
}

jdk() {
  local from_ci="JAVA_HOME_$1_X64"
  if [[ -n ${!from_ci:-} ]]; then
    printf '%s\n' "${!from_ci}"
  else
    /usr/libexec/java_home -F -v "$1"
  fi
}

cd "$(dirname "${BASH_SOURCE[0]}")/../.."
judge=verify
select=(select)
case "$#:${1:-}" in
  0:) ;;
  1:--capture) judge=capture ;;
  2:--base) select+=(--base "$2") ;;
  *) usage ;;
esac

java17=$(jdk 17)
java21=$(jdk 21)
runtime="$PWD/build/quality/pitest-runtime"
mkdir -p "$runtime"/{gradle-user-home,runner-home,runner-tmp,pit-child-home,pit-child-tmp}

selected=$(python3 scripts/quality/verify_mutations.py "${select[@]}")
if [[ -n $selected ]]; then
  tasks=()
  while IFS= read -r task; do tasks+=("$task"); done <<<"$selected"
  # A clean environment and a separate Gradle home keep personal settings out of the result.
  env -i \
    JAVA_HOME="$java21" JAVA_HOME_17_X64="$java17" JAVA_HOME_21_X64="$java21" \
    PATH="$java21/bin:/usr/bin:/bin:/usr/sbin:/sbin" \
    HOME="$runtime/runner-home" GRADLE_USER_HOME="$runtime/gradle-user-home" TMPDIR="$runtime/runner-tmp" \
    LANG=C LC_ALL=C TZ=UTC TERM=dumb CI=true \
    scripts/quality/build_inputs/run_gradle.sh "${tasks[@]}" \
    --configuration-cache --configuration-cache-problems=fail \
    --no-build-cache --rerun-tasks --no-parallel --warning-mode fail
fi
python3 scripts/quality/verify_mutations.py "$judge"
