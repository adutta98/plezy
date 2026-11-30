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

# P3a — classic Home + Libraries (implementer seat)

Commits: `fb2ccc6` feat(ui-classic): classic Home screen, `2f58cec` feat(ui-classic): classic Libraries screen (+ fix-forwards `811d241`, `fd54040`).

## What landed
- `ClassicHome.kt` — 2.26 discover layout: plain app bar (app name, Search action, Refresh spinner while refreshing), Continue Watching shelf first, then server hub rows in store order; each hub = `ShelfRow` with 2.26's heading (hub icon + title + server label + total) and the `SeeAllCard` at the row's end on every device (2.26 phone behavior); three `LoadingShelf` skeletons while loading; `ErrorState`/`EmptyState` per `HomeUiState.load`; toast via `TimedToast`. Store: `HomeStore` (`app.home(route)`), all actions through it (`open`/`menu`/`openHub`/`refresh`/`retry`).
- `ClassicLibraries.kt` — 2.26 phone layout: library dropdown title (kind icon + name + arrow, `ItemMenu` of visible libraries grouped by server via `LibraryListEntry`), Refresh + Manage actions (Manage navigates `Route.SettingsPage(MANAGE_LIBRARIES)`), tab-chip strip (`PlezyChip`s over `state.tabs`), then per-tab content: Recommended = `ClassicHubRow` shelves; Browse = `MediaGrid` wired to `LibraryBrowseStore` paging (`visibleRange` from `snapshotFlow` on the grid state, `ensureIndexLoaded`, filter/folder grouping states handled), folder mode = indented `FolderRowUi` list; Collections/Playlists = `MediaGrid` over the paged tab stores; Genres = accent-color art tiles → `openGenre`. Store: `app.libraries()` + its tab stores; no new getters needed.
- `ClassicShell.kt` — entryProvider: `Route.Home -> ClassicHome`, `Route.Libraries -> ClassicLibraries`, everything else still `RouteContent`.
- `ClassicHubRow` generalized (lambdas) so Home and Libraries-Recommended share it.

## Build outcomes (5090, /home/hermes/plezy-build)
- Home, attempt 1 at `fb2ccc6`: BUILD FAILED — `dimens.shelfSpacing` (not a field; it is a doc term), smart cast on cross-module property, `_` in `items(count, key=)` lambdas.
- Home, attempt 2 at fix `811d241` (fix-forward): **BUILD SUCCESSFUL in 25s** (`:app-android:packageDebug`).
- Libraries, attempt 1 at `2f58cec`: BUILD FAILED — `LazyVerticalGrid`/`items` imported from `foundation.lazy` instead of `foundation.lazy.grid`; non-exhaustive `when` on `FolderTreeUiState.load` (missing EMPTY).
- Libraries, attempt 2 at fix-forward: **BUILD SUCCESSFUL in 25s**.
- `:ui-classic:testAndroidHostTest` — **BUILD SUCCESSFUL** (P2's 10 tests unaffected).

## Store gaps / deviations
- No shared/ changes were needed — every getter the classic views use already exists.
- Hero carousel (2.26 `showHeroSection`, mapping PART) not ported: Continue Watching always rides the top shelf (2.26 behavior with hero off).
- Libraries P3a skips the filter/sort chips, alphabet bar, in-header search and the shuffle action (3.0's own remain); folder rows omit the folder Play/Shuffle menu. Flagged for P3b.
- Library picker uses `ItemMenu` (2.26's adaptiveSheet equivalent) instead of an anchored dropdown; server grouping shown as `detail` lines + header entries.
- New i18n strings: none needed (existing `classic.*`, `libraries.*`, `discover.*`, `common.*` covered it).
