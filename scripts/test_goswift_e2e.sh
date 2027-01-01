#!/usr/bin/env bash
# ==============================================================================
# GoSwift (Phone + Wear) v1 — Full End-to-End Verification & Release Readiness
# ==============================================================================
# Covers:
#   0. Tooling & Auto-ADB Resolution (reads local.properties sdk.dir)
#   1. Git Scope, Tree Hygiene, Wear Parity & Secret Leak Guard
#   2. Full Gradle Build, Unit Tests (Mobile + Data + DB + Features + Wear),
#      Lint & Release Bundle (R8)
#   3. Test Quality, JUnit Tally & Mandatory Punch-List Suite Execution Audit
#   4. Deep Merged Release Manifest XML Audit (SDK, Health Connect, Queries,
#      Backup Rules, Banned Permissions)
#   5. GoSwift Domain, Architecture, Honesty & Safety Audit:
#      5A. Clinical & Regulatory Copy Scrub (zero serum/bloodstream/CYP1A2)
#      5B. Zero Fake Data, Placeholders, StubRoute & Orphan Modules
#      5C. Single Source of Truth (Room v1 Schema — No Migration) & DataStore
#      5D. Health Connect Isolation, Single Contract & 30-Day Lookback Clamp
#      5E. Bounded AI Advisory Wiring & Privacy Wall (Zero Health Data in AI)
#      5F. Nav3 Entry Decorator Ordering, Adaptive Scaffold, Fonts & Perf Rules
#   6. In-App Disclaimer, Privacy Policy, Play Store Docs & Live URL Parity
#   7. Lint Baseline & Release Lint XML Audit
#   8. Release AAB/APK Binary Size Guard (model_pack check), 16 KB ELF Alignment
#      & R8 Survival Verification
#   9. On-Device Instrumented Tests + Cold-Launch & HC Rationale Intent Smoke
#  10. Play Console Manifest Reference Snapshot
#  11. Human-Only Pre-Submission Sign-Offs & Scoreboard
#
# Compatible with macOS (Bash 3.2+ / Zsh / Python 3.8+) and Linux.
# ==============================================================================
set -u

GOSWIFT_ROOT="applications/goswift"
MOBILE_DIR="applications/goswift/apps/mobile"
MOBILE_GRADLE=":applications:goswift:apps:mobile"
WEAR_DIR="applications/goswift/apps/wear"
WEAR_GRADLE=":applications:goswift:apps:wear"
WEAR_APP_GRADLE="applications/goswift/apps/wear/build.gradle.kts"
APP_ID="com.zoewave.probase.goswift"

RUN_GRADLE=1
RUN_DEVICE=0
WITH_WEAR=1
WITH_AI_ADVISORY=1
WITH_HISTORY_HC=0
ALLOW_UNMINIFIED=0
SKIP_LIVE_NET=0
MAX_APK_MB=50

for arg in "$@"; do
  case "$arg" in
    --fast)              RUN_GRADLE=0 ;;
    --device)            RUN_DEVICE=1 ;;
    --with-wear)         WITH_WEAR=1 ;;
    --no-wear)           WITH_WEAR=0 ;;
    --with-ai-advisory)  WITH_AI_ADVISORY=1 ;;
    --no-ai-advisory)    WITH_AI_ADVISORY=0 ;;
    --with-history-hc)   WITH_HISTORY_HC=1 ;;
    --allow-unminified)  ALLOW_UNMINIFIED=1 ;;
    --offline)           SKIP_LIVE_NET=1 ;;
    -h|--help)
      cat <<'EOF'
Usage: ./scripts/test_goswift_e2e.sh [OPTIONS]

Options:
  (default)          Full Gradle build, unit tests across Mobile + Data + DB +
                     Features + Wear, lintRelease, bundleRelease (R8), AAB/APK
                     size & 16 KB alignment inspection, manifest XML audit,
                     clinical-copy/fake-data/HC-isolation/AI-privacy audits,
                     and live Privacy Policy parity check.
  --fast             Skip Gradle build/test execution; audit existing outputs only.
  --device           Auto-resolve adb (including local.properties), run
                     connectedDebugAndroidTest, and execute a live cold-launch +
                     Health Connect rationale intent crash check on the phone.
  --no-wear          Exclude Wear OS companion builds, tests, and parity checks.
  --no-ai-advisory   Audit for clean removal of AI advisory service & UI pills
                     (default expects wired advisory + consent + fallback).
  --with-history-hc  Require READ_HEALTH_DATA_HISTORY in merged manifest
                     (default scopes v1 to 30-day foreground reads).
  --allow-unminified Allow release builds with isMinifyEnabled=false (warn only
                     when R8 mapping.txt is absent).
  --offline          Skip live curl HTTP check against the hosted Privacy Policy.
EOF
      exit 0
      ;;
    *)
      echo "Unknown option: $arg (use --help for usage)"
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

