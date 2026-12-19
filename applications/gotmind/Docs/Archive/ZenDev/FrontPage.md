# TASK: Build the GotMind Front Page (Home Hub Screen)

Implement the new **GotMind Front Page** (Home Hub) in `applications/gotmind/` matching the attached `GotMindFrontPage.png` design and wired cleanly into GotMind's existing **Navigation 3** and **Material 3** architecture.

Read existing files first—do NOT guess package names, route types, or theme setup. You are NOT done until `./scripts/test_gotmind_e2e.sh` passes with **0 FAIL**.

---

## HARD RED LINES (VIOLATING ANY = FAILURE)

1. **Strict Scope:** ONLY create or modify files under `applications/gotmind/**` (and `settings.gradle.kts` ONLY if you create a new feature module; preferring `applications/gotmind/apps/mobile` or an existing home/hub package avoids unnecessary module sprawl). **NEVER** modify `core/`, `build-logic/`, `gradle/libs.versions.toml`, `features/xr/`, or sibling apps.
2. **Navigation 3 ONLY:** Use GotMind's existing `GotMindRoute` / `NavKey` Navigation 3 setup. **DO NOT** introduce Navigation 2 (`NavHost` / `androidx.navigation.compose`).
3. **Theme & Dark Mode Compliance:**
   - The mockup shows **Light Mode**. You MUST support **both Light and Dark themes** controlled by GotMind's existing theme setting (`AppSettingsRepository`).
   - **NEVER** hardcode `Color(0xFF0F0F0F)` or `Color(0xFF1E1E1E)` (your E2E script flags those). Derive dark-mode surfaces from `MaterialTheme.colorScheme` or a dedicated theme-aware token object (`LocalGotMindHomeColors` / `isDark` branch using semantic botanical dark tones).
4. **Resources & Hygiene:**
   - Put **100% of visible strings** into `strings.xml` (no hardcoded UI text in Composables).
   - ZERO `Log.d`, `println`, `// TODO`, `// FIXME`, `com.example` imports, or `@Ignore` annotations.
   - ZERO new manifest permissions or Gradle dependencies.

---

## PHASE 0 — READ-ONLY DISCOVERY (INSPECT BEFORE CODING)

Inspect these files first:
1. `applications/gotmind/apps/mobile/src/main/java/**/MainActivity.kt` and your `GotMindRoute` / navigation shell (`NavigationSuiteScaffold` or adaptive nav bar/rail).
2. Existing Games entry screen (`applications/gotmind/features/games/**`) and Calm/Zen entry screen (`applications/gotmind/features/calm/**`) to see their route keys, typography (`fraunces.ttf`, `commissioner.ttf`), and theme setup.
3. Existing Settings & Leaderboard navigation entry points so users can still reach **Settings** and **Leaderboard** cleanly from the app.
4. Existing Compose instrumentation tests under `applications/gotmind/apps/mobile/src/androidTest/**`.

**CHECKPOINT 0:** Print a short plan stating:
- Where `GotMindFrontPageScreen.kt` (and its preview/test files) will live.
- How `GotMindRoute` will set the Front Page as the start destination while keeping Games, Zen, Leaderboard, and Settings cleanly reachable.
- How the serif (`Fraunces`) and sans-serif (`Commissioner`) fonts will be referenced without duplicating unused assets or touching `core/`.

---

## PHASE 1 — PIXEL-FAITHFUL UI IMPLEMENTATION (`GotMindFrontPageScreen`)

Build the screen using a vertically scrollable layout (`Column` with `verticalScroll(rememberScrollState())`, `fillMaxSize()`, safe-area / `windowInsetsPadding` support, and `horizontalAlignment = Alignment.CenterHorizontally`) wrapped in a centered max-width container (`widthIn(max = 560.dp)`) so it looks balanced on phones, foldables, and tablets.

Use the **exact copy, hierarchy, and visual structure** from `GotMindFrontPage.png`:

### 1. Color Palette (Light Mode from Mockup + Harmonious Dark Mode)
Define theme-aware colors (e.g., `GotMindHomePalette`) so Light Mode matches the mockup and Dark Mode stays legible and cohesive:

