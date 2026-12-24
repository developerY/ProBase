#!/usr/bin/env bash
# ==============================================================================
# ZoeBrew — Full End-to-End Verification & Alpha/Pilot Readiness Suite (v3)
# ==============================================================================
# Covers:
#   0. Tooling & Auto-ADB Resolution (reads local.properties sdk.dir)
#   1. Git Scope, Module Graph (13 Modules), Tree Hygiene & Secret/Key Guards
#   2. Full Gradle Build, Unit Tests (Settings-Verified ZoeBrew Modules),
#      Lint & R8 Release AAB
#   3. JUnit Scoreboard, Mandatory ZB-T-01..10 Suite Tally & Room 3 Schema Check
#   4. Deep Merged Release Manifest XML Audit (minSdk 34+, targetSdk 36+,
#      INTERNET, ACCESS_NETWORK_STATE, CAMERA optional, No Equipment Perms,
#      Backup/Data-Extraction Rules)
#   5. ZoeBrew Architecture, Offline Foundation, Correctness & 16 KB Audit
#      (useLegacyPackaging, Nav3-only / zero Nav2, repo & ConnectivityManager
#       boundary enforcement, zero direct equipment control, separated seed
#       flags, AppAvailabilityMode/CatalogOrigin/AvailabilityState, preview
#       provider, offline grayed-out primitives, ZB-FIX-01..07, edge-to-edge,
#       collectAsStateWithLifecycle)
#   6. Spec/Screenshot Docs, Allergen/Estimated/Offline Disclosures & Privacy URL
#   7. Lint Baseline & Release Lint XML Audit
#   8. Release AAB Binary Inspection, 16 KB ELF Alignment (Zstd/Tink/CameraX),
#      Baseline Profile, ProGuard Hygiene & R8 Symbol Survival (+ --signed-aab)
#   9. On-Device Instrumented Tests + 16 KB Page Size & Cold-Launch Smoke Test
#  10. Play Console Manifest Reference Snapshot
#  11. Human-Only Alpha/Pilot Sign-Offs (incl. ZB-T-11 Airplane-Mode Drill)
#
# Compatible with macOS (Bash 3.2+ / Zsh / Python 3.8+) and Linux.
# ==============================================================================
set -u

ZOEBREW_DIR="applications/zoebrew"
MOBILE_DIR="${ZOEBREW_DIR}/apps/mobile"
MOBILE_GRADLE=":applications:zoebrew:apps:mobile"
APP_ID="com.zoewave.probase.zoebrew"

EXPECTED_MODULES=(
  "applications/zoebrew/model"
  "applications/zoebrew/db"
  "applications/zoebrew/data"
  "applications/zoebrew/designsystem"
  "applications/zoebrew/features/onboarding"
  "applications/zoebrew/features/home"
  "applications/zoebrew/features/locations"
  "applications/zoebrew/features/menu"
  "applications/zoebrew/features/cart"
  "applications/zoebrew/features/orders"
  "applications/zoebrew/features/rewards"
  "applications/zoebrew/features/account"
  "applications/zoebrew/apps/mobile"
)

RUN_GRADLE=1
RUN_DEVICE=0
SKIP_LIVE_NET=0
SIGNED_AAB=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --fast)       RUN_GRADLE=0; shift ;;
    --device)     RUN_DEVICE=1; shift ;;
    --offline)    SKIP_LIVE_NET=1; shift ;;
    --signed-aab)
      if [[ $# -lt 2 ]]; then
        echo "ERROR: --signed-aab requires a path to a signed .aab file"
        exit 2
      fi
      SIGNED_AAB="$2"
      shift 2
      ;;
    -h|--help)
      cat <<'EOF'
Usage: ./scripts/test_zoebrew_e2e.sh [OPTIONS]

Options:
  (default)            Full Gradle build, unit tests across all 13 ZoeBrew
                       modules, lintRelease, bundleRelease (R8), AAB + 16 KB
                       ELF alignment inspection, merged manifest audit, ZoeBrew
                       architecture/offline/correctness/security audits, and doc checks.
  --fast               Skip Gradle build/test execution; audit existing outputs only.
  --device             Auto-resolve adb (including local.properties), check device
                       PAGE_SIZE (16 KB), run connectedDebugAndroidTest, and run
                       a live cold-launch + crash/logcat check on the device.
  --offline            Skip live curl HTTP check against any hosted Privacy Policy.
  --signed-aab <path>  Verify a signed release AAB using jarsigner -verify.
EOF
      exit 0
      ;;
    *)
      echo "Unknown option: $1 (use --help for usage)"
      exit 2
      ;;
  esac
done

