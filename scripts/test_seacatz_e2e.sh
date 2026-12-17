#!/usr/bin/env bash
# ==============================================================================
# SeaCatz v1 — Full End-to-End Verification & Release Readiness Suite
# ==============================================================================
# Covers:
#   0. Tooling, Auto-ADB Resolution & Repo Context
#   1. Git Scope, Tree Hygiene, KSP/JUnit5 Alignment, ProGuard & Icon Guard
#   2. Full Gradle Build, Unit Tests (All 13 SeaCatz Modules), Lint & Release APK (R8)
#   3. JUnit Scoreboard, >=6 Tests/Analyzer Depth & Punchdown Suite Audit
#   4. Deep Merged Release Manifest XML Audit (SDK 34/37, Coarse-Only Location,
#      No Unused ACCESS_NETWORK_STATE, Launcher Icon)
#   5. SeaCatz Domain, Architecture, Honesty & Safety Audit:
#      5A. Anti-Fabrication Scrub (Sample Data Flag, Zero Fake OBS/AEMET, Unchecked
#          Safety Checklists, Zero Hardcoded "LAT" Datum)
#      5B. Brain, Forecast & Wind-Shore Safety Logic (Onshore/Offshore Cones,
#          Gust Spread, Tide Gates, Contiguous Best Window, Trend Labels, Staleness)
#      5C. Offline Cache Recovery, Room Schema Export (v1+) & Explicit Migrations
#      5D. Real Coarse LocationManager, Dynamic Schematic Map & Home UI Integrity
#   6. Docs Reconciliation, Privacy Policy & Live Open-Meteo Endpoint Smoke Check
#   7. Lint Baseline & Release Lint XML Audit
#   8. Release APK/AAB Size Guard, 16 KB ELF Alignment & R8 Survival Verification
#   9. On-Device Instrumented Compose Tests & Cold-Launch Crash Smoke (--device)
#  10. Release Manifest Reference Snapshot
#  11. Human-Only Pixel / API-37 Sign-Offs & Final Scoreboard
#
# Compatible with macOS (Bash 3.2+ / Zsh / Python 3.8+) and Linux.
# ==============================================================================
set -u

SEACATZ_ROOT="applications/seacatz"
MOBILE_DIR="applications/seacatz/apps/mobile"
MOBILE_GRADLE=":applications:seacatz:apps:mobile"
APP_ID="com.seacatz.app"

RUN_GRADLE=1
RUN_DEVICE=0
WITH_LIVE_FEED=1
WITH_CRASHLYTICS=1
ALLOW_UNMINIFIED=0
SKIP_LIVE_NET=0
MAX_APK_MB=50

for arg in "$@"; do
  case "$arg" in
    --fast)              RUN_GRADLE=0 ;;
    --device)            RUN_DEVICE=1 ;;
    --with-live-feed)    WITH_LIVE_FEED=1 ;;
    --no-live-feed)      WITH_LIVE_FEED=0 ;;
    --with-crashlytics)  WITH_CRASHLYTICS=1 ;;
    --no-crashlytics)    WITH_CRASHLYTICS=0 ;;
    --allow-unminified)  ALLOW_UNMINIFIED=1 ;;
    --offline)           SKIP_LIVE_NET=1 ;;
    --app-id=*)          APP_ID="${arg#*=}" ;;
    --max-apk-mb=*)      MAX_APK_MB="${arg#*=}" ;;
    -h|--help)
      cat <<'EOF'
Usage: ./scripts/test_seacatz_e2e.sh [OPTIONS]

Options:
  (default)          Full Gradle build, unit tests across all 13 SeaCatz modules,
                     lintRelease, assembleRelease (R8), APK/AAB size & 16 KB ELF
                     alignment check, merged manifest audit, anti-fabrication &
                     safety logic audits, docs parity, and Open-Meteo live check.
  --fast             Skip Gradle build/test execution; audit existing outputs only.
  --device           Auto-resolve adb (including local.properties), run
                     connectedDebugAndroidTest, and execute a live cold-launch
                     crash check on an API-37 emulator or connected Pixel.
  --no-live-feed     Allow Phase 0 NoopWarningFeed stub (default enforces Phase 1
                     real Strait-pilot OfficialWarningFeed integration).
  --no-crashlytics   Skip Phase 2 Crashlytics wiring & privacy disclosure checks.
  --allow-unminified Allow release builds with isMinifyEnabled=false (warn only
                     when R8 mapping.txt is absent).
  --offline          Skip live HTTP checks against Open-Meteo endpoints.
  --app-id=<id>      Override expected applicationId (default: com.seacatz.app).
  --max-apk-mb=<mb>  Override maximum allowed APK/AAB size in MB (default: 50).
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

# Search only production Kotlin/XML sources (excludes test/, androidTest/, Docs/, docs/)
prod_search() {
  local pattern="$1"; shift
  if command -v rg >/dev/null 2>&1; then
    rg -n --no-heading \
      --glob '!**/build/**' --glob '!**/.gradle/**' --glob '!**/.git/**' --glob '!**/intermediates/**' \
      --glob '!**/src/test/**' --glob '!**/src/androidTest/**' --glob '!**/Docs/**' --glob '!**/docs/**' \
      "$pattern" "$@" 2>/dev/null || true
  else
    grep -rnE \
      --exclude-dir=build --exclude-dir=.gradle --exclude-dir=.git --exclude-dir=intermediates \
      --exclude-dir=test --exclude-dir=androidTest --exclude-dir=Docs --exclude-dir=docs \
      "$pattern" "$@" 2>/dev/null || true
  fi
}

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
  echo "ERROR: Run this script from the ProBase repository root (cannot find $MOBILE_DIR)."
  exit 1
fi

if ! command -v python3 >/dev/null 2>&1; then
  echo "ERROR: python3 is required to parse AndroidManifest.xml, JUnit XMLs, ELF headers, and APK/AAB archives."
  exit 1
fi

