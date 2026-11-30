# P2 implementation notes — ui-classic skeleton (implementer seat: IQ3_S)

Branch `ui-classic`, final commit `a4c98bf` (feature commit 941a561 + five build-fix commits).

## What was added
- **`ui-classic/` module** (Android-only, included from `settings.gradle.kts` under `plezy.android`):
  - `ClassicShell.kt` — the classic app frame over 3.0's `AppSession`/`PlezyNavigator` back stack: `NavDisplay` with a `NavEntry` entry provider over `RouteContent`, `ClassicRail` beside wide windows, `ClassicBottomBar` on compact ones, system Back handled as 3.0's chrome does. All screens still open as 3.0's own until P3.
  - `ClassicChrome.kt` — `ClassicBottomBar` + `ClassicRail` (2.26's plain NavigationBar and 80 dp rail).
  - `ClassicTabs.kt` — the pure-logic 2.26 tab rules (reviewer ruling #2): `visible` (offline→Downloads/Settings only, Live TV only online with a server), `startup` (offline→Downloads first, else preferred), `highlighted`.
  - `FirstRunUiChoice.kt` — the first-run Modern/Classic picker.
- **UiMode setting** (reviewer ruling #3): `UiMode` enum in `shared/settings/SettingEnums.kt`, `AppSettings.uiMode` (`AppSetting<UiMode?>`, unset = first run asks), Appearance row in `AppearancePage.kt`, i18n keys in `shared/i18n/en.i18n.json` (`classic.*`, `settings.uiMode*`).
- **Chrome seams** in `ui-compose`: `ChromeChoice.kt` (`LocalClassicChrome`, `LocalFirstRunChoice`), `PlezyApp.kt` `ProfileContent` falls back to the classic chrome when provided, `RouteContent` made public.
- **Root switch** in `android/app/PlezyActivity.kt`: observes `AppSettings.uiMode` via `graph.data.deviceSettings.observe` (same pattern as autoPip), provides `LocalClassicChrome { ClassicShell(it) }` when CLASSIC and the `FirstRunUiChoice` overlay while the setting is read-and-unset; the picker writes `deviceSettings.set(AppSettings.uiMode, chosen)` on `lifecycleScope` and the observe flow swaps the chrome in place. Dev launches keep 3.0's chrome.
- `android/app/build.gradle.kts`: `implementation(project(":ui-classic"))`.

## Build results (5090, /home/hermes/plezy-build, HEAD a4c98bf)
- `./gradlew :ui-classic:testAndroidHostTest` — **BUILD SUCCESSFUL**. `ClassicTabsTest`: 10 tests, 0 failures, 0 errors, 0 skipped (per test XML).
- `./gradlew :app-android:packageDebug` — **BUILD SUCCESSFUL**. `android/app/build/outputs/apk/debug/app-android-debug.apk` (167,640,389 bytes) produced this run.

## Deviations from the brief
- Unit-test task name is `:ui-classic:testAndroidHostTest`, not `testDebugUnitTest` (AGP 9.4 KMP library naming); the android target needed `withHostTest {}` added, otherwise `commonTest` compiled nowhere.
- `com.android.lint` cannot be `alias()`-ed in a module that also aliases `android.kmp.library` (plugin-portal version clash with the classpath copy); applied via `apply(plugin = …)` exactly as `ui-compose/build.gradle.kts` does.
- First-run overlay is additionally gated on a `uiModeRead` flag so it can't flash before the setting's first flow emission, and on `product != null` so dev launches never show it.

## Fix iterations used (of the 6 budgeted)
1. lint plugin application (configuration failure).
2. `withHostTest {}` (commonTest not compiled).
3. `NavEntry` entry provider + qualified `ClassicTab.of` (classic main compile).
4. `highlighted()` test call sites (destinations, not tabs).
5. named `onPick =` argument (`FirstRunUiChoice`'s trailing lambda bound to `modifier`).

Companion remote stays deferred to P4 (phase-1 ruling); P3 not started.