# Search only production Kotlin/XML sources (excludes test/, androidTest/, Docs/)
prod_search_i() {
  local pattern="$1"; shift
  if command -v rg >/dev/null 2>&1; then
    rg -ni --no-heading \
      --glob '!**/build/**' --glob '!**/.gradle/**' --glob '!**/.git/**' --glob '!**/intermediates/**' \
      --glob '!**/src/test/**' --glob '!**/src/androidTest/**' --glob '!**/Docs/**' --glob '!**/docs/**' \
      "$pattern" "$@" 2>/dev/null || true
  else
    grep -rniE \
      --exclude-dir=build --exclude-dir=.gradle --exclude-dir=.git --exclude-dir=intermediates \
      --exclude-dir=test --exclude-dir=androidTest --exclude-dir=Docs --exclude-dir=docs \
      "$pattern" "$@" 2>/dev/null || true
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

printf "${BOLD}GoSwift v1 — Full End-to-End Verification & Release Readiness Suite${NC}\n"
printf "Timestamp    : %s\n" "$(date '+%Y-%m-%d %H:%M:%S %Z')"
printf "Branch       : %s\n" "$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo 'unknown')"
printf "Commit       : %s\n" "$(git rev-parse --short HEAD 2>/dev/null || echo 'unknown')"
printf "Dirty Tree   : %s modified/untracked files\n" "$(git status --porcelain 2>/dev/null | wc -l | tr -d ' ')"
printf "Mode         : gradle=%s device=%s wear=%s ai_advisory=%s history_hc=%s allow_unminified=%s\n" \
  "$RUN_GRADLE" "$RUN_DEVICE" "$WITH_WEAR" "$WITH_AI_ADVISORY" "$WITH_HISTORY_HC" "$ALLOW_UNMINIFIED"

# ==============================================================================
# 1. GIT SCOPE, TREE HYGIENE, WEAR PARITY & SECRET LEAK GUARD
# ==============================================================================
section "1. GIT SCOPE, TREE HYGIENE & SECRET LEAK GUARD"

DIRTY_FILES=$(git status --porcelain 2>/dev/null | awk '{print $NF}' || true)
OUT_OF_SCOPE=$(echo "$DIRTY_FILES" | grep -E '^(applications/(ashbike|kocolor|seaweed|photodo|gotmind)|features/xr/)' || true)
if [[ -n "$OUT_OF_SCOPE" ]]; then
  warn "Uncommitted edits detected outside GoSwift scope (review before committing):"
  echo "$OUT_OF_SCOPE" | sed 's/^/         | /'
else
  pass "No uncommitted edits in sibling apps or XR modules"
fi

if git ls-files --error-unmatch goswift_audit_report.txt >/dev/null 2>&1; then
  fail "goswift_audit_report.txt is tracked in git — untrack with: git rm --cached goswift_audit_report.txt"
else
  pass "goswift_audit_report.txt is not tracked in git"
fi

# Secret leak guard (raw Google API keys in GoSwift source/docs/scripts, excluding google-services.json)
LEAKED_KEY_FILES=$(git ls-files "$GOSWIFT_ROOT/" "scripts/" 2>/dev/null | grep -v "google-services\.json$" | while IFS= read -r f; do
  [[ -f "$f" ]] || continue
  if grep -qE 'AIzaSy[0-9A-Za-z_-]{20,}' "$f" 2>/dev/null; then
    echo "$f"
  fi
done || true)
if [[ -n "$LEAKED_KEY_FILES" ]]; then
  fail "Tracked file(s) appear to contain a raw Google API key (keys redacted):"
  echo "$LEAKED_KEY_FILES" | sed 's/^/         | /'
else
  pass "No raw Google API keys found in tracked GoSwift source, docs, or scripts"
fi

# Build intermediates accidentally tracked
GOSWIFT_APM=$(git ls-files "$GOSWIFT_ROOT/*asset_pack_manifest*" 2>/dev/null || true)
if [[ -n "$GOSWIFT_APM" ]]; then
  fail "GoSwift build intermediate tracked in git:"
  echo "$GOSWIFT_APM" | sed 's/^/         | /'
else
  pass "Zero asset_pack_manifest build intermediates tracked under $GOSWIFT_ROOT/"
fi

# Orphan insights directory check (GSP-004)
ORPHAN_INSIGHTS="$MOBILE_DIR/features/insights"
if [[ -d "$ORPHAN_INSIGHTS" && ! -f "$ORPHAN_INSIGHTS/build.gradle.kts" && ! -f "$ORPHAN_INSIGHTS/build.gradle" ]]; then
  fail "GSP-004: Orphan directory $ORPHAN_INSIGHTS exists with no build.gradle.kts"
else
  pass "GSP-004: No orphan features/insights directory without a Gradle build file"
fi

# Verify every directory under apps/mobile/features/ has a build file and is registered in settings.gradle.kts
UNREGISTERED_FEATURES=""
if [[ -d "$MOBILE_DIR/features" ]]; then
  for fdir in "$MOBILE_DIR"/features/*; do
    [[ -d "$fdir" ]] || continue
    fname=$(basename "$fdir")
    gradle_mod=":applications:goswift:apps:mobile:features:${fname}"
    if [[ ! -f "$fdir/build.gradle.kts" && ! -f "$fdir/build.gradle" ]]; then
      UNREGISTERED_FEATURES="${UNREGISTERED_FEATURES}${fdir} (missing build.gradle.kts)\n"
    elif [[ -f "settings.gradle.kts" ]] && ! grep -q "$gradle_mod" settings.gradle.kts 2>/dev/null; then
      UNREGISTERED_FEATURES="${UNREGISTERED_FEATURES}${fdir} (not in settings.gradle.kts)\n"
    fi
  done
fi
if [[ -n "$UNREGISTERED_FEATURES" ]]; then
  fail "Unregistered or broken feature directories under $MOBILE_DIR/features/:"
  printf "%b" "$UNREGISTERED_FEATURES" | sed 's/^/         | /'
else
  pass "All feature directories under $MOBILE_DIR/features/ have build files and are registered in settings.gradle.kts"
fi

# google-services.json hygiene (GSP-064)
HAS_GS_FILE=0
[[ -f "$MOBILE_DIR/google-services.json" ]] && HAS_GS_FILE=1
HAS_GS_PLUGIN=0
if src_search "google-services|google\.services|googleServices" "$MOBILE_DIR/build.gradle.kts" | grep -q .; then
  HAS_GS_PLUGIN=1
fi
if [[ "$HAS_GS_FILE" -eq 1 && "$HAS_GS_PLUGIN" -eq 0 ]]; then
  fail "GSP-064: $MOBILE_DIR/google-services.json exists, but Google Services plugin is NOT applied in build.gradle.kts (adopt Firebase or delete file)"
elif [[ "$HAS_GS_FILE" -eq 0 && "$HAS_GS_PLUGIN" -eq 1 ]]; then
  fail "GSP-064: Google Services plugin is applied, but $MOBILE_DIR/google-services.json is missing"
elif [[ "$HAS_GS_FILE" -eq 1 && "$HAS_GS_PLUGIN" -eq 1 ]]; then
  pass "GSP-064: google-services.json present and Google Services plugin applied"
else
  pass "GSP-064: Clean offline-first setup (no unused google-services.json)"
fi

# model_pack asset pack check (GSP-060)
if src_search "model_pack" "$MOBILE_DIR/build.gradle.kts" | grep -q .; then
  fail "GSP-060: $MOBILE_DIR/build.gradle.kts still references :features:ai:model_pack (~153 MB APK bloat)"
else
  pass "GSP-060: No :features:ai:model_pack assetPack attached to $MOBILE_DIR/build.gradle.kts"
fi

# Placeholder Example*Test* files
GOSWIFT_EXAMPLES=$(git ls-files "$GOSWIFT_ROOT/*Example*Test*" 2>/dev/null || true)
if [[ -n "$GOSWIFT_EXAMPLES" ]]; then
  warn "Placeholder Example*Test* files still tracked in GoSwift:"
  echo "$GOSWIFT_EXAMPLES" | sed 's/^/         | /'
else
  pass "Zero Example*Test* placeholder files in GoSwift"
fi

# Wear package/directory mismatch & SDK hygiene (GSP-065, GSP-080)
if [[ "$WITH_WEAR" -eq 1 && -d "$WEAR_DIR" ]]; then
  WEAR_PKG_MISMATCH=$(src_search "^package .*wear\.(shots|hydration)\.ui" "$WEAR_DIR/features/input" || true)
  if [[ -n "$WEAR_PKG_MISMATCH" ]]; then
    fail "GSP-080: Wear package/directory mismatch inside $WEAR_DIR/features/input/:"
    echo "$WEAR_PKG_MISMATCH" | sed 's/^/         | /'
  else
    pass "GSP-080: No wear.shots.ui / wear.hydration.ui package mismatch inside $WEAR_DIR/features/input/"
  fi

  if [[ -f "$WEAR_APP_GRADLE" ]]; then
    if grep -qE 'minSdk\s*=\s*35\b' "$WEAR_APP_GRADLE"; then
      warn "GSP-065: $WEAR_APP_GRADLE hardcodes minSdk = 35 (align to catalog 34 or confirm deliberate in READINESS.md)"
    else
      pass "GSP-065: $WEAR_APP_GRADLE does not hardcode mismatched minSdk = 35"
    fi

    W_VN=$(grep -E 'versionName\s*=' "$WEAR_APP_GRADLE" | head -n 1 | sed -E 's/.*"([^"]+)".*/\1/' || true)
    if [[ "$W_VN" == "0.0.1" ]]; then
      fail "GSP-063: Wear versionName is still '0.0.1' in $WEAR_APP_GRADLE"
    else
      pass "GSP-063: Wear versionName='$W_VN' (out of 0.0.1 prototype versioning)"
    fi
  fi
fi

# ==============================================================================
# 2. FULL GRADLE BUILD, UNIT TESTS, LINT & RELEASE BUNDLE
# ==============================================================================
section "2. GRADLE BUILD, UNIT TESTS, LINT & RELEASE BUNDLE"

MODULE_DIRS=(
  "applications/goswift/apps/mobile/features/home"
  "applications/goswift/apps/mobile/features/shots"
  "applications/goswift/apps/mobile/features/settings"
  "applications/goswift/apps/mobile/features/healthsync"
  "applications/goswift/apps/mobile/features/nutrition"
  "applications/goswift/apps/mobile/features/input"
  "applications/goswift/apps/mobile/features/insights"
  "applications/goswift/apps/mobile/features/schedule"
  "applications/goswift/features/main"
  "applications/goswift/data"
  "applications/goswift/data/caffeine"
  "applications/goswift/data/health"
  "applications/goswift/database"
  "applications/goswift/model"
)
if [[ "$WITH_WEAR" -eq 1 ]]; then
  MODULE_DIRS+=(
    "applications/goswift/apps/wear"
    "applications/goswift/apps/wear/features/home"
    "applications/goswift/apps/wear/features/input"
  )
fi

CORE_TASKS=(
  "${MOBILE_GRADLE}:processReleaseMainManifest"
  "${MOBILE_GRADLE}:assembleDebug"
  "${MOBILE_GRADLE}:testDebugUnitTest"
  "${MOBILE_GRADLE}:assembleDebugAndroidTest"
  "${MOBILE_GRADLE}:lintRelease"
  "${MOBILE_GRADLE}:bundleRelease"
)
if [[ "$WITH_WEAR" -eq 1 && -f "$WEAR_APP_GRADLE" ]]; then
  CORE_TASKS+=(
    "${WEAR_GRADLE}:assembleDebug"
    "${WEAR_GRADLE}:bundleRelease"
  )
fi

MODULE_TEST_TASKS=()
for mod_dir in "${MODULE_DIRS[@]}"; do
  if [[ -f "$mod_dir/build.gradle.kts" || -f "$mod_dir/build.gradle" ]]; then
    gradle_path=":$(echo "$mod_dir" | tr '/' ':')"
    MODULE_TEST_TASKS+=("${gradle_path}:testDebugUnitTest")
  fi
done

if [[ "$RUN_GRADLE" -eq 1 ]]; then
  if [[ ! -x "./gradlew" ]]; then
    fail "./gradlew not found or not executable in repo root"
    exit 1
  fi

  info "Clearing stale JUnit XML reports under $GOSWIFT_ROOT before executing tests..."
  rm -rf "$MOBILE_DIR/build/test-results" 2>/dev/null || true
  for mod_dir in "${MODULE_DIRS[@]}"; do
    rm -rf "$mod_dir/build/test-results" 2>/dev/null || true
  done

  for task in "${CORE_TASKS[@]}" "${MODULE_TEST_TASKS[@]}"; do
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
# 3. JUNIT SCOREBOARD & MANDATORY TEST SUITE AUDIT
# ==============================================================================
section "3. JUNIT SCOREBOARD & TEST QUALITY AUDIT"

JUNIT_REPORT=$(python3 - "$WITH_WEAR" <<'PY'
import sys, os, glob, xml.etree.ElementTree as ET
with_wear = sys.argv[1] == "1"

seen = set()
per_mod = {}
suite_names = {}
failing_files = []
tot_suites = tot_tests = tot_fail = tot_err = tot_skip = 0

for f in glob.glob("applications/goswift/**/build/test-results/**/TEST-*.xml", recursive=True):
    norm = os.path.normpath(f)
    if norm in seen:
        continue
    if not with_wear and "/apps/wear" in norm:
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
  info "$(printf '%-54s tests=%-3s fail=%-2s err=%-2s skip=%-2s' "$mod" "$t" "$fl" "$er" "$sk")"
done

if [[ "${TOTAL_T:-0}" -gt 0 && "${FAIL_T:-1}" -eq 0 && "${ERR_T:-1}" -eq 0 && "${SKIP_T:-1}" -eq 0 ]]; then
  pass "All $TOTAL_T executed unit tests across $SUITES suites PASSED (0 failures, 0 errors, 0 skipped)"
elif [[ "${SKIP_T:-0}" -gt 0 ]]; then
  warn "$SKIP_T unit test(s) were skipped/ignored (tests=$TOTAL_T, failures=$FAIL_T, errors=$ERR_T)"
else
  fail "Unit test issue: suites=${SUITES:-0}, tests=${TOTAL_T:-0}, failures=${FAIL_T:-0}, errors=${ERR_T:-0}"
  echo "$JUNIT_REPORT" | grep "^FAILFILE|" | sed 's/^FAILFILE|/         | /'
fi

IGNORED_TESTS=$(src_search "@Ignore" "$GOSWIFT_ROOT")
if [[ -n "$IGNORED_TESTS" ]]; then
  warn "@Ignore annotation(s) found in GoSwift test sources:"
  echo "$IGNORED_TESTS" | sed 's/^/         | /'
else
  pass "Zero @Ignore annotations in GoSwift test sources"
fi

# Verify mandatory Punch-List unit test suites actually executed
check_junit_suite() {
  local pat="$1"
  local label="$2"
  local severity="${3:-fail}"
  local suite_hit
  suite_hit=$(echo "$JUNIT_REPORT" | grep -E "^SUITE\|.*($pat)\|" | head -n 1 || true)
  if [[ -n "$suite_hit" ]]; then
    IFS='|' read -r _ sname st sf se ss <<< "$suite_hit"
    if [[ "$st" -gt 0 && "$sf" -eq 0 && "$se" -eq 0 && "$ss" -eq 0 ]]; then
      pass "Executed Test Suite: $label ($st test(s) passed)"
    else
      fail "Test Suite issue: $label (tests=$st, fail=$sf, err=$se, skip=$ss)"
    fi
  else
    local file_hit
    file_hit=$(find "$GOSWIFT_ROOT" -type f -name "*.kt" 2>/dev/null | grep -E "(${pat})\.kt$" | head -n 1 || true)
    if [[ -n "$file_hit" ]]; then
      fail "Test file exists ($file_hit) but did NOT execute in JUnit results!"
    elif [[ "$severity" == "warn" ]]; then
      warn "Recommended Test Suite missing: $label (expected ${pat}.kt)"
    else
      fail "MISSING MANDATORY TEST SUITE: $label (expected ${pat}.kt)"
    fi
  fi
}

info "--- 3B. Mandatory Punch-List Test Suite Execution Audit ---"
check_junit_suite "DeterministicCaffeineDecayEngineTest|CaffeineEstimationEngineTest|GoSwiftAlgorithmsVerificationTest" "Pharmacokinetic Decay Engine Tests (GSP-090)"
check_junit_suite "HomeViewModelTest" "HomeViewModel Tests (GSP-001 / GSP-010)"
check_junit_suite "HealthSyncViewModelTest" "HealthSyncViewModel Tests (GSP-002 / GSP-031)"
check_junit_suite "ShotsViewModelTest|ScheduleViewModelTest" "Shots/Schedule ViewModel Tests (GSP-020 / GSP-021)"
check_junit_suite "SettingsViewModelTest|PreferencesRepositoryTest" "Settings / DataStore Persistence Tests (GSP-011)"
check_junit_suite "HealthConnectRepositoryTest|HealthRepositoryTest" "Health Connect Repository / 30-Day Clamp Tests (GSP-091)"
check_junit_suite "LocalWellnessLogRepositoryTest" "Water/Meal Logging Without Health Connect Tests (GSP-105)"
check_junit_suite "PhoneSnapshotTest" "Phone -> Watch Mirror Tests (GSP-107)"
check_junit_suite "WatchLogTest" "Watch -> Phone Log Sync Tests (GSP-106)"
check_junit_suite "WaterLogViewModelTest" "Water Tab ViewModel Tests (GSP-105)"
check_junit_suite "ShotRepositoryTest|ShotDaoTest" "Room v1 Persistence Tests (GSP-013 / GSP-091)"
if [[ "$WITH_AI_ADVISORY" -eq 1 ]]; then
  check_junit_suite "CaffeineAdvisoryAiServiceTest|AdvisoryPrivacyWallTest|DeterministicAdvisoryFallbackTest" "Bounded AI Fallback & Privacy Wall Tests (GSP-040 / GSP-091)"
fi
if [[ "$WITH_WEAR" -eq 1 ]]; then
  WEAR_TEST_COUNT=$(echo "$JUNIT_REPORT" | grep -E "^MOD\|applications/goswift/apps/wear" | awk -F'|' '{s+=$3} END {print s+0}')
  if [[ "$WEAR_TEST_COUNT" -gt 0 ]]; then
    pass "GSP-081: Wear OS modules executed $WEAR_TEST_COUNT unit test(s)"
  else
    fail "GSP-081: Wear OS modules executed 0 unit tests (add Wear Home/Input ViewModel tests)"
  fi
fi

# Verify decay engine tests cover DST & timezone shifts (GSP-090)
DECAY_TEST_FILES=$(find "$GOSWIFT_ROOT" -type f \( -name "*Decay*Test*.kt" -o -name "*Caffeine*Engine*Test*.kt" \) 2>/dev/null || true)
if [[ -n "$DECAY_TEST_FILES" ]]; then
  if echo "$DECAY_TEST_FILES" | xargs grep -qE 'America/Los_Angeles|Asia/Tokyo|ZoneId|DST|daylight' 2>/dev/null; then
    pass "GSP-090: Decay engine unit tests include timezone / DST coverage"
  else
    warn "GSP-090: Decay engine tests lack explicit DST / timezone shift assertions (America/Los_Angeles, Asia/Tokyo)"
  fi
fi

# Verify androidTest smoke test exists (GSP-092)
SMOKE_TEST=$(find "$MOBILE_DIR/src/androidTest" -type f -name "*Test*.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$SMOKE_TEST" ]]; then
  pass "GSP-092: Instrumented androidTest present -> $SMOKE_TEST"
else
  fail "GSP-092: No instrumented androidTest found under $MOBILE_DIR/src/androidTest"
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
    "queries_packages": [],
    "meta_data": {},
    "services": [],
    "app_attrs": {},
    "hc_intents": []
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

for q in root.findall("queries"):
    for pkg in q.findall("package"):
        data["queries_packages"].append(pkg.attrib.get(NS + "name", ""))

app = root.find("application")
if app is not None:
    for k in ("allowBackup", "fullBackupContent", "dataExtractionRules", "usesCleartextTraffic", "debuggable"):
        data["app_attrs"][k] = app.attrib.get(NS + k, "")
    for m in app.findall("meta-data"):
        name = m.attrib.get(NS + "name", "")
        val = m.attrib.get(NS + "value", m.attrib.get(NS + "resource", ""))
        data["meta_data"][name] = val
    for s in app.findall("service"):
        fgs = s.attrib.get(NS + "foregroundServiceType", "")
        sname = s.attrib.get(NS + "name", "")
        if fgs:
            data["services"].append({
                "name": sname,
                "fgsType": fgs,
                "exported": s.attrib.get(NS + "exported", "")
            })
    for tag in ("activity", "activity-alias"):
        for act in app.findall(tag):
            perm = act.attrib.get(NS + "permission", "")
            exported = act.attrib.get(NS + "exported", "")
            for inf in act.findall("intent-filter"):
                actions = [a.attrib.get(NS + "name", "") for a in inf.findall("action")]
                cats = [c.attrib.get(NS + "name", "") for c in inf.findall("category")]
                if any("HEALTH" in x or "PERMISSIONS_RATIONALE" in x or "VIEW_PERMISSION_USAGE" in x for x in actions + cats):
                    data["hc_intents"].append({
                        "tag": tag,
                        "name": act.attrib.get(NS + "name", ""),
                        "exported": exported,
                        "permission": perm,
                        "actions": actions,
                        "categories": cats
                    })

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
[[ -n "$M_TGT" && "$M_TGT" -ge 35 ]] && pass "targetSdk=$M_TGT satisfies Google Play API 35+ requirement" || fail "targetSdk='$M_TGT' is below 35"
[[ "$M_DBG" != "true" ]] && pass "Release manifest is not debuggable" || fail "Release manifest has android:debuggable=true!"
[[ "$M_CLEAR" != "true" ]] && pass "Cleartext HTTP traffic is not enabled in release manifest" || warn "usesCleartextTraffic=true found in release manifest"

if [[ "$WITH_WEAR" -eq 1 && -f "$WEAR_APP_GRADLE" ]]; then
  W_VC=$(grep -E 'versionCode\s*=' "$WEAR_APP_GRADLE" | grep -oE '[0-9]+' | head -n 1 || true)
  if [[ -n "$W_VC" && "$M_VC" == "$W_VC" ]]; then
    warn "GSP-063: Mobile versionCode ($M_VC) == Wear versionCode ($W_VC) for shared applicationId (Play Console requires distinct versionCodes across Phone + Wear tracks)"
  else
    pass "GSP-063: Mobile versionCode ($M_VC) and Wear versionCode (${W_VC:-none}) do not collide"
  fi
fi

# Health Connect manifest checks
HC_PERMS=$(py_get 'print("\n".join(sorted(p["name"] for p in d["permissions"] if p["name"].startswith("android.permission.health."))))')
if [[ -n "$HC_PERMS" ]]; then
  HC_COUNT=$(echo "$HC_PERMS" | wc -l | tr -d ' ')
  pass "Health Connect permissions present in merged release manifest ($HC_COUNT permission(s))"
  echo "$HC_PERMS" | sed 's/^/         | /'
else
  fail "Zero android.permission.health.* permissions found in merged release manifest!"
fi

HAS_HC_HIST=$(py_get 'print(any(p["name"]=="android.permission.health.READ_HEALTH_DATA_HISTORY" for p in d["permissions"]))')
if [[ "$WITH_HISTORY_HC" -eq 1 ]]; then
  [[ "$HAS_HC_HIST" == "True" ]] && pass "GSP-032: READ_HEALTH_DATA_HISTORY present as requested (--with-history-hc)" || fail "GSP-032: --with-history-hc set, but READ_HEALTH_DATA_HISTORY missing from manifest"
else
  [[ "$HAS_HC_HIST" == "False" ]] && pass "GSP-032: v1 30-day foreground scope confirmed (READ_HEALTH_DATA_HISTORY absent)" || warn "GSP-032: READ_HEALTH_DATA_HISTORY is in manifest; pass --with-history-hc if >30d history is in v1 scope"
fi

HAS_HC_QUERY=$(py_get 'print("com.google.android.apps.healthdata" in d["queries_packages"])')
[[ "$HAS_HC_QUERY" == "True" ]] && pass "Manifest <queries> includes com.google.android.apps.healthdata" || fail "Manifest <queries> missing com.google.android.apps.healthdata"

HC_INTENT_OK=$(py_get '
acts = [a for i in d["hc_intents"] for a in i["actions"]]
cats = [c for i in d["hc_intents"] for c in i["categories"]]
perms = [i["permission"] for i in d["hc_intents"]]
ok = ("androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" in acts and
      "android.intent.action.VIEW_PERMISSION_USAGE" in acts and
      "android.intent.category.HEALTH_PERMISSIONS" in cats and
      "android.permission.START_VIEW_PERMISSION_USAGE" in perms)
print("OK" if ok else "FAIL")
')
[[ "$HC_INTENT_OK" == "OK" ]] && pass "Both Android <=13 and Android 14+ Health Connect privacy intent filters verified" || fail "Health Connect privacy intent filter configuration incomplete"

# Stray foreground services & banned permissions
DATASYNC_SVCS=$(py_get 'print("\n".join(s["name"] for s in d["services"] if "dataSync" in s["fgsType"]))')
[[ -z "$DATASYNC_SVCS" ]] && pass "Zero stray dataSync foreground services in merged manifest" || fail "Stray dataSync foreground service(s) found: $DATASYNC_SVCS"

BANNED_PERMS=$(py_get '
banned = {
    "android.permission.RECORD_AUDIO",
    "android.permission.CAMERA",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.ACCESS_BACKGROUND_LOCATION",
    "android.permission.BLUETOOTH_ADVERTISE",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "com.google.android.gms.permission.AD_ID",
    "android.permission.POST_NOTIFICATIONS",
    "com.google.android.apps.aicore.service.BIND_SERVICE"
}
print("\n".join(sorted(p["name"] for p in d["permissions"] if p["name"] in banned)))
')
if [[ -n "$BANNED_PERMS" ]]; then
  fail "Unjustified/banned permissions leaked into GoSwift merged manifest:"
  echo "$BANNED_PERMS" | sed 's/^/         | /'
else
  pass "Zero unjustified permissions (CAMERA, LOCATION, AUDIO, AD_ID, NOTIFICATIONS, AICore) in merged manifest"
fi

# Backup / Leave-No-Trace rules check
ALLOW_BACKUP=$(py_get 'print(d["app_attrs"].get("allowBackup", ""))')
BACKUP_RULE=$(py_get 'print(d["app_attrs"].get("fullBackupContent", ""))')
EXTRACT_RULE=$(py_get 'print(d["app_attrs"].get("dataExtractionRules", ""))')
if [[ "$ALLOW_BACKUP" == "false" || ( "$BACKUP_RULE" == "@xml/backup_rules" && "$EXTRACT_RULE" == "@xml/data_extraction_rules" ) ]]; then
  pass "Backup / Leave-No-Trace manifest rules configured (allowBackup='$ALLOW_BACKUP', rules='$BACKUP_RULE' / '$EXTRACT_RULE')"
else
  warn "Verify backup rules in manifest (allowBackup='$ALLOW_BACKUP', fullBackupContent='$BACKUP_RULE', dataExtractionRules='$EXTRACT_RULE')"
fi

# ==============================================================================
# 5. GOSWIFT DOMAIN, ARCHITECTURE, HONESTY & SAFETY AUDIT
# ==============================================================================
section "5. GOSWIFT ARCHITECTURE, HONESTY & SAFETY AUDIT"

# --- 5A. Clinical & Regulatory Copy Scrub (GSP-050) ---
info "--- 5A. Clinical & Diagnostic Copy Scrub (GSP-050) ---"
CLINICAL_HITS=$(prod_search_i "serum caffeine|mg/dL|bloodstream|Pharmacokinetic Bloodstream|CYP1A2|gene expression|Sleep Arch\.|physician report|medical diagnosis" "$GOSWIFT_ROOT/apps" "$GOSWIFT_ROOT/data" "$GOSWIFT_ROOT/features")
if [[ -n "$CLINICAL_HITS" ]]; then
  fail "GSP-050: Banned clinical/diagnostic claim(s) found in production code:"
  echo "$CLINICAL_HITS" | head -n 12 | sed 's/^/         | /'
else
  pass "GSP-050: Zero clinical/diagnostic claims (serum, mg/dL, bloodstream, CYP1A2, gene expression, physician report) in production code"
fi

if prod_search_i "Estimated caffeine remaining" "$MOBILE_DIR" | grep -q .; then
  pass "GSP-050: Transparent 'Estimated caffeine remaining' estimation label present in mobile UI"
else
  warn "GSP-050: Could not find literal 'Estimated caffeine remaining' in $MOBILE_DIR"
fi

# --- 5B. Zero Fake Data, Placeholders & Stub Routes (GSP-020..GSP-026) ---
info "--- 5B. Fake Data, Placeholder & Stub Route Audit (GSP-020..026) ---"
FAKE_HITS=$(prod_search_i "Alex Rivera|PRO METABOLIC TIER|99\.4% Adherence|99\.4% Fidelity|10482|52\.8|StubRoute|Zero-Crash Streak|Next Window: in 38m|Cleared In-System|Glycemic Stable" "$GOSWIFT_ROOT/apps" "$GOSWIFT_ROOT/features")
if [[ -n "$FAKE_HITS" ]]; then
  fail "GSP-020..026: Fabricated telemetry / placeholder UI / StubRoute found in production code:"
  echo "$FAKE_HITS" | head -n 15 | sed 's/^/         | /'
else
  pass "GSP-020..026: Zero placeholder identities, fake counters, invented tags, or StubRoute in production code"
fi

# Check debug seeding is BuildConfig.DEBUG-gated (GSP-025)
DEBUG_SEED_HITS=$(prod_search_i "generateDebugData" "$MOBILE_DIR")
if [[ -n "$DEBUG_SEED_HITS" ]]; then
  SETTINGS_UI=$(find "$MOBILE_DIR" -name "*SettingsUiRoute*.kt" -o -name "*SettingsScreen*.kt" 2>/dev/null || true)
  if [[ -n "$SETTINGS_UI" ]] && echo "$SETTINGS_UI" | xargs grep -q "BuildConfig\.DEBUG" 2>/dev/null; then
    pass "GSP-025: generateDebugData is gated behind BuildConfig.DEBUG"
  else
    fail "GSP-025: generateDebugData exists in production source without visible BuildConfig.DEBUG guard"
  fi
else
  pass "GSP-025: generateDebugData removed from production source"
fi

# --- 5C. Single Source of Truth, Room v1 Schema (No Migration) & DataStore (GSP-010..013) ---
info "--- 5C. Single Source of Truth & Persistence Audit (GSP-010..013) ---"
HOME_VM=$(find "$MOBILE_DIR" -name "HomeViewModel.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$HOME_VM" && -f "$HOME_VM" ]]; then
  if grep -qE "ShotRepository|CaffeineRepository" "$HOME_VM"; then
    pass "GSP-010: $HOME_VM consumes Room-backed repository (single source of truth)"
  else
    fail "GSP-010: $HOME_VM does NOT inject ShotRepository / CaffeineRepository"
  fi
  if grep -qE "private val records\s*=\s*mutableListOf|MutableStateFlow<List<CaffeineIntakeRecord>>" "$HOME_VM"; then
    fail "GSP-010: $HOME_VM still holds a ViewModel-local in-memory records list!"
  else
    pass "GSP-010: Zero ViewModel-local in-memory shot list in $HOME_VM"
  fi
  if grep -qE "PreferencesRepository|PharmacokineticConfig" "$HOME_VM"; then
    pass "GSP-012: $HOME_VM wires configurable PharmacokineticConfig / PreferencesRepository"
  else
    fail "GSP-012: $HOME_VM does not wire PreferencesRepository / PharmacokineticConfig"
  fi
else
  fail "Could not locate HomeViewModel.kt under $MOBILE_DIR"
fi

# DataStore persistence check (GSP-011)
if prod_search_i "DataStore|preferencesDataStore|stringPreferencesKey|doublePreferencesKey" "$GOSWIFT_ROOT/data" "$MOBILE_DIR" | grep -q .; then
  pass "GSP-011: Jetpack DataStore persistence detected for settings/preferences"
else
  fail "GSP-011: No Jetpack DataStore usage found in GoSwift data/mobile modules"
fi

# Room v1 ShotEntity metadata + clean version = 1 schema export (GSP-013)
SHOT_ENTITY=$(find "$GOSWIFT_ROOT/database" -name "ShotEntity.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$SHOT_ENTITY" && -f "$SHOT_ENTITY" ]]; then
  if grep -q "sourceName" "$SHOT_ENTITY"; then
    pass "GSP-013: ShotEntity includes persisted sourceName metadata"
  else
    fail "GSP-013: ShotEntity missing sourceName column"
  fi
  if grep -q "isPlanned" "$SHOT_ENTITY"; then
    pass "GSP-013: ShotEntity includes isPlanned flag"
  else
    warn "GSP-013: ShotEntity does not include isPlanned column (recommended for CaffeineIntakeRecord parity)"
  fi
else
  fail "GSP-013: Could not locate ShotEntity.kt under $GOSWIFT_ROOT/database"
fi

DB_FILE=$(find "$GOSWIFT_ROOT/database" -name "GoSwiftDatabase.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$DB_FILE" && -f "$DB_FILE" ]]; then
  DB_VERSION=$(grep -oE 'version\s*=\s*[0-9]+' "$DB_FILE" | grep -oE '[0-9]+' | head -n 1)
  if [[ "$DB_VERSION" == "2" ]] && grep -qE 'AutoMigration\(from = 1, to = 2\)' "$DB_FILE"; then
    pass "GSP-013: GoSwiftDatabase v2 keeps existing logs through the 1 -> 2 migration"
  else
    fail "GSP-013: Expected GoSwiftDatabase version 2 with AutoMigration(from = 1, to = 2), found version ${DB_VERSION:-unknown}"
  fi