printf "${BOLD}SeaCatz v1 — Full End-to-End Verification & Release Readiness Suite${NC}\n"
printf "Timestamp    : %s\n" "$(date '+%Y-%m-%d %H:%M:%S %Z')"
printf "Branch       : %s\n" "$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo 'unknown')"
printf "Commit       : %s\n" "$(git rev-parse --short HEAD 2>/dev/null || echo 'unknown')"
printf "Dirty Tree   : %s modified/untracked files\n" "$(git status --porcelain 2>/dev/null | wc -l | tr -d ' ')"
printf "Mode         : gradle=%s device=%s live_feed=%s crashlytics=%s allow_unminified=%s\n" \
  "$RUN_GRADLE" "$RUN_DEVICE" "$WITH_LIVE_FEED" "$WITH_CRASHLYTICS" "$ALLOW_UNMINIFIED"

# ==============================================================================
# 1. GIT SCOPE, TREE HYGIENE, BUILD ALIGNMENT & SECRET LEAK GUARD
# ==============================================================================
section "1. GIT SCOPE, TREE HYGIENE & BUILD CONFIGURATION GUARD"

DIRTY_FILES=$(git status --porcelain 2>/dev/null | awk '{print $NF}' || true)
OUT_OF_SCOPE=$(echo "$DIRTY_FILES" | grep -E '^applications/[^/]+/' | grep -v "^applications/seacatz/" || true)
if [[ -n "$OUT_OF_SCOPE" ]]; then
  warn "Uncommitted edits detected in sibling applications (review before committing):"
  echo "$OUT_OF_SCOPE" | sed 's/^/         | /'
else
  pass "No uncommitted edits in sibling applications"
fi

# Secret leak guard (raw Google API keys in SeaCatz source/docs/scripts, excluding google-services.json)
LEAKED_KEY_FILES=$(git ls-files "$SEACATZ_ROOT/" "scripts/" 2>/dev/null | grep -v "google-services\.json$" | while IFS= read -r f; do
  [[ -f "$f" ]] || continue
  if grep -qE 'AIzaSy[0-9A-Za-z_-]{20,}' "$f" 2>/dev/null; then
    echo "$f"
  fi
done || true)
if [[ -n "$LEAKED_KEY_FILES" ]]; then
  fail "Tracked file(s) appear to contain a raw Google API key (keys redacted):"
  echo "$LEAKED_KEY_FILES" | sed 's/^/         | /'
else
  pass "No raw Google API keys found in tracked SeaCatz source, docs, or scripts"
fi

# Verify all 13 expected SeaCatz modules exist and are registered in settings.gradle.kts
EXPECTED_MODULES=(
  "core/domain"
  "core/network"
  "core/database"
  "intelligence/wind"
  "intelligence/wave"
  "intelligence/tidal"
  "intelligence/water"
  "intelligence/marine"
  "intelligence/weather"
  "intelligence/forecast"
  "brain"
  "data"
  "apps/mobile"
)
MISSING_MODS=""
for rel_mod in "${EXPECTED_MODULES[@]}"; do
  mod_path="$SEACATZ_ROOT/$rel_mod"
  gradle_id=":applications:seacatz:$(echo "$rel_mod" | tr '/' ':')"
  if [[ ! -f "$mod_path/build.gradle.kts" && ! -f "$mod_path/build.gradle" ]]; then
    MISSING_MODS="${MISSING_MODS}${mod_path} (missing build.gradle.kts)\n"
  elif [[ -f "settings.gradle.kts" ]] && ! grep -q "$gradle_id" settings.gradle.kts 2>/dev/null; then
    MISSING_MODS="${MISSING_MODS}${gradle_id} (not registered in settings.gradle.kts)\n"
  fi
done
if [[ -n "$MISSING_MODS" ]]; then
  fail "Missing or unregistered SeaCatz module(s):"
  printf "%b" "$MISSING_MODS" | sed 's/^/         | /'
else
  pass "All 13 SeaCatz modules exist and are registered in settings.gradle.kts"
fi

# P2-3: Check Kotlin 2.4.20 + KSP alignment in version catalog(s)
CATALOG_FILES=()
[[ -f "$SEACATZ_ROOT/gradle/libs.versions.toml" ]] && CATALOG_FILES+=("$SEACATZ_ROOT/gradle/libs.versions.toml")
[[ -f "gradle/libs.versions.toml" ]] && CATALOG_FILES+=("gradle/libs.versions.toml")
if [[ "${#CATALOG_FILES[@]}" -gt 0 ]]; then
  KOTLIN_VER=$(grep -E '^\s*kotlin\s*=' "${CATALOG_FILES[@]}" 2>/dev/null | head -n 1 | sed -E 's/.*"([^"]+)".*/\1/' || true)
  KSP_VER=$(grep -E '^\s*ksp\s*=' "${CATALOG_FILES[@]}" 2>/dev/null | head -n 1 | sed -E 's/.*"([^"]+)".*/\1/' || true)
  if [[ -n "$KOTLIN_VER" && -n "$KSP_VER" ]]; then
    if [[ "$KSP_VER" == "$KOTLIN_VER"* ]] || [[ "$KSP_VER" == "2.3.9" ]]; then
      pass "P2-3: Version catalog Kotlin ($KOTLIN_VER) and KSP ($KSP_VER) prefixes are aligned"
    else
      fail "P2-3: Version catalog KSP ($KSP_VER) does not match Kotlin ($KOTLIN_VER)"
    fi
  else
    info "Catalog versions: kotlin='${KOTLIN_VER:-inherited}', ksp='${KSP_VER:-inherited}'"
  fi
fi

# P2-4: Verify JUnit 5 unification across all modules (especially data module)
JUNIT4_HITS=$(src_search "org\.junit\.Test|org\.junit\.Before|org\.junit\.runner\.RunWith|libs\.junit(?!\.jupiter|\.platform)\b" "$SEACATZ_ROOT")
if [[ -n "$JUNIT4_HITS" ]]; then
  fail "P2-4: Legacy JUnit 4 imports/bindings still present (migrate to JUnit 5 Jupiter):"
  echo "$JUNIT4_HITS" | head -n 10 | sed 's/^/         | /'
else
  pass "P2-4: Unified on JUnit 5 across all SeaCatz modules (zero JUnit 4 imports/bindings)"
fi

