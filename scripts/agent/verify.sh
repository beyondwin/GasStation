#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
scope=${1:-auto}
shift || true

case "$scope" in
  docs|design|tooling|convention|seed|fast|ui|data|room|app|release|auto) ;;
  *) echo "unknown scope: $scope" >&2; exit 64 ;;
esac

dry_run=false
changed_files=()
while (($#)); do
  case "$1" in
    --dry-run)
      dry_run=true
      shift
      ;;
    --changed-file)
      if (($# < 2)); then
        echo "missing value for --changed-file" >&2
        exit 64
      fi
      changed_files+=("$2")
      shift 2
      ;;
    *)
      echo "usage: $0 [docs|design|tooling|convention|seed|fast|ui|data|room|app|release|auto] [--dry-run] [--changed-file PATH]" >&2
      exit 64
      ;;
  esac
done

add_scope() {
  local candidate=$1
  local existing
  for existing in "${scopes[@]:-}"; do
    [[ "$existing" == "$candidate" ]] && return
  done
  scopes+=("$candidate")
}

scopes=()
if [[ "$scope" != auto ]]; then
  add_scope "$scope"
else
  if ((${#changed_files[@]} == 0)); then
    base_commit=
    for candidate in refs/remotes/origin/main refs/heads/main; do
      if git -C "$repo_root" show-ref --verify --quiet "$candidate"; then
        if candidate_base=$(git -C "$repo_root" merge-base "$candidate" HEAD 2>/dev/null); then
          base_commit=$candidate_base
          break
        fi
      fi
    done
    if [[ -z "$base_commit" ]]; then
      echo "verify: auto scope has no usable origin/main or local main merge base; pass an explicit scope" >&2
      exit 65
    fi
    while IFS= read -r file; do
      [[ -n "$file" ]] && changed_files+=("$file")
    done < <(
      {
        # --no-renames lists both sides of a moved file, quotePath=false keeps Korean names readable.
        git -C "$repo_root" -c core.quotePath=false diff --no-renames --name-only "$base_commit"...HEAD
        git -C "$repo_root" -c core.quotePath=false diff --no-renames --name-only
        git -C "$repo_root" -c core.quotePath=false diff --no-renames --cached --name-only
        git -C "$repo_root" -c core.quotePath=false ls-files --others --exclude-standard
      } | LC_ALL=C sort -u
    )
  fi
  for file in "${changed_files[@]}"; do
    case "$file" in
      docs/deployment.md|docs/release-notes/*|CHANGELOG.md)
        add_scope docs
        add_scope release
        ;;
      web/demo/assets/mark.svg)
        add_scope docs
        add_scope design
        add_scope app
        ;;
      web/*|docs/design/*|docs/readme-assets/*|README.md)
        add_scope docs
        add_scope design
        ;;
      docs/*|CONTRIBUTING.md|AGENTS.md|*/AGENTS.md|.impeccable.md)
        add_scope docs
        ;;
      scripts/agent/*|scripts/docs/*|.codex/*|.claude/*)
        add_scope tooling
        ;;
      scripts/quality/*|config/quality/*|.github/actions/setup-build-inputs/*)
        add_scope tooling
        add_scope data
        add_scope app
        add_scope release
        ;;
      build-logic/convention/src/main/kotlin/quality/mutation/*|build-logic/convention/src/test/kotlin/quality/GasStationJvmMutationConventionPluginTest.kt)
        add_scope convention
        add_scope data
        add_scope app
        add_scope release
        ;;
      feature/*/src/test/snapshots/*|feature/*/src/test/*Test.kt)
        add_scope ui
        add_scope design
        ;;
      core/designsystem/*|feature/settings/*|feature/station-list/*|feature/watchlist/*)
        add_scope ui
        ;;
      core/database/*)
        add_scope data
        add_scope room
        ;;
      core/model/*|core/network/*|core/observability/*|core/datastore/*|core/location/*|domain/*|data/*)
        add_scope data
        ;;
      app/build.gradle.kts|*.pro|app/src/release/*|app/src/prodRelease/*|app/*release*|app/*signing*|app/*version*)
        add_scope app
        add_scope release
        ;;
      .github/workflows/*release*|.github/workflows/*publish*|.github/workflows/*deploy*)
        add_scope app
        add_scope release
        ;;
      build-logic/*)
        add_scope convention
        add_scope app
        ;;
      tools/demo-seed/*)
        add_scope seed
        ;;
      app/src/demo/assets/demo-station-seed.json)
        add_scope seed
        add_scope app
        add_scope design
        ;;
      app/*|benchmark/*|gradle/*|build.gradle.kts|settings.gradle.kts|gradle.properties|.github/workflows/*)
        add_scope app
        ;;
      *)
        add_scope fast
        ;;
    esac
  done
  ((${#scopes[@]} > 0)) || add_scope fast
fi

echo "scopes: ${scopes[*]}"

gradle_tasks=()
add_task() {
  local candidate=$1
  local existing
  for existing in "${gradle_tasks[@]:-}"; do
    [[ "$existing" == "$candidate" ]] && return
  done
  gradle_tasks+=("$candidate")
}

run_tooling_tests=false
run_convention_tests=false
run_design_tests=false
run_room_schemas=false
for selected in "${scopes[@]}"; do
  case "$selected" in
    docs)
      ;;
    design)
      run_design_tests=true
      ;;
    tooling)
      run_tooling_tests=true
      ;;
    convention)
      run_convention_tests=true
      ;;
    seed)
      for task in :tools:demo-seed:test :tools:demo-seed:verifyDemoSeedAsset; do add_task "$task"; done
      ;;
    fast)
      for task in :core:model:test :core:network:test :domain:location:test :core:observability:test :core:designsystem:testDebugUnitTest :feature:station-list:testDebugUnitTest :feature:watchlist:testDebugUnitTest :feature:settings:testDebugUnitTest :app:assembleDemoDebug :app:testDemoDebugUnitTest :app:testProdDebugUnitTest :benchmark:assemble; do add_task "$task"; done
      ;;
    ui)
      for task in :core:designsystem:testDebugUnitTest :feature:station-list:testDebugUnitTest :feature:watchlist:testDebugUnitTest :feature:settings:testDebugUnitTest verifyRoborazziDebug :core:designsystem:lint :feature:station-list:lint :feature:watchlist:lint :feature:settings:lint spotlessCheck verifyModuleBoundaries; do add_task "$task"; done
      ;;
    data)
      for task in :core:model:test :core:network:test :core:observability:test :domain:location:test :domain:settings:test :domain:station:test :core:database:testDebugUnitTest :core:datastore:testDebugUnitTest :core:location:testDebugUnitTest :data:settings:testDebugUnitTest :data:station:testDebugUnitTest :core:location:compileDebugAndroidTestKotlin :core:model:checkKotlinAbi :core:observability:checkKotlinAbi :domain:location:checkKotlinAbi :domain:settings:checkKotlinAbi :domain:station:checkKotlinAbi verifyPublicApiBoundaries spotlessCheck verifyModuleBoundaries; do add_task "$task"; done
      ;;
    room)
      run_room_schemas=true
      add_task :core:database:compileDebugAndroidTestKotlin
      ;;
    app)
      for task in :app:testDemoDebugUnitTest :app:testProdDebugUnitTest :app:assembleDemoDebug :app:assembleProdDebug :app:compileDemoDebugAndroidTestKotlin :benchmark:assemble spotlessCheck verifyModuleBoundaries verifyNoDeprecatedComposeTestApis verifyCiRobolectricRuntime; do add_task "$task"; done
      ;;
    release)
      for task in spotlessCheck lint :core:model:test :core:network:test :domain:location:test :core:observability:test :app:testDemoDebugUnitTest :app:testProdDebugUnitTest :feature:station-list:testDebugUnitTest :feature:watchlist:testDebugUnitTest :feature:settings:testDebugUnitTest verifyRoborazziDebug coverageXmlReport verifyCoverageReport :app:assembleProdRelease; do add_task "$task"; done
      ;;
  esac
done

run_contracts_and_tooling_tests() {
  "$repo_root/scripts/agent/check-contracts.sh" --ci
  if $run_tooling_tests; then
    "$repo_root/scripts/agent/test.sh"
  elif $run_design_tests; then
    (cd "$repo_root" && python3 -m unittest scripts.docs.tests.test_design_assets)
  fi
}

if $run_tooling_tests; then
  echo "command: scripts/agent/test.sh"
fi

if $run_design_tests && ! $run_tooling_tests; then
  echo "command: python3 -m unittest scripts.docs.tests.test_design_assets"
fi

if $run_room_schemas; then
  echo "command: scripts/agent/verify-room-schemas.sh"
fi

if $run_convention_tests; then
  echo "command: ./gradlew :build-logic:convention:test --no-configuration-cache --warning-mode fail"
fi

if ((${#gradle_tasks[@]} == 0)) && ! $run_convention_tests; then
  if $dry_run; then
    exit 0
  fi
  run_contracts_and_tooling_tests
  exit 0
fi

gradle_properties=()
if [[ " ${gradle_tasks[*]} " == *" coverageXmlReport "* ]]; then
  coverage_source_commit=$(git -C "$repo_root" rev-parse --verify 'HEAD^{commit}')
  [[ "$coverage_source_commit" =~ ^[0-9a-f]{40}$ ]] || {
    echo "verify: coverage source commit is not an exact 40-hex SHA" >&2
    exit 65
  }
  gradle_properties+=(
    "-Pgasstation.coverageSourceCommit=$coverage_source_commit"
    "-Pgasstation.coverageEvent=local"
  )
  coverage_base_commit=
  for candidate in refs/remotes/origin/main refs/heads/main; do
    if git -C "$repo_root" show-ref --verify --quiet "$candidate"; then
      if candidate_base=$(git -C "$repo_root" merge-base "$candidate" HEAD 2>/dev/null); then
        coverage_base_commit=$candidate_base
        break
      fi
    fi
  done
  if [[ -n "$coverage_base_commit" && "$coverage_base_commit" != "$coverage_source_commit" ]]; then
    gradle_properties+=("-Pgasstation.coverageBaseRef=$coverage_base_commit")
  fi
fi

if ((${#gradle_tasks[@]} > 0)); then
  printf 'command: ./gradlew'
  printf ' %q' "${gradle_tasks[@]}"
  printf ' %q' "${gradle_properties[@]}"
  printf ' --warning-mode fail\n'
fi
if $dry_run; then
  exit 0
fi
run_contracts_and_tooling_tests
"$repo_root/scripts/agent/preflight.sh" --require-build --hook
cd "$repo_root"
run_gradle() {
  if [[ ${GASSTATION_BUILD_INPUT_EVIDENCE:-} == sealed-v1 ]]; then
    scripts/quality/build_inputs/run_gradle.sh "$@"
  else
    ./gradlew "$@"
  fi
}
if $run_room_schemas; then
  scripts/agent/verify-room-schemas.sh
fi
if $run_convention_tests; then
  run_gradle :build-logic:convention:test --no-configuration-cache --warning-mode fail
fi
if ((${#gradle_tasks[@]} > 0)); then
  run_gradle "${gradle_tasks[@]}" "${gradle_properties[@]}" --warning-mode fail
fi