fi

SCHEMA_V1=$(find "$GOSWIFT_ROOT/database/schemas" -name "1.json" 2>/dev/null | head -n 1 || true)
if [[ -n "$SCHEMA_V1" && -f "$SCHEMA_V1" ]]; then
  if grep -q "sourceName" "$SCHEMA_V1"; then
    pass "GSP-013: Exported Room v1 schema refreshed with sourceName ($SCHEMA_V1)"
  else
    fail "GSP-013: $SCHEMA_V1 is stale (missing sourceName — rebuild database module to refresh 1.json)"
  fi
else
  fail "GSP-013: Missing exported Room v1 schema JSON (1.json) under $GOSWIFT_ROOT/database/schemas/"
fi

# --- 5D. Health Connect Isolation, Single Contract & 30-Day Clamp (GSP-030..033) ---
info "--- 5D. Health Connect Architecture & Isolation Audit (GSP-030..033) ---"
HC_REPO_INTERFACES=$(find "$GOSWIFT_ROOT/data" -name "*HealthRepository*.kt" ! -name "*Impl*.kt" ! -name "*Test*.kt" 2>/dev/null || true)
HC_REPO_IFACE_COUNT=$(echo "$HC_REPO_INTERFACES" | grep -c "HealthRepository" || true)
if [[ "$HC_REPO_IFACE_COUNT" -eq 1 ]]; then
  pass "GSP-030: Single canonical HealthRepository contract -> $(echo "$HC_REPO_INTERFACES" | tr '\n' ' ')"
