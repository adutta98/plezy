# Phase-3d review — classic player (reviewer seat: IQ3_XXS)

**Verdict: PASS.** Range: 6ec3e19..934aad3 (P3d1 feature + 2 fix-forwards + notes + P3d2 + addendum).

## Verification
- Remote HEAD 934aad3 = 5090 HEAD; APK rebuilt 03:56 local; junit XML ClassicTabsTest tests=10 failures=0 at 08:56Z. `git diff 6ec3e19..934aad3` outside ui-classic/docs: empty.
- `ClassicPlayer.kt` read in full: every interaction is a `PlayerCommand` dispatch on 3.0's PlayerStore (ShowControls, Back, ScrubTo/CommitScrub, Skip burst, Play/Pause, episode commands); video via public `LocalPlezyPlatform.VideoSurface`; null-playback frame guard matches 3.0's PlayerRoute. No new primitives, zero shared/ui-compose changes — additive-accessor rule never triggered.

## Process honesty
P3d1 shipped the screen as dead code (missing entryProvider branch); P3d2 fixed it and the notes addendum records the correction explicitly. Good: deviation disclosed, not hidden.

## Rulings
1. Accepted as-is: plain Slider scrub (no preview art), no gesture layer, PiP/Watch Together stay 3.0-only.
2. **Functional gap worth one more pass (P3d3):** `state.menu` is not rendered — in classic mode the user cannot reach subtitle/audio/quality menus from the player. "Fully functional" per the user brief means menus land next: reuse 3.0's public menus (PlayerMenus.kt exists in ui-compose — verify public) or rebuild over PlezySheet/ChoiceMenu/MenuChoice. Gestures/PiP/watch-together remain optional polish.
3. Milestone: all 7 bar destinations + player now render classic. APK at 5090:/home/hermes/plezy-build/android/app/build/outputs/apk/debug/app-android-debug.apk is the full classic-experience build.
