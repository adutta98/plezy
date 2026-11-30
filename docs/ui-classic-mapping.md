# ui-classic mapping — Plezy 2.26 (Flutter) screens → 3.0 (KMP) counterparts

Implementer-seat mapping spec (P1). Sources actually read:
- 2.26: `v226/lib/screens/**` (152 files incl. `libraries/`, `livetv/`, `music/`, `playlist/`, `profile/`, `settings/`, `video_player/`, `downloads/`, `media_detail/`, `companion_remote/`, `auth/`), `v226/lib/navigation/**`, `v226/lib/widgets/**` (117 entries), `v226/lib/screens/main_screen.dart` (2356 lines, shell).
- 3.0: `v3/ui-compose/src/commonMain/.../ui/**` (31 dirs), `v3/shared/src/commonMain/.../presentation/**` (~170 files), `presentation/navigation/Route.kt` + `NavigationTabs.kt` (full route table).

Status legend: **MAP** = direct counterpart exists (restyle it), **PART** = counterpart partial (needs classic-side work), **GAP** = no 3.0 equivalent found.

Actual tree versions (brief said AGP 9.0.1 / Gradle 9.10.1 / Kotlin 2.3.21 — stale): AGP 9.4.1, Gradle 9.8.0 wrapper, Kotlin 2.4.10, compileSdk 37, targetSdk 36, minSdk 25, jvmTarget 17.

---

## 1. Navigation shell