else
  fail "GSP-030: Expected exactly 1 HealthRepository interface under $GOSWIFT_ROOT/data, found $HC_REPO_IFACE_COUNT:"
  echo "$HC_REPO_INTERFACES" | sed 's/^/         | /'
fi

HEALTH_MOD=$(find "$GOSWIFT_ROOT/data" -name "HealthModule.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$HEALTH_MOD" && -f "$HEALTH_MOD" ]]; then
  if grep -qE "@Module|@Binds|@Provides" "$HEALTH_MOD"; then
    pass "GSP-030: HealthModule.kt actively binds HealthRepository via Hilt"
  else
    fail "GSP-030: $HEALTH_MOD is still an empty/comment-only file"
  fi
fi

# Verify UI features do not call HealthConnectClient directly (GSP-031)
HC_UI_LEAKS=$(prod_search_i "HealthConnectClient\.getOrCreate|readRecords\(|insertRecords\(|aggregate\(" "$MOBILE_DIR/features")
if [[ -n "$HC_UI_LEAKS" ]]; then
  fail "GSP-031: Direct HealthConnectClient read/write calls leaked into UI feature layer:"
  echo "$HC_UI_LEAKS" | head -n 10 | sed 's/^/         | /'
else
  pass "GSP-031: Zero direct HealthConnectClient data calls in $MOBILE_DIR/features/ (isolated to data/)"