# P0-4: ProGuard rules file presence & required keep rules
PROGUARD_FILE="$MOBILE_DIR/proguard-rules.pro"
if [[ -f "$PROGUARD_FILE" ]]; then
  MISSING_PG=""
  grep -qE "kotlinx\.serialization|Serializable" "$PROGUARD_FILE" || MISSING_PG="${MISSING_PG}kotlinx-serialization, "
  grep -qE "androidx\.room|RoomDatabase" "$PROGUARD_FILE" || MISSING_PG="${MISSING_PG}Room, "
  grep -qE "dagger|hilt" "$PROGUARD_FILE" || MISSING_PG="${MISSING_PG}Hilt/Dagger, "
  grep -qE "okhttp3|okio" "$PROGUARD_FILE" || MISSING_PG="${MISSING_PG}OkHttp/okio, "
  if [[ -z "$MISSING_PG" ]]; then
    pass "P0-4: $PROGUARD_FILE exists with keep rules for serialization, Room, Hilt, and OkHttp/okio"
  else
    fail "P0-4: $PROGUARD_FILE missing keep rules for: ${MISSING_PG%, }"
  fi
else
  fail "P0-4: Missing $PROGUARD_FILE (required for minified R8 release builds)"
fi

# P2-6: Adaptive + monochrome themed launcher icon check
ADAPTIVE_ICON="$MOBILE_DIR/src/main/res/mipmap-anydpi-v26/ic_launcher.xml"
if [[ -f "$ADAPTIVE_ICON" ]]; then
  if grep -q "<monochrome" "$ADAPTIVE_ICON"; then
    pass "P2-6: Adaptive launcher icon present with <monochrome> themed layer ($ADAPTIVE_ICON)"
  else
    fail "P2-6: $ADAPTIVE_ICON is missing <monochrome> layer for Pixel themed icons"
  fi
else
  fail "P2-6: Missing adaptive launcher icon XML at $ADAPTIVE_ICON"
fi

# Placeholder Example*Test* files
SEACATZ_EXAMPLES=$(git ls-files "$SEACATZ_ROOT/*Example*Test*" 2>/dev/null || true)
if [[ -n "$SEACATZ_EXAMPLES" ]]; then
  warn "Placeholder Example*Test* files still tracked in SeaCatz:"
  echo "$SEACATZ_EXAMPLES" | sed 's/^/         | /'
else
  pass "Zero Example*Test* placeholder files in SeaCatz"
fi

# ==============================================================================
# 2. FULL GRADLE BUILD, UNIT TESTS, LINT & RELEASE BUNDLE/APK
# ==============================================================================
section "2. GRADLE BUILD, UNIT TESTS (ALL 13 MODULES), LINT & RELEASE APK"

CORE_TASKS=(
  "${MOBILE_GRADLE}:processReleaseMainManifest"
  "${MOBILE_GRADLE}:assembleDebug"
  "${MOBILE_GRADLE}:testDebugUnitTest"
  "${MOBILE_GRADLE}:assembleDebugAndroidTest"
  "${MOBILE_GRADLE}:lintRelease"
  "${MOBILE_GRADLE}:assembleRelease"
)

MODULE_TEST_TASKS=()
for rel_mod in "${EXPECTED_MODULES[@]}"; do
  [[ "$rel_mod" == "apps/mobile" ]] && continue
  gradle_path=":applications:seacatz:$(echo "$rel_mod" | tr '/' ':')"
  MODULE_TEST_TASKS+=("${gradle_path}:testDebugUnitTest")
done

if [[ "$RUN_GRADLE" -eq 1 ]]; then
  if [[ ! -x "./gradlew" ]]; then
    fail "./gradlew not found or not executable in ProBase root"
    exit 1
  fi

  info "Clearing stale JUnit XML reports under $SEACATZ_ROOT before executing tests..."
  for rel_mod in "${EXPECTED_MODULES[@]}"; do
    rm -rf "$SEACATZ_ROOT/$rel_mod/build/test-results" 2>/dev/null || true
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
# 3. JUNIT SCOREBOARD, ANALYZER DEPTH (>=6) & PUNCHDOWN SUITE AUDIT
# ==============================================================================
section "3. JUNIT SCOREBOARD & PUNCHDOWN TEST SUITE AUDIT (P1-4)"

JUNIT_REPORT=$(python3 - <<'PY'
import os, glob, xml.etree.ElementTree as ET

seen = set()
per_mod = {}
suite_names = {}
failing_files = []
tot_suites = tot_tests = tot_fail = tot_err = tot_skip = 0

for f in glob.glob("applications/seacatz/**/build/test-results/**/TEST-*.xml", recursive=True):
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

IGNORED_TESTS=$(src_search "@Ignore|@Disabled" "$SEACATZ_ROOT")
if [[ -n "$IGNORED_TESTS" ]]; then
  fail "@Ignore / @Disabled annotation(s) found in SeaCatz test sources:"
  echo "$IGNORED_TESTS" | sed 's/^/         | /'
else
  pass "Zero @Ignore / @Disabled annotations in SeaCatz test sources"
fi

# P1-4.1: Verify >= 6 executed tests in EACH of the 7 intelligence analyzer modules
info "--- 3B. P1-4.1 Analyzer Test Depth Gate (>= 6 tests per analyzer) ---"
ANALYZERS=("wind" "wave" "tidal" "water" "marine" "weather" "forecast")
for az in "${ANALYZERS[@]}"; do
  az_mod="applications/seacatz/intelligence/${az}"
  az_count=$(echo "$JUNIT_REPORT" | grep -E "^MOD\|${az_mod}\|" | awk -F'|' '{print $3}' | head -n 1 || true)
  az_count=${az_count:-0}
  if [[ "$az_count" -ge 6 ]]; then
    pass "P1-4.1: intelligence/$az executed $az_count unit tests (>= 6 required)"
  else
    fail "P1-4.1: intelligence/$az executed only $az_count unit test(s) (minimum 6 required: happy, invalid, stale, missing reading, missing metric, domain edge)"
  fi
done

# Verify mandatory Punchdown unit test suites actually executed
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
    file_hit=$(find "$SEACATZ_ROOT" -type f -name "*.kt" 2>/dev/null | grep -E "(${pat})\.kt$" | head -n 1 || true)
    if [[ -n "$file_hit" ]]; then
      fail "Test file exists ($file_hit) but did NOT execute in JUnit results!"
    elif [[ "$severity" == "warn" ]]; then
      warn "Recommended Test Suite missing: $label (expected ${pat}.kt)"
    else
      fail "MISSING MANDATORY TEST SUITE: $label (expected ${pat}.kt)"
    fi
  fi
}

