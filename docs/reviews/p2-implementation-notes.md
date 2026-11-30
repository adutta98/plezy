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

# P3c — classic Live TV + Libraries deferred details (implementer seat)

Commits: `8a759b6` feat(ui-classic): classic Live TV screen (+ fix-forward `cefe59f`), `d7815f2` feat(ui-classic): Libraries filters, sort, alphabet, search, shuffle (+ fix-forwards `4feace7`, `071e178`).

## What landed
- `ClassicLiveTv.kt` / `ClassicLiveTvSheets.kt` / `ClassicGuide.kt` — the three files a prior run left untracked, now fixed, compiled and committed: the 2.26 Live TV layout over the 3.0 `LiveTvStore` surface (`LiveTvState` guideEmpty/favoritesEmpty/search/reorder/actions, `LiveTvAction` + `perform`, `selectSearchChannel/Program`, `moveFavorite/removeFavorite`), the record-setting sheets (`RecordSettingRow` shapes over the store's rows), and the what's-on guide (`GuideDayChoice.label/epochDay/selected`, `GuideTimeSlot.label`). `liveTvArtwork` is internal to ui-compose → the screen carries a private one-line classic copy over `app.servers.store::client` + `Artwork.of(ServerId.tryParse(...))`.
- `ClassicShell.kt` — entryProvider now also routes `Route.LiveTv` → `ClassicLiveTv` (the shell already pushes LiveTV over Home via `openLiveTv()`); everything else still `RouteContent`.
- `ClassicLibraries.kt` — the P3a/P3b deferred details: filter + sort chips and the grouping control in the browse header (`MenuChip`/`ChoiceMenu` over `browse.options`, `FilterEditorKind` rows and `BooleanFilterRow` inside a `PlezySheet` filter editor), an in-header search field (`browse.setSearch`), the alphabet jump bar down the grid's end with the active letter tracked (`state.alphaLetters/currentLetter`, `browse.selectLetter`, `browse.jumps` → `grid.scrollToItem`) plus the `filterLetter` chip that clears it (`browse.clearLetter`), the shuffle header action (`state.canShuffle` → `store.shuffle`), and folder rows ending in Play/Shuffle with a long-press `ItemMenu` (`store.canPlayFolders`, `store.playFolder(id, shuffle)`).
- All screens drive 3.0 stores only; no shared/ or ui-compose changes — additive-only was not needed, no new accessors.

## Build outcomes (5090, /home/hermes/plezy-build)
- LiveTV, attempt 1 at `8a759b6`: BUILD FAILED — missing `setValue` import, a `sectionSpacing` receiver used outside the grid scope, and a nullable lambda passed to non-null `PlezySurface.onClick`.
- LiveTV, attempt 2 at `cefe59f` (fix-forward): **BUILD SUCCESSFUL** (`:app-android:packageDebug`).
- Libraries, attempt 1 at `d7815f2`: BUILD FAILED — smart-cast on `state.emptyLetter`, missing `verticalScroll` import, grid item `y` unresolved, `scrollToItem` (suspend) called from a non-suspend `clickable`.
- Libraries, attempt 2 at `4feace7`: BUILD FAILED — `LazyGridItemInfo` has no `offsetY` member either; hand-rolled row/column counting was the wrong approach.
- Libraries, attempt 3 at `071e178` (fix-forward): **BUILD SUCCESSFUL in 26s**. The grid now reports layout with 3.0's own `screenGeometry` expression (`maxSpan` × viewportHeight/(cellHeight+spacing)), plus `visibleRange` and `setScrolling` wired as 3.0's `PagedItemsGrid` does.
- End gate `:ui-classic:testAndroidHostTest`: **BUILD SUCCESSFUL**, test report: tests=10, skipped=0, failures=0, errors=0.

## Store gaps / deviations
- No shared/ additions: `alphaLetters/currentLetter/filterLetter/jumps/selectLetter/setLayout/setScrolling/visibleRange/canShuffle/shuffle/canPlayFolders/playFolder` and the whole LiveTV surface already existed.
- `PagedItemsGrid` is internal to ui-compose → the classic grid stays a `MediaGrid` with the alphabet bar, geometry reporting and jump handling replicated in `ClassicItemsGrid` (3.0's `screenGeometry` formula copied verbatim, reach=0 since classic is touch-first).
- The alphabet bar is a plain end-column letter list (scroll on tap); no 300 ms eased `AlphaJumper` animation (that jumper is internal to ui-compose; accepted deviation).
- The filter editor is one `PlezySheet` listing all of the library's `LibraryFilter`s as `FilterEditorKind` rows — 2.26's paged filter UI is flattened (same accepted shape as P3b's Downloads filters).
- LiveTV: the three prior-run files kept their 2.26-layout choices; only compile fixes (`cefe59f`) were applied — no design rework.
- New i18n strings: none (existing `libraries.*`, `livetv.*`, `common.*` covered everything).

# P3d — classic player (implementer seat)

Commits: `46f6131` feat(ui-classic): classic player (P3d1) (+ fix-forwards `8eb49c3`, `45a67a5`).

## Architecture decision
The real classic player, NOT the accepted 3.0-PlayerScreen fallback: the video surface is reachable from
ui-classic without touching ui-compose — `PlayerRoute` renders it via `LocalPlezyPlatform.current.VideoSurface(engine,
modifier)`, and `AppSession.player` (the current `ActivePlayback`: store, config, engine) is public. So `ClassicPlayer.kt`
renders 2.26's mobile control layout — title row (Back + title/subtitle), scrub bar with position/duration, transport row
(skip-previous / back-step / play-pause / forward-step / skip-next) — over 3.0's `PlayerStore`: the store owns every
decision (`state`/`timeline` flows in, `PlayerCommand`s out). No ui-compose change; no shared/ change (additive-only
never triggered — the whole surface, incl. `ShowControls`, `ScrubTo`/`CommitScrub`, `Skip(forward)`, episode commands,
`PlayerPrompt`, `ErrorState.buttons`, already existed). `ClassicShell` entryProvider routes `Route.Player` →
`ClassicPlayer`; chrome stays hidden for Player/NowPlaying as before, and `Route.NowPlaying` keeps 3.0's own.

## Build outcomes (5090, /home/hermes/plezy-build)
- Attempt 1 at `46f6131`: BUILD FAILED — smart-cast on `state.error` (cross-module public property), `onDragStopped`
  not a parameter of this Material3 `Slider`, an `it` unresolved in the drag lambda.
- Attempt 2 at `8eb49c3`: BUILD FAILED — the smart-cast fix landed below the null check instead of above it; Slider
  still used `onDragStopped`.
- Attempt 3 at `45a67a5` (fix-forward): **BUILD SUCCESSFUL in 26s** (`:app-android:packageDebug`).
- End gate `:ui-classic:testAndroidHostTest`: **BUILD SUCCESSFUL**, test report: tests=10, skipped=0, failures=0, errors=0.

## Scope kept / P3d2 open
P3d1 kept the store's own chrome visibility (`controlsVisible` gates the overlay; a video tap sends `ShowControls`)
and the error/prompt/loading states, but left 2.26's peripheral player features on the store side with no classic
rendering yet:
- menus (tracks, subtitles, speed, versions, options) — `state.menu`/`PlayerMenu` sheets are 3.0's, not drawn by the
  classic screen (a `menu != null` state currently shows nothing classic);
- touch gestures (double-tap skip badges, edge brightness/volume swipes, pinch zoom, hold-to-speed) — input plumbing
  (`onInput`, `playerTouch`) stays 3.0's;
- PiP button, Watch Together pill/prompts, sleep timer's still-watching card, chapter/queue strip, playback info,
  lock/fullscreen buttons;
- scrub preview art (`ScrubState.frame`) and the hover tooltip; the classic bar is a plain 0–1 `Slider` wired to
  `ScrubTo`/`CommitScrub` (its thumb can track `timeline.scrub.progress`, but `progressNow()` re-reads each frame and
  a slider's own drag state competes — P3d2 should hand-roll the 2.26 bar like 3.0's `Scrubber` view to make the
  preview exact).
P3d2 = that overlay set (menus + prompts + scrub preview + gestures), each still via the existing store surface;
flag an accessor only if one proves missing.

## P3d2 (same seat, second commit)
`fe29502` feat(ui-classic): classic player (P3d2): the P3d1 commit had defined `ClassicPlayer` but never added the
`Route.Player -> ClassicPlayer` branch to the shell's entryProvider (the player was dead code — `RouteContent` still
answered Player); it adds that branch and switches the transport row's step buttons from `SeekBy(±seekSeconds)` to
`PlayerCommand.Skip(forward)`, the store's own burst step the OS controls use. Gates at `fe29502`:
`:app-android:packageDebug` **BUILD SUCCESSFUL in 25s**; `:ui-classic:testAndroidHostTest` **BUILD SUCCESSFUL**,
tests=10 skipped=0 failures=0 errors=0. The wider P3d2 overlay set listed above (menus, gestures, scrub preview,
PiP/Watch-Together) remains open.

## P3d3 (same seat, third commit) — classic player menus
`4417a2c` feat(ui-classic): classic player menus — `state.menu` (the public `PlayerMenu` model) now renders on the
classic screen as a new `ClassicPlayerMenus`: 3.0's `PlayerMenuSheet`/`PlayerMenuPanel` are internal to ui-compose, so
the sheet is rebuilt on the public components (`PlezySheet`, `SheetOption`, `GroupHeader`, `Badge`, `ConfirmDialog`,
`PlezyToggleSurface`/`RowSwitch`). Every page of the model is covered — audio (source tracks while transcoding, the
audio settings and delay), subtitles (second-subtitle long press, More subtitles, the language pages, the subtitle
search with the store's debounce and the keyboard's Search), speed + custom speed (slider on the model's step grid,
Normal), both delays (slider + −/+ + Reset), options (page rows, switches, read-only rows, Lock screen), sleep timer
(banner: text, extend, Cancel), shaders (delete asks via `ConfirmDialog`, import through `PlezyPlatform.openFile`),
versions/qualities (headings when both show), chapters, queue (text rows), file info (`FileInfoSections.page` cards
rendered flat), and the empty-state messages (`noChaptersAvailable`/`noQueueItems`/`noAudioDevicesAvailable`).
Entry points: the transport row grows subtitle/audio buttons (shown with the store's `showsSubtitleMenu`/
`showsAudioMenu`) and a settings button; the sheet opens whenever `state.menu != null` and sends `CloseMenu`/`Back`.
No shared/ change (additive-only never triggered — the whole model surface was already public); ui-compose untouched.

### Build outcomes (5090, /home/hermes/plezy-build)
- Attempt 1 at `4417a2c`: BUILD FAILED — `Modifier.weight` in `MenuList` unresolved (no `ColumnScope`).
- Attempt 2 at `6c17332` (fix-forward): the menu pages take the sheet's `ColumnScope`; **BUILD SUCCESSFUL in 26s**
  (`:app-android:packageDebug`).
- End gate `:ui-classic:testAndroidHostTest`: **BUILD SUCCESSFUL**, test report: tests=10, skipped=0, failures=0, errors=0.

### Deviations from 3.0's menu (classic skin)
- No focus management (no `initialFocus`/`menuItem` probes; one `classic.player.menu` probe only), no centred-list
  auto-scroll to the selected track, no edge fades, no `layoutProbe` harness names under `player.*`.
- Delay/speed: plain `Slider` + tap −/+ — 3.0's held-repeat `RepeatButton` and `StepSlider` are internal; the slider
  dispatches `Set…Delay`/`SetSpeed` as it moves (the store is the source of truth).
- `use24HourClock()` is internal to ui-compose — file info always renders on the 24-hour clock.
- Chapter/queue rows are text-only (no `RemoteImage` thumbnails / now-playing mark).
- Subtitle rows' second action is the long press only (`menuGestures` — held Select, right-click — is internal);
  the forced/"2" badges are plain `Badge`s (no `SecondBadge` semantics).
- Options list: the moved-top-bar rows (rotation lock, fit, PiP) are skipped — `LocalMovedBarButtons` is internal; the
  `lockLabel` row is kept. The `WATCH_TOGETHER` row is filtered out and `WATCH_TOGETHER`/`CONTENT_STRIP` pages render
  title-only (classic has no entry for them); `TRACKS` mirrors 3.0's `Unit` (the player opens Audio and Subtitles).
- Subtitle search: language list expands in place of the entries; the searching state shows a text line, and a
  downloading result can't dim (`SheetOption` has no `enabled`).

### P4 candidates (capabilities unreachable from the classic skin today)
- Watch Together's session sheet (`PlayerWatchUi`/`WatchCommand` rendering) — reachable only through a still-3.0 player.
- The chapters-and-queue strip (`CONTENT_STRIP`) with its tabs, and its swipe/D-pad entry.
- The moved top-bar buttons surface (rotation lock, video fit, PiP, screen lock) as a public component.
- Chapter/queue thumbnails and the now-playing mark; scrub preview art (`ScrubState.frame`); gestures (double-tap
  skip, edge brightness/volume, pinch zoom, hold-to-speed); PiP; always-on-top.