fi

# Shared health modules read Health Connect without handling a missing permission (crashed Log -> Water)
SHARED_HC_USE=$(grep -rnE 'project\(":features:health[:"]' "$MOBILE_DIR" --include=build.gradle.kts --exclude-dir=build || true)
if [[ -n "$SHARED_HC_USE" ]]; then
  fail "GSP-105: GoSwift mobile depends on shared :features:health modules (they crash without Health Connect permission):"
  echo "$SHARED_HC_USE" | sed 's/^/         | /'
else
  pass "GSP-105: Water and meal logging use GoSwift's own Room-backed repositories"
fi

# Watch -> phone sync: the phone listener path must match the path the watch writes
SYNC_PREFIX=$(grep -oE 'PATH_PREFIX = "[^"]+"' "$GOSWIFT_ROOT/data/src/main/java/com/zoewave/probase/goswift/data/sync/WatchLog.kt" 2>/dev/null | cut -d'"' -f2)
if [[ -n "$SYNC_PREFIX" ]] && grep -q "android:pathPrefix=\"$SYNC_PREFIX\"" "$MOBILE_DIR/src/main/AndroidManifest.xml"; then
  pass "GSP-106: Phone listens on the path the watch writes ($SYNC_PREFIX)"
else
  fail "GSP-106: Watch log path '$SYNC_PREFIX' does not match a listener pathPrefix in the phone manifest"
