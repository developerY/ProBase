#!/usr/bin/env bash
# ==============================================================================
# GotMind — Full End-to-End Verification & Production Readiness Suite
# ==============================================================================
# Covers:
#   0. Tooling & Auto-ADB Resolution (reads local.properties sdk.dir)
#   1. Git Scope, Tree Hygiene, Debug Leftovers & Secret Leak Guard
#   2. Full Gradle Build, Unit Tests (All GotMind Modules), Lint & R8 Bundle
#   3. Test Quality & JUnit Tally (auto-clears stale XMLs; engine/VM/repo checks)
#   4. Deep Merged Release Manifest XML Audit (minSdk 34, targetSdk 36+,
#      Permissions, AD_ID/POST_NOTIFICATIONS/FGS/Health removal, Firebase, Backup)
#   5. GotMind Production-Readiness Code, 16 KB Config & Hygiene Audit
#      (useLegacyPackaging, DataStore valueOf hardening across data repos/stores,
#       Room exportSchema / 1.json / migration safety, asset & font dedup checks,
#       About version, AI asset pack, SoundMind string key, theme tokens,
#       Crashlytics logging, MindWaveEvent.NextLevel)
#   6. Privacy Policy, Store Copy, Release Docs & Live URL Parity Check
#   7. Lint Baseline & Release Lint XML Audit
#   8. Release AAB Binary Inspection, 16 KB ELF Alignment, Baseline Profile &
#      R8 Symbol Survival Check (+ optional Android Studio signed-AAB verify)
#   9. On-Device Instrumented Tests + 16 KB Page Size & Cold-Launch Smoke Test
#  10. Play Console Manifest Reference Snapshot & Scoreboard
#
# Compatible with macOS (Bash 3.2+ / Zsh / Python 3.8+) and Linux.
# ==============================================================================
set -u

GOTMIND_DIR="applications/gotmind"
MOBILE_DIR="${GOTMIND_DIR}/apps/mobile"
MOBILE_GRADLE=":applications:gotmind:apps:mobile"
APP_ID="com.zoewave.probase.gotmind"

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
Usage: ./scripts/test_gotmind_e2e.sh [OPTIONS]

Options:
  (default)            Full Gradle build, unit tests across all GotMind modules,
                       lintRelease, bundleRelease (R8), AAB + 16 KB ELF alignment
                       inspection, merged manifest audit, GotMind code/hygiene
                       checks, and live Privacy Policy parity check.
  --fast               Skip Gradle build/test execution; audit existing outputs only.
  --device             Auto-resolve adb (including local.properties), check device
                       PAGE_SIZE, run connectedDebugAndroidTest, and execute a live
                       cold-launch crash check on the connected device.
  --offline            Skip live curl HTTP check against the hosted Privacy Policy.
  --signed-aab <path>  Verify an Android Studio manually-signed release AAB using
                       jarsigner -verify (matches GotMind manual signing workflow).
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

printf "${BOLD}GotMind — Full End-to-End Verification & Production Readiness Suite${NC}\n"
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
OUT_OF_SCOPE=$(echo "$DIRTY_FILES" | grep -E '^(applications/(ashbike|kocolor|seaweed|photodo|goswift)|features/xr/)' || true)
if [[ -n "$OUT_OF_SCOPE" ]]; then
  warn "Uncommitted edits detected outside GotMind scope (review before committing):"
  echo "$OUT_OF_SCOPE" | sed 's/^/         | /'
else
  pass "No uncommitted edits in sibling apps or XR/Glass modules"
fi

if git ls-files --error-unmatch gotmind_audit_report.txt >/dev/null 2>&1; then
  fail "gotmind_audit_report.txt is tracked in git — untrack with: git rm --cached gotmind_audit_report.txt"
else
  pass "gotmind_audit_report.txt is not tracked in git"
fi

# Check for accidentally tracked build/ outputs or keystores under GotMind
TRACKED_BUILD=$(git ls-files "${GOTMIND_DIR}/*/build/*" "${GOTMIND_DIR}/*/*/build/*" "${GOTMIND_DIR}/**/*.aab" "${GOTMIND_DIR}/**/*.apk" 2>/dev/null || true)
if [[ -n "$TRACKED_BUILD" ]]; then
  fail "Build output(s) tracked in git under $GOTMIND_DIR:"
  echo "$TRACKED_BUILD" | head -n 10 | sed 's/^/         | /'
else
  pass "Zero build/ artifacts tracked in git under $GOTMIND_DIR"
fi

TRACKED_KEYSTORE=$(git ls-files "${GOTMIND_DIR}/*.jks" "${GOTMIND_DIR}/**/*.jks" "${GOTMIND_DIR}/**/*.keystore" 2>/dev/null || true)
if [[ -n "$TRACKED_KEYSTORE" ]]; then
  fail "Keystore file tracked in git (MUST be removed and rotated!):"
  echo "$TRACKED_KEYSTORE" | sed 's/^/         | /'
else
  pass "Zero .jks/.keystore files tracked in git under $GOTMIND_DIR"
fi

# Check for accidentally tracked raw Google API keys (excluding google-services.json)
LEAKED_KEY_FILES=$(git ls-files "${GOTMIND_DIR}/" "scripts/" 2>/dev/null | grep -v "google-services\.json$" | while IFS= read -r f; do
  [[ -f "$f" ]] || continue
  if grep -qE 'AIzaSy[0-9A-Za-z_-]{20,}' "$f" 2>/dev/null; then
    echo "$f"
  fi
done || true)
if [[ -n "$LEAKED_KEY_FILES" ]]; then
  fail "Tracked file(s) appear to contain a raw Google API key (keys redacted):"
  echo "$LEAKED_KEY_FILES" | sed 's/^/         | /'
else
  pass "No raw Google API keys found in tracked GotMind source, docs, or scripts"
fi

