#!/usr/bin/env bash
# ==============================================================================
# SeaWeed — Full End-to-End Verification & Production Readiness Suite (Alpha R3+)
# ==============================================================================
# Covers:
#   0. Tooling & Auto-ADB Resolution (reads local.properties sdk.dir)
#   1. Git Scope, Tree Hygiene, Debug Leftovers, Stripe/Secret & Firebase Guards
#   2. Full Gradle Build, Unit Tests (Settings-Verified SeaWeed Modules), Lint & R8 AAB
#   3. Test Quality, 8-Gear, Database/Migration & Envelope Test Tally
#   4. Deep Merged Release Manifest XML Audit (minSdk, targetSdk, Permissions,
#      NFC/FGS/AD_ID removal, Stripe/Health leak guard, Firebase, Backup Rules)
#   5. SeaWeed Production-Readiness Code, 8-Gear, Crypto, AI & 16 KB Audit
#      (useLegacyPackaging, zero V1 multimodal bitmap shortcut, minor-unit math,
#       Dispatchers.Default off-main-thread, Room migration safety, AppCheck
#       PlayIntegrity gate, PipelineGearLogger release guard, shared
#       FirebaseAiClient schema neutrality, theme tokens & collectAsStateWithLifecycle)
#   6. Privacy Policy, Store Copy, Release Docs & Live Content/URL Parity Check
#   7. Lint Baseline & Release Lint XML Audit
#   8. Release AAB Binary Inspection, 16 KB ELF Alignment, Baseline Profile,
#      ProGuard Hygiene & R8 Symbol Survival (+ optional signed-AAB verify)
#   9. On-Device Instrumented Tests + 16 KB Page Size & Cold-Launch Smoke Test
#  10. Play Console Manifest Reference Snapshot
#  11. Human-Only Pre-Submission Sign-Offs & Scoreboard
#
# Compatible with macOS (Bash 3.2+ / Zsh / Python 3.8+) and Linux.
# ==============================================================================
set -u

SEAWEED_DIR="applications/seaweed"
MOBILE_DIR="${SEAWEED_DIR}/apps/mobile"
MOBILE_GRADLE=":applications:seaweed:apps:mobile"
AI_SHARED_DIR="features/ai"
APP_ID="com.zoewave.probase.seaweed"
EXPECTED_PROJECT_NUMBER="786488326984"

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
Usage: ./scripts/test_seaweed_e2e.sh [OPTIONS]

Options:
  (default)            Full Gradle build, unit tests across all SeaWeed modules,
                       lintRelease, bundleRelease (R8), AAB + 16 KB ELF alignment
                       inspection, merged manifest audit, SeaWeed 8-gear/crypto/AI
                       code audits, and live Privacy Policy content + parity check.
  --fast               Skip Gradle build/test execution; audit existing outputs only.
  --device             Auto-resolve adb (including local.properties), check device
                       PAGE_SIZE, run connectedDebugAndroidTest, and execute a live
                       cold-launch + crash/logcat check on the connected device.
  --offline            Skip live curl HTTP check against the hosted Privacy Policy.
  --signed-aab <path>  Verify an Android Studio manually-signed release AAB using
                       jarsigner -verify.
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

if [[ ! -d "$MOBILE_DIR" ]]; then
  echo "ERROR: Run this script from the repository root (cannot find $MOBILE_DIR)."
  exit 1
fi

if ! command -v python3 >/dev/null 2>&1; then
  echo "ERROR: python3 is required to parse AndroidManifest.xml, JUnit XMLs, ELF headers, and AAB archives."
  exit 1
fi

printf "${BOLD}SeaWeed — Full End-to-End Verification & Production Readiness Suite${NC}\n"
printf "Timestamp    : %s\n" "$(date '+%Y-%m-%d %H:%M:%S %Z')"
printf "Branch       : %s\n" "$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo 'unknown')"
printf "Commit       : %s\n" "$(git rev-parse --short HEAD 2>/dev/null || echo 'unknown')"
printf "Dirty Tree   : %s modified/untracked files\n" "$(git status --porcelain 2>/dev/null | wc -l | tr -d ' ')"
printf "Mode         : gradle=%s device=%s offline=%s signed_aab=%s\n" "$RUN_GRADLE" "$RUN_DEVICE" "$SKIP_LIVE_NET" "${SIGNED_AAB:-none}"

# ==============================================================================
# 1. GIT SCOPE, TREE HYGIENE, DEBUG LEFTOVERS & SECRET LEAK GUARD
# ==============================================================================
section "1. GIT SCOPE, TREE HYGIENE & SECRET LEAK GUARD"

DIRTY_FILES=$(git status --porcelain 2>/dev/null | awk '{print $NF}' || true)
OUT_OF_SCOPE=$(echo "$DIRTY_FILES" | grep -E '^(applications/(ashbike|kocolor|photodo|goswift)|features/xr/)' || true)
if [[ -n "$OUT_OF_SCOPE" ]]; then
  warn "Uncommitted edits detected outside SeaWeed scope (review before committing):"
  echo "$OUT_OF_SCOPE" | sed 's/^/         | /'
else
  pass "No uncommitted edits in sibling apps or XR/Glass modules"
fi

if git ls-files --error-unmatch seaweed_audit_report.txt >/dev/null 2>&1; then
  fail "seaweed_audit_report.txt is tracked in git — untrack with: git rm --cached seaweed_audit_report.txt"
else
  pass "seaweed_audit_report.txt is not tracked in git"
fi

# SW-001: Retired Gemini model guard (gemini-1.5 / gemini-2.5 404 in Firebase AI Logic)
SEARCH_AI_TARGETS=("$SEAWEED_DIR")
[[ -d "$AI_SHARED_DIR" ]] && SEARCH_AI_TARGETS+=("$AI_SHARED_DIR")

HAS_OLD_GEMINI=$(src_search_i "gemini-1\.5|gemini-2\.5" "${SEARCH_AI_TARGETS[@]}" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v 'Auto-migrating' | grep -v 'Deprecated model' | grep -v 'isDeprecatedModel' || true)
if [[ -n "$HAS_OLD_GEMINI" ]]; then
  fail "SW-001: Found retired gemini-1.5/2.5 model references in production .kt files:"
  echo "$HAS_OLD_GEMINI" | head -n 10 | sed 's/^/         | /'
