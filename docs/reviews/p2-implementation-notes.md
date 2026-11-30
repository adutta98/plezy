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

# P3b — classic Explore, Search + Downloads (implementer seat)

Commits: `8982f9a` feat(ui-classic): classic Explore + Search screens (+ fix-forwards `107bf0b`, `1d41e24`), `eec3a69` feat(ui-classic): classic Downloads screen (+ fix-forward `e50ed4a`).

## What landed
- `ClassicExplore.kt` — 2.26 explore layout (`explore_screen.dart`, touch): app-bar row with the source's name as title, the source switcher as a `MenuChip` dropdown from two sources up, and Refresh; the source's inline search field under the bar (`ClassicSearchField`); below it the source's shelves as `ClassicHubRow`s via `ExploreStore` + `toHubUi`. A live query swaps the shelves for the source's results in a poster grid (`CatalogSearchBody`), as 2.26's inline search did. Cards open through `rememberCatalogCardActions`; a long press opens the same catalog menu (`CatalogMenuState`, wrapped without 3.0's Explore focus plumbing). Loading = `LoadingShelf` skeletons, plus `ErrorState`/`EmptyState`; toast via `TimedToast`.
- `ClassicSearch.kt` — 2.26 search screen (`search_screen.dart`): the big search field with the hub's Clear/back, server hub pickers and local suggestions where 3.0's `SearchStore` offers them, and results as the classic poster rows/grid through the same `SearchStore` surface the 3.0 screen uses.
- `ClassicDownloads.kt` — 2.26 downloads layout (`downloads_screen.dart`): app-bar title with Retry failed (while any download failed) and Active sync rules as actions; the four tabs (Manage, TV Shows, Movies, Music) as `PlezyChip` tabs; the tab's grouping/sort/filters as `MenuChip` dropdowns under them (2.26's options chip bar); the background-restriction banner row (WarningAmber + text + TEXT button); Manage reuses 3.0's public `DownloadTreeView` as-is; the titles tabs draw the classic poster grid (`PosterCard` + `store.card`, folder cards long-press into `ItemMenu` over `downloadsFolderMenuEntries`), library sections as span headers over the same grid, Music as album headers (square art) + numbered track rows (`ClassicTrackRow`, private copies of the 3.0 rows); play/open mirror `DownloadsDestination` (offline detail/collection routes via a private `classicDownloadedScreen` copy — `downloadedScreen` is internal to ui-compose — album → `musicScreens.open`, else `playDownloaded`; tracks → `musicScreens.playDownloaded`).
- `ClassicShell.kt` — entryProvider now: Home, Libraries, Explore, Search, Downloads → classic; everything else still `RouteContent`.
- All three screens drive 3.0 stores only (`app.explore(route)`, `app.search()`, `app.downloadsStore()`); no shared/ or ui-compose changes — additive-only was not needed, no new accessors.

## Build outcomes (5090, /home/hermes/plezy-build)
- Explore/Search, attempt 1 at `8982f9a`: BUILD FAILED — `items(IntRange)` in the skeleton shelf loop (LazyListScope wants a count or a List) and a lambda inferred `(MediaCardUi) -> Unit?` for `onMenu`; `107bf0b` also corrected the `RemoteImage` import to `com.edde746.plezy.ui.image` and typed `openCard`/card pairs while inspecting the same file.
- Explore/Search, attempt 2 at `1d41e24` (fix-forward): **BUILD SUCCESSFUL** (`:app-android:packageDebug`).
- Downloads, attempt 1 at `eec3a69`: BUILD FAILED — `Artwork` unresolved (it lives in `com.edde746.plezy.image`, not `presentation.browse`).
- Downloads, attempt 2 at `e50ed4a` (fix-forward): **BUILD SUCCESSFUL in 25s**.
- End gate `:ui-classic:testAndroidHostTest`: **BUILD SUCCESSFUL**, test report: `ClassicTabsTest` tests=10, failures+errors=0.

## Store gaps / deviations
- No shared/ additions; every store member used already existed (`DownloadsStore.select/toggle/perform/retryFailed/performFolder/card/artworkOf/messageShown/showBackgroundDetails/options`, `DownloadsTabOptions.selectGrouping/selectSort/clearSort/resetFilters/setUnwatchedFilter/toggleLibraryFilterValue`, `libraryFilterValues`, `isDownloadsFolder`, `downloadsFolderMenuEntries`).
- `downloadedScreen()` is internal to ui-compose → classic carries a private `classicDownloadedScreen` copy (accepted in the P3b brief).
- Classic Downloads always draws the poster grid, ignoring `appearance.viewMode` LIST (accepted deviation).
- The Downloads filters are one flat `MenuChip` menu (Clear all, Unwatched toggle, one choice per library holding downloads) instead of 2.26's multi-page option sheet — `MenuChoice` has no submenus (accepted deviation). Library-filter exclusion (`setLibraryFilterExcluded`) is therefore not reachable from the classic screen yet.
- Explore: no source logos in the switcher and no pull-to-refresh (2.26 widgets with no 3.0 equivalent; as flagged in P3a style).
- P3a's deferred Libraries chips/alphabet bar/search/shuffle and folder Play/Shuffle menu were NOT picked up in P3b (scope was Explore/Search/Downloads); they remain open for a later pass.
- New i18n strings: none (existing `explore.*`, `search.*`, `downloads.*`, `libraries.*`, `common.*` covered everything).