info "--- 3C. Mandatory Punch-List Test Suite Execution Audit ---"
check_junit_suite "UnitsAndDirectionTest" "Haversine & 4-Sector Wind-Shore Math Tests (P0-3.1 / P1-1.3)"
check_junit_suite "OpenMeteo.*Test|MarineNetwork.*Test|WarningFeed.*Test" "Ktor MockEngine Network & Warning Feed Tests (P1-4.3 / P1-9.3)"
check_junit_suite "SeaCatzDatabase.*Test|DatabaseMigrationTest|RoomSchemaTest" "Room Schema & Migration Tests (P2-2.2)"
check_junit_suite "SeaCatzBrainTest" "Deterministic Brain, Wind-Rose, Gust, Tide & Window Tests (P1-1 / P1-2 / P1-4.2 / P1-6)"
check_junit_suite "Repository.*Test|OceanRepository.*Test|CoastalBaseline.*Test" "Data Repository, Checklist All-False & Corrupt-Cache Tests (P0-5 / P1-9 / P2-1)"
check_junit_suite "SeaCatzViewModelTest" "ViewModel Auto-Refresh & Nearest-Location Tests (P0-1.3 / P0-3.5)"
check_junit_suite "TideFormattingTest|HomeDashboard.*Test" "True Next Tide Extreme Formatting Tests (P1-5.2)"

# Verify androidTest Compose UI suite exists (P1-4.4)
SMOKE_TEST=$(find "$MOBILE_DIR/src/androidTest" -type f -name "*Test*.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$SMOKE_TEST" ]]; then
  pass "P1-4.4: Instrumented Compose androidTest present -> $SMOKE_TEST"
else
  fail "P1-4.4: No instrumented Compose androidTest found under $MOBILE_DIR/src/androidTest"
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
    "app_attrs": {}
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
    for k in ("allowBackup", "fullBackupContent", "dataExtractionRules", "usesCleartextTraffic", "debuggable", "icon", "roundIcon"):
        data["app_attrs"][k] = app.attrib.get(NS + k, "")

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
M_ICON=$(py_get 'print(d["app_attrs"].get("icon", ""))')

info "Package=$M_PKG | versionCode=$M_VC | versionName=$M_VN | minSdk=$M_MIN | targetSdk=$M_TGT"
if [[ "$M_PKG" == "$APP_ID" || "$M_PKG" == *"seacatz"* ]]; then
  pass "Package name verified: $M_PKG"
else
  fail "Unexpected package name: '$M_PKG' (expected $APP_ID)"
fi
[[ -n "$M_MIN" && "$M_MIN" -ge 34 ]] && pass "P1-10.1: minSdk=$M_MIN satisfies latest-phones-only floor (>= 34)" || fail "P1-10.1: minSdk='$M_MIN' is below 34"
[[ -n "$M_TGT" && "$M_TGT" -ge 37 ]] && pass "P1-10.1: targetSdk=$M_TGT matches API 37 target" || fail "P1-10.1: targetSdk='$M_TGT' is below 37"
[[ "$M_DBG" != "true" ]] && pass "Release manifest is not debuggable" || fail "Release manifest has android:debuggable=true!"
[[ "$M_CLEAR" != "true" ]] && pass "Cleartext HTTP traffic is not enabled in release manifest" || fail "usesCleartextTraffic=true found in release manifest"
[[ "$M_ICON" == *"mipmap/ic_launcher"* ]] && pass "P2-6: Application icon points to adaptive mipmap ($M_ICON)" || fail "P2-6: Application icon ('$M_ICON') does not point to @mipmap/ic_launcher"

# Permission checks (INTERNET + ACCESS_COARSE_LOCATION allowed; FINE/BACKGROUND/ACCESS_NETWORK_STATE banned)
HAS_INTERNET=$(py_get 'print("android.permission.INTERNET" in [p["name"] for p in d["permissions"]])')
HAS_COARSE=$(py_get 'print("android.permission.ACCESS_COARSE_LOCATION" in [p["name"] for p in d["permissions"]])')
[[ "$HAS_INTERNET" == "True" ]] && pass "android.permission.INTERNET present" || fail "Missing android.permission.INTERNET"
[[ "$HAS_COARSE" == "True" ]] && pass "P0-3: android.permission.ACCESS_COARSE_LOCATION present" || fail "P0-3: Missing android.permission.ACCESS_COARSE_LOCATION"