fi

# Phone -> watch sync: the watch listener path must match the path the phone writes
STATE_PATH=$(grep -oE 'const val PATH = "[^"]+"' "$GOSWIFT_ROOT/data/src/main/java/com/zoewave/probase/goswift/data/sync/PhoneSnapshot.kt" 2>/dev/null | cut -d'"' -f2)
if [[ -n "$STATE_PATH" ]] && grep -q "android:pathPrefix=\"$STATE_PATH\"" "$GOSWIFT_ROOT/apps/wear/src/main/AndroidManifest.xml"; then
  pass "GSP-107: Watch listens on the path the phone writes ($STATE_PATH)"
else
  fail "GSP-107: Phone snapshot path '$STATE_PATH' does not match a listener pathPrefix in the watch manifest"
fi

# Verify 30-day lookback clamping guard exists in data layer (GSP-032)
if prod_search_i "isClampedTo30Days|thirtyDaysAgo|ofDays\(30\)|ofDays\(29\)" "$GOSWIFT_ROOT/data" | grep -q .; then
  pass "GSP-032: 30-day lookback clamp guard present in data layer"
else
  fail "GSP-032: Missing 30-day lookback clamp guard in $GOSWIFT_ROOT/data"
fi

# --- 5E. Bounded AI Advisory & Privacy Wall (GSP-040) ---
info "--- 5E. Bounded AI Advisory & Privacy Wall Audit (GSP-040) ---"
if [[ "$WITH_AI_ADVISORY" -eq 1 ]]; then
  AI_CALLS=$(prod_search_i "generateTrendAdvisory|CaffeineAdvisoryAiService" "$MOBILE_DIR/features" "$MOBILE_DIR/src/main")
  if [[ -n "$AI_CALLS" ]]; then
    pass "GSP-040: CaffeineAdvisoryAiService is wired into mobile UI/ViewModels"
  else
    fail "GSP-040: CaffeineAdvisoryAiService has ZERO call sites in $MOBILE_DIR (pass --no-ai-advisory if intentionally cut)"
  fi

  AI_PAYLOAD_FILE=$(find "$GOSWIFT_ROOT" -type f -name "*.kt" ! -name "*Test*.kt" -exec grep -l "SanitizedCaffeineTrendPayload" {} + 2>/dev/null | head -n 1 || true)
  if [[ -n "$AI_PAYLOAD_FILE" ]]; then
    if grep -qE "data\.health|SleepSummary|HrvSample|HeartRateSample|DailyActivitySummary|androidx\.health\.connect" "$AI_PAYLOAD_FILE"; then
      fail "GSP-040 PRIVACY BREACH: $AI_PAYLOAD_FILE references Health Connect / data.health types!"
    else
      pass "GSP-040: Privacy wall intact — $AI_PAYLOAD_FILE has zero Health Connect or data.health imports"
    fi
  else
    fail "GSP-040: Could not locate SanitizedCaffeineTrendPayload in source"
  fi
else
  AI_PILLS=$(prod_search_i "AI Active" "$MOBILE_DIR")
  if [[ -n "$AI_PILLS" ]]; then
    fail "GSP-040 (--no-ai-advisory): Deceptive 'AI Active' UI text remains in $MOBILE_DIR"
  else
    pass "GSP-040 (--no-ai-advisory): Zero 'AI Active' claims in mobile UI"
  fi
fi

# --- 5F. Adaptive Navigation 3, Entry Decorator Order, Fonts & Performance ---
info "--- 5F. Nav3 Decorators, Adaptive Layout, Typography & Perf Audit ---"
MAIN_SCREEN=$(find "$MOBILE_DIR" -name "GoSwiftMainScreen.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$MAIN_SCREEN" && -f "$MAIN_SCREEN" ]]; then
  NAV3_CHECK=$(python3 - "$MAIN_SCREEN" <<'PY'
import sys
txt = open(sys.argv[1], "r", encoding="utf-8").read()
has_suite = "NavigationSuiteScaffold" in txt
has_adapt = "currentWindowAdaptiveInfo" in txt
idx_save = txt.find("rememberSaveableStateHolderNavEntryDecorator")
idx_vm = txt.find("rememberViewModelStoreNavEntryDecorator")
order_ok = (idx_save != -1 and idx_vm != -1 and idx_save < idx_vm)
print("{}|{}|{}".format(has_suite, has_adapt, order_ok))
PY
)
  IFS='|' read -r HAS_SUITE HAS_ADAPT NAV_ORDER_OK <<< "$NAV3_CHECK"
  [[ "$HAS_SUITE" == "True" && "$HAS_ADAPT" == "True" ]] && pass "GoSwiftMainScreen uses NavigationSuiteScaffold + currentWindowAdaptiveInfo" || fail "GoSwiftMainScreen missing NavigationSuiteScaffold ($HAS_SUITE) or currentWindowAdaptiveInfo ($HAS_ADAPT)"
  [[ "$NAV_ORDER_OK" == "True" ]] && pass "Nav3 entry decorator order verified: SaveableStateHolder BEFORE ViewModelStore" || fail "Nav3 entry decorator order invalid or missing in $MAIN_SCREEN!"
else
  fail "Could not locate GoSwiftMainScreen.kt under $MOBILE_DIR"
fi

# Check tabular numerals & font bundling (GSP-052)
TYPE_FILE=$(find "$MOBILE_DIR" -name "Type.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$TYPE_FILE" && -f "$TYPE_FILE" ]]; then
  if grep -q '"tnum"' "$TYPE_FILE"; then
    pass "GSP-052: Tabular numerals (fontFeatureSettings = \"tnum\") enabled in $TYPE_FILE"
  else
    fail "GSP-052: Missing fontFeatureSettings = \"tnum\" in $TYPE_FILE"
  fi
  if grep -qi "Replace with Space Grotesk" "$TYPE_FILE"; then
    warn "GSP-052: Stale 'Replace with Space Grotesk' comment still in $TYPE_FILE (bundle fonts in res/font/ or close gap)"
  else
    pass "GSP-052: No stale font placeholder TODOs in $TYPE_FILE"
  fi