if [[ -t 1 ]]; then
  RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[0;33m'; CYAN='\033[0;36m'; BOLD='\033[1m'; NC='\033[0m'
else
  RED=''; GREEN=''; YELLOW=''; CYAN=''; BOLD=''; NC=''
fi

PASS=0; FAIL=0; WARN=0; MANUAL=0

section() { printf "\n${BOLD}${CYAN}============================================================\n%s\n============================================================${NC}\n" "$1"; }
pass()    { PASS=$((PASS + 1));     printf "${GREEN}[PASS]${NC}   %s\n" "$1"; }
fail()    { FAIL=$((FAIL + 1));     printf "${RED}[FAIL]${NC}   %s\n" "$1"; }
warn()    { WARN=$((WARN + 1));     printf "${YELLOW}[WARN]${NC}   %s\n" "$1"; }
manual()  { MANUAL=$((MANUAL + 1)); printf "${BOLD}[MANUAL]${NC} %s\n" "$1"; }
info()    { printf "         %s\n" "$1"; }

# Always exclude build/, .gradle/, intermediates/, and .git/
src_search() {
  local pattern="$1"; shift
  if command -v rg >/dev/null 2>&1; then
    rg -n --no-heading --glob '!**/build/**' --glob '!**/.gradle/**' --glob '!**/.git/**' --glob '!**/intermediates/**' "$pattern" "$@" 2>/dev/null || true
  else
    grep -rnE --exclude-dir=build --exclude-dir=.gradle --exclude-dir=.git --exclude-dir=intermediates "$pattern" "$@" 2>/dev/null || true
  fi
}

src_search_i() {
  local pattern="$1"; shift
  if command -v rg >/dev/null 2>&1; then
    rg -ni --no-heading --glob '!**/build/**' --glob '!**/.gradle/**' --glob '!**/.git/**' --glob '!**/intermediates/**' "$pattern" "$@" 2>/dev/null || true
  else
    grep -rniE --exclude-dir=build --exclude-dir=.gradle --exclude-dir=.git --exclude-dir=intermediates "$pattern" "$@" 2>/dev/null || true
  fi
}

# Resolve adb automatically from local.properties, ANDROID_HOME, or PATH
resolve_adb() {
  local sdk_dir=""
  if [[ -f "local.properties" ]]; then
    sdk_dir=$(grep '^sdk\.dir=' local.properties 2>/dev/null | head -n 1 | cut -d'=' -f2- | sed 's/\\:/:/g;s/\\\\/\\/g' || true)
    if [[ -n "$sdk_dir" && -x "$sdk_dir/platform-tools/adb" ]]; then
      echo "$sdk_dir/platform-tools/adb"
      return 0
    fi
  fi
  for candidate in \
    "${ANDROID_HOME:-}/platform-tools/adb" \
    "${ANDROID_SDK_ROOT:-}/platform-tools/adb" \
    "$HOME/Library/Android/sdk/platform-tools/adb" \
    "$HOME/Android/Sdk/platform-tools/adb"; do
    if [[ -n "$candidate" && -x "$candidate" ]]; then
      echo "$candidate"
      return 0
    fi
  done
  if command -v adb >/dev/null 2>&1; then
    command -v adb
    return 0
  fi
  return 1
}

if [[ ! -d "$ZOEBREW_DIR" ]]; then
  echo "ERROR: Run this script from the repository root (cannot find $ZOEBREW_DIR)."
  exit 1
fi

if ! command -v python3 >/dev/null 2>&1; then
  echo "ERROR: python3 is required to parse AndroidManifest.xml, JUnit XMLs, ELF headers, and AAB archives."
  exit 1
fi

printf "${BOLD}ZoeBrew — Full End-to-End Verification & Alpha/Pilot Readiness Suite (v3)${NC}\n"
printf "Timestamp    : %s\n" "$(date '+%Y-%m-%d %H:%M:%S %Z')"
printf "Branch       : %s\n" "$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo 'unknown')"
printf "Commit       : %s\n" "$(git rev-parse --short HEAD 2>/dev/null || echo 'unknown')"
printf "Dirty Tree   : %s modified/untracked files\n" "$(git status --porcelain 2>/dev/null | wc -l | tr -d ' ')"
printf "Mode         : gradle=%s device=%s offline=%s signed_aab=%s\n" "$RUN_GRADLE" "$RUN_DEVICE" "$SKIP_LIVE_NET" "${SIGNED_AAB:-none}"

# ==============================================================================
# 1. GIT SCOPE, MODULE GRAPH, TREE HYGIENE & SECRET LEAK GUARD
# ==============================================================================
section "1. GIT SCOPE, MODULE GRAPH, TREE HYGIENE & SECRET LEAK GUARD"

DIRTY_FILES=$(git status --porcelain 2>/dev/null | awk '{print $NF}' || true)
OUT_OF_SCOPE=$(echo "$DIRTY_FILES" | grep -E '^(applications/(ashbike|kocolor|photodo|goswift|seaweed)|features/xr/|app/)' || true)
if [[ -n "$OUT_OF_SCOPE" ]]; then
  warn "Uncommitted edits detected outside ZoeBrew scope (review before committing):"
  echo "$OUT_OF_SCOPE" | sed 's/^/         | /'
else
  pass "No uncommitted edits in sibling apps, :app (ProBase), or XR modules"
fi

# Version catalog freeze guard
CATALOG_DIFF=$(git status --porcelain gradle/libs.versions.toml 2>/dev/null || true)
if [[ -n "$CATALOG_DIFF" ]]; then
  warn "gradle/libs.versions.toml has uncommitted changes (Alpha rule: keep pinned catalog versions unless approved)"
else
  pass "gradle/libs.versions.toml is clean (pinned catalog versions preserved)"
fi

# ZB-P0-01 / ZB-P0-02: Verify all 13 declared ZoeBrew modules exist on disk
MISSING_MODS=()
for mdir in "${EXPECTED_MODULES[@]}"; do
  if [[ ! -d "$mdir" || ( ! -f "$mdir/build.gradle.kts" && ! -f "$mdir/build.gradle" ) ]]; then
    MISSING_MODS+=("$mdir")
  fi
done
if [[ "${#MISSING_MODS[@]}" -gt 0 ]]; then
  fail "ZB-P0-01/02: Missing ${#MISSING_MODS[@]} ZoeBrew module directory/build file(s):"
  for mm in "${MISSING_MODS[@]}"; do
    info "  - $mm"
  done
else
  pass "ZB-P0-01/02: All ${#EXPECTED_MODULES[@]} ZoeBrew modules exist on disk with Gradle build files"
fi

# ZB-P0-08: Ensure ZoeBrew does not depend on ProBase :app
APP_COUPLING=$(src_search 'project\(":app"\)|projects\.app\b' "$ZOEBREW_DIR" \
  | grep -E '^[^:]+\.gradle(\.kts)?:' || true)
if [[ -n "$APP_COUPLING" ]]; then
  fail "ZB-P0-08: ZoeBrew module depends on ProBase :app:"
  echo "$APP_COUPLING" | sed 's/^/         | /'
else
  pass "ZB-P0-08: Zero dependency from ZoeBrew onto ProBase :app"
fi

# Build artifacts & keystores tracked in git
TRACKED_BUILD=$(git ls-files "${ZOEBREW_DIR}/*/build/*" "${ZOEBREW_DIR}/*/*/build/*" "${ZOEBREW_DIR}/**/*.aab" "${ZOEBREW_DIR}/**/*.apk" 2>/dev/null || true)
if [[ -n "$TRACKED_BUILD" ]]; then
  fail "Build output(s) tracked in git under $ZOEBREW_DIR:"
  echo "$TRACKED_BUILD" | head -n 10 | sed 's/^/         | /'
else
  pass "Zero build/ artifacts tracked in git under $ZOEBREW_DIR"
fi

TRACKED_KEYSTORE=$(git ls-files "${ZOEBREW_DIR}/*.jks" "${ZOEBREW_DIR}/**/*.jks" "${ZOEBREW_DIR}/**/*.keystore" 2>/dev/null || true)
if [[ -n "$TRACKED_KEYSTORE" ]]; then
  fail "Keystore file tracked in git (MUST be removed and rotated!):"
  echo "$TRACKED_KEYSTORE" | sed 's/^/         | /'
else
  pass "Zero .jks/.keystore files tracked in git under $ZOEBREW_DIR"
fi

# Private signing keys, live payment secrets, raw Google API keys
LEAKED_SECRETS=$(git ls-files "${ZOEBREW_DIR}/" "scripts/" 2>/dev/null | grep -v "google-services\.json$" | while IFS= read -r f; do
  [[ -f "$f" ]] || continue
  if grep -qE 'AIzaSy[0-9A-Za-z_-]{20,}|BEGIN (OPENSSH |EC |RSA )?PRIVATE KEY|sk_live_[0-9A-Za-z]{16,}|rk_live_[0-9A-Za-z]{16,}' "$f" 2>/dev/null; then
    echo "$f"
  fi
done || true)
if [[ -n "$LEAKED_SECRETS" ]]; then
  fail "Tracked file(s) appear to contain raw API keys, private signing keys, or live payment secrets (redacted):"
  echo "$LEAKED_SECRETS" | sed 's/^/         | /'
else
  pass "Zero raw Google API keys, Ed25519/PEM private keys, or live payment keys in tracked ZoeBrew files"
fi

# GitGuardian high-entropy dummy token hygiene check
GG_HEX_TOKENS=$(src_search 'ZB-PKP-[0-9A-F]{10,}' "$ZOEBREW_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v 'ggignore' || true)
if [[ -n "$GG_HEX_TOKENS" ]]; then
  warn "High-entropy dummy QR token(s) found without // ggignore (may trigger GitGuardian false positives):"
  echo "$GG_HEX_TOKENS" | head -n 6 | sed 's/^/         | /'
else
  pass "No unguarded high-entropy dummy QR tokens likely to trigger GitGuardian false positives"
fi

# Debug leftovers in production Kotlin sources
DEBUG_LEFTOVERS=$(src_search '\b(Log\.d|println)\s*\(|//\s*(TODO|FIXME)\b' "$ZOEBREW_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$DEBUG_LEFTOVERS" ]]; then
  warn "Debug leftovers (Log.d / println / TODO / FIXME) found in ZoeBrew main sources:"
  echo "$DEBUG_LEFTOVERS" | head -n 10 | sed 's/^/         | /'
else
  pass "Zero ungated Log.d / println / TODO / FIXME leftovers in ZoeBrew production sources"
fi

# Placeholder Example*Test* files
ZB_EXAMPLES=$(git ls-files "${ZOEBREW_DIR}/*Example*Test*" "${ZOEBREW_DIR}/**/*Example*Test*" 2>/dev/null || true)
if [[ -n "$ZB_EXAMPLES" ]]; then
  warn "Placeholder Example*Test* files still tracked in ZoeBrew:"
  echo "$ZB_EXAMPLES" | sed 's/^/         | /'
else
  pass "Zero Example*Test* placeholder files in ZoeBrew"
fi

# ==============================================================================
# 2. FULL GRADLE BUILD, UNIT TESTS, LINT & R8 BUNDLE
# ==============================================================================
section "2. GRADLE BUILD, UNIT TESTS, LINT & R8 BUNDLE"

SETTINGS_FILE=""
[[ -f "settings.gradle.kts" ]] && SETTINGS_FILE="settings.gradle.kts"
[[ -z "$SETTINGS_FILE" && -f "settings.gradle" ]] && SETTINGS_FILE="settings.gradle"

MODULE_DIRS=()
while IFS= read -r bfile; do
  mod_dir=$(dirname "$bfile")
  [[ "$mod_dir" == "$ZOEBREW_DIR" ]] && continue
  [[ "$mod_dir" == "$MOBILE_DIR" ]] && continue
  gradle_path=":$(echo "$mod_dir" | tr '/' ':')"
  if [[ -n "$SETTINGS_FILE" ]] && ! grep -qF "$gradle_path" "$SETTINGS_FILE"; then
    warn "Orphaned ZoeBrew module dir not in $SETTINGS_FILE (skipping tests): $mod_dir"
    continue
  fi
  MODULE_DIRS+=("$mod_dir")
done < <(find "$ZOEBREW_DIR" -maxdepth 4 \( -name "build.gradle.kts" -o -name "build.gradle" \) -not -path "*/build/*" 2>/dev/null | sort)

CORE_TASKS=(
  "${MOBILE_GRADLE}:processReleaseMainManifest"
  "${MOBILE_GRADLE}:assembleDebug"
  "${MOBILE_GRADLE}:testDebugUnitTest"
  "${MOBILE_GRADLE}:assembleDebugAndroidTest"
  "${MOBILE_GRADLE}:lintRelease"
  "${MOBILE_GRADLE}:bundleRelease"
)

MODULE_TEST_TASKS=()
if [[ "${#MODULE_DIRS[@]}" -gt 0 ]]; then
  for mod_dir in "${MODULE_DIRS[@]}"; do
    gradle_path=":$(echo "$mod_dir" | tr '/' ':')"
    MODULE_TEST_TASKS+=("${gradle_path}:testDebugUnitTest")
  done
fi

if [[ "$RUN_GRADLE" -eq 1 ]]; then
  if [[ ! -d "$MOBILE_DIR" ]]; then
    fail "BLOCKER: $MOBILE_DIR does not exist yet (complete ZB-P0-02 before running Gradle tasks)"
    exit 1
  fi
  rm -f "$MOBILE_DIR/build/outputs/bundle/release/"*.aab 2>/dev/null || true
  if [[ ! -x "./gradlew" ]]; then
    fail "./gradlew not found or not executable in repo root"
    exit 1
  fi

  info "Clearing stale JUnit XML reports in ZoeBrew scope before executing tests..."
  rm -rf "$MOBILE_DIR/build/test-results" 2>/dev/null || true
  if [[ "${#MODULE_DIRS[@]}" -gt 0 ]]; then
    for mod_dir in "${MODULE_DIRS[@]}"; do
      rm -rf "$mod_dir/build/test-results" 2>/dev/null || true
    done
  fi

  ALL_TASKS=("${CORE_TASKS[@]}")
  [[ "${#MODULE_TEST_TASKS[@]}" -gt 0 ]] && ALL_TASKS+=("${MODULE_TEST_TASKS[@]}")

  for task in "${ALL_TASKS[@]}"; do
    printf "Running ./gradlew %s ...\n" "$task"
    TMP_LOG=$(mktemp)
    if ./gradlew "$task" >"$TMP_LOG" 2>&1; then
      pass "Gradle PASSED: $task"
    else
      if [[ "$task" == *":testDebugUnitTest" ]] && grep -q "not found in project" "$TMP_LOG"; then
        alt_task="${task%:testDebugUnitTest}:test"
        if ./gradlew "$alt_task" >"$TMP_LOG" 2>&1; then
          pass "Gradle PASSED: $alt_task"
        else
          fail "Gradle FAILED: $alt_task"
          tail -n 25 "$TMP_LOG" | sed 's/^/         | /'
        fi
      else
        fail "Gradle FAILED: $task"
        tail -n 30 "$TMP_LOG" | sed 's/^/         | /'
      fi
    fi
    rm -f "$TMP_LOG"
  done
else
  warn "Skipped Gradle execution (--fast); auditing existing build artifacts only"
fi

# ==============================================================================
# 3. JUNIT SCOREBOARD, ZB-T-01..10 & ROOM SCHEMA AUDIT
# ==============================================================================
section "3. JUNIT SCOREBOARD, ZB-T-01..10 & ROOM SCHEMA AUDIT"

JUNIT_REPORT=$(python3 - "$ZOEBREW_DIR" <<'PY'
import sys, os, glob, xml.etree.ElementTree as ET
root_dir = sys.argv[1]

seen = set()
per_mod = {}
suite_names = {}
failing_files = []
tot_suites = tot_tests = tot_fail = tot_err = tot_skip = 0

if os.path.isdir(root_dir):
    for f in glob.glob(os.path.join(root_dir, "**/build/test-results/**/TEST-*.xml"), recursive=True):
        norm = os.path.normpath(f)
        if norm in seen:
            continue
        seen.add(norm)
        try:
            xml_root = ET.parse(norm).getroot()
            if xml_root.tag != "testsuite":
                continue
            t = int(xml_root.attrib.get("tests", 0))
            fl = int(xml_root.attrib.get("failures", 0))
            er = int(xml_root.attrib.get("errors", 0))
            sk = int(xml_root.attrib.get("skipped", 0))
            sname = xml_root.attrib.get("name", os.path.basename(norm))
            tot_suites += 1
            tot_tests += t
            tot_fail += fl
            tot_err += er
            tot_skip += sk
            mod = norm.split("/build/test-results/")[0]
            s = per_mod.setdefault(mod, [0, 0, 0, 0])
            s[0] += t; s[1] += fl; s[2] += er; s[3] += sk
            suite_names[sname] = (t, fl, er, sk)
            if fl > 0 or er > 0:
                failing_files.append("{} (failures={}, errors={})".format(norm, fl, er))
        except Exception:
            pass

print("TOTALS|{}|{}|{}|{}|{}".format(tot_suites, tot_tests, tot_fail, tot_err, tot_skip))
for mod in sorted(per_mod):
    t, fl, er, sk = per_mod[mod]
    print("MOD|{}|{}|{}|{}|{}".format(mod, t, fl, er, sk))
for sname in sorted(suite_names):
    t, fl, er, sk = suite_names[sname]
    print("SUITE|{}|{}|{}|{}|{}".format(sname, t, fl, er, sk))
for ff in failing_files:
    print("FAILFILE|{}".format(ff))
PY
)

TOT_LINE=$(echo "$JUNIT_REPORT" | grep "^TOTALS|" | head -n 1 || true)
IFS='|' read -r _ SUITES TOTAL_T FAIL_T ERR_T SKIP_T <<< "$TOT_LINE"
echo "$JUNIT_REPORT" | grep "^MOD|" | while IFS='|' read -r _ mod t fl er sk; do
  info "$(printf '%-52s tests=%-3s fail=%-2s err=%-2s skip=%-2s' "$mod" "$t" "$fl" "$er" "$sk")"
done

if [[ "${TOTAL_T:-0}" -gt 0 && "${FAIL_T:-1}" -eq 0 && "${ERR_T:-1}" -eq 0 && "${SKIP_T:-1}" -eq 0 ]]; then
  pass "All $TOTAL_T executed unit tests across $SUITES suites PASSED (0 failures, 0 errors, 0 skipped)"
elif [[ "${TOTAL_T:-0}" -eq 0 ]]; then
  fail "BLOCKER: 0 automated unit tests executed across ZoeBrew (required by ZB-T-01..05, ZB-T-09)"
elif [[ "${SKIP_T:-0}" -gt 0 ]]; then
  fail "$SKIP_T unit test(s) were skipped/ignored (tests=$TOTAL_T, failures=$FAIL_T, errors=$ERR_T)"
else
  fail "Unit test issue: suites=${SUITES:-0}, tests=${TOTAL_T:-0}, failures=${FAIL_T:-0}, errors=${ERR_T:-0}"
  echo "$JUNIT_REPORT" | grep "^FAILFILE|" | sed 's/^FAILFILE|/         | /'
fi

# Verify mandatory ZoeBrew unit test suites (ZB-T-01 .. ZB-T-05 & ZB-T-09)
EXECUTED_SUITES=$(echo "$JUNIT_REPORT" | grep "^SUITE|" || true)
for req_suite in \
  "CustomizationCalculator" \
  "OrderingRepository" \
  "BundleVerifier" \
  "CatalogSync" \
  "AppAvailabilityMode" \
  "OfflinePreviewIsolation" \
  "OfflineWriteGuard" \
  "HomeViewModel" \
  "LocationsViewModel" \
  "MenuViewModel" \
  "Customize" \
  "Cart" \
  "OrdersViewModel"; do
  if echo "$EXECUTED_SUITES" | grep -qi "$req_suite"; then
    pass "Mandatory ZoeBrew unit test suite executed: *$req_suite*"
  else
    warn "Expected ZoeBrew test suite not detected in JUnit XMLs: *$req_suite*"
  fi
done

# Room 3 schema export & DAO/migration tests (ZB-P0-12 / ZB-T-05)
ROOM_SCHEMAS=$(find "${ZOEBREW_DIR}/db/schemas" -type f -name "*.json" 2>/dev/null | wc -l | tr -d ' ')
if [[ "${ROOM_SCHEMAS:-0}" -gt 0 ]]; then
  pass "ZB-P0-12: Room 3 exported schema JSON present (${ROOM_SCHEMAS} file(s) under ${ZOEBREW_DIR}/db/schemas/)"
else
  fail "ZB-P0-12: No exported Room 3 schema JSON found under ${ZOEBREW_DIR}/db/schemas/"
fi

DB_TEST_COUNT=$(echo "$JUNIT_REPORT" | grep "^MOD|${ZOEBREW_DIR}/db|" | awk -F'|' '{s+=$3} END {print int(s)}')
if [[ "${DB_TEST_COUNT:-0}" -gt 0 ]]; then
  pass "ZB-T-05: Room database / DAO / migration tests executed: $DB_TEST_COUNT test(s) in :db"
else
  warn "ZB-T-05: 0 unit tests executed directly in ${ZOEBREW_DIR}/db (check whether DAO/migration tests live in :db or androidTest)"
fi

# Instrumentation / Compose UI golden-path & offline crawl tests (ZB-T-06 / ZB-T-10)
ANDROID_TEST_COUNT=$(find "$ZOEBREW_DIR" -path "*/src/androidTest/*" -type f -name "*.kt" 2>/dev/null | wc -l | tr -d ' ')
if [[ "${ANDROID_TEST_COUNT:-0}" -gt 0 ]]; then
  pass "ZB-T-06/10: Instrumentation / Compose UI test source(s) present: $ANDROID_TEST_COUNT Kotlin file(s)"
  if src_search 'OFFLINE_FIRST_BOOT' "$ZOEBREW_DIR" | grep -q '/src/androidTest/'; then
    pass "ZB-T-10: Offline First-Boot Crawl Compose UI test detected under src/androidTest"
  else
    warn "ZB-T-10: No OFFLINE_FIRST_BOOT crawl test found under src/androidTest"
  fi
  if src_search 'OFFLINE_CACHED' "$ZOEBREW_DIR" | grep -q '/src/androidTest/'; then
    pass "ZB-T-10: Offline Cached Active-Order Preservation UI test detected under src/androidTest"
  else
    warn "ZB-T-10: No OFFLINE_CACHED active-order preservation UI test found under src/androidTest"
  fi
else
  warn "ZB-T-06/10: 0 instrumentation test files found under $ZOEBREW_DIR/*/src/androidTest"
fi

IGNORED_TESTS=$(src_search "@(Ignore|Disabled)\b" "$ZOEBREW_DIR" | grep -E '/src/(test|androidTest)/' || true)
if [[ -n "$IGNORED_TESTS" ]]; then
  fail "@Ignore / @Disabled annotation(s) found in ZoeBrew test sources:"
  echo "$IGNORED_TESTS" | sed 's/^/         | /'
else
  pass "Zero @Ignore / @Disabled annotations in ZoeBrew test sources"
fi

# ==============================================================================
# 4. DEEP MERGED RELEASE MANIFEST AUDIT
# ==============================================================================
section "4. MERGED RELEASE MANIFEST AUDIT"

MERGED_MANIFEST=$(find "$MOBILE_DIR/build/intermediates/merged_manifests/release" -name "AndroidManifest.xml" 2>/dev/null | head -n 1 || true)
if [[ -z "$MERGED_MANIFEST" ]]; then
  MERGED_MANIFEST=$(find "$MOBILE_DIR/build/intermediates/merged_manifest/release" -name "AndroidManifest.xml" 2>/dev/null | head -n 1 || true)
fi

if [[ -z "$MERGED_MANIFEST" ]]; then
  fail "Merged release AndroidManifest.xml NOT FOUND — run without --fast!"
  exit 1
fi
info "Merged release manifest: $MERGED_MANIFEST"

MANIFEST_JSON=$(python3 - "$MERGED_MANIFEST" <<'PY'
import sys, json, xml.etree.ElementTree as ET
NS = "{http://schemas.android.com/apk/res/android}"
root = ET.parse(sys.argv[1]).getroot()

uses_sdk = root.find("uses-sdk")
data = {
    "package": root.attrib.get("package", ""),
    "versionCode": root.attrib.get(NS + "versionCode", ""),
    "versionName": root.attrib.get(NS + "versionName", ""),
    "minSdk": uses_sdk.attrib.get(NS + "minSdkVersion", "") if uses_sdk is not None else "",
    "targetSdk": uses_sdk.attrib.get(NS + "targetSdkVersion", "") if uses_sdk is not None else "",
    "permissions": [],
    "features": [],
    "meta_data": {},
    "app_attrs": {},
    "all_components": [],
    "exported_components": []
}

for p in root.findall("uses-permission"):
    data["permissions"].append({
        "name": p.attrib.get(NS + "name", ""),
        "flags": p.attrib.get(NS + "usesPermissionFlags", "")
    })

for f in root.findall("uses-feature"):
    name = f.attrib.get(NS + "name", "")
    gles = f.attrib.get(NS + "glEsVersion", "")
    label = name if name else ("glEsVersion=" + gles if gles else "(unnamed)")
    data["features"].append({
        "name": name,
        "label": label,
        "required": f.attrib.get(NS + "required", "true (implicit)")
    })

app = root.find("application")
if app is not None:
    for k in ("allowBackup", "fullBackupContent", "dataExtractionRules", "usesCleartextTraffic", "debuggable", "enableOnBackInvokedCallback"):
        data["app_attrs"][k] = app.attrib.get(NS + k, "")
    for m in app.findall("meta-data"):
        name = m.attrib.get(NS + "name", "")
        val = m.attrib.get(NS + "value", m.attrib.get(NS + "resource", ""))
        data["meta_data"][name] = val
    for tag in ("activity", "service", "receiver", "provider"):
        for c in app.findall(tag):
            cname = c.attrib.get(NS + "name", "")
            data["all_components"].append(tag + ":" + cname)
            if c.attrib.get(NS + "exported", "") == "true":
                data["exported_components"].append(tag + ":" + cname)

print(json.dumps(data))
PY
)

py_get() {
  python3 -c "import sys, json; d=json.loads(sys.stdin.read()); $1" <<< "$MANIFEST_JSON"
}

M_PKG=$(py_get 'print(d["package"])')
M_VC=$(py_get 'print(d["versionCode"])')
M_VN=$(py_get 'print(d["versionName"])')
M_MIN=$(py_get 'print(d["minSdk"])')
M_TGT=$(py_get 'print(d["targetSdk"])')
M_DBG=$(py_get 'print(d["app_attrs"].get("debuggable", ""))')
M_CLEAR=$(py_get 'print(d["app_attrs"].get("usesCleartextTraffic", ""))')

info "Package=$M_PKG | versionCode=$M_VC | versionName=$M_VN | minSdk=$M_MIN | targetSdk=$M_TGT"
[[ "$M_PKG" == "$APP_ID" ]] && pass "Package name matches $APP_ID" || fail "Unexpected package name: '$M_PKG'"
[[ -n "$M_MIN" && "$M_MIN" -ge 34 ]] && pass "minSdk=$M_MIN matches Android 14+ latest-phone baseline" || warn "minSdk='$M_MIN' (punchdown pins minSdk 34)"
[[ -n "$M_TGT" && "$M_TGT" -ge 36 ]] && pass "targetSdk=$M_TGT satisfies Google Play API 36+ (Android 16+) requirement" || fail "targetSdk='$M_TGT' is below Google Play's API 36 minimum!"
[[ "$M_DBG" != "true" ]] && pass "Release manifest is not debuggable" || fail "Release manifest has android:debuggable=true!"
[[ "$M_CLEAR" != "true" ]] && pass "Cleartext HTTP traffic is not enabled in release manifest" || fail "BLOCKER: usesCleartextTraffic=true found in ZoeBrew release manifest!"

# Banned/privacy-sensitive & equipment-control permissions (§23.18 & §15)
BANNED_PERMS=$(py_get '
banned = {
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_BACKGROUND_LOCATION",
    "android.permission.RECORD_AUDIO",
    "android.permission.READ_CONTACTS",
    "android.permission.READ_SMS",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_EXTERNAL_STORAGE",
    "android.permission.NFC",
    "android.permission.BLUETOOTH",
    "android.permission.BLUETOOTH_ADMIN",
    "android.permission.BLUETOOTH_CONNECT",
    "android.permission.BLUETOOTH_SCAN"
}
print("\n".join(sorted(p["name"] for p in d["permissions"] if p["name"] in banned)))
')
if [[ -n "$BANNED_PERMS" ]]; then
  fail "Unneeded, privacy-sensitive, or equipment-control permissions leaked into merged manifest:"
  echo "$BANNED_PERMS" | sed 's/^/         | /'
else
  pass "AD_ID, Background Location, Mic, Contacts, SMS, legacy Storage, NFC & Bluetooth permissions all absent"
fi

# Required permissions check (ZB-P0-09 & ZB-P0-13)
HAS_INTERNET=$(py_get 'print(any(p["name"]=="android.permission.INTERNET" for p in d["permissions"]))')
[[ "$HAS_INTERNET" == "True" ]] && pass "ZB-P0-09: android.permission.INTERNET present" || fail "ZB-P0-09: android.permission.INTERNET missing!"

HAS_NET_STATE=$(py_get 'print(any(p["name"]=="android.permission.ACCESS_NETWORK_STATE" for p in d["permissions"]))')
if [[ "$HAS_NET_STATE" == "True" ]]; then
  pass "ZB-P0-09/13: android.permission.ACCESS_NETWORK_STATE present (required by ConnectivityMonitor)"
else
  fail "ZB-P0-09/13 BLOCKER: android.permission.ACCESS_NETWORK_STATE missing (registerDefaultNetworkCallback throws SecurityException!)"
fi

HAS_CAMERA=$(py_get 'print(any(p["name"]=="android.permission.CAMERA" for p in d["permissions"]))')
if [[ "$HAS_CAMERA" == "True" ]]; then
  pass "ZB-P0-09: android.permission.CAMERA present for Drive-Through / Café / Kiosk QR scanning"
else
  warn "ZB-P0-09: android.permission.CAMERA missing (required for ZB-P1-15 QR scanner)"
fi

CAM_FEAT_REQ=$(py_get '
feats = [f["required"] for f in d["features"] if f["name"]=="android.hardware.camera"]
print(feats[0] if feats else "missing")
')
if [[ "$CAM_FEAT_REQ" == "false" ]]; then
  pass "ZB-P0-09: android.hardware.camera marked required=false"
else
  warn "ZB-P0-09: android.hardware.camera required='$CAM_FEAT_REQ' — set android:required=\"false\""
fi

# Guard against unused Health Connect or sibling-app components leaking into merged manifest
LEAKED_COMPS=$(py_get '
bad = [c for c in d["all_components"] if "androidx.health." in c or "seaweed" in c.lower() or "kocolor" in c.lower()]
print("\n".join(sorted(bad)))
')
if [[ -n "$LEAKED_COMPS" ]]; then
  fail "Unused Health Connect or sibling-app components leaked into merged manifest:"
  echo "$LEAKED_COMPS" | sed 's/^/         | /'
else
  pass "Zero Health Connect or sibling-app components in merged release manifest"
fi

# Backup & Data Extraction Rules Audit (ZB-P0-09)
ALLOW_BACKUP=$(py_get 'print(d["app_attrs"].get("allowBackup", ""))')
BACKUP_RULE=$(py_get 'print(d["app_attrs"].get("fullBackupContent", ""))')
EXTRACT_RULE=$(py_get 'print(d["app_attrs"].get("dataExtractionRules", ""))')
if [[ "$ALLOW_BACKUP" == "false" ]]; then
  pass "ZB-P0-09: allowBackup=false — ordering DB, cart & payment prefs excluded from cloud backup"
elif [[ -n "$BACKUP_RULE" && -n "$EXTRACT_RULE" ]]; then
  pass "ZB-P0-09: Explicit backup/extraction rules declared ($BACKUP_RULE / $EXTRACT_RULE)"
else
  fail "ZB-P0-09: allowBackup='$ALLOW_BACKUP' without BOTH fullBackupContent & dataExtractionRules!"
fi

# ==============================================================================
# 5. ZOEBREW ARCHITECTURE, OFFLINE FOUNDATION, CORRECTNESS & 16 KB AUDIT
# ==============================================================================
section "5. ZOEBREW ARCHITECTURE, OFFLINE FOUNDATION, CORRECTNESS & 16 KB AUDIT"

# 5A: 16 KB page-size packaging in AndroidApplicationConventionPlugin.kt
info "--- 5A. 16 KB Page-Size Convention Plugin Check ---"
APP_CONV_PLUGIN=$(find build-logic -type f -name "AndroidApplicationConventionPlugin.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$APP_CONV_PLUGIN" && -f "$APP_CONV_PLUGIN" ]]; then
  LEGACY_LINES=$(grep -n "useLegacyPackaging" "$APP_CONV_PLUGIN" 2>/dev/null | grep -vE '^\s*[0-9]+:\s*//' || true)
  LEGACY_COUNT=$(echo "$LEGACY_LINES" | sed '/^$/d' | wc -l | tr -d ' ')
  if [[ "$LEGACY_COUNT" -gt 1 ]]; then
    fail "BLOCKER: Contradictory multiple useLegacyPackaging assignments in $APP_CONV_PLUGIN:"
    echo "$LEGACY_LINES" | sed 's/^/         | /'
  elif echo "$LEGACY_LINES" | grep -q "=\s*true"; then
    fail "BLOCKER: useLegacyPackaging = true breaks 16 KB page-size compliance!"
  elif echo "$LEGACY_LINES" | grep -q "=\s*false"; then
    pass "16 KB packaging: $APP_CONV_PLUGIN cleanly sets useLegacyPackaging = false"
  else
    pass "16 KB packaging: $APP_CONV_PLUGIN relies on AGP default (useLegacyPackaging = false)"
  fi
else
  warn "Could not locate AndroidApplicationConventionPlugin.kt under build-logic/"
fi

# 5B: Architecture, Offline Foundation & Punchdown Fix Checks
info "--- 5B. ZoeBrew Architecture, Offline Foundation & ZB-FIX Checks ---"

# Nav3-only guard (zero Navigation 2 imports)
NAV2_HITS=$(src_search 'androidx\.navigation\.compose\.|rememberNavController\b' "$ZOEBREW_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$NAV2_HITS" ]]; then
  fail "ZB-P0-05: Navigation 2 imports found in ZoeBrew (MUST use Navigation 3 / NavDisplay):"
  echo "$NAV2_HITS" | head -n 8 | sed 's/^/         | /'
else
  pass "ZB-P0-05: Zero Navigation 2 imports in ZoeBrew"
fi

if src_search '\bNavDisplay\b' "$MOBILE_DIR" | grep -q .; then
  pass "ZB-P0-05: Navigation 3 NavDisplay host present in $MOBILE_DIR"
else
  fail "ZB-P0-05: NavDisplay not found under $MOBILE_DIR"
fi

# Repository & ConnectivityManager boundary guard: features/ must NOT bypass repositories
REPO_BYPASS=$(src_search '\b(ZoeBrewDao|ZoeBrewDatabase|DataStore<|preferencesDataStore|ConnectivityManager)\b' "${ZOEBREW_DIR}/features" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$REPO_BYPASS" ]]; then
  fail "Architecture / Offline.md §1 boundary violated: feature module touches Room/DataStore/ConnectivityManager directly:"
  echo "$REPO_BYPASS" | head -n 8 | sed 's/^/         | /'
else
  pass "Boundary clean: zero direct Room DAO, DataStore, or ConnectivityManager calls inside features/"
fi

# §23.18: Zero direct equipment control
EQUIP_CTRL=$(src_search '\b(BluetoothAdapter|BluetoothGatt|UsbManager|UsbDeviceConnection|SerialPort|ServerSocket)\b' "$ZOEBREW_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$EQUIP_CTRL" ]]; then
  fail "Spec §23.18 BLOCKER: Direct hardware/equipment control API detected in ZoeBrew:"
  echo "$EQUIP_CTRL" | sed 's/^/         | /'
else
  pass "Spec §23.18: Zero direct equipment/hardware control APIs in ZoeBrew"
fi

# ZB-P0-10 & ZB-P0-19: Separated BuildConfig flags check
if [[ -f "$MOBILE_DIR/build.gradle.kts" ]]; then
  for flag_name in "DEMO_USER_FIXTURES" "ALLOW_ALPHA_SEED_CATALOG" "ALLOW_OFFLINE_SIMULATED_ORDERING"; do
    if grep -q "$flag_name" "$MOBILE_DIR/build.gradle.kts"; then
      pass "ZB-P0-10/19: BuildConfig flag declared in mobile build.gradle.kts: $flag_name"
    else
      fail "ZB-P0-10/19: Missing expected BuildConfig flag in $MOBILE_DIR/build.gradle.kts: $flag_name"
    fi
  done
fi

# ZB-P0-13..18: Offline foundation symbols present in model/data/designsystem/mobile
if src_search '\benum class AppAvailabilityMode\b' "${ZOEBREW_DIR}/model" | grep -q . \
  && src_search '\benum class CatalogOrigin\b' "${ZOEBREW_DIR}/model" | grep -q .; then
  pass "ZB-P0-13: AppAvailabilityMode and CatalogOrigin defined in :model"
else
  fail "ZB-P0-13: AppAvailabilityMode and/or CatalogOrigin missing from ${ZOEBREW_DIR}/model"
fi

if src_search '\bval isPlaceholder\s*:\s*Boolean\s*=\s*false' "${ZOEBREW_DIR}/model" | grep -q .; then
  pass "ZB-P0-14: isPlaceholder: Boolean = false present on :model entities"
else
  fail "ZB-P0-14: isPlaceholder: Boolean = false missing from ${ZOEBREW_DIR}/model"
fi

if src_search '\bZoeBrewOfflineStatusBar\b' "${ZOEBREW_DIR}/designsystem" | grep -q . \
  && src_search '\bofflineGrayedOut\b' "${ZOEBREW_DIR}/designsystem" | grep -q . \
  && src_search '\bZoeBrewOfflineActionButton\b' "${ZOEBREW_DIR}/designsystem" | grep -q .; then
  pass "ZB-P0-17: Offline design-system primitives present (ZoeBrewOfflineStatusBar, offlineGrayedOut, ZoeBrewOfflineActionButton)"
else
  fail "ZB-P0-17: Missing one or more offline primitives in ${ZOEBREW_DIR}/designsystem"
fi

if src_search '\bZoeBrewOfflineStatusBar\b' "$MOBILE_DIR" | grep -q .; then
  pass "ZB-P0-18: ZoeBrewOfflineStatusBar wired at top-level scaffold in $MOBILE_DIR"
else
  fail "ZB-P0-18: ZoeBrewOfflineStatusBar not wired into $MOBILE_DIR scaffold"
fi

# ZB-FIX-01: Order number collision formula removed
COLLISION_MATH=$(src_search 'nowMs\s*%\s*8999' "$ZOEBREW_DIR" | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$COLLISION_MATH" ]]; then
  fail "ZB-FIX-01: Colliding pickup/order number formula (nowMs % 8999) still present:"
  echo "$COLLISION_MATH" | sed 's/^/         | /'
else
  pass "ZB-FIX-01: Colliding (nowMs % 8999) order/pickup number formula removed"
fi

# ZB-FIX-02: images.unsplash.com removed from TRUSTED_CDN_HOSTS
SEC_CONST_FILE=$(find "${ZOEBREW_DIR}/data" -type f -name "ZoeBrewSecurityConstants.kt" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$SEC_CONST_FILE" && -f "$SEC_CONST_FILE" ]]; then
  if grep -q "images\.unsplash\.com" "$SEC_CONST_FILE"; then
    fail "ZB-FIX-02: images.unsplash.com is still inside $SEC_CONST_FILE TRUSTED_CDN_HOSTS!"
  else
    pass "ZB-FIX-02: images.unsplash.com removed from ZoeBrewSecurityConstants.TRUSTED_CDN_HOSTS"
  fi
else
  warn "ZoeBrewSecurityConstants.kt not found under ${ZOEBREW_DIR}/data"
fi

# ZB-FIX-03: Hardcoded SF_TAX_RATE removed from ordering math
SF_TAX_HITS=$(src_search '\bSF_TAX_RATE\b' "${ZOEBREW_DIR}/data" | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$SF_TAX_HITS" ]]; then
  fail "ZB-FIX-03: Hardcoded SF_TAX_RATE still present in data layer (move tax rate onto ZoeBrewLocation):"
  echo "$SF_TAX_HITS" | sed 's/^/         | /'
else
  pass "ZB-FIX-03: Hardcoded SF_TAX_RATE removed from ordering repository"
fi

# ZB-FIX-05: Silent JSON drops check in data/
SILENT_JSON=$(src_search 'runCatching\s*\{[^}]*decodeFromString[^}]*\}\.getOrNull\(\)' "${ZOEBREW_DIR}/data" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$SILENT_JSON" ]]; then
  warn "ZB-FIX-05: Found silent runCatching { decodeFromString }.getOrNull() in data/ — ensure decode errors are logged & surfaced:"
  echo "$SILENT_JSON" | head -n 6 | sed 's/^/         | /'
else
  pass "ZB-FIX-05: No one-line silent JSON decode drops found in data/"
fi

# ZB-P1-21 / ZB-P1-26: Hardcoded demo user / greeting checks
HARDCODED_MAYA=$(src_search 'GOOD AFTERNOON,\s*MAYA|maya\.lin@zoebrew-member\.com' "${ZOEBREW_DIR}/features" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$HARDCODED_MAYA" ]]; then
  fail "ZB-P1-21/26: Hardcoded demo greeting or prefilled Maya Lin email still present in feature UI:"
  echo "$HARDCODED_MAYA" | sed 's/^/         | /'
else
  pass "ZB-P1-21/26: Zero hardcoded 'GOOD AFTERNOON, MAYA' or prefilled Maya email in feature UI"
fi

# ZB-P1-22 / ZB-P1-23: Locations search hack & fake canvas map removed
LOC_HACK=$(src_search 'San Francisco 94123 94111 94102|LIVE STATION MAP' "${ZOEBREW_DIR}/features/locations" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$LOC_HACK" ]]; then
  fail "ZB-P1-22/23: Hardcoded SF postal search hack or fake 'LIVE STATION MAP' canvas still present:"
  echo "$LOC_HACK" | sed 's/^/         | /'
else
  pass "ZB-P1-22/23: Locations search hack and fake canvas map removed"
fi

# ZB-P0-12: Room 3 exportSchema = true
DB_FILE=$(find "${ZOEBREW_DIR}/db" -type f -name "ZoeBrewDatabase.kt" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$DB_FILE" && -f "$DB_FILE" ]]; then
  if grep -qE 'exportSchema\s*=\s*true' "$DB_FILE"; then
    pass "ZB-P0-12: ZoeBrewDatabase sets exportSchema = true"
  else
    fail "ZB-P0-12: ZoeBrewDatabase must set exportSchema = true"
  fi
fi

# Core Alpha + Offline components present across modules
for key_class in \
  "ZoeBrewDatabase" \
  "ConnectivityMonitor" \
  "ZoeBrewOfflinePreviewProvider" \
  "CustomizationCalculator" \
  "ZoeBrewBundleVerifier" \
  "ZoeBrewOrderingRepository" \
  "ZoeBrewCatalogSyncRepository" \
  "ZoeBrewNavHost" \
  "MenuScreen" \
  "CustomizeDrinkScreen" \
  "CartCheckoutScreen" \
  "OrdersScreen" \
  "RewardsScreen" \
  "AccountScreen"; do
  found_cls=$(find "$ZOEBREW_DIR" -type f -name "*${key_class}*.kt" -not -path "*/build/*" -not -path "*/test/*" 2>/dev/null | head -n 1 || true)
  if [[ -n "$found_cls" ]]; then
    pass "Core ZoeBrew component present: $key_class ($found_cls)"
  else
    fail "Core ZoeBrew component missing: *${key_class}*.kt"
  fi
done

# 5C: UI, Edge-to-Edge & Compose Hygiene Checks
info "--- 5C. UI, Edge-to-Edge & Compose Hygiene Checks ---"

if src_search '\benableEdgeToEdge\s*\(' "$MOBILE_DIR" | grep -q .; then
  pass "ZB-P0-04: enableEdgeToEdge() called in mobile MainActivity"
else
  fail "ZB-P0-04: enableEdgeToEdge() missing from $MOBILE_DIR (required for Android 15/16+)"
fi

UNSAFE_COLLECT=$(src_search '\.collectAsState\s*\(' "$ZOEBREW_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$UNSAFE_COLLECT" ]]; then
  warn "Found bare collectAsState() instead of lifecycle-aware collectAsStateWithLifecycle():"
  echo "$UNSAFE_COLLECT" | head -n 8 | sed 's/^/         | /'
else
  pass "Compose state collection uses collectAsStateWithLifecycle() (0 bare collectAsState calls)"
fi

# ==============================================================================
# 6. DOCS, SCREENSHOTS, ALLERGEN/OFFLINE DISCLOSURES & LIVE PRIVACY URL
# ==============================================================================
section "6. DOCS, SCREENSHOTS, DISCLOSURES & PRIVACY URL"

if [[ -f "docs/ZoeBrew_Mobile_App_Full_Specification.md" ]]; then
  pass "Source-of-truth spec present: docs/ZoeBrew_Mobile_App_Full_Specification.md"
else
  warn "docs/ZoeBrew_Mobile_App_Full_Specification.md not found at repo root"
fi

if src_search_i "shared equipment" "${ZOEBREW_DIR}/features" | grep -q .; then
  pass "ZB-P1-04: Shared-equipment severe allergy disclaimer present in feature UI"
else
  fail "ZB-P1-04: Shared-equipment allergy disclaimer not found in ${ZOEBREW_DIR}/features"
fi

if src_search_i "Estimated" "${ZOEBREW_DIR}/features/menu" "${ZOEBREW_DIR}/features/cart" | grep -q .; then
  pass "ZB-P1-04 / ZB-FIX-03: 'Estimated' labeling present for nutrition / tax"
else
  warn "ZB-P1-04 / ZB-FIX-03: Verify calories/caffeine and tax are explicitly labeled 'Estimated'"
fi

if src_search_i "Unavailable offline" "${ZOEBREW_DIR}/designsystem" | grep -q .; then
  pass "ZB-P0-17: TalkBack offline disabled stateDescription ('Unavailable offline') present in :designsystem"
else
  fail "ZB-P0-17: Missing TalkBack 'Unavailable offline' stateDescription in ${ZOEBREW_DIR}/designsystem"
fi

PRIV_URL=$(src_search "https://[^\"'[:space:])<>]+" "$ZOEBREW_DIR" \
  | grep -E '^[^:]+\.(kt|xml):' | grep -v '/src/test/' | grep -i "privacy" | grep -oE 'https://[^"'\''[:space:])<>]+' | head -n 1 || true)
if [[ -n "$PRIV_URL" ]]; then
  pass "In-app Privacy Policy URL wired: $PRIV_URL"
  if [[ "$SKIP_LIVE_NET" -eq 0 ]] && command -v curl >/dev/null 2>&1; then
    TMP_BODY=$(mktemp)
    HTTP_CODE=$(curl -A "Mozilla/5.0" -sL --retry 3 --retry-delay 2 -o "$TMP_BODY" -w "%{http_code}" --max-time 15 "$PRIV_URL" 2>/dev/null || echo "000")
    if [[ "$HTTP_CODE" == "200" ]]; then
      if grep -qi "privacy" "$TMP_BODY" && grep -qi "zoebrew" "$TMP_BODY"; then
        pass "Live Privacy Policy URL returned HTTP 200 and contains ZoeBrew privacy text"
      else
        fail "Live URL ($PRIV_URL) returned HTTP 200 but does NOT contain ZoeBrew privacy content"
      fi
    else
      fail "Live Privacy Policy URL returned HTTP $HTTP_CODE (must return public HTTP 200)"
    fi
    rm -f "$TMP_BODY"
  else
    info "Skipped live HTTP check (--offline or curl unavailable)"
  fi
else
  warn "No hosted HTTPS Privacy Policy URL wired yet (acceptable for local Alpha; required for Play pilot ZB-P2-14)"
fi

# ==============================================================================
# 7. LINT BASELINE & RELEASE LINT XML AUDIT
# ==============================================================================
section "7. LINT BASELINE & RELEASE LINT REPORT"

[[ ! -f "$MOBILE_DIR/lint-baseline.xml" ]] && pass "No lint-baseline.xml suppressing issues" || warn "lint-baseline.xml exists under $MOBILE_DIR"
if [[ -f "$MOBILE_DIR/build.gradle.kts" ]] && src_search "lint-baseline|abortOnError\s*=\s*false" "$MOBILE_DIR/build.gradle.kts" | grep -q .; then
  warn "build.gradle.kts references lint-baseline or abortOnError=false"
else
  pass "build.gradle.kts has no lint-baseline or abortOnError=false"
fi

LINT_XML="$MOBILE_DIR/build/reports/lint-results-release.xml"
if [[ -f "$LINT_XML" ]]; then
  LINT_STATS=$(python3 - "$LINT_XML" <<'PY'
import sys, xml.etree.ElementTree as ET
root = ET.parse(sys.argv[1]).getroot()
fatals = errors = warns = 0
for i in root.findall("issue"):
    sev = i.attrib.get("severity", "")
    if sev == "Fatal": fatals += 1
    elif sev == "Error": errors += 1
    elif sev == "Warning": warns += 1
print("{}|{}|{}".format(fatals, errors, warns))
PY
)
  IFS='|' read -r L_FATAL L_ERR L_WARN <<< "$LINT_STATS"
  if [[ "$L_FATAL" -eq 0 && "$L_ERR" -eq 0 ]]; then
    pass "lint-results-release.xml verified: 0 Fatal, 0 Error ($L_WARN warnings)"
  else
    fail "lint-results-release.xml has Fatal=$L_FATAL, Error=$L_ERR"
  fi
else
  warn "lint-results-release.xml not found (run without --fast)"
fi

# ==============================================================================
# 8. RELEASE AAB INSPECTION, 16 KB ELF ALIGNMENT & R8 SURVIVAL
# ==============================================================================
section "8. RELEASE AAB, 16 KB ELF ALIGNMENT & R8 SURVIVAL"

AAB_FILE=$(find "$MOBILE_DIR/build/outputs/bundle/release" -name "*.aab" 2>/dev/null | head -n 1 || true)
MAPPING_FILE="$MOBILE_DIR/build/outputs/mapping/release/mapping.txt"
SEEDS_FILE="$MOBILE_DIR/build/outputs/mapping/release/seeds.txt"

if [[ -n "$AAB_FILE" && -f "$AAB_FILE" ]]; then
  pass "Release AAB present: $AAB_FILE ($(du -h "$AAB_FILE" | awk '{print $1}'))"

  AAB_REPORT=$(python3 - "$AAB_FILE" <<'PY'
import sys, struct, zipfile

aab_path = sys.argv[1]
with zipfile.ZipFile(aab_path, "r") as z:
    names = z.namelist()
    has_manifest = "base/manifest/AndroidManifest.xml" in names
    dex_files = [n for n in names if n.startswith("base/dex/") and n.endswith(".dex")]
    has_map = any("proguard.map" in n for n in names)
    has_prof = any("baseline.prof" in n for n in names)
    so_files = [n for n in names if n.endswith(".so")]
    sym_files = [n for n in names if "debugsymbols" in n.lower()]
    asset_packs = sorted({n.split("/")[0] for n in names if "/" in n and n.split("/")[0] not in ("base", "BUNDLE-METADATA", "META-INF")})

    unaligned = []
    aligned_64 = 0
    for so in so_files:
        if "/arm64-v8a/" not in so and "/x86_64/" not in so:
            continue
        data = z.read(so)
        if len(data) < 64 or data[:4] != b"\x7fELF":
            continue
        ei_class = data[4]
        ei_data = data[5]
        if ei_class != 2:
            continue
        endian = "<" if ei_data == 1 else ">"
        e_phoff = struct.unpack_from(endian + "Q", data, 32)[0]
        e_phentsize, e_phnum = struct.unpack_from(endian + "HH", data, 54)
        bad_align = None
        for i in range(e_phnum):
            off = e_phoff + i * e_phentsize
            if off + 56 > len(data):
                break
            p_type = struct.unpack_from(endian + "I", data, off)[0]
            if p_type == 1:  # PT_LOAD
                p_align = struct.unpack_from(endian + "Q", data, off + 48)[0]
                if p_align < 16384 or (p_align % 16384) != 0:
                    bad_align = p_align
                    break
        if bad_align is not None:
            unaligned.append("{} (p_align={})".format(so, bad_align))
        else:
            aligned_64 += 1

    print("META|{}|{}|{}|{}|{}|{}|{}|{}".format(
        has_manifest, len(dex_files), has_map, has_prof,
        len(so_files), len(sym_files), aligned_64, ",".join(asset_packs)
    ))
    for u in unaligned:
        print("UNALIGNED|" + u)
PY
)

  META_LINE=$(echo "$AAB_REPORT" | grep "^META|" | head -n 1 || true)
  IFS='|' read -r _ A_MAN A_DEX A_MAP A_PROF A_SO A_SYM A_ALIGN64 A_PACKS <<< "$META_LINE"
  info "AAB inspection: manifest=$A_MAN, dex=$A_DEX, proguard_map=$A_MAP, baseline_prof=$A_PROF, .so=$A_SO, debug_syms=$A_SYM, extra_modules='${A_PACKS:-none}'"

  [[ "$A_MAN" == "True" && "$A_DEX" -ge 1 ]] && pass "AAB archive is structurally valid ($A_DEX dex file(s))" || fail "AAB archive missing manifest or DEX!"
  [[ "$A_MAP" == "True" ]] && pass "R8 ProGuard mapping bundled in AAB metadata" || warn "ProGuard mapping not found in AAB BUNDLE-METADATA"
  [[ "$A_PROF" == "True" ]] && pass "Baseline profile (baseline.prof) bundled in AAB metadata" || warn "baseline.prof not found in AAB BUNDLE-METADATA (ZB-P2-21)"

  UNALIGNED_LIBS=$(echo "$AAB_REPORT" | grep "^UNALIGNED|" | sed 's/^UNALIGNED|//' || true)
  if [[ -n "$UNALIGNED_LIBS" ]]; then
    fail "BLOCKER (ZB-P2-19): 64-bit native .so library(ies) NOT 16 KB ELF-aligned (check Zstd / Tink / CameraX / ML Kit):"
    echo "$UNALIGNED_LIBS" | sed 's/^/         | /'
  elif [[ "${A_ALIGN64:-0}" -gt 0 ]]; then
    pass "16 KB ELF alignment PASSED: all $A_ALIGN64 64-bit native .so lib(s) have PT_LOAD p_align >= 16384"
  else
    pass "16 KB ELF alignment PASSED: 0 64-bit native .so libraries packaged"
  fi
else
  fail "Release AAB not found under $MOBILE_DIR/build/outputs/bundle/release/"
fi

PROGUARD_FILE="$MOBILE_DIR/proguard-rules.pro"
if [[ -f "$PROGUARD_FILE" ]]; then
  pass "proguard-rules.pro present"
  if grep -qiE "serialization|zoebrew\.model" "$PROGUARD_FILE"; then
    pass "proguard-rules.pro contains explicit keep rules for Kotlinx Serialization / ZoeBrew models"
  else
    warn "Verify $PROGUARD_FILE keeps @Serializable models, Room 3, Retrofit & Nav3 routes (ZB-P2-13)"
  fi
  if grep -qiE "sqlcipher|kocolor|seaweed" "$PROGUARD_FILE"; then
    warn "Stale sibling-app keep rules (sqlcipher/kocolor/seaweed) found in $PROGUARD_FILE"
  else
    pass "No stale sibling-app rules in proguard-rules.pro"
  fi
else
  fail "Missing $PROGUARD_FILE"
fi

if [[ -f "$MAPPING_FILE" ]]; then
  pass "R8 mapping.txt generated ($(wc -l < "$MAPPING_FILE" | tr -d ' ') lines)"

  NAV_HITS=$(grep -E "ZoeBrewRoute" "$SEEDS_FILE" "$MAPPING_FILE" 2>/dev/null | head -n 8 || true)
  if [[ -n "$NAV_HITS" ]]; then
    pass "ZoeBrewRoute Nav3 route symbols verified in R8 outputs"
  else
    warn "Could not find ZoeBrewRoute symbols in R8 seeds.txt/mapping.txt — verify Nav3 keep rules"
  fi

  CORE_R8_HITS=$(grep -E "CustomizationCalculator|ZoeBrewOrderingRepository|ZoeBrewCatalogSyncRepository|ZoeBrewBundleVerifier|ZoeBrewDatabase|ZoeBrewOfflinePreviewProvider" "$MAPPING_FILE" 2>/dev/null | head -n 12 || true)
  if [[ -n "$CORE_R8_HITS" ]]; then
    pass "Core ZoeBrew ordering, offline preview, CDN verifier & Room 3 DB classes compiled into release AAB"
  else
    fail "Core ZoeBrew repository/database classes NOT found in release R8 mapping.txt!"
  fi

  SERIAL_R8_HITS=$(grep -E "(ZoeBrewCatalogBundle|Product|Order|CartItem)\$\$serializer" "$SEEDS_FILE" "$MAPPING_FILE" 2>/dev/null | head -n 8 || true)
  if [[ -n "$SERIAL_R8_HITS" ]]; then
    pass "Kotlinx Serialization \$\$serializer classes survived R8 full-mode"
  else
    warn "Could not verify ZoeBrew \$\$serializer classes in R8 outputs — test release Room JSON decoding on device!"
  fi
else
  fail "R8 mapping.txt missing"
fi

if [[ -n "$SIGNED_AAB" ]]; then
  if [[ -f "$SIGNED_AAB" ]]; then
    if command -v jarsigner >/dev/null 2>&1; then
      if jarsigner -verify "$SIGNED_AAB" >/dev/null 2>&1; then
        pass "Signed AAB signature verified via jarsigner: $SIGNED_AAB"
      else
        fail "jarsigner verification FAILED for: $SIGNED_AAB"
      fi
    else
      warn "jarsigner not found on PATH — cannot verify $SIGNED_AAB"
    fi
  else
    fail "--signed-aab file not found: $SIGNED_AAB"
  fi
fi

# ==============================================================================
# 9. ON-DEVICE INSTRUMENTED TESTS & LIVE SMOKE TEST (--device)
# ==============================================================================
if [[ "$RUN_DEVICE" -eq 1 ]]; then
  section "9. ON-DEVICE INSTRUMENTED & LIVE SMOKE TESTS (--device)"
  ADB_BIN=$(resolve_adb || true)
  if [[ -z "$ADB_BIN" ]]; then
    fail "--device requested, but could not locate adb in local.properties, ANDROID_HOME, or PATH"
  else
    info "Resolved adb: $ADB_BIN"
    DEVICES=$("$ADB_BIN" devices 2>/dev/null | awk 'NR>1 && $2=="device" {print $1}' || true)
    if [[ -z "$DEVICES" ]]; then
      fail "No authorized adb device connected (run '$ADB_BIN devices' to check status)"
    else
      FIRST_DEV=$(echo "$DEVICES" | head -n 1)
      DEV_MODEL=$("$ADB_BIN" -s "$FIRST_DEV" shell getprop ro.product.model 2>/dev/null | tr -d '\r' || echo "unknown")
      DEV_API=$("$ADB_BIN" -s "$FIRST_DEV" shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' || echo "?")
      DEV_PAGESIZE=$("$ADB_BIN" -s "$FIRST_DEV" shell getconf PAGE_SIZE 2>/dev/null | tr -d '\r' || echo "?")
      info "Testing on device: $FIRST_DEV ($DEV_MODEL, API $DEV_API, PAGE_SIZE=$DEV_PAGESIZE)"
      if [[ "$DEV_API" != "?" && "$DEV_API" -ge 34 ]]; then
        pass "Device API $DEV_API meets ZoeBrew minSdk 34+ target matrix"
      else
        warn "Device API $DEV_API is below ZoeBrew minSdk 34"
      fi
      if [[ "$DEV_PAGESIZE" == "16384" ]]; then
        pass "Connected device/emulator is running a 16 KB page-size kernel (PAGE_SIZE=16384)"
      else
        warn "Connected device PAGE_SIZE=$DEV_PAGESIZE — also smoke-test on a 16 KB Android 15+ emulator/device before Play submission"
      fi

      TMP_LOG=$(mktemp)
      if ./gradlew "${MOBILE_GRADLE}:connectedDebugAndroidTest" >"$TMP_LOG" 2>&1; then
        pass "connectedDebugAndroidTest PASSED on $DEV_MODEL ($FIRST_DEV)"
      else
        fail "connectedDebugAndroidTest FAILED on $DEV_MODEL"
        tail -n 30 "$TMP_LOG" | sed 's/^/         | /'
      fi
      rm -f "$TMP_LOG"

      if "$ADB_BIN" -s "$FIRST_DEV" shell pm path "$APP_ID" >/dev/null 2>&1; then
        "$ADB_BIN" -s "$FIRST_DEV" shell am force-stop "$APP_ID" 2>/dev/null || true
        "$ADB_BIN" -s "$FIRST_DEV" logcat -c 2>/dev/null || true
        "$ADB_BIN" -s "$FIRST_DEV" shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
        sleep 4
        PID=$("$ADB_BIN" -s "$FIRST_DEV" shell pidof "$APP_ID" 2>/dev/null | tr -d '\r' || true)
        CRASH_LOG=$("$ADB_BIN" -s "$FIRST_DEV" logcat -d -b crash 2>/dev/null | grep -A 8 "$APP_ID" || true)
        MAIN_LOG=$("$ADB_BIN" -s "$FIRST_DEV" logcat -d 2>/dev/null || true)
        if [[ -n "$PID" && -z "$CRASH_LOG" ]]; then
          pass "Cold-launch smoke test PASSED: $APP_ID running (PID $PID) with 0 crash-buffer entries"
        else
          fail "Cold-launch smoke test FAILED (PID='${PID:-dead}')"
          [[ -n "$CRASH_LOG" ]] && echo "$CRASH_LOG" | head -n 15 | sed 's/^/         | /'
        fi

        if echo "$MAIN_LOG" | grep -qE "SerializationException|JsonDecodingException"; then
          fail "Logcat detected Kotlinx Serialization / JSON decode exception during cold launch!"
        else
          pass "Zero SerializationException / JsonDecodingException errors on cold launch"
        fi

        if echo "$MAIN_LOG" | grep -q "SecurityException.*ACCESS_NETWORK_STATE"; then
          fail "Logcat detected SecurityException for ACCESS_NETWORK_STATE during cold launch!"
        else
          pass "Zero ConnectivityManager SecurityException errors on cold launch"
        fi

        if echo "$MAIN_LOG" | grep -qE "Davey! duration=[3-9][0-9]{3}ms|Skipped [1-9][0-9]{2} frames"; then
          warn "Main-thread jank (Davey / skipped frames) detected during cold launch — inspect logcat"
        else
          pass "No severe main-thread frame drops detected during cold launch"
        fi
      else
        warn "$APP_ID is not installed on $FIRST_DEV; skipping live launch smoke test"
      fi
    fi
  fi
else
  manual "Run with --device while a current Pixel/Galaxy or 16 KB emulator is connected to execute connectedDebugAndroidTest (ZB-T-06 + ZB-T-10) + live cold-launch smoke test"
fi

# ==============================================================================
# 10. PLAY CONSOLE REFERENCE SNAPSHOT
# ==============================================================================
section "10. PLAY CONSOLE MANIFEST REFERENCE SNAPSHOT"

info "All <uses-permission> ($(py_get 'print(len(d["permissions"]))')):"
py_get '
for p in sorted(d["permissions"], key=lambda x: x["name"]):
    flg = "  [flags=" + p["flags"] + "]" if p["flags"] else ""
    print("         | " + p["name"] + flg)
'

info "All <uses-feature> ($(py_get 'print(len(d["features"]))')):"
py_get '
for f in sorted(d["features"], key=lambda x: x["label"]):
    print("         | " + f["label"] + "  (required=" + f["required"] + ")")
'

info "Exported components ($(py_get 'print(len(d["exported_components"]))')):"
py_get '
for c in sorted(d["exported_components"]):
    print("         | " + c)
'

# ==============================================================================
# 11. HUMAN-ONLY ALPHA / PILOT SIGN-OFFS & SCOREBOARD
# ==============================================================================
section "11. REMAINING HUMAN-ONLY SIGN-OFFS"
manual "Fresh-Install Clean State (ZB-P0-10/11): verify cold start shows Onboarding/Home with 0 cart items, 0 orders, 0 points, no auto-applied reward, and explicit 'Select a location' state"
manual "Physical Airplane-Mode Drill (ZB-T-11): on current Pixel + Galaxy, fresh install with Airplane Mode ON -> walk all 11 routes (generic art, 10 preview categories, grayed CTAs, offline banner) -> disable Airplane Mode -> banner dismisses & live menu hydrates with NO restart -> place order -> enable Airplane Mode -> pickup code & real QR remain full-contrast and readable while Place Order/Cancel are disabled"
manual "Physical Device Golden Path (ZB-T-06/07): verify Walk-Up, Drive-Through, and Café (counter + table QR / wrong-table-token rejection), double-tap checkout dedup, sold-out blocking, station outage banner, reorder skipping unavailable items, and Account Deletion wipe"
manual "Accessibility & Display (ZB-P2-16): test TalkBack traversal (incl. 'Unavailable offline' announcements), 48dp touch targets, font scale 2.0 clipping, and predictive back gestures"
manual "Screenshots & Assets (§1.4 / ZB-P1-28): fix docs/screens/ filenames (Home.png / Menu.png swapped), add Customize/Cart/Orders/Rewards/Account captures, and replace Unsplash placeholders before external pilot"
manual "Play Console & Signing (ZB-R-01/02/03): sign AAB with upload keystore outside repo, re-run with --signed-aab <path>, verify versionCode ($M_VC), Data Safety disclosures, in-app account deletion, 16 KB compliance, and document any alpha simulation flags in ZB-R-03"

section "FINAL END-TO-END SCOREBOARD"
printf "${GREEN}PASS${NC}   : %d\n" "$PASS"
printf "${RED}FAIL${NC}   : %d\n" "$FAIL"
printf "${YELLOW}WARN${NC}   : %d\n" "$WARN"
printf "${BOLD}MANUAL${NC} : %d\n" "$MANUAL"

if [[ "$FAIL" -gt 0 ]]; then
  exit 1
fi
exit 0