| Token | Light Mode (Mockup) | Dark Mode (Harmonious Equivalent) |
| :--- | :--- | :--- |
| Screen canvas | Warm alabaster `#F8F8F6` | `MaterialTheme.colorScheme.background` |
| Brand & Zen circle | Deep forest green `#184231` | `#235A43` (icon `#E8F3EC`) |
| Games card surface | Crisp white `#FFFFFF` (subtle 1dp hairline `#ECECE8` or 1–2dp tonal shadow) | `MaterialTheme.colorScheme.surfaceContainerHigh` |
| Games icon circle | Warm peach-coral `#F7A278` (dark terracotta icon `#5C2E14`) | `#5C3420` (icon `#FFB997`) |
| Games subtitle text | Warm terracotta `#9E552F` | `#F4A982` |
| Zen card surface | Soft sage `#DCE4DF` | `#1C2E26` (subtle hairline `#2D473B`) |
| Zen subtitle text | Deep forest green `#1B4332` | `#9FD0B7` |
| Info card surface | Soft stone `#F0F0EE` | `MaterialTheme.colorScheme.surfaceContainer` |
| Primary ink / headings | Deep charcoal `#1B1E1B` | `MaterialTheme.colorScheme.onSurface` |
| Secondary / body text | Muted slate `#525852` | `MaterialTheme.colorScheme.onSurfaceVariant` |

### 2. Layout Sections (Top to Bottom)

1. **Top Brand Header** (centered, top padding ~28–36dp):
   - **Icon Badge:** 52.dp circle in deep forest green (`#184231`) with a crisp white centered botanical sprout / three-leaf vector icon (custom `ImageVector` or `Icons.Rounded.Spa` / `Icons.Rounded.Eco`, ~24.dp).
   - **Title:** `"GotMind"` — bold serif (`Fraunces` if available, else `FontFamily.Serif`), ~30.sp, tight tracking, primary ink.
   - **Tagline:** `"Challenge Your Mind. Find Your Calm."` — sans-serif (`Commissioner` / `bodyMedium`), ~14–15.sp, secondary muted text, centered.

2. **Two-Column Pillar Action Cards** (top spacing ~28–32dp, `Row` with `horizontalArrangement = Arrangement.spacedBy(14.dp)`, both cards `Modifier.weight(1f)` and `height(IntrinsicSize.Max)` so both cards stay identical height even at large font scales):
   - **Left Card — `GAMES`** (`RoundedCornerShape(22.dp)`, clickable with ripple + `Role.Button`, vertical padding 22.dp, horizontal padding 16.dp, centered column):
     - 48.dp circle in warm peach-coral (`#F7A278`) with centered cognitive/mind-gear icon (`Icons.Outlined.Psychology` or custom head-with-gear vector, ~24.dp).
     - Spacer 14.dp.
     - Title: `"GAMES"` — bold uppercase sans-serif, ~15.sp, letterSpacing `1.2.sp`.
     - Spacer 6.dp.
     - Subtitle: `"Cognitive\nstimulation"` — ~13.sp, lineHeight ~18.sp, centered, terracotta accent color.
     - **Action:** `onGamesClick()` -> navigates to GotMind's Games hub (`MemBlox` & `SoundMind`).
   - **Right Card — `ZEN`** (`RoundedCornerShape(22.dp)`, clickable with ripple + `Role.Button`, vertical padding 22.dp, horizontal padding 16.dp, centered column):
     - 48.dp circle in deep forest green (`#184231`) with centered crisp white geometric flower / lotus icon (`Icons.Outlined.LocalFlorist` / `Icons.Outlined.FilterVintage` or custom vector, ~24.dp).
     - Spacer 14.dp.
     - Title: `"ZEN"` — bold uppercase sans-serif, ~15.sp, letterSpacing `1.2.sp`.
     - Spacer 6.dp.
     - Subtitle: `"Mindfulness and\nrelaxation"` — ~13.sp, lineHeight ~18.sp, centered, forest green accent color.
     - **Action:** `onZenClick()` -> navigates to GotMind's Zen / Calm hub (`ZenHomeScreen`).