fi

# Check for expensive blur shaders in Compose UI (GSP-094)
BLUR_HITS=$(prod_search_i "createBlurEffect|\.blur\(" "$MOBILE_DIR")
if [[ -n "$BLUR_HITS" ]]; then
  warn "GSP-094: Blur effect detected in mobile UI (verify not inside scrolling lists):"
  echo "$BLUR_HITS" | head -n 6 | sed 's/^/         | /'
else
  pass "GSP-094: Zero expensive blur shaders detected in mobile Compose UI"
fi

# ==============================================================================
# 6. DISCLAIMER, PRIVACY POLICY, PLAY STORE DOCS & LIVE URL PARITY
# ==============================================================================
section "6. DISCLAIMER, PRIVACY POLICY & PLAY STORE COMPLIANCE DOCS"

# In-app non-medical disclaimer check (GSP-051)
if prod_search_i "disclaimerAccepted|not medical advice|informational estimates|estimation purposes" "$MOBILE_DIR" "$GOSWIFT_ROOT/data" | grep -q .; then
  pass "GSP-051: In-app non-medical disclaimer detected in source"
else
  fail "GSP-051: Missing in-app non-medical disclaimer in $MOBILE_DIR"
fi

# Check Play Store docs (GSP-051, GSP-070, GSP-071, GSP-072)
PLAY_DOCS_DIR="$GOSWIFT_ROOT/Docs/PlayStore"
for doc_spec in \
  "PRIVACY_POLICY*.md|Privacy Policy doc (GSP-051)" \
  "HEALTH_CONNECT_DECLARATION*.md|Health Connect Declaration doc (GSP-070)" \
  "DATA_SAFETY*.md|Data Safety Answers doc (GSP-071)" \
  "STORE_LISTING*.md|Play Store Listing copy (GSP-072)"; do
  IFS='|' read -r glob_pat label <<< "$doc_spec"
  doc_hit=$(find "$GOSWIFT_ROOT" -iname "$glob_pat" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
  if [[ -n "$doc_hit" && -f "$doc_hit" ]]; then
    pass "Play doc present: $label -> $doc_hit"
    DOC_BAD=$(src_search_i "serum caffeine|mg/dL|bloodstream|CYP1A2|gene expression|physician report" "$doc_hit")
    if [[ -n "$DOC_BAD" ]]; then
      fail "GSP-050: Banned clinical wording found inside $doc_hit:"
      echo "$DOC_BAD" | sed 's/^/         | /'
    fi
  else
    warn "Missing $label (expected under $PLAY_DOCS_DIR/)"
  fi
done

# Live Privacy Policy URL HTTP 200 & GitHub parity check
PRIV_URL=$(prod_search_i "https://[^\"'[:space:])]+" "$MOBILE_DIR/src/main" "$MOBILE_DIR/features" | grep -i "privacy" | grep -oE 'https://[^"'\''[:space:])]+' | head -n 1 || true)
if [[ -n "$PRIV_URL" ]]; then
  info "Wired Privacy Policy URL: $PRIV_URL"
  if [[ "$SKIP_LIVE_NET" -eq 0 ]] && command -v curl >/dev/null 2>&1; then
    HTTP_CODE=$(curl -A "Mozilla/5.0" -sL --retry 3 --retry-delay 2 -o /dev/null -w "%{http_code}" --max-time 15 "$PRIV_URL" 2>/dev/null || echo "000")
    if [[ "$HTTP_CODE" == "200" ]]; then
      pass "GSP-051: Live Privacy Policy URL returned HTTP 200"
      LOCAL_POLICY=$(find "$GOSWIFT_ROOT" -iname "*PRIVACY_POLICY*.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
      if [[ "$PRIV_URL" == https://github.com/*/blob/* && -n "$LOCAL_POLICY" && -f "$LOCAL_POLICY" ]]; then
        RAW_URL=$(echo "$PRIV_URL" | sed 's#https://github.com/#https://raw.githubusercontent.com/#; s#/blob/#/#')
        TMP_LIVE=$(mktemp)
        if curl -A "Mozilla/5.0" -sL --retry 3 --retry-delay 2 --max-time 15 "$RAW_URL" -o "$TMP_LIVE" 2>/dev/null; then
          if cmp -s "$LOCAL_POLICY" "$TMP_LIVE"; then
            pass "Live hosted Privacy Policy matches local $LOCAL_POLICY byte-for-byte"
          else
            warn "LIVE POLICY DRIFT: Hosted URL ($RAW_URL) differs from local $LOCAL_POLICY — push before Play submission"
          fi
        fi
        rm -f "$TMP_LIVE"
      fi
    else
      fail "GSP-051: Live Privacy Policy URL returned HTTP $HTTP_CODE (must be HTTP 200)"
    fi
  else
    info "Skipped live HTTP check (--offline or curl unavailable)"
  fi
else
  fail "GSP-051: Could not find a wired HTTPS Privacy Policy URL in $MOBILE_DIR"
fi

# ==============================================================================
# 7. LINT BASELINE & RELEASE LINT XML AUDIT
# ==============================================================================
section "7. LINT BASELINE & RELEASE LINT REPORT"

[[ ! -f "$MOBILE_DIR/lint-baseline.xml" ]] && pass "lint-baseline.xml is absent" || fail "lint-baseline.xml STILL EXISTS"
if src_search "lint-baseline|abortOnError\s*=\s*false" "$MOBILE_DIR/build.gradle.kts" | grep -q .; then
  fail "build.gradle.kts references lint-baseline or abortOnError=false"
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
# 8. BINARY SIZE GUARD, 16 KB ELF ALIGNMENT & R8 SURVIVAL
# ==============================================================================
section "8. RELEASE AAB/APK SIZE, 16 KB ALIGNMENT & R8 SURVIVAL"

DEBUG_APK=$(find "$MOBILE_DIR/build/outputs/apk/debug" -name "*.apk" 2>/dev/null | head -n 1 || true)
AAB_FILE=$(find "$MOBILE_DIR/build/outputs/bundle/release" -name "*.aab" 2>/dev/null | head -n 1 || true)
MAPPING_FILE="$MOBILE_DIR/build/outputs/mapping/release/mapping.txt"
SEEDS_FILE="$MOBILE_DIR/build/outputs/mapping/release/seeds.txt"

if [[ -n "$DEBUG_APK" && -f "$DEBUG_APK" ]]; then
  APK_BYTES=$(wc -c < "$DEBUG_APK" | tr -d ' ')
  APK_MB=$(( APK_BYTES / 1048576 ))
  if [[ "$APK_MB" -gt "$MAX_APK_MB" ]]; then
    fail "GSP-060: Debug APK is ${APK_MB} MB (exceeds ${MAX_APK_MB} MB ceiling — check for leaked model_pack!)"
  else
    pass "GSP-060: Debug APK size is lean: ${APK_MB} MB ($DEBUG_APK)"
  fi
fi

if [[ -n "$AAB_FILE" && -f "$AAB_FILE" ]]; then
  AAB_BYTES=$(wc -c < "$AAB_FILE" | tr -d ' ')
  AAB_MB=$(( AAB_BYTES / 1048576 ))
  pass "Release AAB present: $AAB_FILE (${AAB_MB} MB)"
  if [[ "$AAB_MB" -gt "$MAX_APK_MB" ]]; then
    fail "GSP-060: Release AAB is ${AAB_MB} MB (exceeds ${MAX_APK_MB} MB ceiling)"
  fi

  # Archive structure + 16 KB ELF64 PT_LOAD alignment check (GSP-073)
  AAB_CHECK=$(python3 - "$AAB_FILE" <<'PY'
import sys, zipfile, struct

with zipfile.ZipFile(sys.argv[1], "r") as z:
    names = z.namelist()
    has_manifest = "base/manifest/AndroidManifest.xml" in names
    dex_files = [n for n in names if n.startswith("base/dex/") and n.endswith(".dex")]
    has_map = any("proguard.map" in n for n in names)
    so_files = [n for n in names if n.endswith(".so")]
    sym_files = [n for n in names if "debugsymbols" in n.lower()]

    bad_16k = []
    for so in so_files:
        # Check 64-bit ABIs (arm64-v8a / x86_64) for ELF PT_LOAD p_align >= 16384
        if "/arm64-v8a/" not in so and "/x86_64/" not in so:
            continue
        blob = z.read(so)
        if len(blob) < 64 or blob[:4] != b"\x7fELF" or blob[4] != 2:
            continue
        endian = "<" if blob[5] == 1 else ">"
        e_phoff = struct.unpack_from(endian + "Q", blob, 32)[0]
        e_phentsize, e_phnum = struct.unpack_from(endian + "HH", blob, 54)
        for i in range(e_phnum):
            off = e_phoff + i * e_phentsize
            if off + 56 > len(blob):
                break
            p_type = struct.unpack_from(endian + "I", blob, off)[0]
            if p_type == 1:  # PT_LOAD
                p_align = struct.unpack_from(endian + "Q", blob, off + 48)[0]
                if p_align < 16384:
                    bad_16k.append("{}(p_align={})".format(so, p_align))
                    break

    print("{}|{}|{}|{}|{}|{}".format(
        has_manifest, len(dex_files), has_map, len(so_files), len(sym_files), ",".join(bad_16k)
    ))
PY
)
  IFS='|' read -r A_MAN A_DEX A_MAP A_SO A_SYM A_BAD16K <<< "$AAB_CHECK"
  info "AAB inspection: manifest=$A_MAN, dex_count=$A_DEX, proguard_map=$A_MAP, native_so=$A_SO, debug_symbols=$A_SYM"
  [[ "$A_MAN" == "True" && "$A_DEX" -ge 1 ]] && pass "AAB archive is structurally valid ($A_DEX dex file(s))" || fail "AAB archive missing manifest or DEX!"

  if [[ -n "$A_BAD16K" ]]; then
    fail "GSP-073: 64-bit native .so library NOT 16 KB page-aligned: $A_BAD16K"
  else
    pass "GSP-073: 16 KB ELF page-alignment verified across all 64-bit native libraries ($A_SO total .so)"
  fi

  if [[ "$A_SO" -gt 0 && "$A_SYM" -eq 0 ]]; then
    warn "AAB contains $A_SO native .so files but 0 bundled debug symbols — check ndk.debugSymbolLevel"
  elif [[ "$A_SO" -gt 0 ]]; then
    pass "Native debug symbols bundled inside AAB ($A_SYM entries)"
  fi
else
  fail "Release AAB not found under $MOBILE_DIR/build/outputs/bundle/release/"
fi

# R8 / Minify verification (GSP-062)
if [[ -f "$MAPPING_FILE" ]]; then
  pass "GSP-062: R8 mapping.txt generated ($(wc -l < "$MAPPING_FILE" | tr -d ' ') lines)"
  NAV_HITS=$(grep -E "GoSwiftDestination|goswift.*Destination|goswift.*Route" "$SEEDS_FILE" "$MAPPING_FILE" 2>/dev/null | head -n 8 || true)
  if [[ -n "$NAV_HITS" ]]; then
    pass "GoSwift Nav3 destination symbols verified in R8 outputs"
  else
    warn "Could not find 'GoSwiftDestination' in R8 seeds.txt/mapping.txt — verify ProGuard keep rules"
  fi
  CORE_R8_HITS=$(grep -E "DeterministicCaffeineDecayEngine|CaffeineEstimationEngine|HealthConnectRepositoryImpl|ShotDao" "$MAPPING_FILE" 2>/dev/null | head -n 8 || true)
  if [[ -n "$CORE_R8_HITS" ]]; then
    pass "Core GoSwift engine, Room DAO & Health repository compiled into release AAB (verified in mapping.txt)"
  else
    fail "Core GoSwift classes not found in R8 mapping.txt — verify wiring!"
  fi
else
  if [[ "$ALLOW_UNMINIFIED" -eq 1 ]]; then
    warn "GSP-062: R8 mapping.txt absent (allowed via --allow-unminified; ensure decision is recorded in READINESS.md)"
  else
    fail "GSP-062: R8 mapping.txt missing (isMinifyEnabled=false — enable R8 or pass --allow-unminified)"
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
      info "Testing on device: $FIRST_DEV ($DEV_MODEL, API $DEV_API)"

      # Clean uninstall prior pre-v1 debug build so updated v1 Room schema initializes cleanly
      "$ADB_BIN" -s "$FIRST_DEV" uninstall "$APP_ID" >/dev/null 2>&1 || true

      TMP_LOG=$(mktemp)
      if ./gradlew "${MOBILE_GRADLE}:connectedDebugAndroidTest" >"$TMP_LOG" 2>&1; then
        pass "GSP-092: connectedDebugAndroidTest PASSED on $DEV_MODEL ($FIRST_DEV)"
      else
        fail "GSP-092: connectedDebugAndroidTest FAILED on $DEV_MODEL"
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
        if [[ -n "$PID" && -z "$CRASH_LOG" ]]; then
          pass "Cold-launch smoke test PASSED: $APP_ID running (PID $PID) with 0 crash-buffer entries"
        else
          fail "Cold-launch smoke test FAILED (PID='${PID:-dead}')"
          [[ -n "$CRASH_LOG" ]] && echo "$CRASH_LOG" | head -n 15 | sed 's/^/         | /'
        fi

        HC_RES=$("$ADB_BIN" -s "$FIRST_DEV" shell cmd package resolve-activity --brief -a androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE "$APP_ID" 2>/dev/null | tr -d '\r' || true)
        if echo "$HC_RES" | grep -q "$APP_ID"; then
          pass "On-device PackageManager resolves ACTION_SHOW_PERMISSIONS_RATIONALE -> $(echo "$HC_RES" | tail -n 1)"
        else
          fail "On-device PackageManager did NOT resolve ACTION_SHOW_PERMISSIONS_RATIONALE for $APP_ID"
        fi

        HC_USAGE=$("$ADB_BIN" -s "$FIRST_DEV" shell cmd package resolve-activity --brief -a android.intent.action.VIEW_PERMISSION_USAGE -c android.intent.category.HEALTH_PERMISSIONS "$APP_ID" 2>/dev/null | tr -d '\r' || true)
        if echo "$HC_USAGE" | grep -q "$APP_ID"; then
          pass "On-device PackageManager resolves Android 14+ VIEW_PERMISSION_USAGE -> $(echo "$HC_USAGE" | tail -n 1)"
        else
          fail "On-device PackageManager did NOT resolve Android 14+ VIEW_PERMISSION_USAGE for $APP_ID"
        fi
      else
        warn "$APP_ID is not installed on $FIRST_DEV; skipping live launch smoke test"
      fi
    fi
  fi
else
  manual "Run with --device while your phone/emulator is connected to execute connectedDebugAndroidTest + live cold-launch & Health Connect intent smoke tests (GSP-092)"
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

# ==============================================================================
# 11. HUMAN-ONLY PRE-SUBMISSION SIGN-OFFS & SCOREBOARD
# ==============================================================================
section "11. REMAINING HUMAN-ONLY SIGN-OFFS"
manual "GSP-061: Produce signed Release AAB in Android Studio, install on physical phone, and verify: Log shot -> Ring updates -> Force-stop/Restart persists shot & DataStore theme/ceiling"
manual "GSP-033: Verify Hydration & Nutrition write/read round-trip in Health Connect app on physical device"
manual "GSP-053 / GSP-095: Verify 200% system font scale (no clipped text), TalkBack traversal on CaffeineRemainingRing, and tablet/foldable Navigation Rail layout"
manual "GSP-070: Submit Play Console Health Connect declaration and await approval for every android.permission.health.* permission listed above"
manual "GSP-071 / GSP-072: File Play Console Data Safety form and upload store listing text + screenshots from Docs/PlayStore/"
if [[ "$WITH_WEAR" -eq 1 ]]; then
  manual "GSP-081 / Wear Smoke: Verify signed Wear companion install & shot/hydration logging on Pixel Watch"
fi

section "FINAL END-TO-END SCOREBOARD"
printf "${GREEN}PASS${NC}   : %d\n" "$PASS"
printf "${RED}FAIL${NC}   : %d\n" "$FAIL"
printf "${YELLOW}WARN${NC}   : %d\n" "$WARN"
printf "${BOLD}MANUAL${NC} : %d\n" "$MANUAL"

if [[ "$FAIL" -gt 0 ]]; then
  exit 1
fi
exit 0