# Check debug leftovers (Log.d, println, TODO, FIXME) in production Kotlin sources
DEBUG_LEFTOVERS=$(src_search '\b(Log\.d|println)\s*\(|//\s*(TODO|FIXME)\b' "$GOTMIND_DIR" \
  | grep -E '\.kt:' | grep -v '/src/test/' | grep -v '/src/androidTest/' || true)
if [[ -n "$DEBUG_LEFTOVERS" ]]; then
  warn "Debug leftovers (Log.d / println / TODO / FIXME) found in GotMind main sources:"
  echo "$DEBUG_LEFTOVERS" | head -n 10 | sed 's/^/         | /'
else
  pass "Zero Log.d / println / TODO / FIXME leftovers in GotMind production sources"
fi

# Check for stray com.example package/import leftovers from standalone reference repos
COM_EXAMPLE_LEFTOVERS=$(src_search '^\s*(package|import)\s+com\.example(\.|\b)' "$GOTMIND_DIR" \
  | grep -E '\.kt:' || true)
if [[ -n "$COM_EXAMPLE_LEFTOVERS" ]]; then
  fail "Leftover com.example package/import references found under $GOTMIND_DIR:"
  echo "$COM_EXAMPLE_LEFTOVERS" | head -n 10 | sed 's/^/         | /'
else
  pass "Zero com.example package/import leftovers in GotMind sources"
fi

# Check placeholder Example*Test* files
GOTMIND_EXAMPLES=$(git ls-files "${GOTMIND_DIR}/*Example*Test*" "${GOTMIND_DIR}/**/*Example*Test*" 2>/dev/null || true)
if [[ -n "$GOTMIND_EXAMPLES" ]]; then
  warn "Placeholder Example*Test* files still tracked in GotMind:"
  echo "$GOTMIND_EXAMPLES" | sed 's/^/         | /'
else
  pass "Zero Example*Test* placeholder files in GotMind"
fi

# Firebase config hygiene
if [[ -f "$MOBILE_DIR/google-services.json" ]]; then
  pass "google-services.json present under $MOBILE_DIR"
  GS_META=$(python3 - "$MOBILE_DIR/google-services.json" "$APP_ID" <<'PY'
import sys, json
d = json.load(open(sys.argv[1], "r", encoding="utf-8"))
target = sys.argv[2]
pid = d.get("project_info", {}).get("project_id", "")
pkgs = [c.get("client_info", {}).get("android_client_info", {}).get("package_name", "") for c in d.get("client", [])]
has_target = target in pkgs
print("{}|{}|{}|{}".format(pid, len(pkgs), has_target, ",".join(pkgs)))
PY
)
  IFS='|' read -r GS_PID GS_CNT GS_HAS GS_PKGS <<< "$GS_META"
  info "google-services.json: project_id=$GS_PID, client_count=$GS_CNT"
  if [[ "$GS_HAS" == "True" ]]; then
    pass "google-services.json includes client entry for $APP_ID"
  else
    fail "google-services.json does NOT include $APP_ID (found: $GS_PKGS)"
  fi
else
  fail "Missing $MOBILE_DIR/google-services.json"
fi

# ==============================================================================
# 2. FULL GRADLE BUILD, UNIT TESTS, LINT & R8 BUNDLE
# ==============================================================================
section "2. GRADLE BUILD, UNIT TESTS, LINT & R8 BUNDLE"

MODULE_DIRS=(
  "${GOTMIND_DIR}/features/games"
  "${GOTMIND_DIR}/features/memblox"
  "${GOTMIND_DIR}/features/mindwave"
  "${GOTMIND_DIR}/features/calm"
  "${GOTMIND_DIR}/features/tea"
  "${GOTMIND_DIR}/features/learn"
  "${GOTMIND_DIR}/features/leaderboard"
  "${GOTMIND_DIR}/features/settings"
  "${GOTMIND_DIR}/model"
  "${GOTMIND_DIR}/data"
  "${GOTMIND_DIR}/database"
  "${GOTMIND_DIR}/analytics"
)

CORE_TASKS=(
  "${MOBILE_GRADLE}:processReleaseMainManifest"
  "${MOBILE_GRADLE}:testDebugUnitTest"
  "${MOBILE_GRADLE}:assembleDebugAndroidTest"
  "${MOBILE_GRADLE}:lintRelease"
  "${MOBILE_GRADLE}:bundleRelease"
)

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

  info "Clearing stale JUnit XML reports in GotMind scope before executing tests..."
  rm -rf "$MOBILE_DIR/build/test-results" 2>/dev/null || true
  for mod_dir in "${MODULE_DIRS[@]}"; do
    rm -rf "$mod_dir/build/test-results" 2>/dev/null || true
  done

  ALL_TASKS=("${CORE_TASKS[@]}")
  if [[ "${#MODULE_TEST_TASKS[@]}" -gt 0 ]]; then
    ALL_TASKS+=("${MODULE_TEST_TASKS[@]}")
  fi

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
# 3. JUNIT SCOREBOARD & TEST QUALITY AUDIT
# ==============================================================================
section "3. JUNIT SCOREBOARD & TEST QUALITY AUDIT"