3. **"Two Complementary Ways" Overview Card** (top spacing ~20.dp, full width, `RoundedCornerShape(24.dp)`, soft stone surface, padding 22–24.dp):
   - **Eyebrow:** `"TWO COMPLEMENTARY WAYS"` — bold uppercase sans-serif, ~11.sp, letterSpacing `1.2.sp`, deep forest green (`#1B4332` in light / `#9FD0B7` in dark).
   - Spacer 8.dp.
   - **Heading:** `"Maintaining mental fitness throughout life"` — bold serif (`Fraunces`), ~22.sp, lineHeight ~28.sp, primary ink.
   - Spacer 18.dp.
   - **Item 1 (Games):** `Row` (`verticalAlignment = Alignment.Top`, `spacedBy(12.dp)`):
     - Leading icon: 20.dp outlined puzzle piece (`Icons.Outlined.Extension`) in warm terracotta (`#9E552F`), nudged ~2.dp top padding to align with title baseline.
     - Column:
       - Title: `"Games"` — semi-bold sans-serif, ~15.sp, primary ink.
       - Description: `"Challenge the brain through memory, logic, attention, reasoning and problem-solving."` — regular sans-serif, ~13.5.sp, lineHeight ~19.sp, secondary text.
   - Spacer 16.dp.
   - **Item 2 (Zen):** `Row` (`verticalAlignment = Alignment.Top`, `spacedBy(12.dp)`):
     - Leading icon: 20.dp meditation icon (`Icons.Rounded.SelfImprovement`) in deep forest green (`#1B4332`), nudged ~2.dp top padding.
     - Column:
       - Title: `"Zen"` — semi-bold sans-serif, ~15.sp, primary ink.
       - Description: `"Encourages mindfulness, attention, relaxation and stress management."` — regular sans-serif, ~13.5.sp, lineHeight ~19.sp, secondary text.

4. **Bottom Footer** (pushed down cleanly via `Spacer(Modifier.weight(1f, fill = true))` + `heightIn(min = 24.dp)` inside a `BoxWithConstraints` or minimum-height column so it sits gracefully at the bottom on tall phones and still scrolls smoothly on compact screens / 1.5x font scale, bottom padding 20.dp):
   - Line 1: `"Two complementary ways to support mental wellbeing"` — medium/semi-bold sans-serif, ~12.5.sp, primary ink, centered.
   - Spacer 4.dp.
   - Line 2: `"Free · Ad-free · At your own pace"` — regular sans-serif, ~12.sp, secondary muted text, centered.

### 3. Navigation & Chrome Integration
- Set the new **Front Page** (`GotMindRoute.Home` or equivalent) as GotMind's initial launch screen.
- Keep navigation clean and non-intrusive:
  - Tapping **GAMES** navigates to the Games pillar.
  - Tapping **ZEN** navigates to the Zen / Calm pillar.
  - Ensure **Settings** and **Leaderboard** remain reachable (either via GotMind's existing adaptive navigation bar/rail, or via subtle, unobtrusive top-right icon actions if the Front Page intentionally hides the bottom bar—follow whichever pattern best preserves the clean visual design without stranding Settings/Leaderboard).
- Add `@Preview` functions for **Light Mode**, **Dark Mode**, and **Large Font (`fontScale = 1.3f`)**.
- Add clear `Modifier.testTag(...)` tags (`"front_page_games_card"`, `"front_page_zen_card"`, `"front_page_title"`) and accessibility semantics (`contentDescription` on decorative icons set to `null` when paired with visible labels).

---

## PHASE 2 — TESTS & VERIFICATION

1. **Compose UI / Navigation Tests:**
   - Add/update tests in `applications/gotmind/apps/mobile/src/androidTest/` (and/or JVM Robolectric/unit tests if appropriate) verifying:
     - Front Page renders `"GotMind"`, `"Challenge Your Mind. Find Your Calm."`, both `"GAMES"` and `"ZEN"` cards, the `"Maintaining mental fitness throughout life"` card, and the `"Free · Ad-free · At your own pace"` footer.
     - Clicking `"GAMES"` triggers navigation to the Games screen.
     - Clicking `"ZEN"` triggers navigation to the Zen screen.
2. **R8 & ProGuard Survival:**
   - Confirm the new Nav3 route (`@Serializable`) and Front Page screen compile cleanly into `bundleRelease` and appear in `mapping.txt` / `seeds.txt`.
3. **Full End-to-End Verification Gate (DO NOT USE `--fast`):**
   Run from the repository root:
   ```bash
   ./scripts/test_gotmind_e2e.sh
   ```
   Require **0 FAIL**, **0 lintRelease errors**, **all unit tests passing**, and **zero edits outside `applications/gotmind/**`**.

---

## FINAL REPORT FORMAT
When finished, output ONLY:
1. Exact `FINAL END-TO-END SCOREBOARD` from `./scripts/test_gotmind_e2e.sh` (without `--fast`).
2. Output of `git status --short`.
3. Confirmation of how Settings & Leaderboard are accessed from the Front Page and how Light/Dark themes behave.