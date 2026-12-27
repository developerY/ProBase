# Is GotMind Production Ready?

**Not yet, but it is close.** Checked December 26, 2026, on `versionCode 9` / `versionName 0.1.0` (not yet committed).

The serious problems found in the code are fixed, and the automated checks pass. Before a public release, GotMind still needs testing on a real device, a few decisions, and the publishing steps below.

This replaces the "GO" verdict in [Production_Readiness.md](Production_Readiness.md). The automated checks were passing then too, but they did not catch any of the problems listed under "Fixed".

## Before release

| # | What | Why |
|---|---|---|
| 1 | Finish testing on a device | Updates and most fixes pass on a phone (see "Update test" and "Device checks"). The list below is what remains. |
| 2 | Decide what to do about the Learn server | `gotmind.app` does not exist in DNS, so Learn cannot download new content. The app works with its built-in lessons. If you launch without a server, the privacy policy and store listing should not promise content updates. |
| 3 | Commit and push the updated privacy policy and data deletion page | The app and Play Store link to the copies on GitHub `main`, which still have the old wording. |
| 4 | Check the version code in Play Console | It must be higher than every past upload. The project was briefly set to 100 in May 2026. |
| 5 | Build and sign a new bundle | The signed bundle in `apps/mobile/release/` is from December 21 and has none of these fixes. |
| 6 | Complete the Play Console Data safety and Health apps forms | These can only be checked in Play Console. |

### Still to test

- Play MemBlox and SoundMind through to game over, and check that the scores are saved. No automated test covers the games.
- Use Learn in airplane mode.
- Let the screen turn off during a meditation, and take a call while sound is playing (see "Known gaps").
- Smoke-test the final signed bundle.

### Device checks (passed)

Run on the same Pixel 9a, debug build. Sound was confirmed from Android's list of active audio players, not by ear.

| Check | Result |
|---|---|
| Breath reset and **Begin** | Both start on the screen that opens |
| Leave and reopen Soundscapes, twice | Sound stops on leaving and plays again each time |
| Leave and reopen Tea, twice | The kettle button starts off, plays after one tap, and stops on leaving |
| Soundscape tiles | All six show their colour and icon |
| Rotate on Soundscapes, MemBlox and during a MemBlox game | Stays on the same screen |
| Slow back swipe from a soundscape to its lesson | No crash |
| Your Zen Progress | Opens |
| Starting bell setting | Remembered after a restart |

The shrunk release build (R8), signed with a debug key, was also installed on the phone. Opening a lesson, rotating it, leaving and reopening Soundscapes twice, and starting a MemBlox game all worked with no crashes.

### Update test (passed)

Run December 26, 2026 on a Pixel 9a with Android 17, using debug builds. Marker scores for all three score tables were placed in each database; the app was then opened on the Learn tab.

| Database | App | Result |
|---|---|---|
| Version 5 | Old build (code 8) | **Crashed**: "A migration from 5 to 1 was required but not found" |
| The phone's own, from code 8 | Updated in place to code 9 | Opened, scores kept |
| Version 5 | Code 9 | Opened, scores kept |
| Version 1 with 3 tables | Code 9 | Opened, scores kept |
| Version 1 with 6 tables | Code 9 | Opened, scores kept |

The last three used recreated old databases rather than installs of those old builds. The bundle signed with the release key has not been tested on a device.

## Fixed

| Problem | Fix | Covered by a test? |
|---|---|---|
| Updating from an older build would crash, because the database version had been reset from 5 to 1 | Now version 6, with upgrades from versions 1 to 5. Scores are kept, except MemBlox scores from versions 2 and 3 (early development builds). | Yes, for versions 1 and 5, and on a phone |
| Zen and Tea sound stopped working after leaving a screen | Leaving a screen stops playback but no longer disables the audio engine | Yes |
| Breath reset and featured meditation started on the wrong screen | They start on the screen that opens | Checked on a phone |
| Rotating the phone returned to Home | The current screen is saved | Checked on a phone |
| Likely crash when swiping back from a soundscape to a lesson | Removed the unsafe cast | Checked on a phone |
| Zen Progress could not be opened | Added a row to the Zen screen | Checked on a phone |
| Several settings did nothing | Connected the working ones; removed reminders, font size and offline downloads | Zen settings only |
| Learn had no images without the server, and daily content never changed | Images are built in, and the daily lesson and word rotate | Rotation only |
| Soundscape images were blank because their temporary Google links had expired | Replaced with built-in colours and icons, so nothing is downloaded from those links | Checked on a phone |
| The Tea kettle button said "on" while silent | It starts off each time the screen opens and always matches the sound | Yes, and on a phone |
| Privacy documents were wrong about backup and where to find the Firebase Device ID | Both corrected | Not applicable |

## Check results

| Check | Result |
|---|---|
| Unit tests | 78 passed, 0 failed, **but 26 of them are placeholders that check nothing** |
| Release lint | 0 errors, 4 warnings |
| Release bundle | Builds with R8 (unsigned) |
| UI test code | App and Zen UI tests compile; **not run** |
| `test_gotmind_e2e.sh --fast`, on that build | 81 pass, 0 fail, 3 warnings |

The three audit warnings are: the build step was skipped because it had just been run separately, the live privacy policy is out of date (item 3), and the bundle has no native debug symbols, which makes native crashes harder to read.

## Known gaps

Worth fixing, but they need not block a limited test release:

- **Audio:** the app does not request audio focus, so it can play over calls or music. It has no background playback service, so sound and timers may stop when the screen is off.
- **Tests:** 26 of the 78 unit tests only assert `true`. That includes every MemBlox and SoundMind test, so **neither game has any real automated tests**. The Games hub, Leaderboard, model and analytics tests, two of the three app settings tests, and the on-device navigation test are placeholders too. The audit script counts the unit tests as passing.
- **New users see progress they did not make:** Learn starts with two lessons completed, two bookmarks and two saved words.
- **Accessibility:** several icon buttons, including Back in the settings screens, have no label for screen readers.
- **Languages:** English only, with much of the text written directly in code.
- **Crossword:** it shows clues and the answer grid, but cannot be played.
- **Firebase Device ID:** it cannot be copied, although people need it to request data deletion.
- **Automation:** no GotMind workflow was found in `.github`, so these checks depend on someone running them.
- **Older docs:** `GotMindProDev.md` and `Release.md` still describe version 0.0.8.

## Recommendation

1. Run the device test list and fix anything it finds.
2. Finish items 2 to 6, then release to **internal or closed testing**.
3. Move to production after a stable test period with no new crashes in Crashlytics.