| 2.26 element | File | 3.0 counterpart | ui-classic plan |
|---|---|---|---|
| Tab set: `NavigationTabId` discover/home, libraries, liveTv, explore, search, downloads, settings (order) | `lib/navigation/navigation_tabs.dart` | `presentation/navigation/TopLevelDestination` (HOME, LIBRARIES, DOWNLOADS, EXPLORE, SEARCH, SETTINGS) — order differs, **Live TV is NOT a destination in 3.0**: pushed over Home (`Startup.LIVE_TV`, `Route.LiveTv`) | Classic rail/bottom-bar keeps the 2.26 7-tab order incl. a LiveTv entry that pushes `Route.LiveTv` over Home. **MAP** (via routes, chrome is the UI's own) |
| Tab visibility rules (offline → only Downloads+Settings; liveTv only if server; explore only if catalog source; AppleTV no Downloads) | `NavigationTab.getVisibleTabs` | `presentation/navigation/NavigationTabs.visible` | MAP (same semantics; classic adds liveTv-tab visibility) |
| Startup tab resolution (offline prefers Downloads; `preferredStartup` honored) | `NavigationTab.resolveDefaultTab`, `startupSectionTabs` | `NavigationTabs.startup` + `startupOf(StartupSection)` — **no offline-prefer-Downloads rule** | PART — classic reimplements 2.26's offline-preference locally over the same `StartupSection` setting |
| Phone bottom `NavigationBar` (labels clamp, hide-labels mode) | `main_screen.dart` `_buildBottomNavigationBar` | `ui/navigation/NavigationScaffold.kt` + `ui/app/AppChrome.kt` (3.0's own chrome) | Classic writes its own bar mirroring 2.26; `moreHeld` (>5 → More menu) logic already in `NavigationTabs` |
| `MobileNavigationRail` | `lib/widgets/mobile_navigation_rail.dart` | no direct widget (3.0 phone uses bar) | GAP-widget — classic authors `ClassicBottomBar`/`ClassicRail` |
| `SideNavigationRail` (landscape/tablet/TV: expand/collapse, `NavigationRailItem`) | `lib/widgets/side_navigation_rail.dart` | `ui/components/TvBrowse.kt` + `NavigationScaffold` sidebar | Classic port of the rail look onto `TopLevelDestination` |
| Landscape shell switch (`shouldUseLandscapeNavigationRail`) | `main_screen.dart` 2217+ | `ui/adaptive/*` | MAP (adaptive switch exists in 3.0) |
| Scopes/shortcuts: `main_screen_scope`, `profile_navigation_scope`, `page_refresh_shortcut`, `settings_shortcut` | `lib/navigation/` | `presentation/navigation/PlezyNavigator` + `ShellStore`; `ui/app/DesktopShortcuts.kt` | MAP — classic uses `PlezyNavigator` back stack directly |
| `profile_session_screen.dart` (required profile pick at launch) | `lib/navigation/` | `Route.ProfilePicker(required=true)` (+ `overPlayer` layout) | MAP |

## 2. Screens — top level

| 2.26 screen | Key widgets (2.26) | 3.0 ui-compose | 3.0 presentation (VMs/stores) | Status |
|---|---|---|---|---|
| `discover_screen.dart` (Home/Continue Watching + hubs) | `HubSection`, `MediaCard`, `cycling_media_backdrop`, `hero_carousel_backdrop`, `server_activities_button`, `media_progress_bar` | `ui/home/HomeScreen.kt`, `HomeBarActions.kt` | `presentation/home/HomeStore`, `DiscoverStore`, `UserMenuStore`, `ServerTasksStore`, `LibraryShortcuts`; `presentation/homescreen/*` (TopShelfPayload, SystemShelf, ShelfArtworkLedger) | MAP |
| `hub_detail_screen.dart` (row View-all) | `HubSection`, `MediaCard` grid, `nested_tab_scrollbar` | `ui/home/HubDetailScreen.kt` | `HubDetailStore`, `browse/MediaCards` | MAP |
| `explore_screen.dart` (catalog rows) | `HubSection`, `catalog_source_logo` | `ui/explore/ExploreScreen.kt`, `ExploreRowScreen.kt` | `explore/ExploreStore`, `ExploreRowStore`, `ExploreUiState`, `CatalogSources`, `CatalogCards` | MAP |
| `catalog_item_detail_screen.dart` | `catalog_context_menu`, `watchlist_source_chooser`, `cast_member_strip` | `ui/catalog/CatalogDetailScreen.kt`, `CatalogCardMenu.kt` | `catalog/CatalogDetailStore`, `CatalogDetailUiState`, `CatalogItemMenu`; `seerr/SeerrRequestStore` (request) | MAP |
| `catalog_search_screen.dart` | `search_input_field`, `person_search_row` | `ui/explore/CatalogSearchScreen.kt` | `explore/CatalogSearchStore`, `CatalogSearch` | MAP |
| `search_screen.dart` (server-wide search) | `search_input_field`, `media_card_list_layout`, `focusable_media_card` | `ui/search/SearchScreen.kt` | `search/SearchStore` | MAP |
| `libraries/libraries_screen.dart` | server/library picker, `library_server_label`, `library_browse_grouping`, `content_state_builder` | `ui/libraries/LibrariesScreen.kt`, `LibrariesDestination.kt` | `libraries/LibrariesScreenStore`, `LibraryBrowseStore`, `LibraryTabStores`, `LibraryRules`, `LibraryAdmin` | MAP |
| `libraries/tabs/` browse / collections / genres / playlists / recommended (`paginated_card_grid_tab`) | `media_grid_delegate`, `media_card_sliver_layout`, `focusable_filter_chip` | `ui/components/MediaGrid.kt`, `PagedGrid` (detail pkg), `TabNavigation.kt` | `libraries/LibraryTabStores`, `PagedItems`, `browse/BrowseUi` | MAP |
| `libraries/filters_bottom_sheet` + `filters/*` (operator/range/text/value pages) | `filter_summary`, `filter_operator_row` | `ui/components/FilterChips.kt`, `FilterRows.kt`; `LibrarySheets.kt` | `libraries/LibraryFilterEditing` | MAP |
| `libraries/sort_bottom_sheet` | `setting_tile` rows | `LibrarySheets.kt` | `LibraryBrowseStore` (sort) | MAP |
| `libraries/alpha_jump_bar` + alpha helpers | `alpha_jump_bar`, `alpha_scroll_handle` | `ui/libraries/AlphaBars.kt` | `browse/FocusFollow` | MAP |
| `libraries/folder_tree_view` / `folder_tree_item` | tree slivers | `LibrariesScreen.kt` (folder mode) | `libraries/FolderTree` | MAP |
| `library_quick_picker_sheet` | quick sheet | `LibrarySheets.kt` | `LibrariesScreenStore` | MAP |
| `livetv/live_tv_screen.dart` | tab chips, server iteration (`live_tv_server_iteration`) | `ui/livetv/LiveTvScreen.kt`, `LiveTvTabs.kt` | `livetv/LiveTvStore`, `LiveTvServers`, `LiveTvRefreshGate` | MAP |
| `livetv/tabs/guide_tab` (channel grid, focus selector, recording dots) | `_GuideFocusSelector`, `_ChannelCell` | `ui/livetv/GuideTab.kt` | `livetv/guide/GuideStore`, `GuideLayout`, `GuideNavigation`, `GuideWindow` | MAP |
| `livetv/tabs/whats_on_tab` | program rows | `LiveTvTabs.kt` | `livetv/whatson/WhatsOnStore` | MAP |
| `livetv/tabs/recordings_tab` (`_GrabTile`, `_RuleTile`) | tiles | `LiveTvTabs.kt`, `LiveTvSheets.kt` | `livetv/recordings/RecordingsStore`, `RecordingActions`, `RecordOptionsStore` | MAP |
| `livetv/program_details_sheet`, `record_options_sheet`, `guide_search_sheet`, `reorder_favorites_sheet` | bottom sheets | `ui/livetv/LiveTvSheets.kt` | `livetv/details/ProgramDetailsStore`, `recordings/RecordOptionsStore`, `guide/GuidePrograms` | MAP |
| `livetv/live_tv_show_schedule_screen.dart` | schedule list | `ui/livetv/ShowScheduleScreen.kt` | `livetv/schedule/ShowScheduleStore` | MAP |
| `downloads/downloads_screen.dart` (grid + downloaded music) | `download_status_icon`, `download_tree_view`, `media_grid_delegate` | `ui/downloads/DownloadsScreen.kt`, `DownloadsDestination.kt`, `DownloadTreeView.kt`, `DownloadStatusIcon.kt` | `downloads/DownloadsStore`, `DownloadCards`, `DownloadTree`, `MusicDownloads`, `SmartDeletion` | MAP |
| `downloads/downloads_options.dart` | download sheet | `ui/downloads/DownloadDialogsHost.kt` | `downloads/DownloadsOptions`, `DetailDownload`, `DownloadLocation` | MAP |
| `downloads/sync_rules_screen.dart` | rule rows | `ui/downloads/SyncRulesScreen.kt` | `downloads/SyncRulesStore` | MAP |
| `video_player_screen.dart` (3188 lines) + `video_player/parts/*` | `video_controls` (mobile+desktop), sheets, pip, episode queue, watch_together, companion binding | `ui/player/PlayerScreen.kt`, `PlayerRoute.kt`, `PlayerControls.kt`, `PlayerMenus.kt`, `PlayerPanels.kt`, `PlayerSheets.kt`, `PlayerTouch.kt`; `ui/watch/WatchTogetherScreen.kt` | `presentation/player/*` (PlayerStore, PlayerUiState, PlayerChrome, Scrubber, SeekBurst, SkipPrompt, UpNextPrompt, PictureInPicture, SleepTimer, MoreSubtitles, SubtitleSearch, DiscordPresence, EpisodeQueue-ish NowPlaying); `watch/WatchTogetherStore` | MAP (classic restyles `PlayerControls` layout per 2.26 `mobile_video_controls`) |
| `media_detail_screen.dart` (5089 lines) | backdrop, `cast_member_strip`, `collapsible_text`, `episode_card`, `_SeasonEpisodePager`, `media_rating_badge`, `media_context_menu`, unwatched badges | `ui/detail/MediaDetailScreen.kt`, `DetailPage.kt`, `DetailParts.kt`, `DetailSeasonChips.kt`, `DetailTvPage.kt`, `EpisodeListRow.kt`, `TrackStatus.kt` | `detail/MediaDetailStore`, `MediaDetailUi`, `AppendPager`, `MediaQualityLabels`; `browse/MediaMenu`, `MediaActions`; `ratings/*` | MAP |
| `media_detail/action_buttons` + `playback_tracks_status` | rows | `ui/components/ActionRow.kt`; `detail/TrackStatus.kt` | `detail/*`, `player/TrackLabels` | MAP |
| `collection_detail_screen.dart` | grid | `ui/detail/CollectionScreen.kt`, `PagedGrid.kt` | `detail/PagedGridStore` | MAP |
| `actor_media_screen.dart` | person header + grid | `ui/detail/PersonScreen.kt` | `detail/ItemLink`, `PagedGridStore` | MAP |
| `base_media_list_detail_screen.dart` (generic paged grid base) | `media_card_sliver_layout` | `ui/components/MediaGrid.kt` + `PagedGrid.kt` | `libraries/PagedItems`, `browse/MediaCards` | MAP |
| `playlist/playlist_detail_screen.dart` + `playlist_item_card` | reorderable cards | `ui/playlists/PlaylistDetailScreen.kt` | `playlists/PlaylistDetailStore`; `components/Reorder.kt`, `SwipeToRemove.kt` | MAP |
| `music/album_detail_screen.dart` | cover header, track rows | `ui/music/MusicDetailScreens.kt` | `music/AlbumStore` | MAP |
| `music/artist_detail_screen.dart` | portrait, discography | `ui/music/MusicDetailScreens.kt` | `music/ArtistStore` | MAP |
| `music/now_playing_screen.dart` + `queue_sheet` | `lyrics_view`, `track_row`, `repeat_mode` | `ui/music/NowPlayingScreen.kt`, `MiniPlayer.kt`, `MusicComponents.kt` | `music/NowPlayingStore`, `MiniPlayerStore`, `MusicPlaylistStore`, `MusicScreens` | MAP (queue lives inside NowPlaying) |
| `auth_screen.dart` (first sign-in) | `quick_connect_code_panel`, `device_code_dialog`, `oauth_proxy_dialog` | `ui/onboarding/SignInScreen.kt`, `AddServerScreens.kt`, `OnboardingRoute.kt` | `onboarding/PlexSignIn`, `Onboarding`, `Reconnect`; `navigation/AuthErrorBanner` | MAP |
| `auth/plex_pin_auth_flow.dart` | PIN flow | `ui/onboarding/SignInScreen.kt` `AddPlexAccountScreen`; `PinPad.kt` | `onboarding/AddMediaBrowserStore` (quick-connect/device code confirmed present), `PlexSignIn` | MAP |
| `profile/profile_switch_screen.dart` (`_ProfileTile`, `_ConnectionChips`) | tiles | `ui/onboarding/ProfileScreens.kt` `ProfilePickerScreen` | `onboarding/ProfileStores` (ProfilePickerStore), `PinPrompter` | MAP |
| `profile/profile_detail_screen.dart` | connections list | `ProfileDetailScreen` | `ProfileStores` (ProfileDetailStore) | MAP |
| `profile/add_local_profile_screen.dart` (+`profile_name_field`) | form | `AddProfileScreen`, `PinStatus` | `ProfileStores` (AddProfileStore) | MAP |
| `profile/borrow_connection_screen.dart` | list | `BorrowConnectionScreen` | `ProfileStores` (BorrowStore) | MAP |
| `profile/pin_entry_dialog.dart` / `pin_status_row.dart` | dialog | `ui/onboarding/PinPad.kt` | `onboarding/PinPrompter` | MAP |
| `metadata_edit_screen.dart` | form + images | `ui/metadata/MetadataEditScreen` (`MetadataScreens.kt`), `MetadataDialogs.kt` | `metadata/MetadataEditStore`, `MetadataEditing`, `TagEditStore` | MAP |
| `plex_match_screen.dart` | match search | `PlexMatchScreen` (same file) | `metadata/PlexMatchStore` | MAP |
| `settings/settings_screen.dart` (hub) | `settings_section`, `settings_builder`, `_RelayUrlDialog` | `ui/settings/SettingsScreen.kt`, `SettingsSlots.kt`, `ManageLibrariesPage.kt` | `settings/SettingsPage` (SettingsPageId), `SettingsStores`, `HubPage` | MAP |
| `settings/general_settings_screen` | tiles | SettingsPage route | `settings/GeneralPage` | MAP |
| `settings/appearance_settings_screen` | tiles | SettingsPage route | `settings/AppearancePage` — **UI-mode toggle lives here (P2)** | MAP |
| `settings/theme_settings_screen` + `custom_theme_editor_screen` + `palette_swatch` | swatches, editor | `ui/settings/ThemeScreens.kt` | `settings/ThemePickerPage`, `CustomThemeEditorPage`; `theme/Palette` | MAP |
| `settings/playback_settings_screen` | tiles | SettingsPage route | `settings/VideoPlaybackPage` | MAP |
| `settings/mpv_config_screen` + `mpv_config_line_editor` | line editor | `ui/settings/MpvConfigScreen.kt` | `settings/MpvConfigPage` | MAP |
| `settings/external_player_screen` | picker | `ui/settings/ExternalPlayerScreen.kt` | `settings/ExternalPlayerPage` | MAP |
| `settings/subtitle_styling_screen` | preview | SettingsPage route | `settings/SubtitleStylingPage` | MAP |
| `settings/keyboard_shortcuts_screen` + `hotkey_recorder_widget` | table | `ui/settings/KeyboardShortcutsScreen.kt` | `settings/KeyboardShortcutsPage` | MAP |
| `settings/logs_screen` | log view | `ui/settings/LogsScreen.kt` | `settings/LogsPage` | MAP |
| `settings/licenses_screen` | text | `ui/settings/LicensesScreen.kt` | `settings/LicensesStore`, `LicenseReflow`, `ThirdPartyNotices` | MAP |
| `settings/about_screen` | info | SettingsPage route | `settings/AboutPage` | MAP |
| `settings/account_preferences_screen` + `_detail_screen` | rows | SettingsPage route | `settings/AccountPreferencesPage`, `AccountPreferenceAccounts` | MAP |
| `settings/services_settings_screen` | tracker rows | `ui/trackers/ServicesScreen.kt` | `trackers/TrackerServicesStore`, `ServicesUiState`, `ServicesRowSubtitle` | MAP |
| `settings/tracker_settings_screen` + `tracker_account_settings_body` + `tracker_connect_launcher` + `tracker_service_info` | rows | `ui/trackers/TrackerSettingsScreen.kt` | `trackers/*` | MAP |
| `settings/tracker_library_filter_screen` | filter | TrackerSettings route (`Route.TrackerLibraryFilter`) | `libraries/LibraryRules` side; tracker stores | MAP |
| `settings/seerr_connect_screen` / `seerr_settings_screen` | forms | `ui/seerr/SeerrScreens.kt`, `SeerrRequestSheet.kt`, `SeerrPersonScreen.kt` | `seerr/SeerrConnectStore`, `SeerrSettingsStore`, `SeerrAvailability` | MAP |
| `settings/supporter_settings_tile` + `supporter_sheet` | tile | `ui/supporter/*` | `supporter/SupporterStores` | MAP |
| `settings/app_icon_setting.dart` | picker tile | `SettingsSlots.kt` `SettingSlot.APP_ICON` | app settings store | MAP |
| `companion_remote/mobile_remote_screen.dart` + `video_player/parts/companion_remote.dart` + `widgets/companion_remote/*` | phone-as-remote for TV session | — | — | **GAP** (no companion/mobile-remote in v3 `shared` or `ui-compose`; see §4) |
| navigation `profile_session_screen` | gate screen | `Route.ProfilePicker(required=true)` | `ProfileStores`, `PinPrompter` | MAP |

## 3. Component/widget vocabulary (classic reuses, not rewrites)

| 2.26 widget | 3.0 `ui/components` (or host) |
|---|---|
| `media_card.dart`, `skeleton_media_card`, `focusable_media_card` | `PosterCard.kt`, `ArtworkPlaceholder.kt` |
| `media_grid_delegate`, `media_card_sliver_layout`, `media_card_list_layout` | `MediaGrid.kt`, `GridMotion.kt` |
| `hub_section` | `ShelfRow.kt`, `HubRows.kt`, `ScrollRow.kt` |
| `cycling_media_backdrop` / `hero_carousel_backdrop` | detail header in `ui/detail/DetailPage.kt` (classic ports cycling behavior) — PART (no rotate widget; `presentation/browse/BackdropRotation.kt` exists) |
| `options_chips_bar`, `focusable_filter_chip` | `FilterChips.kt` |
| `media_context_menu`, `catalog_context_menu` | `ItemMenu.kt`, `MenuPrompts` (presentation) |
| `rating_bottom_sheet`, `media_rating_badge` | `ui/ratings/RatingBadges.kt`, `Badges.kt` + `ratings/RatingSheetStore` |
| `download_status_icon`, `download_tree_view` | `DownloadMarks.kt`, `ui/downloads/DownloadTreeView.kt` |
| `search_input_field`, `pill_input_decoration` | `SearchField.kt`, `PasswordField.kt` |
| `bottom_sheet_header`, `bottom_sheet_page_scaffold`, `overlay_sheet` | `Overlays.kt`, `Dialogs.kt` (3.0 `RoutePresentation.SHEET` + `PlezySheet`) |
| `focusable_tab_chip`, `nested_tab_scrollbar` | `TabNavigation.kt` |
| `unwatched_count_badge`, `watched_indicator`, `backend_badge`, `stat_chip` | `Badges.kt` |
| `episode_card` | `detail/EpisodeListRow.kt` |
| `cast_member_strip` | detail cast strip (`DetailParts.kt`) |
| `collection_picker_dialog`, `tag_edit_dialog`, `deep_link_dialog`, `deletion_progress_dialog` | `LinkDialog.kt`, `Dialogs.kt`, `metadata/MetadataDialogs.kt` |
| `collapsible_text`, `fitting_title_text`, `fitted_metadata_line` | `ScreenHeader.kt`, `ScaleDownToFit.kt`, `ContentColumn.kt` |
| `media_progress_bar` | `ShelfRow.kt` progress + `PosterCard.kt` |
| `tv_virtual_keyboard`, `tv_color_picker`, `tv_number_spinner`, `tv_spotlight_*` | `ui/focus/*` + `ui/components/TvBrowse.kt` (TV path; secondary for Android classic) |
| `clickable_cursor`, `scroll_ink_boundary`, `rasterized_gradient`, `card_inflation_budget` | perf/behavioral analogs: `GridMotion.kt`, `HitTarget.kt`, `Fades.kt` |
| `server_activities_button` | `HomeBarActions.kt` + `home/ServerTasksStore` |
| `auth_error_banner` | `presentation/navigation/AuthErrorBanner.kt` (shared) |
| `startup_failure_view` | `ui/app/StartupFailureScreen.kt` |

## 4. GAP list (no 3.0 equivalent — implementer decision per item)

1. **Companion remote** (`companion_remote/mobile_remote_screen.dart`, `video_player/parts/companion_remote.dart`, `widgets/companion_remote/discovery_view.dart`, `remote_session_dialog.dart`): phone-as-remote for a TV playback session, LAN discovery. Nothing named companion/remote-session in v3 `shared` or `ui-compose`. GAP — P2+ decision: port relay-based remote on 3.0 relay infra, or drop from classic v1.
2. **Offline startup preference** (2.26 opens Downloads when offline; 3.0 `NavigationTabs.startup` has no offline rule). Behavioral PART — classic's chrome applies its own default over `NavigationTabs.visible`.
3. **Bottom-nav 7-tab parity with Live TV as a tab** — 3.0 chrome never lists LiveTv; classic rail adds it. Chrome-level only, routes exist. PART.
4. **`video_player` desktop controls + hotkey layer** (`video_controls/desktop_video_controls.dart`, `hotkey_recorder`): present in 3.0 desktop paths but out of scope for the Android classic skin; Android uses `mobile_video_controls` ↔ `PlayerControls.kt`. Not a gap for Android-only scope.

No other 2.26 screen lacks a 3.0 route/store.

## 5. 3.0-only (no 2.26 origin — no classic work)

- Chromecast-style casting: `ui/cast/*` + `presentation/cast/CastUi.kt`.
- Watch Together as its own route (`Route.WatchTogether`) — 2.26 had it only inside the player (`parts/watch_together.dart`); classic keeps 3.0's route.
- `ui/probe`, `ui/crash`, `ui/updates` (crash/update chrome).
- Explore `Seerr` person/request deep screens (2.26 had seerr sheets; 3.0 expands them).

## 6. ui-classic implications (hard-rule recap for P2)

- Route vocabulary for classic = the `Route` sealed interface + `PlezyNavigator` back stack; the 2.26 rail is a *rendering* of `TopLevelDestination` + a LiveTv push — no new navigation state.
- UI-mode switch (first run + Settings → Appearance) persists via `shared/settings`; root router (P2) picks classic vs ui-compose screens for the same back stack.
- Every row above marked MAP reuses `ui/components/*` primitives and the named presentation store; classic files own only layout/geometry per 2.26.
