# Phase-1 review — mapping spec (reviewer seat: IQ3_XXS)

**Verdict: PASS. P2 greenlit.** Commit reviewed: 8062115.

## Verification performed (programmatic, both trees)
- 176 referenced identifiers extracted from the doc: 169 exact file hits across v226/v3; the remaining 7 (`ProfilePickerScreen`, `AddProfileScreen`, `BorrowConnectionScreen`, `ProfileDetailScreen`, `AddPlexAccountScreen`, `PlexMatchScreen`, `TopLevelDestination`) are composables/enum inside `ProfileScreens.kt`, `SignInScreen.kt`, `MetadataScreens.kt`, `Route.kt:242` — all exist in the exact host files the doc names. Zero invented names.
- Line-count claims exact: `main_screen.dart` 2356, `video_player_screen.dart` 3188, `media_detail_screen.dart` 5089.
- GAP #1 (companion remote): strict grep (`mobile.?remote|remote.?session|RemoteControl|companion_remote`) over `shared/src` + `ui-compose/src` main sources — no hits. GAP holds.
- `TopLevelDestination` (Route.kt:242) confirmed to lack a LiveTv entry; doc's PART framing is correct.

## Reviewer decisions for P2
1. **Companion remote: deferred to P4 candidate.** Classic v1 ships without it (it needs its own discovery/relay work with no 3.0 base). Owner can override.
2. **PART items must be testable chrome logic, not scattered conditionals**: classic chrome owns one `ClassicTabs.visible/startup` helper implementing 2.26 rules (offline→Downloads, LiveTv tab visibility) over `NavigationTabs` data — unit-test it.
3. **UI-mode setting**: put the enum in `shared/settings/SettingEnums.kt` alongside existing enums; `AppearancePage` gets the row; default = native (3.0). First-run picker only when the setting is unset.

## Process notes
- Implementer's stale-toolchain correction accepted (AGP 9.4.1 / Gradle 9.8.0 / Kotlin 2.4.10 / compileSdk 37); brief patched.
- P0 compile probe (`:shared:compileAndroidMain` BUILD SUCCESSFUL) accepted as build-env proof.