JUNIT_REPORT=$(python3 - "$GOTMIND_DIR" <<'PY'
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
  fail "BLOCKER: 0 automated unit tests executed across GotMind (add engine, ViewModel, DataStore & DB tests)"
elif [[ "${SKIP_T:-0}" -gt 0 ]]; then
  warn "$SKIP_T unit test(s) were skipped/ignored (tests=$TOTAL_T, failures=$FAIL_T, errors=$ERR_T)"
else
  fail "Unit test issue: suites=${SUITES:-0}, tests=${TOTAL_T:-0}, failures=${FAIL_T:-0}, errors=${ERR_T:-0}"
  echo "$JUNIT_REPORT" | grep "^FAILFILE|" | sed 's/^FAILFILE|/         | /'
fi

# Verify mandatory GotMind test suites executed (format: "<regex_patterns>|<Human Label>")
info "--- Mandatory GotMind Unit Test Suites ---"
for test_spec in \
  "MemBloxEngine|BaseMemBloxEngine|MemBlox Engine Unit Tests" \
  "MindWaveEngine|BaseMindWaveEngine|MindWave / SoundMind Engine Unit Tests" \
  "MemBloxViewModel|MemBloxVm|MemBlox ViewModel Unit Tests" \
  "MindWaveViewModel|MindWaveVm|MindWave ViewModel Unit Tests" \
  "CalmSharedViewModel|ZenViewModel|Meditation / Calm ViewModel Unit Tests" \
  "ZenCatalog|CalmCatalog|Meditation Catalog Unit Tests" \
  "CalmRepository|ZenRepository|ZenPreferencesRepository|Meditation Repository / Preferences Unit Tests" \
  "AppSettingsRepository|SettingsRepository|DataStore Settings Repository Unit Tests" \
  "TeaViewModel|ZenTeaViewModel|Zen Tea ViewModel Unit Tests" \
  "TeaAudioEngine|ZenTeaAudioEngine|Zen Tea Audio Engine Unit Tests" \
  "TeaPreferencesRepository|ZenSessionHistoryRepository|Zen Tea Preferences / Session Logging Unit Tests" \
  "LearnViewModel|LearnVm|Learn ViewModel Unit Tests" \
  "LearnBundleVerifier|Learn Bundle Crypto Verifier Unit Tests" \
  "LearnSyncRepository|Learn CDN Sync Repository Unit Tests" \
  "LearnAmbientAudio|LearnAmbientAudioController|AmbientSoundPlayer|Learn Ambient Audio Unit Tests" \
  "LearnPreferencesRepository|UserPreferencesStore|Learn Preferences Repository Unit Tests" \
  "GotMindDatabase|ScoreRepository|Leaderboard|Database / Score Repository Unit Tests"; do
  label="${test_spec##*|}"
  pat="${test_spec%|*}"
  suite_hit=$(echo "$JUNIT_REPORT" | grep -Ei "^SUITE\|.*($pat).*Test.*\|" | head -n 1 || true)
  if [[ -n "$suite_hit" ]]; then
    IFS='|' read -r _ sname st sf se ss <<< "$suite_hit"
    if [[ "$st" -gt 0 && "$sf" -eq 0 && "$se" -eq 0 && "$ss" -eq 0 ]]; then
      pass "Executed Test Suite: $label ($sname: $st test(s) passed)"
    else
      fail "Test Suite issue: $label ($sname: tests=$st, fail=$sf, err=$se, skip=$ss)"
    fi
  else
    file_hit=$(find "$GOTMIND_DIR" -path "*/src/test/*" -type f -name "*Test*.kt" 2>/dev/null | grep -Ei "($pat)" | head -n 1 || true)
    if [[ -n "$file_hit" ]]; then
      fail "Test file exists ($file_hit) but did NOT execute in JUnit results!"
    else
      fail "MISSING TEST SUITE: $label (expected *(${pat})*Test*.kt)"
    fi
  fi
done

# Dedicated ZenAudioEngine unit test check (separate from ZenCatalog so neither masks the other)
AUDIO_SUITE_HIT=$(echo "$JUNIT_REPORT" | grep -Ei "^SUITE\|.*(ZenAudioEngine|CalmAudioEngine).*Test.*\|" | head -n 1 || true)
if [[ -n "$AUDIO_SUITE_HIT" ]]; then
  IFS='|' read -r _ sname st sf se ss <<< "$AUDIO_SUITE_HIT"
  if [[ "$st" -gt 0 && "$sf" -eq 0 && "$se" -eq 0 && "$ss" -eq 0 ]]; then
    pass "Executed Test Suite: Meditation Audio Engine Unit Tests ($sname: $st test(s) passed)"
  else
    fail "Test Suite issue: Meditation Audio Engine ($sname: tests=$st, fail=$sf, err=$se, skip=$ss)"
  fi
else
  warn "No dedicated ZenAudioEngineTest executed (consider adding unit tests for audio state & release lifecycle)"
fi

ANDROID_TEST_COUNT=$(find "$GOTMIND_DIR" -path "*/src/androidTest/*" -type f -name "*.kt" 2>/dev/null | wc -l | tr -d ' ')
if [[ "${ANDROID_TEST_COUNT:-0}" -gt 0 ]]; then
  pass "Instrumentation test source(s) present: $ANDROID_TEST_COUNT Kotlin file(s) under src/androidTest"
else
  warn "0 instrumentation test files found under $GOTMIND_DIR/*/src/androidTest (add Compose/Nav3 smoke tests)"
fi

IGNORED_TESTS=$(src_search "@Ignore" "$GOTMIND_DIR" | grep -E '/src/(test|androidTest)/' || true)
if [[ -n "$IGNORED_TESTS" ]]; then
  warn "@Ignore annotation(s) found in GotMind test sources:"
  echo "$IGNORED_TESTS" | sed 's/^/         | /'
else
  pass "Zero @Ignore annotations in GotMind test sources"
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
    for k in ("allowBackup", "fullBackupContent", "dataExtractionRules", "usesCleartextTraffic", "debuggable"):
        data["app_attrs"][k] = app.attrib.get(NS + k, "")
    for m in app.findall("meta-data"):
        name = m.attrib.get(NS + "name", "")
        val = m.attrib.get(NS + "value", m.attrib.get(NS + "resource", ""))
        data["meta_data"][name] = val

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
[[ -n "$M_MIN" && "$M_MIN" -eq 34 ]] && pass "minSdk=$M_MIN matches product decision (latest phones only)" || warn "minSdk='$M_MIN' (expected 34 per product decision)"
[[ -n "$M_TGT" && "$M_TGT" -ge 36 ]] && pass "targetSdk=$M_TGT satisfies Google Play API 36+ requirement" || fail "targetSdk='$M_TGT' is below 36 (Android 16)"
[[ "$M_DBG" != "true" ]] && pass "Release manifest is not debuggable" || fail "Release manifest has android:debuggable=true!"
[[ "$M_CLEAR" != "true" ]] && pass "Cleartext HTTP traffic is not enabled in release manifest" || warn "usesCleartextTraffic=true found in release manifest"

# Check Firebase telemetry metadata
CRASH_FLAG=$(py_get 'print(d["meta_data"].get("firebase_crashlytics_collection_enabled", ""))')
ANAL_FLAG=$(py_get 'print(d["meta_data"].get("firebase_analytics_collection_enabled", ""))')
DEACT_FLAG=$(py_get 'print(d["meta_data"].get("firebase_analytics_collection_deactivated", ""))')
if [[ "$CRASH_FLAG" == "false" || "$ANAL_FLAG" == "false" || "$DEACT_FLAG" == "true" ]]; then
  warn "Crashlytics or Analytics disabled in merged manifest (crash='$CRASH_FLAG', anal='$ANAL_FLAG', deact='$DEACT_FLAG')"
else
  pass "Crashlytics & Analytics enabled by default in merged manifest"
fi

# Check unused POST_NOTIFICATIONS & stripped/banned permissions
HAS_POST_NOTIF=$(py_get 'print(any(p["name"]=="android.permission.POST_NOTIFICATIONS" for p in d["permissions"]))')
if [[ "$HAS_POST_NOTIF" == "True" ]]; then
  fail "Unused android.permission.POST_NOTIFICATIONS is still present in merged release manifest"
else
  pass "Unused android.permission.POST_NOTIFICATIONS removed from merged release manifest"
fi

BANNED_PERMS=$(py_get '
banned = {
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.CAMERA",
    "android.permission.RECORD_AUDIO",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.ACCESS_BACKGROUND_LOCATION",
    "android.permission.READ_EXTERNAL_STORAGE",
    "android.permission.WRITE_EXTERNAL_STORAGE",
    "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
    "android.permission.health.READ_MINDFULNESS",
    "android.permission.health.WRITE_MINDFULNESS",
    "com.google.android.apps.aicore.service.BIND_SERVICE"
}
print("\n".join(sorted(p["name"] for p in d["permissions"] if p["name"] in banned)))
')
if [[ -n "$BANNED_PERMS" ]]; then
  fail "Unneeded/stripped permissions leaked into merged manifest:"
  echo "$BANNED_PERMS" | sed 's/^/         | /'
else
  pass "AD_ID, AdServices, Camera, Mic, Location, Storage, MediaFGS, HealthConnect & AICore permissions all absent"
fi

# Backup rules audit
ALLOW_BACKUP=$(py_get 'print(d["app_attrs"].get("allowBackup", ""))')
BACKUP_RULE=$(py_get 'print(d["app_attrs"].get("fullBackupContent", ""))')
EXTRACT_RULE=$(py_get 'print(d["app_attrs"].get("dataExtractionRules", ""))')
if [[ "$ALLOW_BACKUP" == "true" && -z "$BACKUP_RULE" && -z "$EXTRACT_RULE" ]]; then
  warn "allowBackup=true with no fullBackupContent/dataExtractionRules XML (consider adding explicit rules)"
elif [[ -n "$BACKUP_RULE" || -n "$EXTRACT_RULE" || "$ALLOW_BACKUP" == "false" ]]; then
  pass "Backup configuration explicitly declared (allowBackup='$ALLOW_BACKUP', fullBackupContent='$BACKUP_RULE', dataExtractionRules='$EXTRACT_RULE')"
else
  info "Backup attrs: allowBackup='$ALLOW_BACKUP', fullBackupContent='$BACKUP_RULE', dataExtractionRules='$EXTRACT_RULE'"
fi

# ==============================================================================
# 5. GOTMIND PRODUCTION-READINESS CODE, 16 KB CONFIG & HYGIENE AUDIT
# ==============================================================================
section "5. GOTMIND CODE, 16 KB PACKAGING & HYGIENE AUDIT"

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
    pass "16 KB packaging: $APP_CONV_PLUGIN cleanly sets useLegacyPackaging = false (single assignment)"
  else
    pass "16 KB packaging: $APP_CONV_PLUGIN relies on AGP default (useLegacyPackaging = false)"
  fi
else
  warn "Could not locate AndroidApplicationConventionPlugin.kt under build-logic/"
fi

# 5B: High-Priority Fixes Verification
info "--- 5B. High-Priority Production Fixes ---"

# 1. Hardcoded About version in Settings
HARDCODED_VER=$(src_search "GotMind v1\.0\.0|>v?1\.0\.0<" "${GOTMIND_DIR}/features/settings" || true)
if [[ -n "$HARDCODED_VER" ]]; then
  fail "Hardcoded 'GotMind v1.0.0' still present in features/settings (must read versionName dynamically):"
  echo "$HARDCODED_VER" | sed 's/^/         | /'
else
  pass "No hardcoded 'GotMind v1.0.0' in features/settings"
fi

# 2. DataStore bare valueOf() hardening across ALL repositories & stores under gotmind/data
BARE_VALOF=$(python3 - "${GOTMIND_DIR}/data" <<'PY'
import sys, os, re
base = sys.argv[1]
hits = []
if os.path.isdir(base):
    for root, dirs, files in os.walk(base):
        dirs[:] = [d for d in dirs if d not in ("build", ".gradle", "test", "androidTest")]
        for fn in sorted(files):
            if fn.endswith(("Repository.kt", "Store.kt")):
                path = os.path.join(root, fn)
                lines = open(path, "r", encoding="utf-8").read().splitlines()
                for idx, line in enumerate(lines, 1):
                    s = line.strip()
                    if s.startswith("//") or s.startswith("*"):
                        continue
                    if ".valueOf(" in line:
                        ctx = "\n".join(lines[max(0, idx-3):min(len(lines), idx+2)])
                        if not re.search(r'runCatching|try\s*\{', ctx):
                            hits.append("{}:{}: {}".format(path, idx, s))
print("\n".join(hits))
PY
)
if [[ -n "$BARE_VALOF" ]]; then
  fail "Unhardened bare valueOf(...) call(s) in ${GOTMIND_DIR}/data repositories/stores (wrap in runCatching { ... }.getOrDefault(...)):"
  echo "$BARE_VALOF" | sed 's/^/         | /'
else
  pass "All data repositories & stores guard enum .valueOf(...) parsing against corrupt DataStore values"
fi

# 2b. Release OkHttp logging hygiene in gotmind/data (must gate release builds to Level.NONE, never unconditional Level.BODY)
UNSAFE_HTTP_LOG=$(src_search "HttpLoggingInterceptor\.Level\.BODY" "${GOTMIND_DIR}/data/src/main" || true)
RELEASE_LOG_NONE=$(src_search "HttpLoggingInterceptor\.Level\.NONE" "${GOTMIND_DIR}/data/src/main" || true)
if [[ -n "$UNSAFE_HTTP_LOG" ]]; then
  fail "HttpLoggingInterceptor.Level.BODY found in ${GOTMIND_DIR}/data/src/main (must use Level.NONE in release):"
  echo "$UNSAFE_HTTP_LOG" | sed 's/^/         | /'
elif [[ -z "$RELEASE_LOG_NONE" ]]; then
  fail "OkHttp HttpLoggingInterceptor in ${GOTMIND_DIR}/data/src/main is missing release Level.NONE gate"
else
  pass "OkHttp logging in ${GOTMIND_DIR}/data is gated to HttpLoggingInterceptor.Level.NONE in release"
fi

# 3. Room fallbackToDestructiveMigration, exportSchema & exported schema JSON check
DESTRUCTIVE_MIG=$(src_search "fallbackToDestructiveMigration" "${GOTMIND_DIR}/database" || true)
if [[ -n "$DESTRUCTIVE_MIG" ]]; then
  warn "fallbackToDestructiveMigration() still present in ${GOTMIND_DIR}/database (will wipe Hall of Fame scores on schema bump):"
  echo "$DESTRUCTIVE_MIG" | sed 's/^/         | /'
else
  pass "Zero fallbackToDestructiveMigration() calls in ${GOTMIND_DIR}/database"
fi

DB_FILE=$(find "${GOTMIND_DIR}/database" -type f -name "*GotMindDatabase*.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$DB_FILE" && -f "$DB_FILE" ]]; then
  if grep -q "exportSchema\s*=\s*false" "$DB_FILE" 2>/dev/null; then
    warn "GotMindDatabase sets exportSchema = false (enable exportSchema = true for migration safety)"
  else
    pass "GotMindDatabase does not disable Room schema export"
  fi
fi

SCHEMA_JSON=$(find "${GOTMIND_DIR}/database" -path "*/schemas/*" -name "*.json" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
if [[ -n "$SCHEMA_JSON" ]]; then
  pass "Exported Room schema JSON present: $SCHEMA_JSON"
else
  warn "No exported Room schema JSON found under ${GOTMIND_DIR}/database/schemas/"
fi

# 4. Asset optimization, font deduplication & standalone stub hygiene (Calm / Tea / Learn)
RAW_TIMESTAMP_JPGS=$(find "$GOTMIND_DIR" -path "*/src/main/res/*" -type f \
  \( -name "*_[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]*.jpg" \
     -o -name "*_[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]*.jpeg" \) \
  -not -path "*/build/*" 2>/dev/null || true)
if [[ -n "$RAW_TIMESTAMP_JPGS" ]]; then
  fail "Unoptimized timestamped JPEG asset(s) found under $GOTMIND_DIR (convert to WebP & strip timestamp):"
  echo "$RAW_TIMESTAMP_JPGS" | sed 's/^/         | /'
else
  pass "Zero unoptimized timestamped JPEG assets in GotMind resources"
fi

DUP_FONTS=$(python3 - "$GOTMIND_DIR" <<'PY'
import sys, os
from collections import defaultdict
base = sys.argv[1]
fonts = defaultdict(list)
for root, dirs, files in os.walk(base):
    dirs[:] = [d for d in dirs if d not in ("build", ".gradle", ".git")]
    for fn in files:
        if fn.lower().endswith((".ttf", ".otf")):
            fonts[fn.lower()].append(os.path.join(root, fn))
for name, paths in sorted(fonts.items()):
    if len(paths) > 1:
        print("{} -> {}".format(name, ", ".join(sorted(paths))))
PY
)
if [[ -n "$DUP_FONTS" ]]; then
  fail "Duplicate bundled font file(s) found across GotMind modules:"
  echo "$DUP_FONTS" | sed 's/^/         | /'
else
  pass "Zero duplicate bundled .ttf/.otf font files across GotMind modules"
fi

LEARN_STUBS=$(find "${GOTMIND_DIR}/features/learn" -type f \( -name "GamesScreen.kt" -o -name "ZenScreen.kt" \) -not -path "*/build/*" 2>/dev/null || true)
if [[ -n "$LEARN_STUBS" ]]; then
  fail "Standalone demo stub screen(s) leaked into features/learn:"
  echo "$LEARN_STUBS" | sed 's/^/         | /'
else
  pass "Zero duplicate GamesScreen/ZenScreen demo stubs in features/learn"
fi

# 5. Unused AI asset pack check
if src_search "features:ai:model_pack|model_pack" "$MOBILE_DIR/build.gradle.kts" | grep -q .; then
  fail "Unused AI asset pack (:features:ai:model_pack) still referenced in $MOBILE_DIR/build.gradle.kts"
else
  pass "Unused :features:ai:model_pack removed from $MOBILE_DIR/build.gradle.kts"
fi

# 6. SoundMind string resource key rename
PLACEHOLDER_KEY=$(src_search "games_placeholder_1" "$GOTMIND_DIR" | grep -v 'Docs/' | grep -v '\.md' || true)
if [[ -n "$PLACEHOLDER_KEY" ]]; then
  warn "SoundMind still uses legacy string key 'games_placeholder_1' (rename to 'games_soundmind'):"
  echo "$PLACEHOLDER_KEY" | head -n 5 | sed 's/^/         | /'
else
  pass "Legacy 'games_placeholder_1' string key cleaned up"
fi

# 7. Manual signing decision check (ensure no hardcoded keystore passwords in Gradle)
if src_search "storePassword|keyPassword" "$MOBILE_DIR/build.gradle.kts" | grep -q .; then
  warn "signingConfig password reference found in $MOBILE_DIR/build.gradle.kts (product decision is manual Android Studio signing)"
else
  pass "No hardcoded signing credentials in $MOBILE_DIR/build.gradle.kts (manual Android Studio signing)"
fi

# 5C: Medium / Low Priority Hardening Checks
info "--- 5C. Medium / Low Priority Hardening Checks ---"

# Hardcoded dark surfaces ignoring Light theme
HARDCODED_DARK=$(src_search "Color\(0xFF0F0F0F\)|Color\(0xFF1E1E1E\)" "$GOTMIND_DIR" | grep -v '/src/test/' | grep -v 'Docs/' | grep -v '\.md' || true)
if [[ -n "$HARDCODED_DARK" ]]; then
  warn "Hardcoded dark surface Color(0xFF0F0F0F / 0xFF1E1E1E) still present (Light theme may be ignored):"
  echo "$HARDCODED_DARK" | head -n 6 | sed 's/^/         | /'
else
  pass "No hardcoded 0xFF0F0F0F / 0xFF1E1E1E dark surfaces found (uses MaterialTheme.colorScheme)"
fi

# FirebaseAnalyticsHelper non-fatal exception reporting in getFirebaseId()
FB_HELPER=$(find "${GOTMIND_DIR}/analytics" -type f -name "*FirebaseAnalyticsHelper*.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$FB_HELPER" && -f "$FB_HELPER" ]]; then
  if grep -q "recordException" "$FB_HELPER" 2>/dev/null; then
    pass "FirebaseAnalyticsHelper logs non-fatal exceptions to Crashlytics"
  else
    warn "FirebaseAnalyticsHelper does not call recordException() on Firebase ID failures"
  fi
fi

# MindWaveEvent.NextLevel silent no-op check
MW_VM=$(find "${GOTMIND_DIR}/features/mindwave" -type f -name "*MindWaveViewModel*.kt" 2>/dev/null | head -n 1 || true)
if [[ -n "$MW_VM" && -f "$MW_VM" ]]; then
  if grep -Eq 'MindWaveEvent\.NextLevel\s*->\s*(\{\s*\}|Unit)' "$MW_VM" 2>/dev/null; then
    warn "MindWaveEvent.NextLevel is still a silent no-op in $MW_VM"
  else
    pass "No silent MindWaveEvent.NextLevel no-op in MindWaveViewModel"
  fi
fi

# ==============================================================================
# 6. PRIVACY POLICY, STORE COPY, RELEASE DOCS & LIVE URL PARITY
# ==============================================================================
section "6. PRIVACY POLICY, STORE COPY & LIVE URL PARITY"

DOCS_DIR="${GOTMIND_DIR}/Docs"
[[ ! -d "$DOCS_DIR" && -d "${GOTMIND_DIR}/docs" ]] && DOCS_DIR="${GOTMIND_DIR}/docs"

PRIVACY_DOC=$(find "$GOTMIND_DIR" -iname "Privacy_Policy.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
DELETION_DOC=$(find "$GOTMIND_DIR" -iname "Data_Deletion_Instructions.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
PLAYSTORE_DOC=$(find "$GOTMIND_DIR" -iname "PlayStore.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)
RELEASE_DOC=$(find "$GOTMIND_DIR" -iname "Release.md" -not -path "*/build/*" 2>/dev/null | head -n 1 || true)

if [[ -n "$PRIVACY_DOC" && -f "$PRIVACY_DOC" ]]; then
  pass "Privacy policy doc found: $PRIVACY_DOC"
  if src_search_i "Crashlytics" "$PRIVACY_DOC" | grep -q . && src_search_i "Analytics" "$PRIVACY_DOC" | grep -q .; then
    pass "Privacy policy discloses Firebase Crashlytics and Analytics"
  else
    warn "Verify $PRIVACY_DOC discloses both Firebase Crashlytics and Firebase Analytics"
  fi
  if src_search_i "Meditation|Mental Wellness|Mindfulness|Zen" "$PRIVACY_DOC" | grep -q .; then
    pass "Privacy policy covers Mental Wellness / Meditation features"
  else
    fail "Privacy policy ($PRIVACY_DOC) does not mention Meditation / Mental Wellness"
  fi
  if src_search_i "Learn|Learning|Discovery" "$PRIVACY_DOC" | grep -q .; then
    pass "Privacy policy covers Learn / Discovery features"
  else
    fail "Privacy policy ($PRIVACY_DOC) does not mention Learn / Learning features"
  fi
else
  fail "Privacy_Policy.md not found under $GOTMIND_DIR"
fi

[[ -n "$DELETION_DOC" && -f "$DELETION_DOC" ]] && pass "Data deletion instructions found: $DELETION_DOC" || warn "Data_Deletion_Instructions.md not found"
[[ -n "$RELEASE_DOC" && -f "$RELEASE_DOC" ]] && pass "Release documentation found: $RELEASE_DOC" || warn "Release.md not found"

# Verify PlayStore.md covers all shipped pillars: Games (MemBlox, SoundMind), Learn, and Zen (Meditation + Tea)
if [[ -n "$PLAYSTORE_DOC" && -f "$PLAYSTORE_DOC" ]]; then
  HAS_MEMBLOX=$(src_search_i "MemBlox" "$PLAYSTORE_DOC" || true)
  HAS_SOUNDMIND=$(src_search_i "SoundMind|MindWave" "$PLAYSTORE_DOC" || true)
  HAS_MEDITATION=$(src_search_i "Meditation|Mental Wellness|Zen" "$PLAYSTORE_DOC" || true)
  HAS_TEA=$(src_search_i "Zen Tea|Tea Ritual|Tea Ceremony|\bTea\b" "$PLAYSTORE_DOC" || true)
  HAS_LEARN=$(src_search_i "\bLearn\b|Learning Path|Daily Discovery" "$PLAYSTORE_DOC" || true)
  if [[ -n "$HAS_MEMBLOX" && -n "$HAS_SOUNDMIND" && -n "$HAS_MEDITATION" && -n "$HAS_TEA" && -n "$HAS_LEARN" ]]; then
    pass "PlayStore.md describes Games (MemBlox, SoundMind), Learn, and Zen (Meditation & Tea)"
  else
    fail "PlayStore.md out of sync with shipped app (MemBlox=$([[ -n "$HAS_MEMBLOX" ]] && echo yes || echo no), SoundMind=$([[ -n "$HAS_SOUNDMIND" ]] && echo yes || echo no), Meditation=$([[ -n "$HAS_MEDITATION" ]] && echo yes || echo no), Tea=$([[ -n "$HAS_TEA" ]] && echo yes || echo no), Learn=$([[ -n "$HAS_LEARN" ]] && echo yes || echo no))"
  fi
else
  warn "PlayStore.md not found under $GOTMIND_DIR"
fi

# Verify in-app Privacy Policy URL in Settings/Mobile + real HTTP 200 & GitHub parity
PRIV_URL=$(src_search "https://[^\"'[:space:])<>]+" "${GOTMIND_DIR}/features/settings" "$MOBILE_DIR/src/main" \
  | grep -i "privacy" | grep -oE 'https://[^"'\''[:space:])<>]+' | head -n 1 || true)
if [[ -n "$PRIV_URL" ]]; then
  pass "In-app Privacy Policy URL wired: $PRIV_URL"
  if [[ "$SKIP_LIVE_NET" -eq 0 ]] && command -v curl >/dev/null 2>&1; then
    CHECK_URL="$PRIV_URL"
    if [[ "$PRIV_URL" == https://github.com/*/blob/* ]]; then
      CHECK_URL=$(echo "$PRIV_URL" | sed 's#https://github.com/#https://raw.githubusercontent.com/#; s#/blob/#/#')
    fi
    TMP_LIVE=$(mktemp)
    HTTP_CODE=$(curl -A "Mozilla/5.0" -sL --retry 3 --retry-delay 2 -o "$TMP_LIVE" -w "%{http_code}" --max-time 15 "$CHECK_URL" 2>/dev/null || echo "000")
    if [[ "$HTTP_CODE" == "200" ]]; then
      pass "Live Privacy Policy URL returned HTTP 200 ($CHECK_URL)"
      if [[ "$PRIV_URL" == https://github.com/*/blob/* && -n "$PRIVACY_DOC" && -f "$PRIVACY_DOC" ]]; then
        if cmp -s "$PRIVACY_DOC" "$TMP_LIVE"; then
          pass "Live hosted policy on GitHub matches local $PRIVACY_DOC byte-for-byte!"
        else
          warn "LIVE POLICY DRIFT: Hosted URL ($CHECK_URL) differs from local $PRIVACY_DOC — push updated policy before Play submission!"
        fi
      fi
    else
      fail "Live Privacy Policy URL returned HTTP $HTTP_CODE ($CHECK_URL — must return HTTP 200 before submission)"
    fi
    rm -f "$TMP_LIVE"
  else
    info "Skipped live HTTP check (--offline or curl unavailable)"
  fi
else
  fail "No in-app HTTPS Privacy Policy URL found in features/settings or $MOBILE_DIR/src/main"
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
    pass "No extraneous feature/AI asset-pack modules packaged in AAB"
  fi

  UNALIGNED_LIBS=$(echo "$AAB_REPORT" | grep "^UNALIGNED|" | sed 's/^UNALIGNED|//' || true)
  if [[ -n "$UNALIGNED_LIBS" ]]; then
    fail "BLOCKER: Native 64-bit .so library(ies) NOT 16 KB ELF-aligned (p_align < 16384):"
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

# ProGuard rules & R8 mapping verification
PROGUARD_FILE="$MOBILE_DIR/proguard-rules.pro"
if [[ -f "$PROGUARD_FILE" ]]; then
  pass "proguard-rules.pro present"
else
  fail "Missing $PROGUARD_FILE"
fi

if [[ -f "$MAPPING_FILE" ]]; then
  pass "R8 mapping.txt generated ($(wc -l < "$MAPPING_FILE" | tr -d ' ') lines)"

  NAV_HITS=$(grep -E "GotMindRoute|gotmind.*Route|gotmind.*NavKey" "$SEEDS_FILE" "$MAPPING_FILE" 2>/dev/null | head -n 8 || true)
  if [[ -n "$NAV_HITS" ]]; then
    pass "GotMind Nav3 route symbols verified in R8 outputs"
  else
    warn "Could not find 'GotMindRoute' in R8 seeds.txt/mapping.txt — verify Navigation 3 keep rules"
  fi

  CORE_R8_HITS=$(grep -E "BaseMemBloxEngine|BaseMindWaveEngine|AppSettingsRepository|GotMindDatabase|FirebaseAnalyticsHelper" "$MAPPING_FILE" 2>/dev/null | head -n 10 || true)
  if [[ -n "$CORE_R8_HITS" ]]; then
    pass "Core GotMind engines, Room DB, DataStore & Analytics classes compiled into release AAB"
  else
    fail "Core GotMind classes NOT found in release R8 mapping.txt!"
  fi

  # Dedicated per-symbol R8 survival checks (prevents OR-masking across pillars)
  CALM_MISSING=""
  grep -Eq "CalmSharedViewModel|ZenViewModel" "$MAPPING_FILE" 2>/dev/null || CALM_MISSING="${CALM_MISSING} ViewModel"
  grep -Eq "ZenAudioEngine|CalmAudioEngine" "$MAPPING_FILE" 2>/dev/null || CALM_MISSING="${CALM_MISSING} AudioEngine"
  grep -Eq "CalmRepository|ZenRepository" "$MAPPING_FILE" 2>/dev/null || CALM_MISSING="${CALM_MISSING} Repository"
  if [[ -z "$CALM_MISSING" ]]; then
    pass "Meditation / Calm ViewModel, AudioEngine & Repository classes verified in release R8 mapping.txt"
  else
    fail "Meditation / Calm class(es) missing from release R8 mapping.txt:${CALM_MISSING}"
  fi

  TEA_MISSING=""
  grep -Eq "TeaViewModel|ZenTeaViewModel" "$MAPPING_FILE" 2>/dev/null || TEA_MISSING="${TEA_MISSING} TeaViewModel"
  grep -Eq "TeaAudioEngine|ZenTeaAudioEngine" "$MAPPING_FILE" 2>/dev/null || TEA_MISSING="${TEA_MISSING} TeaAudioEngine"
  grep -Eq "TeaPreferencesRepository|ZenSessionHistoryRepository" "$MAPPING_FILE" 2>/dev/null || TEA_MISSING="${TEA_MISSING} TeaPreferencesRepository"
  if [[ -z "$TEA_MISSING" ]]; then
    pass "Zen Tea ViewModel, AudioEngine & Repository classes verified in release R8 mapping.txt"
  else
    fail "Zen Tea class(es) missing from release R8 mapping.txt:${TEA_MISSING}"
  fi

  LEARN_MISSING=""
  grep -Eq "LearnViewModel" "$MAPPING_FILE" 2>/dev/null || LEARN_MISSING="${LEARN_MISSING} LearnViewModel"
  grep -Eq "LearnSyncRepository" "$MAPPING_FILE" 2>/dev/null || LEARN_MISSING="${LEARN_MISSING} LearnSyncRepository"
  grep -Eq "LearnBundleVerifier" "$MAPPING_FILE" 2>/dev/null || LEARN_MISSING="${LEARN_MISSING} LearnBundleVerifier"
  grep -Eq "LearnSyncWorker" "$MAPPING_FILE" 2>/dev/null || LEARN_MISSING="${LEARN_MISSING} LearnSyncWorker"
  grep -Eq "LearnAmbientAudioController|AmbientSoundPlayer" "$MAPPING_FILE" 2>/dev/null || LEARN_MISSING="${LEARN_MISSING} LearnAmbientAudio"
  grep -Eq "LearnPreferencesRepository|UserPreferencesStore" "$MAPPING_FILE" 2>/dev/null || LEARN_MISSING="${LEARN_MISSING} LearnPreferencesRepository"
  if [[ -z "$LEARN_MISSING" ]]; then
    pass "Learn ViewModel, SyncRepository, BundleVerifier, SyncWorker, AmbientAudio & PreferencesRepository classes verified in release R8 mapping.txt"
  else
    fail "Learn class(es) missing from release R8 mapping.txt:${LEARN_MISSING}"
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
        if [[ -n "$PID" && -z "$CRASH_LOG" ]]; then
          pass "Cold-launch smoke test PASSED: $APP_ID running (PID $PID) with 0 crash-buffer entries"
        else
          fail "Cold-launch smoke test FAILED (PID='${PID:-dead}')"
          [[ -n "$CRASH_LOG" ]] && echo "$CRASH_LOG" | head -n 15 | sed 's/^/         | /'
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

# ==============================================================================
# 11. HUMAN-ONLY PRE-SUBMISSION SIGN-OFFS & SCOREBOARD
# ==============================================================================
section "11. REMAINING HUMAN-ONLY SIGN-OFFS"
manual "Android Studio Signing: sign release AAB with GotMind.jks and re-run with --signed-aab <path> to verify signature"
manual "Version Code: confirm versionCode ($M_VC) is strictly higher than every previous track upload (see Docs/PlayStore/Release/Release.md)"
manual "Play Console Data Safety & Health Apps: confirm local-first storage, AD_ID removed, Analytics/Crashlytics disclosed, hosted Privacy Policy + Data Deletion URLs live, and Health apps declaration completed (general mindfulness/wellness, no medical claims)"
manual "Play Store Assets: verify Docs/PlayStore.md listing copy and screenshots match the 3-pillar Front Page, Games (MemBlox + SoundMind), Learn (Discover, Paths, Explore, Saved, My Learning), and Zen (Meditation + Zen Tea)"
manual "Signed Release AAB Device Smoke Test: fresh-install (clear prior v1 dev DB) and verify 3-pillar Front Page, MemBlox + SoundMind gameplay, Learn (all 6 screens, bookmarks, lesson completion & reading audio exclusivity), Zen Meditation (all 7 sub-screens), Zen Tea (all 4 screens + Personal Zen Progress logging & audio exclusivity), Leaderboard & session persistence across restarts, Light/Dark theme switch, Settings > About version + Privacy Policy link + Firebase ID, and large-screen adaptive navigation"

section "FINAL END-TO-END SCOREBOARD"
printf "${GREEN}PASS${NC}   : %d\n" "$PASS"
printf "${RED}FAIL${NC}   : %d\n" "$FAIL"
printf "${YELLOW}WARN${NC}   : %d\n" "$WARN"
printf "${BOLD}MANUAL${NC} : %d\n" "$MANUAL"

if [[ "$FAIL" -gt 0 ]]; then
  exit 1
fi
exit 0