else
  pass "SW-001: No retired gemini-1.5/2.5 models hardcoded in SeaWeed or :features:ai sources"
fi

# SW-002: API key query string leak guard
HAS_KEY_QS=$(src_search_i '\?key=' "${SEARCH_AI_TARGETS[@]}" | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$HAS_KEY_QS" ]]; then
  fail "SW-002: Found ?key= API key in URL query string (use x-goog-api-key header instead):"
  echo "$HAS_KEY_QS" | head -n 8 | sed 's/^/         | /'
else
  pass "SW-002: No API keys passed in URL query strings"
fi

# SW-003: Hardcoded App Check debug token guard
HAS_DEBUG_TOKEN=$(src_search_i '44248c92-1d34-48c1-aa0e-d11d4d7f6d1d|appcheck:debugtokens' "${SEARCH_AI_TARGETS[@]}" \
  | grep -E '^[^:]+\.(kt|java|xml|kts):' || true)
if [[ -n "$HAS_DEBUG_TOKEN" ]]; then
  fail "SW-003: Found hardcoded Firebase App Check debug token in source files:"
  echo "$HAS_DEBUG_TOKEN" | sed 's/^/         | /'
else
  pass "SW-003: Zero hardcoded Firebase App Check debug tokens in sources"
fi

# SW-004: Build artifacts & keystores tracked in git
TRACKED_BUILD=$(git ls-files "${SEAWEED_DIR}/*/build/*" "${SEAWEED_DIR}/*/*/build/*" "${SEAWEED_DIR}/**/*.aab" "${SEAWEED_DIR}/**/*.apk" 2>/dev/null || true)
if [[ -n "$TRACKED_BUILD" ]]; then
  fail "Build output(s) tracked in git under $SEAWEED_DIR:"
  echo "$TRACKED_BUILD" | head -n 10 | sed 's/^/         | /'
else
  pass "Zero build/ artifacts tracked in git under $SEAWEED_DIR"
fi

TRACKED_KEYSTORE=$(git ls-files "${SEAWEED_DIR}/*.jks" "${SEAWEED_DIR}/**/*.jks" "${SEAWEED_DIR}/**/*.keystore" 2>/dev/null || true)
if [[ -n "$TRACKED_KEYSTORE" ]]; then
  fail "Keystore file tracked in git (MUST be removed and rotated!):"
  echo "$TRACKED_KEYSTORE" | sed 's/^/         | /'
else
  pass "Zero .jks/.keystore files tracked in git under $SEAWEED_DIR"
fi

# SW-005: Raw Google API keys in tracked files (excluding google-services.json)
LEAKED_KEY_FILES=$(git ls-files "${SEAWEED_DIR}/" "${AI_SHARED_DIR}/" "scripts/" 2>/dev/null | grep -v "google-services\.json$" | while IFS= read -r f; do
  [[ -f "$f" ]] || continue
  if grep -qE 'AIzaSy[0-9A-Za-z_-]{20,}' "$f" 2>/dev/null; then
    echo "$f"
  fi
done || true)
if [[ -n "$LEAKED_KEY_FILES" ]]; then
  fail "Tracked file(s) appear to contain a raw Google API key (keys redacted):"
  echo "$LEAKED_KEY_FILES" | sed 's/^/         | /'
else
  pass "No raw Google API keys found in tracked SeaWeed, :features:ai, or script files"
fi

# SW-006: Debug leftovers in production Kotlin sources (PipelineGearLogger.kt excluded as gated)
DEBUG_LEFTOVERS=$(src_search '\b(Log\.d|println)\s*\(|//\s*(TODO|FIXME)\b' "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' | grep -v 'PipelineGearLogger\.kt:' || true)
if [[ -n "$DEBUG_LEFTOVERS" ]]; then
  warn "Debug leftovers (Log.d / println / TODO / FIXME) found in SeaWeed main sources:"
  echo "$DEBUG_LEFTOVERS" | head -n 10 | sed 's/^/         | /'
else
  pass "Zero ungated Log.d / println / TODO / FIXME leftovers in SeaWeed production sources"
fi

# SW-007: Placeholder Example*Test* files
SEAWEED_EXAMPLES=$(git ls-files "${SEAWEED_DIR}/*Example*Test*" "${SEAWEED_DIR}/**/*Example*Test*" 2>/dev/null || true)
if [[ -n "$SEAWEED_EXAMPLES" ]]; then
  warn "Placeholder Example*Test* files still tracked in SeaWeed:"
  echo "$SEAWEED_EXAMPLES" | sed 's/^/         | /'
else
  pass "Zero Example*Test* placeholder files in SeaWeed"
fi

# SW-008: Firebase google-services.json & project number parity (for Gemma Cloudflare proxy)
if [[ -f "$MOBILE_DIR/google-services.json" ]]; then
  pass "google-services.json present under $MOBILE_DIR"
  GS_META=$(python3 - "$MOBILE_DIR/google-services.json" "$APP_ID" <<'PY'
import sys, json
d = json.load(open(sys.argv[1], "r", encoding="utf-8"))
target = sys.argv[2]
pinfo = d.get("project_info", {})
pid = pinfo.get("project_id", "")
pnum = str(pinfo.get("project_number", ""))
pkgs = [c.get("client_info", {}).get("android_client_info", {}).get("package_name", "") for c in d.get("client", [])]
has_target = target in pkgs
print("{}|{}|{}|{}|{}".format(pid, pnum, len(pkgs), has_target, ",".join(pkgs)))
PY
)
  IFS='|' read -r GS_PID GS_PNUM GS_CNT GS_HAS GS_PKGS <<< "$GS_META"
  info "google-services.json: project_id=$GS_PID, project_number=$GS_PNUM, client_count=$GS_CNT"
  if [[ "$GS_HAS" == "True" ]]; then
    pass "google-services.json includes client entry for $APP_ID"
  else
    fail "google-services.json does NOT include $APP_ID (found: $GS_PKGS)"
  fi
  if [[ "$GS_PNUM" == "$EXPECTED_PROJECT_NUMBER" ]]; then
    pass "Firebase project_number=$GS_PNUM matches Gemma proxy FIREBASE_PROJECT_NUMBER allowlist"
  else
    warn "Firebase project_number=$GS_PNUM differs from expected $EXPECTED_PROJECT_NUMBER — verify Cloudflare kocolor-gemma-proxy FIREBASE_PROJECT_NUMBER!"
  fi
else
  fail "Missing $MOBILE_DIR/google-services.json"
fi

# SW-009: Stripe / hardcoded test payment secret guard (R3-003)
STRIPE_LEFTOVERS=$(src_search 'Stripe|PaymentSheet|pi_test_|pay_with_stripe' "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.(kt|xml|kts|gradle):' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$STRIPE_LEFTOVERS" ]]; then
  fail "SW-009 (R3-003): Found Stripe / PaymentSheet / pi_test_ reference in SeaWeed sources:"
  echo "$STRIPE_LEFTOVERS" | head -n 10 | sed 's/^/         | /'
else
  pass "SW-009: Zero Stripe / PaymentSheet / pi_test_ references in SeaWeed code, resources, or Gradle files"
fi

# ==============================================================================
# 2. FULL GRADLE BUILD, UNIT TESTS, LINT & R8 BUNDLE
# ==============================================================================
section "2. GRADLE BUILD, UNIT TESTS, LINT & R8 BUNDLE"

SETTINGS_FILE=""
[[ -f "settings.gradle.kts" ]] && SETTINGS_FILE="settings.gradle.kts"
[[ -z "$SETTINGS_FILE" && -f "settings.gradle" ]] && SETTINGS_FILE="settings.gradle"

# Dynamically discover Gradle sub-modules under applications/seaweed verified against settings.gradle(.kts)
MODULE_DIRS=()
while IFS= read -r bfile; do
  mod_dir=$(dirname "$bfile")
  [[ "$mod_dir" == "$SEAWEED_DIR" ]] && continue
  [[ "$mod_dir" == "$MOBILE_DIR" ]] && continue
  gradle_path=":$(echo "$mod_dir" | tr '/' ':')"
  if [[ -n "$SETTINGS_FILE" ]] && ! grep -qF "$gradle_path" "$SETTINGS_FILE"; then
    warn "Orphaned SeaWeed module dir not in $SETTINGS_FILE (skipping tests — delete if unused): $mod_dir"
    continue
  fi
  MODULE_DIRS+=("$mod_dir")
done < <(find "$SEAWEED_DIR" -maxdepth 4 \( -name "build.gradle.kts" -o -name "build.gradle" \) -not -path "*/build/*" 2>/dev/null | sort)

# Also include shared :features:ai modules in unit test runs if present (skip asset packs)
AI_TEST_TASKS=()
if [[ -d "$AI_SHARED_DIR" ]]; then
  while IFS= read -r bfile; do
    mod_dir=$(dirname "$bfile")
    [[ "$mod_dir" == "$AI_SHARED_DIR" ]] && continue
    [[ "$mod_dir" == *"/model_pack" ]] && continue
    gradle_path=":$(echo "$mod_dir" | tr '/' ':')"
    if [[ -n "$SETTINGS_FILE" ]] && ! grep -qF "$gradle_path" "$SETTINGS_FILE"; then
      continue
    fi
    AI_TEST_TASKS+=("${gradle_path}:testDebugUnitTest")
  done < <(find "$AI_SHARED_DIR" -maxdepth 3 \( -name "build.gradle.kts" -o -name "build.gradle" \) -not -path "*/build/*" 2>/dev/null | sort)
fi

CORE_TASKS=(
  "${MOBILE_GRADLE}:processReleaseMainManifest"
  "${MOBILE_GRADLE}:testDebugUnitTest"
  "${MOBILE_GRADLE}:assembleDebugAndroidTest"
  "${MOBILE_GRADLE}:lintRelease"
  "${MOBILE_GRADLE}:bundleRelease"
)

MODULE_TEST_TASKS=()
for mod_dir in "${MODULE_DIRS[@]}"; do
  gradle_path=":$(echo "$mod_dir" | tr '/' ':')"
  MODULE_TEST_TASKS+=("${gradle_path}:testDebugUnitTest")
done

if [[ "$RUN_GRADLE" -eq 1 ]]; then
  rm -f "$MOBILE_DIR/build/outputs/bundle/release/"*.aab 2>/dev/null || true
  if [[ ! -x "./gradlew" ]]; then
    fail "./gradlew not found or not executable in repo root"
    exit 1
  fi

  info "Clearing stale JUnit XML reports in SeaWeed scope before executing tests..."
  rm -rf "$MOBILE_DIR/build/test-results" 2>/dev/null || true
  for mod_dir in "${MODULE_DIRS[@]}"; do
    rm -rf "$mod_dir/build/test-results" 2>/dev/null || true
  done

  ALL_TASKS=("${CORE_TASKS[@]}")
  [[ "${#MODULE_TEST_TASKS[@]}" -gt 0 ]] && ALL_TASKS+=("${MODULE_TEST_TASKS[@]}")
  [[ "${#AI_TEST_TASKS[@]}" -gt 0 ]] && ALL_TASKS+=("${AI_TEST_TASKS[@]}")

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
# 3. JUNIT SCOREBOARD, 8-GEAR & DATABASE/ENVELOPE TEST QUALITY AUDIT
# ==============================================================================
section "3. JUNIT SCOREBOARD & TEST QUALITY AUDIT"

JUNIT_REPORT=$(python3 - "$SEAWEED_DIR" <<'PY'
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
  fail "BLOCKER: 0 automated unit tests executed across SeaWeed (verify 8-gear & model tests)"
elif [[ "${SKIP_T:-0}" -gt 0 ]]; then
  warn "$SKIP_T unit test(s) were skipped/ignored (tests=$TOTAL_T, failures=$FAIL_T, errors=$ERR_T)"
else
  fail "Unit test issue: suites=${SUITES:-0}, tests=${TOTAL_T:-0}, failures=${FAIL_T:-0}, errors=${ERR_T:-0}"
  echo "$JUNIT_REPORT" | grep "^FAILFILE|" | sed 's/^FAILFILE|/         | /'
fi

# Verify core 8-Gear SeaWeed unit test suites executed
EXECUTED_SUITES=$(echo "$JUNIT_REPORT" | grep "^SUITE|" || true)
for req_suite in "StrictMoneyParser" "CoordinateTransformMapper" "BundleTrimmer" "Validator" "ChunkInterpretationMerger" "EndToEndPipeline"; do
  if echo "$EXECUTED_SUITES" | grep -qi "$req_suite"; then
    pass "Mandatory 8-Gear test suite executed: *$req_suite*"
  else
    warn "Expected 8-Gear test suite not detected in JUnit XMLs: *$req_suite*"
  fi
done

# Check Room migration / database & Envelope test coverage (R3-001 / R3-011)
DB_TEST_COUNT=$(echo "$JUNIT_REPORT" | grep "^MOD|${SEAWEED_DIR}/database|" | awk -F'|' '{s+=$3} END {print int(s)}')
if [[ "${DB_TEST_COUNT:-0}" -gt 0 ]]; then
  pass "Room database / migration tests executed: $DB_TEST_COUNT test(s) in :database"
else
  warn "0 unit tests executed in ${SEAWEED_DIR}/database (add Room v1->v2->v3 migration & DAO tests)"
fi

ENV_TEST_COUNT=$(echo "$JUNIT_REPORT" | grep "^MOD|${SEAWEED_DIR}/features/spendingcontrol|" | awk -F'|' '{s+=$3} END {print int(s)}')
if [[ "${ENV_TEST_COUNT:-0}" -gt 0 ]]; then
  pass "Envelope / spending-control tests executed: $ENV_TEST_COUNT test(s)"
else
  warn "0 unit tests executed in ${SEAWEED_DIR}/features/spendingcontrol (add Envelope CRUD & override tests before Beta)"
fi

# Pocket Money calculator unit tests (calculator lives in :model; UI/DB deferred to Alpha 2)
if echo "$EXECUTED_SUITES" | grep -qi "PocketMoney"; then
  pass "Pocket Money calculator unit suite executed cleanly"
else
  info "Pocket Money calculator unit suite not detected"
fi

ANDROID_TEST_COUNT=$(find "$SEAWEED_DIR" -path "*/src/androidTest/*" -type f -name "*.kt" 2>/dev/null | wc -l | tr -d ' ')
if [[ "${ANDROID_TEST_COUNT:-0}" -gt 0 ]]; then
  pass "Instrumentation test source(s) present: $ANDROID_TEST_COUNT Kotlin file(s) under src/androidTest"
else
  warn "0 instrumentation test files found under $SEAWEED_DIR/*/src/androidTest (add Compose/Room/Nav3 smoke tests)"
fi

IGNORED_TESTS=$(src_search "@Ignore" "$SEAWEED_DIR" | grep -E '/src/(test|androidTest)/' || true)
if [[ -n "$IGNORED_TESTS" ]]; then
  warn "@Ignore annotation(s) found in SeaWeed test sources:"
  echo "$IGNORED_TESTS" | sed 's/^/         | /'
else
  pass "Zero @Ignore annotations in SeaWeed test sources"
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
    for k in ("allowBackup", "fullBackupContent", "dataExtractionRules", "usesCleartextTraffic", "debuggable"):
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
[[ -n "$M_MIN" && "$M_MIN" -ge 26 ]] && pass "minSdk=$M_MIN valid for Keystore/Tink/Room/CameraX" || warn "minSdk='$M_MIN' (verify Tink/Keystore compatibility)"
[[ -n "$M_TGT" && "$M_TGT" -ge 35 ]] && pass "targetSdk=$M_TGT satisfies Google Play API 35+ requirement" || fail "targetSdk='$M_TGT' is below 35"
[[ "$M_DBG" != "true" ]] && pass "Release manifest is not debuggable" || fail "Release manifest has android:debuggable=true!"
[[ "$M_CLEAR" != "true" ]] && pass "Cleartext HTTP traffic is not enabled in release manifest" || fail "BLOCKER: usesCleartextTraffic=true found in financial app release manifest!"

# Firebase telemetry metadata
CRASH_FLAG=$(py_get 'print(d["meta_data"].get("firebase_crashlytics_collection_enabled", ""))')
ANAL_FLAG=$(py_get 'print(d["meta_data"].get("firebase_analytics_collection_enabled", ""))')
DEACT_FLAG=$(py_get 'print(d["meta_data"].get("firebase_analytics_collection_deactivated", ""))')
if [[ "$CRASH_FLAG" == "false" || "$ANAL_FLAG" == "false" || "$DEACT_FLAG" == "true" ]]; then
  warn "Crashlytics or Analytics disabled in merged manifest (crash='$CRASH_FLAG', anal='$ANAL_FLAG', deact='$DEACT_FLAG')"
else
  pass "Crashlytics & Analytics enabled by default in merged manifest"
fi

# Banned/unneeded permissions (includes NFC & FOREGROUND_SERVICE_DATA_SYNC)
BANNED_PERMS=$(py_get '
banned = {
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
    "android.permission.NFC",
    "android.permission.RECORD_AUDIO",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.ACCESS_BACKGROUND_LOCATION",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_EXTERNAL_STORAGE",
    "android.permission.READ_CONTACTS",
    "android.permission.READ_SMS"
}
print("\n".join(sorted(p["name"] for p in d["permissions"] if p["name"] in banned)))
')
if [[ -n "$BANNED_PERMS" ]]; then
  fail "Unneeded/privacy-sensitive permissions leaked into merged manifest:"
  echo "$BANNED_PERMS" | sed 's/^/         | /'
else
  pass "AD_ID, AdServices, NFC, FGS_DATA_SYNC, Mic, Location, Contacts, SMS & legacy Storage permissions all absent"
fi

# Guard against unused Stripe or Health Connect components leaking into merged manifest
LEAKED_COMPS=$(py_get '
bad = [c for c in d["all_components"] if "com.stripe.android." in c or "androidx.health." in c]
print("\n".join(sorted(bad)))
')
if [[ -n "$LEAKED_COMPS" ]]; then
  fail "BLOCKER (R3-003): Unused Stripe or Health Connect components leaked into merged manifest:"
  echo "$LEAKED_COMPS" | sed 's/^/         | /'
else
  pass "Zero Stripe or Health Connect components in merged release manifest"
fi

HAS_CAMERA=$(py_get 'print(any(p["name"]=="android.permission.CAMERA" for p in d["permissions"]))')
if [[ "$HAS_CAMERA" == "True" ]]; then
  pass "android.permission.CAMERA is retained for receipt scanning"
else
  fail "android.permission.CAMERA missing from merged manifest!"
fi

CAM_FEAT_REQ=$(py_get '
feats = [f["required"] for f in d["features"] if f["name"]=="android.hardware.camera"]
print(feats[0] if feats else "missing")
')
if [[ "$CAM_FEAT_REQ" == "false" ]]; then
  pass "android.hardware.camera marked required=false (tablets/Chromebooks supported)"
else
  warn "android.hardware.camera required='$CAM_FEAT_REQ' — consider setting android:required=\"false\""
fi

# Strict Financial Backup & Keystore Exclusion Audit
ALLOW_BACKUP=$(py_get 'print(d["app_attrs"].get("allowBackup", ""))')
BACKUP_RULE=$(py_get 'print(d["app_attrs"].get("fullBackupContent", ""))')
EXTRACT_RULE=$(py_get 'print(d["app_attrs"].get("dataExtractionRules", ""))')
if [[ "$ALLOW_BACKUP" == "false" ]]; then
  pass "Backup disabled (allowBackup=false) — Room DB & Tink AndroidKeysetManager safe from cloud backup"
elif [[ -n "$BACKUP_RULE" && -n "$EXTRACT_RULE" ]]; then
  pass "Explicit backup rules declared (fullBackupContent='$BACKUP_RULE', dataExtractionRules='$EXTRACT_RULE')"
  BACKUP_XML_FILES=$(find "$MOBILE_DIR/src/main/res/xml" -type f \( -iname "*backup*" -o -iname "*extraction*" \) 2>/dev/null || true)
  if [[ -n "$BACKUP_XML_FILES" ]]; then
    if grep -q "sharedpref" $BACKUP_XML_FILES 2>/dev/null && grep -q "database" $BACKUP_XML_FILES 2>/dev/null; then
      pass "Backup/extraction XML explicitly excludes both database (Room .db) and sharedpref (Tink keysets)"
    else
      fail "BLOCKER: Backup XML must exclude BOTH database (Room .db) AND sharedpref (Tink AndroidKeysetManager keysets)!"
    fi
  fi
else
  fail "BLOCKER: allowBackup='$ALLOW_BACKUP' without BOTH fullBackupContent & dataExtractionRules risks backing up Tink keysets / Room DB!"
fi

# ==============================================================================
# 5. SEAWEED CODE, 8-GEAR PIPELINE, CRYPTO, AI & 16 KB AUDIT
# ==============================================================================
section "5. SEAWEED 8-GEAR, CRYPTO, AI & 16 KB PACKAGING AUDIT"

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
    fail "BLOCKER: useLegacyPackaging = true in $APP_CONV_PLUGIN breaks 16 KB page-size compliance!"
    echo "$LEGACY_LINES" | sed 's/^/         | /'
  elif echo "$LEGACY_LINES" | grep -q "=\s*false"; then
    pass "16 KB packaging: $APP_CONV_PLUGIN cleanly sets useLegacyPackaging = false"
  else
    pass "16 KB packaging: $APP_CONV_PLUGIN relies on AGP default (useLegacyPackaging = false)"
  fi
else
  warn "Could not locate AndroidApplicationConventionPlugin.kt under build-logic/"
fi

# 5B: SeaWeed 8-Gear Financial Pipeline, Crypto & AI Integrity Checks
info "--- 5B. SeaWeed 8-Gear Financial Pipeline, Crypto & AI Checks ---"

# Check 1: Zero V1 raw bitmap sent directly to multimodal LLM in SeaWeed receipt flow
MULTIMODAL_SHORTCUT=$(src_search '\bimage\s*\(\s*(rawBitmap|cleanedBitmap|bitmap)\s*\)' "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$MULTIMODAL_SHORTCUT" ]]; then
  fail "BLOCKER: V1 multimodal raw Bitmap shortcut still present in SeaWeed (must send PII-redacted JSON only!):"
  echo "$MULTIMODAL_SHORTCUT" | sed 's/^/         | /'
else
  pass "V2 text-only AI contract verified: zero raw Bitmap images passed to LLM in SeaWeed"
fi

# Check 2: DocumentPipelineOrchestrator uses Dispatchers.Default/IO and avoids slow WEBP_LOSSLESS
ORCH_FILE=$(find "$SEAWEED_DIR" -type f -name "DocumentPipelineOrchestrator.kt" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$ORCH_FILE" && -f "$ORCH_FILE" ]]; then
  if grep -Eq "Dispatchers\.(Default|IO)" "$ORCH_FILE"; then
    pass "ANR guard: DocumentPipelineOrchestrator runs off main thread (Dispatchers.Default/IO)"
  else
    fail "BLOCKER: DocumentPipelineOrchestrator missing Dispatchers.Default/IO (risks 7s+ main-thread Davey freeze!)"
  fi
  if grep -q "WEBP_LOSSLESS" "$ORCH_FILE"; then
    fail "Performance blocker: WEBP_LOSSLESS found in DocumentPipelineOrchestrator (switch to JPEG quality 85)"
  else
    pass "Fast bitmap compression verified (no slow WEBP_LOSSLESS in DocumentPipelineOrchestrator)"
  fi
else
  fail "DocumentPipelineOrchestrator.kt not found under $SEAWEED_DIR"
fi

# Check 3: Zero destructive Room migrations in SeaWeed production code
DESTRUCTIVE_MIG=$(src_search "fallbackToDestructiveMigration" "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$DESTRUCTIVE_MIG" ]]; then
  fail "BLOCKER: fallbackToDestructiveMigration found in SeaWeed production DB code (will wipe user financial ledger!):"
  echo "$DESTRUCTIVE_MIG" | sed 's/^/         | /'
else
  pass "Zero fallbackToDestructiveMigration calls in SeaWeed production database code"
fi

# Check 4A: Zero floating-point money parsing in deterministic engine
FLOAT_ENGINE=$(src_search '\.(toDouble|toDoubleOrNull|toFloat|toFloatOrNull)\s*\(' "$SEAWEED_DIR" \
  | grep -E '^[^:]*(StrictMoneyParser|PocketMoney|ArithmeticReconciler).*\.kt:' | grep -v '/src/test/' || true)
if [[ -n "$FLOAT_ENGINE" ]]; then
  fail "BLOCKER: Floating-point money conversion found in deterministic financial engine:"
  echo "$FLOAT_ENGINE" | sed 's/^/         | /'
else
  pass "Integer minor-unit math verified: zero Double/Float parsing in deterministic engine"
fi

# Check 4B: Visibility check for float write-path / scale math in ViewModels & Repositories (R3-004 / R3-005)
FLOAT_WRITE_MATH=$(src_search '(\*\s*100\b|/\s*100\.0\b)' "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' | grep -v 'CurrencyUtils' || true)
if [[ -n "$FLOAT_WRITE_MATH" ]]; then
  warn "R3-004/R3-005: Float/fixed-100 money math still present outside CurrencyUtils (refactor before non-USD/Beta):"
  echo "$FLOAT_WRITE_MATH" | head -n 8 | sed 's/^/         | /'
else
  pass "Zero fixed *100 / /100.0 money math found outside CurrencyUtils"
fi

# Check 5: AppCheckInitializer strictly gates DebugAppCheckProviderFactory behind BuildConfig.DEBUG
APPCHECK_FILE=$(find "$SEAWEED_DIR" "$AI_SHARED_DIR" -type f -name "*AppCheck*Initializer*.kt" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$APPCHECK_FILE" && -f "$APPCHECK_FILE" ]]; then
  if grep -q "PlayIntegrityAppCheckProviderFactory" "$APPCHECK_FILE" && grep -q "BuildConfig.DEBUG" "$APPCHECK_FILE"; then
    pass "AppCheckInitializer gates DebugAppCheckProviderFactory on BuildConfig.DEBUG & uses PlayIntegrity for release"
  else
    fail "BLOCKER: Verify $APPCHECK_FILE gates DebugAppCheckProviderFactory behind BuildConfig.DEBUG and uses PlayIntegrityAppCheckProviderFactory!"
  fi
else
  warn "Could not locate AppCheckInitializer.kt under $SEAWEED_DIR or $AI_SHARED_DIR"
fi

# Check 6: Shared FirebaseAiClient does not hardcode KoColor schema/instructions
FB_AI_CLIENT=$(find "$AI_SHARED_DIR" -type f -name "FirebaseAiClient.kt" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$FB_AI_CLIENT" && -f "$FB_AI_CLIENT" ]]; then
  if grep -Eq "selectedClothingIds|KoColor Style Architect" "$FB_AI_CLIENT"; then
    fail "BLOCKER: Shared FirebaseAiClient.kt still contains hardcoded KoColor schema/systemInstruction!"
  else
    pass "Shared FirebaseAiClient.kt is schema-neutral (safe for SeaWeed, KoColor, PhotoDo, GoSwift)"
  fi
  if grep -q "TimeoutCancellationException" "$FB_AI_CLIENT"; then
    pass "FirebaseAiClient.kt implements fast TimeoutCancellationException failover"
  else
    warn "FirebaseAiClient.kt does not explicitly catch TimeoutCancellationException for fast failover"
  fi
else
  info "FirebaseAiClient.kt not found under $AI_SHARED_DIR (skipping shared client check)"
fi

# Check 7: Core Alpha components present (Gear 8 purge & ManifestHmacGenerator intentionally cut for Alpha)
for key_class in "TinkStreamingFileEncryptor" "BundleTrimmer" "PostLlmSemanticValidator" "SeaweedDiagnosticDelegate" "EnvelopeDao"; do
  found_cls=$(find "$SEAWEED_DIR" -type f -name "*${key_class}*.kt" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
  if [[ -n "$found_cls" ]]; then
    pass "Core component present: $key_class ($found_cls)"
  else
    warn "Core component not found by filename: *${key_class}*.kt"
  fi
done

# Check 8: PipelineGearLogger release build safety
GEAR_LOGGER=$(find "$SEAWEED_DIR" -type f -name "PipelineGearLogger.kt" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$GEAR_LOGGER" && -f "$GEAR_LOGGER" ]]; then
  if grep -q "isDebugEnabled" "$GEAR_LOGGER"; then
    pass "PipelineGearLogger supports isDebugEnabled release no-op gate"
    if src_search "PipelineGearLogger\.isDebugEnabled\s*=\s*BuildConfig\.DEBUG" "$SEAWEED_DIR" | grep -q .; then
      pass "PipelineGearLogger.isDebugEnabled is wired to BuildConfig.DEBUG in Application startup"
    else
      warn "Verify Application.onCreate() sets PipelineGearLogger.isDebugEnabled = BuildConfig.DEBUG so release builds never emit financial logs"
    fi
  else
    fail "BLOCKER: PipelineGearLogger.kt missing isDebugEnabled gate!"
  fi
fi

# 5C: UI, CameraX & Compose Hygiene Checks
info "--- 5C. UI, CameraX & Compose Hygiene Checks ---"

HARDCODED_DARK=$(src_search "Color\(0xFF0F0F0F\)|Color\(0xFF1E1E1E\)" "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v 'theme/Color' || true)
if [[ -n "$HARDCODED_DARK" ]]; then
  warn "Hardcoded dark surface Color(0xFF0F0F0F / 0xFF1E1E1E) found (prefer MaterialTheme.colorScheme):"
  echo "$HARDCODED_DARK" | head -n 6 | sed 's/^/         | /'
else
  pass "No hardcoded 0xFF0F0F0F / 0xFF1E1E1E dark surfaces found (uses MaterialTheme.colorScheme)"
fi

UNSAFE_COLLECT=$(src_search '\.collectAsState\s*\(' "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$UNSAFE_COLLECT" ]]; then
  warn "Found collectAsState() instead of lifecycle-aware collectAsStateWithLifecycle():"
  echo "$UNSAFE_COLLECT" | head -n 6 | sed 's/^/         | /'
else
  pass "Compose state collection uses collectAsStateWithLifecycle() (0 bare collectAsState calls)"
fi

# ==============================================================================
# 6. PRIVACY POLICY, STORE COPY, RELEASE DOCS & LIVE CONTENT/URL PARITY
# ==============================================================================
section "6. PRIVACY POLICY, STORE COPY & LIVE URL PARITY"

PRIVACY_DOC=$(find "$SEAWEED_DIR" -iname "PrivacyPolicy.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
DELETION_DOC=$(find "$SEAWEED_DIR" -iname "DataDeletion.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
PLAYSTORE_DOC=$(find "$SEAWEED_DIR" -iname "PlayStore.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
RELEASE_DOC=$(find "$SEAWEED_DIR" -iname "Release.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)

if [[ -n "$PRIVACY_DOC" && -f "$PRIVACY_DOC" ]]; then
  pass "Privacy policy doc found: $PRIVACY_DOC"
  if src_search_i "Crashlytics" "$PRIVACY_DOC" | grep -q . && src_search_i "Analytics" "$PRIVACY_DOC" | grep -q .; then
    pass "Privacy policy discloses Firebase Crashlytics and Analytics"
  else
    warn "Verify $PRIVACY_DOC discloses Firebase Crashlytics, Analytics, and optional cloud AI text processing"
  fi
else
  fail "PrivacyPolicy.md not found under $SEAWEED_DIR"
fi

[[ -n "$DELETION_DOC" && -f "$DELETION_DOC" ]] && pass "Data deletion instructions found: $DELETION_DOC" || warn "DataDeletion.md not found under $SEAWEED_DIR"
[[ -n "$PLAYSTORE_DOC" && -f "$PLAYSTORE_DOC" ]] && pass "PlayStore.md found: $PLAYSTORE_DOC" || warn "PlayStore.md not found under $SEAWEED_DIR"
[[ -n "$RELEASE_DOC" && -f "$RELEASE_DOC" ]] && pass "Release documentation found: $RELEASE_DOC" || warn "Release.md not found under $SEAWEED_DIR"

# Anchor strictly to Kotlin/XML sources so docs never match
PRIV_URL=$(src_search "https://[^\"'[:space:])<>]+" "$SEAWEED_DIR" \
  | grep -E '^[^:]+\.(kt|xml):' | grep -v '/src/test/' | grep -i "privacy" | grep -oE 'https://[^"'\''[:space:])<>]+' | head -n 1 || true)
if [[ -n "$PRIV_URL" ]]; then
  pass "In-app Privacy Policy URL wired: $PRIV_URL"
  if [[ "$SKIP_LIVE_NET" -eq 0 ]] && command -v curl >/dev/null 2>&1; then
    TMP_BODY=$(mktemp)
    HTTP_CODE=$(curl -A "Mozilla/5.0" -sL --retry 3 --retry-delay 2 -o "$TMP_BODY" -w "%{http_code}" --max-time 15 "$PRIV_URL" 2>/dev/null || echo "000")
    if [[ "$HTTP_CODE" == "200" ]]; then
      pass "Live Privacy Policy URL returned HTTP 200"
      if grep -qi "privacy" "$TMP_BODY" && grep -qi "seaweed" "$TMP_BODY"; then
        pass "Live Privacy Policy page body verified (contains SeaWeed privacy policy content)"
      else
        fail "BLOCKER (R3-006): Live URL ($PRIV_URL) returned HTTP 200 but does NOT contain SeaWeed privacy policy text (possible homepage redirect!)"
      fi
      if [[ "$PRIV_URL" == https://github.com/*/blob/* && -n "$PRIVACY_DOC" && -f "$PRIVACY_DOC" ]]; then
        RAW_URL=$(echo "$PRIV_URL" | sed 's#https://github.com/#https://raw.githubusercontent.com/#; s#/blob/#/#')
        TMP_LIVE=$(mktemp)
        if curl -A "Mozilla/5.0" -sL --retry 3 --retry-delay 2 --max-time 15 "$RAW_URL" -o "$TMP_LIVE" 2>/dev/null; then
          if cmp -s "$PRIVACY_DOC" "$TMP_LIVE"; then
            pass "Live hosted policy on GitHub matches local $PRIVACY_DOC byte-for-byte!"
          else
            warn "LIVE POLICY DRIFT: Hosted URL ($RAW_URL) differs from local $PRIVACY_DOC — push updated policy to main before Play submission!"
          fi
        fi
        rm -f "$TMP_LIVE"
      fi
    else
      fail "Live Privacy Policy URL returned HTTP $HTTP_CODE (must return public HTTP 200 without login)"
    fi
    rm -f "$TMP_BODY"
  else
    info "Skipped live HTTP check (--offline or curl unavailable)"
  fi
else
  fail "No in-app HTTPS Privacy Policy URL found in Kotlin/XML under $SEAWEED_DIR"
fi

# ==============================================================================
# 7. LINT BASELINE & RELEASE LINT XML AUDIT
# ==============================================================================
section "7. LINT BASELINE & RELEASE LINT REPORT"

[[ ! -f "$MOBILE_DIR/lint-baseline.xml" ]] && pass "No lint-baseline.xml suppressing issues" || warn "lint-baseline.xml exists under $MOBILE_DIR"
if src_search "lint-baseline|abortOnError\s*=\s*false" "$MOBILE_DIR/build.gradle.kts" | grep -q .; then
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

  # Structural + Baseline Profile + Pure-Python 16 KB ELF64 PT_LOAD alignment inspection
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
        if ei_class != 2:  # 64-bit ELF only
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
  [[ "$A_PROF" == "True" ]] && pass "Baseline profile (baseline.prof) bundled in AAB metadata" || warn "baseline.prof not found in AAB BUNDLE-METADATA"

  if [[ -n "$A_PACKS" ]]; then
    warn "Extra feature/asset-pack module(s) packaged in AAB: $A_PACKS"
  else
    pass "No extraneous feature/asset-pack modules packaged in AAB"
  fi

  UNALIGNED_LIBS=$(echo "$AAB_REPORT" | grep "^UNALIGNED|" | sed 's/^UNALIGNED|//' || true)
  if [[ -n "$UNALIGNED_LIBS" ]]; then
    fail "BLOCKER: Native 64-bit .so library(ies) NOT 16 KB ELF-aligned (check BundledSQLiteDriver / ML Kit versions!):"
    echo "$UNALIGNED_LIBS" | sed 's/^/         | /'
  elif [[ "${A_ALIGN64:-0}" -gt 0 ]]; then
    pass "16 KB ELF alignment PASSED: all $A_ALIGN64 64-bit native .so lib(s) have PT_LOAD p_align >= 16384"
  else
    pass "16 KB ELF alignment PASSED: 0 64-bit native .so libraries packaged"
  fi

  if [[ "${A_SO:-0}" -gt 0 && "${A_SYM:-0}" -eq 0 ]]; then
    warn "AAB contains $A_SO native .so files but 0 bundled debug symbols — verify ndk.debugSymbolLevel"
  elif [[ "${A_SO:-0}" -gt 0 ]]; then
    pass "Native debug symbols bundled inside AAB ($A_SYM entries for $A_SO .so libs)"
  fi
else
  fail "Release AAB not found under $MOBILE_DIR/build/outputs/bundle/release/"
fi

# ProGuard rules & R8 symbol survival for Serialization, Tink, Room & 8-Gear Engine
PROGUARD_FILE="$MOBILE_DIR/proguard-rules.pro"
if [[ -f "$PROGUARD_FILE" ]]; then
  pass "proguard-rules.pro present"
  if grep -qiE "serialization|tink" "$PROGUARD_FILE"; then
    pass "proguard-rules.pro contains explicit keep rules for Serialization & Tink"
  else
    warn "Verify $PROGUARD_FILE has explicit keep rules for @Serializable models and Tink"
  fi
  if grep -qiE "sqlcipher|kocolor" "$PROGUARD_FILE"; then
    warn "R3-010: Stale sqlcipher/kocolor keep rules still present in $PROGUARD_FILE"
  else
    pass "No stale sqlcipher/kocolor rules in proguard-rules.pro"
  fi
else
  fail "Missing $PROGUARD_FILE"
fi

if [[ -f "$MAPPING_FILE" ]]; then
  pass "R8 mapping.txt generated ($(wc -l < "$MAPPING_FILE" | tr -d ' ') lines)"

  NAV_HITS=$(grep -E "SeaweedRoute|SeaWeedRoute|seaweed.*Route|seaweed.*Destination|seaweed.*NavKey" "$SEEDS_FILE" "$MAPPING_FILE" 2>/dev/null | head -n 8 || true)
  if [[ -n "$NAV_HITS" ]]; then
    pass "SeaWeed Nav3 route symbols verified in R8 outputs"
  else
    warn "Could not find SeaWeed Nav3 route symbols in R8 seeds.txt/mapping.txt — verify Navigation 3 keep rules"
  fi

  CORE_R8_HITS=$(grep -E "DocumentPipelineOrchestrator|StrictMoneyParser|BundleTrimmer|PostLlmSemanticValidator|TinkStreamingFileEncryptor|SeaweedDatabase|EnvelopeDao" "$MAPPING_FILE" 2>/dev/null | head -n 12 || true)
  if [[ -n "$CORE_R8_HITS" ]]; then
    pass "Core SeaWeed pipeline, Tink crypto, Room DB & Envelope DAO classes compiled into release AAB"
  else
    fail "Core SeaWeed engine/database classes NOT found in release R8 mapping.txt!"
  fi

  SERIAL_R8_HITS=$(grep -E "DocumentInterpretation\$\$serializer|LlmAnalysisBundle\$\$serializer" "$SEEDS_FILE" "$MAPPING_FILE" 2>/dev/null | head -n 6 || true)
  if [[ -n "$SERIAL_R8_HITS" ]]; then
    pass "Kotlinx Serialization \$\$serializer classes survived R8 full-mode"
  else
    warn "Could not verify DocumentInterpretation\$\$serializer / LlmAnalysisBundle\$\$serializer in R8 outputs — test release JSON parsing on device!"
  fi
else
  fail "R8 mapping.txt missing"
fi

# Optional verification of Android Studio manually-signed AAB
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
      if [[ "$DEV_PAGESIZE" == "16384" ]]; then
        pass "Connected device/emulator is running a 16 KB page-size kernel (PAGE_SIZE=16384)"
      else
        warn "Connected device PAGE_SIZE=$DEV_PAGESIZE — also smoke-test on a 16 KB Android 15+ emulator/device before Production"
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

        if echo "$MAIN_LOG" | grep -q "CONFIGURATION_NOT_FOUND"; then
          fail "Logcat detected Firebase Auth CONFIGURATION_NOT_FOUND (verify Anonymous Sign-in enabled in Firebase Console)"
        else
          pass "Zero Firebase Auth CONFIGURATION_NOT_FOUND errors on launch"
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
  manual "Run with --device while a phone or 16 KB emulator is connected to execute connectedDebugAndroidTest + live cold-launch smoke test"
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
# 11. HUMAN-ONLY PRE-SUBMISSION SIGN-OFFS & SCOREBOARD
# ==============================================================================
section "11. REMAINING HUMAN-ONLY SIGN-OFFS"
manual "Android Studio Signing: sign mobile release AAB with SeaWeed.jks and re-run with --signed-aab <path> to verify signature"
manual "Version Code: confirm versionCode ($M_VC) is strictly higher than every previous Play Console track upload (and distinct from Wear if uploading both)"
manual "Play Console Data Safety: declare Firebase Analytics, Crashlytics, Anonymous Auth, Play Integrity App Check, and optional PII-redacted cloud AI text processing truthfully (do NOT answer 'No' collection)"
manual "Firebase Console & Cloudflare Proxy: verify Anonymous Auth enabled, Play App Signing SHA-256 registered for Play Integrity App Check, and kocolor-gemma-proxy allows project $EXPECTED_PROJECT_NUMBER"
manual "Signed Release AAB Device Smoke Test: verify fresh install + v1->v3 upgrade, real receipt scan & R8 JSON parsing, mismatched-total review gate, Room Envelopes persisting across app restart, category add/combine/delete, zero test-data UI in release, and AI Debug Telemetry on Gemini + Gemma."

section "FINAL END-TO-END SCOREBOARD"
printf "${GREEN}PASS${NC}   : %d\n" "$PASS"
printf "${RED}FAIL${NC}   : %d\n" "$FAIL"
printf "${YELLOW}WARN${NC}   : %d\n" "$WARN"
printf "${BOLD}MANUAL${NC} : %d\n" "$MANUAL"

if [[ "$FAIL" -gt 0 ]]; then
  exit 1
fi
exit 0