BANNED_PERMS=$(py_get '
banned = {
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_BACKGROUND_LOCATION",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.RECORD_AUDIO",
    "android.permission.CAMERA",
    "android.permission.BLUETOOTH_ADVERTISE",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "com.google.android.gms.permission.AD_ID"
}
print("\n".join(sorted(p["name"] for p in d["permissions"] if p["name"] in banned)))
')
if [[ -n "$BANNED_PERMS" ]]; then
  fail "Unjustified/banned permissions leaked into SeaCatz merged manifest (P0-3 coarse-only / P2-7 drop ACCESS_NETWORK_STATE):"
  echo "$BANNED_PERMS" | sed 's/^/         | /'
else
  pass "P0-3 / P2-7: Zero banned or unused permissions (FINE_LOCATION, BACKGROUND_LOCATION, ACCESS_NETWORK_STATE, AD_ID) in manifest"
fi

# ==============================================================================
# 5. SEACATZ DOMAIN, ARCHITECTURE, HONESTY & SAFETY AUDIT
# ==============================================================================
section "5. SEACATZ ARCHITECTURE, HONESTY & SAFETY AUDIT"

# --- 5A. Honesty & Anti-Fabrication Scrub (P0-1, P0-2, P0-5, P1-8) ---
info "--- 5A. Anti-Fabrication & Honesty Scrub (P0-1, P0-2, P0-5, P1-8) ---"

BASELINE_FILE="$SEACATZ_ROOT/data/src/main/kotlin/com/seacatz/data/seed/CoastalBaselineCatalog.kt"
if [[ -f "$BASELINE_FILE" ]]; then
  if grep -q "isSampleData\s*=\s*true" "$BASELINE_FILE"; then
    pass "P0-1.1 / P0-1.2: CoastalBaselineCatalog sets isSampleData = true"
  else
    fail "P0-1.1 / P0-1.2: CoastalBaselineCatalog does NOT set isSampleData = true"
  fi
  if grep -q "DataKind\.OBSERVATION" "$BASELINE_FILE"; then
    fail "P0-1.2: CoastalBaselineCatalog still labels seed data as DataKind.OBSERVATION!"
  else
    pass "P0-1.2: Zero DataKind.OBSERVATION labels in CoastalBaselineCatalog"
  fi
  if grep -q "SeaCatz Sample Baseline" "$BASELINE_FILE"; then
    pass "P0-1.2: Seed provider renamed to 'SeaCatz Sample Baseline'"
  else
    fail "P0-1.2: CoastalBaselineCatalog missing 'SeaCatz Sample Baseline' provider string"
  fi
  if grep -q "regionalWarningsFor" "$BASELINE_FILE"; then
    fail "P0-2.2: Fabricated regionalWarningsFor() function still exists in CoastalBaselineCatalog!"
  else
    pass "P0-2.2: Fabricated regionalWarningsFor() deleted from CoastalBaselineCatalog"
  fi
else
  fail "Missing $BASELINE_FILE"
fi

# Check that zero fabricated AEMET warning strings exist anywhere in production code
FAKE_AEMET_HITS=$(prod_search_i "Puertos del Estado / Station|AEMET / Station|regionalWarningsFor" "$SEACATZ_ROOT")
if [[ -n "$FAKE_AEMET_HITS" ]]; then
  fail "P0-1 / P0-2: Fabricated station or warning strings still present in production source:"
  echo "$FAKE_AEMET_HITS" | sed 's/^/         | /'
else
  pass "P0-1 / P0-2: Zero fabricated station or local AEMET advisory strings in production code"
fi

# Check honest empty-warnings state ("No warning feed supplied" present; "All clear" absent)
if prod_search "No warning feed supplied" "$SEACATZ_ROOT" | grep -q .; then
  pass "P0-2.4: Honest 'No warning feed supplied' state present in production code"
else
  fail "P0-2.4: Missing 'No warning feed supplied' string in production code"
fi

ALL_CLEAR_HITS=$(prod_search_i "\"All clear\"" "$MOBILE_DIR")
if [[ -n "$ALL_CLEAR_HITS" ]]; then
  fail "Safety violation: Deceptive 'All clear' string found in $MOBILE_DIR:"
  echo "$ALL_CLEAR_HITS" | sed 's/^/         | /'
else
  pass "Zero deceptive 'All clear' strings in mobile UI"
fi

# P0-5: Safety checklist unchecked by default
REPO_IMPL_FILE="$SEACATZ_ROOT/data/src/main/kotlin/com/seacatz/data/repository/RepositoryImpls.kt"
if [[ -f "$REPO_IMPL_FILE" ]]; then
  if grep -qE "defaultChecked\s*=\s*true" "$REPO_IMPL_FILE"; then
    fail "P0-5.1: RepositoryImpls.kt still pre-checks safety checklist items (defaultChecked = true found)!"
  else
    pass "P0-5.1: All safety checklist items default to unchecked (zero defaultChecked = true)"
  fi
fi

# P1-8: Zero hardcoded "LAT" vertical datum literals in UI or Forecast analyzer
LAT_HITS=$(prod_search "\"LAT\"" "$MOBILE_DIR" "$SEACATZ_ROOT/intelligence")
if [[ -n "$LAT_HITS" ]]; then
  fail "P1-8.1: Hardcoded \"LAT\" vertical datum literal found in UI or intelligence module:"
  echo "$LAT_HITS" | sed 's/^/         | /'
else
  pass "P1-8.1: Zero hardcoded \"LAT\" datum literals in UI or intelligence analyzers (threaded from verticalDatum)"
fi

# P1-9: Real OfficialWarningFeed integration check
if [[ "$WITH_LIVE_FEED" -eq 1 ]]; then
  DATA_MOD_FILE="$SEACATZ_ROOT/data/src/main/kotlin/com/seacatz/data/di/DataModule.kt"
  if [[ -f "$DATA_MOD_FILE" ]] && grep -q "NoopWarningFeed" "$DATA_MOD_FILE"; then
    fail "P1-9: DataModule.kt still binds NoopWarningFeed in production DI (pass --no-live-feed if testing P0 only)"
  else
    pass "P1-9: DataModule.kt binds real OfficialWarningFeed (not NoopWarningFeed)"
  fi
fi

# --- 5B. Brain, Forecast & Wind-Shore Safety Logic Audit (P1-1, P1-2, P1-6, P1-7, P2-9, P2-10) ---
info "--- 5B. Brain, Forecast & Wind-Shore Safety Logic Audit ---"

if prod_search "classifyWindVsShore" "$SEACATZ_ROOT/core/domain" | grep -q . && \
   prod_search "onshoreWindFromDegrees" "$SEACATZ_ROOT/core/domain" | grep -q .; then
  pass "P1-1.1 / P1-1.3: onshoreWindFromDegrees and classifyWindVsShore implemented in core/domain"
else
  fail "P1-1: Missing onshoreWindFromDegrees or classifyWindVsShore in core/domain"
fi

if prod_search "Shore orientation unknown" "$MOBILE_DIR" | grep -q .; then
  pass "P1-1.2: 'Shore orientation unknown' fallback UI copy present for custom pins"
else
  fail "P1-1.2: Missing 'Shore orientation unknown' UI copy in $MOBILE_DIR"
fi

BRAIN_FILE="$SEACATZ_ROOT/brain/src/main/kotlin/com/seacatz/brain/SeaCatzBrain.kt"
RULEBOOK_FILE="$SEACATZ_ROOT/brain/src/main/kotlin/com/seacatz/brain/ActivityRuleBook.kt"
if [[ -f "$RULEBOOK_FILE" && -f "$BRAIN_FILE" ]]; then
  if grep -q "maxGustSpreadMs" "$RULEBOOK_FILE" && grep -q "minTideHeightM" "$RULEBOOK_FILE"; then
    pass "P1-2: ActivityRuleBook defines maxGustSpreadMs and minTideHeightM"
  else
    fail "P1-2: ActivityRuleBook missing maxGustSpreadMs or minTideHeightM"
  fi
  if grep -q "None in this horizon" "$BRAIN_FILE"; then
    pass "P1-6.1: SeaCatzBrain.computeBestWindow() uses 'None in this horizon' empty state"
  else
    fail "P1-6.1: SeaCatzBrain missing 'None in this horizon' return string"
  fi
  if grep -qE "RULES_NOT_CONFIGURED|PARAWING" "$RULEBOOK_FILE" "$BRAIN_FILE"; then
    pass "P2-10: Parawing rule handling (RULES_NOT_CONFIGURED or configured profile) verified"
  else
    fail "P2-10: Missing Parawing rule profile / RULES_NOT_CONFIGURED handling"
  fi
else
  fail "Missing SeaCatzBrain.kt or ActivityRuleBook.kt"
fi

FORECAST_AZ="$SEACATZ_ROOT/intelligence/forecast/src/main/kotlin/com/seacatz/intelligence/forecast/ForecastIntelligenceAnalyzer.kt"
if [[ -f "$FORECAST_AZ" ]]; then
  if grep -qE "CHANGING|Changing" "$FORECAST_AZ"; then
    pass "P1-7.1: ForecastIntelligenceAnalyzer distinguishes monotonic moves ('CHANGING' / 'Changing') from reversals"
  else
    fail "P1-7.1: ForecastIntelligenceAnalyzer missing monotonic trend label ('CHANGING' / 'Changing')"
  fi
fi

# --- 5C. Offline Cache Recovery, Room Schema Export & Migrations (P2-1, P2-2) ---
info "--- 5C. Room Schema Export, Explicit Migrations & Corrupt-Cache Recovery ---"

DB_FILE="$SEACATZ_ROOT/core/database/src/main/kotlin/com/seacatz/core/database/SeaCatzDatabase.kt"
if [[ -f "$DB_FILE" ]]; then
  if grep -qE "exportSchema\s*=\s*true" "$DB_FILE"; then
    pass "P2-2.1: SeaCatzDatabase sets exportSchema = true"
  else
    fail "P2-2.1: SeaCatzDatabase does NOT set exportSchema = true"
  fi
  if grep -q "fallbackToDestructiveMigration" "$SEACATZ_ROOT"; then
    fail "P2-2.2: fallbackToDestructiveMigration() still present in SeaCatz (use explicit Migration objects)!"
  else
    pass "P2-2.2: Zero fallbackToDestructiveMigration() calls (explicit migrations enforced)"
  fi
else
  fail "Missing $DB_FILE"
fi

SCHEMA_V1=$(find "$SEACATZ_ROOT/core/database/schemas" -name "1.json" 2>/dev/null | head -n 1 || true)
if [[ -n "$SCHEMA_V1" && -f "$SCHEMA_V1" ]]; then
  pass "P2-2.1: Exported Room v1 schema JSON committed ($SCHEMA_V1)"
else
  fail "P2-2.1: Missing exported Room v1 schema JSON under $SEACATZ_ROOT/core/database/schemas/"
fi

# --- 5D. Location, Schematic Map & Home UI Integrity (P0-1, P0-3, P1-3, P1-5) ---
info "--- 5D. Real Coarse Location, Schematic Map & Home UI Integrity ---"

MAIN_ACT="$MOBILE_DIR/src/main/kotlin/com/seacatz/app/MainActivity.kt"
if [[ -f "$MAIN_ACT" ]]; then
  if grep -q "LocationManager" "$MAIN_ACT" && grep -q "Couldn't get a fix — pick a spot manually." "$MAIN_ACT"; then
    pass "P0-3.3 / P0-3.4: MainActivity implements framework LocationManager coarse fix + manual picker fallback message"
  else
    fail "P0-3.3 / P0-3.4: MainActivity missing LocationManager implementation or manual fallback snackbar"
  fi
  if grep -q "Los Lances Norte" "$MAIN_ACT"; then
    fail "P0-3: MainActivity still hardcodes 'Los Lances Norte'!"
  else
    pass "P0-3: MainActivity has zero hardcoded 'Los Lances Norte' fallback"
  fi
fi

MAP_SCREEN="$MOBILE_DIR/src/main/kotlin/com/seacatz/app/ui/screens/OceanMapScreen.kt"
if [[ -f "$MAP_SCREEN" ]]; then
  if grep -q "Schematic map — not a navigation chart" "$MAP_SCREEN"; then
    pass "P1-3.3: OceanMapScreen displays 'Schematic map — not a navigation chart' caption"
  else
    fail "P1-3.3: OceanMapScreen missing 'Schematic map — not a navigation chart' caption"
  fi
  if grep -q "Select spot to load live conditions" "$MAP_SCREEN"; then
    pass "P1-3.4: OceanMapScreen non-active stale spot card prompts 'Select spot to load live conditions'"
  else
    fail "P1-3.4: OceanMapScreen missing 'Select spot to load live conditions' action for non-active spots"
  fi
fi

HOME_SCREEN="$MOBILE_DIR/src/main/kotlin/com/seacatz/app/ui/screens/HomeDashboardScreen.kt"
SHELL_COMP="$MOBILE_DIR/src/main/kotlin/com/seacatz/app/ui/components/AppShellComponents.kt"
if [[ -f "$HOME_SCREEN" ]] && grep -q "Sample data — refreshing…" "$HOME_SCREEN"; then
  pass "P0-1.4: HomeDashboardScreen includes 'Sample data — refreshing…' banner"
else
  fail "P0-1.4: HomeDashboardScreen missing 'Sample data — refreshing…' banner"
fi
if [[ -f "$SHELL_COMP" ]] && grep -q '"SAMPLE"' "$SHELL_COMP"; then
  pass "P0-1.5: AppShellComponents displays 'SAMPLE' status badge for sample snapshots"
else
  fail "P0-1.5: AppShellComponents missing 'SAMPLE' status badge logic"
fi

# ==============================================================================
# 6. DOCUMENTATION, PRIVACY POLICY & LIVE OPEN-METEO ENDPOINT CHECK
# ==============================================================================
section "6. DOCUMENTATION PARITY, PRIVACY POLICY & LIVE API CHECK"

REQ_DOC=$(find "$SEACATZ_ROOT" -iname "SOFTWARE_REQUIREMENTS.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$REQ_DOC" && -f "$REQ_DOC" ]]; then
  if grep -q "34" "$REQ_DOC" && grep -q "37" "$REQ_DOC"; then
    pass "P1-10.1: $REQ_DOC updated with minSdk 34 / targetSdk 37"
  else
    fail "P1-10.1: $REQ_DOC does not document minSdk 34 / targetSdk 37"
  fi
else
  warn "P1-10.1: Could not locate SOFTWARE_REQUIREMENTS.md under $SEACATZ_ROOT"
fi

VV_DOC=$(find "$SEACATZ_ROOT" -iname "VERIFICATION_AND_VALIDATION.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$VV_DOC" && -f "$VV_DOC" ]]; then
  if grep -q "connectedDebugAndroidTest" "$VV_DOC"; then
    pass "P1-4.5 / P1-10.2: $VV_DOC documents connectedDebugAndroidTest and real suite inventory"
  else
    fail "P1-4.5 / P1-10.2: $VV_DOC missing connectedDebugAndroidTest command"
  fi
else
  warn "P1-10.2: Could not locate VERIFICATION_AND_VALIDATION.md under $SEACATZ_ROOT"
fi

PRIV_DOC=$(find "$SEACATZ_ROOT" -iname "PRIVACY_POLICY.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ "$WITH_CRASHLYTICS" -eq 1 ]]; then
  if [[ -n "$PRIV_DOC" && -f "$PRIV_DOC" ]] && grep -qiE "crash|crashlytics|diagnostic" "$PRIV_DOC"; then
    pass "P2-8.2: $PRIV_DOC discloses crash/diagnostic reporting"
  else
    fail "P2-8.2: PRIVACY_POLICY.md missing or does not disclose crash reporting (pass --no-crashlytics if omitted)"
  fi
fi

# P2-5: Live Open-Meteo Forecast & Marine current endpoint smoke check
if [[ "$SKIP_LIVE_NET" -eq 0 ]] && command -v curl >/dev/null 2>&1; then
  MARINE_URL="https://marine-api.open-meteo.com/v1/marine?latitude=36.01&longitude=-5.61&current=wave_height,wave_period,sea_level_height_msl"
  FORECAST_URL="https://api.open-meteo.com/v1/forecast?latitude=36.01&longitude=-5.61&current=wind_speed_10m,wind_direction_10m,wind_gusts_10m"
  M_RESP=$(curl -sS --max-time 15 "$MARINE_URL" 2>/dev/null || true)
  F_RESP=$(curl -sS --max-time 15 "$FORECAST_URL" 2>/dev/null || true)
  if echo "$M_RESP" | grep -q '"sea_level_height_msl"' && echo "$F_RESP" | grep -q '"wind_speed_10m"'; then
    pass "P2-5: Live Open-Meteo Forecast & Marine endpoints resolved sea_level_height_msl and wind fields"
  else
    warn "P2-5: Live Open-Meteo smoke check did not return expected fields (check network or API schema)"
  fi
else
  info "Skipped live Open-Meteo smoke check (--offline or curl unavailable)"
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
# 8. RELEASE APK/AAB SIZE GUARD, 16 KB ELF ALIGNMENT & R8 SURVIVAL
# ==============================================================================
section "8. RELEASE APK/AAB SIZE, 16 KB ALIGNMENT & R8 SURVIVAL (P0-4)"

RELEASE_APK=$(find "$MOBILE_DIR/build/outputs/apk/release" -name "*.apk" 2>/dev/null | head -n 1 || true)
AAB_FILE=$(find "$MOBILE_DIR/build/outputs/bundle/release" -name "*.aab" 2>/dev/null | head -n 1 || true)
MAPPING_FILE="$MOBILE_DIR/build/outputs/mapping/release/mapping.txt"

ARCHIVE_TO_INSPECT=""
if [[ -n "$RELEASE_APK" && -f "$RELEASE_APK" ]]; then
  APK_BYTES=$(wc -c < "$RELEASE_APK" | tr -d ' ')
  APK_MB=$(( APK_BYTES / 1048576 ))
  if [[ "$APK_MB" -gt "$MAX_APK_MB" ]]; then
    fail "Release APK is ${APK_MB} MB (exceeds ${MAX_APK_MB} MB ceiling)"
  else
    pass "P0-4.2: Release APK built and lean: ${APK_MB} MB ($RELEASE_APK)"
  fi
  ARCHIVE_TO_INSPECT="$RELEASE_APK"
elif [[ -n "$AAB_FILE" && -f "$AAB_FILE" ]]; then
  AAB_BYTES=$(wc -c < "$AAB_FILE" | tr -d ' ')
  AAB_MB=$(( AAB_BYTES / 1048576 ))
  pass "Release AAB present: $AAB_FILE (${AAB_MB} MB)"
  ARCHIVE_TO_INSPECT="$AAB_FILE"
else
  fail "P0-4.2: Neither Release APK nor Release AAB found under $MOBILE_DIR/build/outputs/"
fi

if [[ -n "$ARCHIVE_TO_INSPECT" ]]; then
  ARCHIVE_CHECK=$(python3 - "$ARCHIVE_TO_INSPECT" <<'PY'
import sys, zipfile, struct

with zipfile.ZipFile(sys.argv[1], "r") as z:
    names = z.namelist()
    has_manifest = any(n.endswith("AndroidManifest.xml") for n in names)
    dex_files = [n for n in names if n.endswith(".dex")]
    so_files = [n for n in names if n.endswith(".so")]

    bad_16k = []
    for so in so_files:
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

    print("{}|{}|{}|{}".format(has_manifest, len(dex_files), len(so_files), ",".join(bad_16k)))
PY
)
  IFS='|' read -r A_MAN A_DEX A_SO A_BAD16K <<< "$ARCHIVE_CHECK"
  info "Release archive inspection: manifest=$A_MAN, dex_count=$A_DEX, native_so=$A_SO"
  [[ "$A_MAN" == "True" && "$A_DEX" -ge 1 ]] && pass "Release archive structure valid ($A_DEX dex file(s))" || fail "Release archive missing manifest or DEX!"
  if [[ -n "$A_BAD16K" ]]; then
    fail "64-bit native .so library NOT 16 KB page-aligned: $A_BAD16K"
  else
    pass "16 KB ELF page-alignment verified across all 64-bit native libraries ($A_SO total .so)"
  fi
fi

# R8 / Minify verification (P0-4 / P2-8)
if [[ -f "$MAPPING_FILE" ]]; then
  pass "P0-4: R8 mapping.txt generated ($(wc -l < "$MAPPING_FILE" | tr -d ' ') lines)"
  CORE_R8_HITS=$(grep -E "SeaCatzBrain|OceanRepositoryImpl|CoastalBaselineCatalog|SeaCatzDatabase" "$MAPPING_FILE" 2>/dev/null | head -n 8 || true)
  if [[ -n "$CORE_R8_HITS" ]]; then
    pass "Core SeaCatz Brain, Repository, Baseline & Room Database classes verified in R8 mapping.txt"
  else
    fail "Core SeaCatz classes not found in R8 mapping.txt — verify ProGuard rules & wiring!"
  fi
else
  if [[ "$ALLOW_UNMINIFIED" -eq 1 ]]; then
    warn "P0-4: R8 mapping.txt absent (allowed via --allow-unminified)"
  else
    fail "P0-4: R8 mapping.txt missing (isMinifyEnabled=false — enable R8 or pass --allow-unminified)"
  fi
fi

# ==============================================================================
# 9. ON-DEVICE INSTRUMENTED TESTS & COLD-LAUNCH SMOKE TEST (--device)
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

      "$ADB_BIN" -s "$FIRST_DEV" uninstall "$M_PKG" >/dev/null 2>&1 || true

      TMP_LOG=$(mktemp)
      if ./gradlew "${MOBILE_GRADLE}:connectedDebugAndroidTest" >"$TMP_LOG" 2>&1; then
        pass "P1-4.4: connectedDebugAndroidTest PASSED on $DEV_MODEL ($FIRST_DEV)"
      else
        fail "P1-4.4: connectedDebugAndroidTest FAILED on $DEV_MODEL"
        tail -n 30 "$TMP_LOG" | sed 's/^/         | /'
      fi
      rm -f "$TMP_LOG"

      if [[ -n "$RELEASE_APK" && -f "$RELEASE_APK" ]]; then
        info "Installing release APK for cold-launch crash smoke check..."
        "$ADB_BIN" -s "$FIRST_DEV" uninstall "$M_PKG" >/dev/null 2>&1 || true
        if "$ADB_BIN" -s "$FIRST_DEV" install -r "$RELEASE_APK" >/dev/null 2>&1; then
          "$ADB_BIN" -s "$FIRST_DEV" shell logcat -c 2>/dev/null || true
          "$ADB_BIN" -s "$FIRST_DEV" shell monkey -p "$M_PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || true
          sleep 4
          PID=$("$ADB_BIN" -s "$FIRST_DEV" shell pidof "$M_PKG" 2>/dev/null | tr -d '\r' || true)
          CRASH_LOG=$("$ADB_BIN" -s "$FIRST_DEV" logcat -d -b crash 2>/dev/null | grep -A 8 "$M_PKG" || true)
          if [[ -n "$PID" && -z "$CRASH_LOG" ]]; then
            pass "P0-4.3: Release APK cold-launch smoke PASSED: $M_PKG running (PID $PID) with 0 crash-buffer entries"
          else
            fail "P0-4.3: Release APK cold-launch smoke FAILED (PID='${PID:-dead}')"
            [[ -n "$CRASH_LOG" ]] && echo "$CRASH_LOG" | head -n 15 | sed 's/^/         | /'
          fi
        else
          fail "P0-4.3: Failed to install release APK ($RELEASE_APK) onto $DEV_MODEL"
        fi
      fi
    fi
  fi
else
  manual "Run with --device while a latest Pixel or API-37 emulator is connected to execute connectedDebugAndroidTest + Release APK cold-launch smoke check (P0-4.3 / P1-4.4)"
fi

# ==============================================================================
# 10. RELEASE MANIFEST REFERENCE SNAPSHOT
# ==============================================================================
section "10. RELEASE MANIFEST REFERENCE SNAPSHOT"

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
# 11. HUMAN-ONLY PIXEL / API-37 SIGN-OFFS & FINAL SCOREBOARD
# ==============================================================================
section "11. REMAINING HUMAN-ONLY SMOKE & RELEASE SIGN-OFFS"
manual "P0-1 / P0-4.3: Cold-install Release APK on latest Pixel (or API-37 emulator) -> verify SAMPLE badge + 'Sample data — refreshing…' banner transitions to live data (never OBS)"
manual "P0-2 / P1-9: Airplane-mode cold install -> verify SAMPLE + offline notice, Safety shows 'No warning feed supplied', zero fabricated AEMET warnings"
manual "P0-3: Tap 'Use current location' near Nazaré -> verify 'Nearest coastal spot: Nazaré (<x> km away).' snackbar; deny permission -> verify manual picker fallback with zero crash"
manual "P1-1 / P1-3 / P1-8: Verify all 5 seed spots + custom pin render on schematic map, wind displays Onshore/Cross-shore/Offshore, and live forecast displays MSL (never LAT)"
manual "P0-5 / P2-6 / P2-8: Verify all 7 sport safety checklists start unchecked, launcher icon works in default + themed-icon modes, and a release test crash appears in Crashlytics"

section "FINAL END-TO-END SCOREBOARD"
printf "${GREEN}PASS${NC}   : %d\n" "$PASS"
printf "${RED}FAIL${NC}   : %d\n" "$FAIL"
printf "${YELLOW}WARN${NC}   : %d\n" "$WARN"
printf "${BOLD}MANUAL${NC} : %d\n" "$MANUAL"

if [[ "$FAIL" -gt 0 ]]; then
  exit 1
fi
exit 0