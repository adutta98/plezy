package com.edde746.plezy.classic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.model.FilterEditorKind
import com.edde746.plezy.model.LibraryFilter
import com.edde746.plezy.model.MediaFilter
import com.edde746.plezy.model.MediaFilterValue
import com.edde746.plezy.presentation.browse.LoadState
import com.edde746.plezy.presentation.browse.MediaCardUi
import com.edde746.plezy.presentation.libraries.BooleanFilterState
import com.edde746.plezy.presentation.libraries.BrowseGrouping
import com.edde746.plezy.presentation.libraries.BrowseUiState
import com.edde746.plezy.presentation.libraries.booleanFilterState
import com.edde746.plezy.presentation.libraries.filterFieldSummary
import com.edde746.plezy.presentation.libraries.isFilterExcluded
import com.edde746.plezy.presentation.libraries.selectedFilterValues
import com.edde746.plezy.presentation.libraries.toggleFilterValue
import com.edde746.plezy.presentation.libraries.withBooleanFilter
import com.edde746.plezy.presentation.libraries.withFilterExcluded
import com.edde746.plezy.presentation.libraries.FolderRowUi
import com.edde746.plezy.presentation.libraries.GenreTileUi
import com.edde746.plezy.presentation.libraries.LibrariesLoad
import com.edde746.plezy.presentation.libraries.LibrariesScreenStore
import com.edde746.plezy.presentation.libraries.LibrariesUiState
import com.edde746.plezy.presentation.libraries.LibraryBrowseStore
import com.edde746.plezy.presentation.libraries.LibraryListEntry
import com.edde746.plezy.presentation.libraries.LibraryPagedTabStore
import com.edde746.plezy.presentation.libraries.LibraryTab
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.presentation.settings.SettingsPageId
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.app.RouteContent
import com.edde746.plezy.ui.components.ArtworkPlaceholder
import com.edde746.plezy.ui.components.BooleanFilterRow
import com.edde746.plezy.ui.components.ChoiceMenu
import com.edde746.plezy.ui.components.EmptyState
import com.edde746.plezy.ui.components.ErrorState
import com.edde746.plezy.ui.components.ItemMenu
import com.edde746.plezy.ui.components.ItemMenuEntry
import com.edde746.plezy.ui.components.LoadingState
import com.edde746.plezy.ui.components.MediaGrid
import com.edde746.plezy.ui.components.MenuChoice
import com.edde746.plezy.ui.components.PlezyButton
import com.edde746.plezy.ui.components.PlezyChip
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PlezySheet
import com.edde746.plezy.ui.components.PlezySurface
import com.edde746.plezy.ui.components.RowSwitch
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.image.RemoteImage
import com.edde746.plezy.ui.libraries.libraryIcon
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * Libraries as 2.26 drew it (`libraries_screen.dart`, phone layout): the selected library's kind icon, name and a drop
 * arrow as the app-bar title — tapping it opens a menu to pick another library — Refresh as the app bar's action, and a
 * strip of tab chips (Recommended, Browse, Collections, Playlists, Genres — the set the library allows) under it. The
 * tab shows its content through 3.0's [MediaGrid] and folder rows; every action runs through 3.0's
 * [LibrariesScreenStore] and its per-tab stores.
 */
@Composable
fun ClassicLibraries(app: AppSession, route: Route) {
    val store = remember(app) { app.libraries() }
    if (store == null) {
        RouteContent(app, route)
        return
    }
    val state by store.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        // 2.26's app bar: the library dropdown title, with Refresh and Manage as actions (Manage opens 3.0's settings
        // page, where the reordering and hiding live).
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val selected = state.selected
            if (selected != null && state.load == LibrariesLoad.CONTENT) {
                var picker by remember { mutableStateOf(false) }
                PlezySurface(onClick = { picker = true }, modifier = Modifier, color = Color.Transparent, grows = false) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(libraryIcon(selected.kind), contentDescription = null, Modifier.size(20.dp))
                        Column {
                            Text(selected.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (state.entries.any { it is LibraryListEntry.Row && it.showServerName }) {
                                selected.serverName?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = PlezyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Icon(PlezyIcons.ArrowDropDown, contentDescription = T.libraries.selectLibrary, Modifier.size(24.dp))
                    }
                }
                if (picker) {
                    ItemMenu(
                        expanded = true,
                        onDismiss = { picker = false },
                        entries = state.entries.map { entry ->
                            when (entry) {
                                is LibraryListEntry.Header -> ItemMenuEntry(entry.serverName, keepsOpen = true)
                                is LibraryListEntry.Row -> ItemMenuEntry(
                                    entry.library.title,
                                    icon = libraryIcon(entry.library.kind),
                                    selected = entry.library.globalKey == selected.globalKey,
                                    detail = if (entry.showServerName) entry.library.serverName else null,
                                    onClick = {
                                        picker = false
                                        store.selectLibrary(entry.library.globalKey)
                                    },
                                )
                            }
                        },
                        probe = "classic.libraries.picker",
                        title = T.libraries.selectLibrary,
                        contentTitle = true,
                    )
                }
            } else {
                Text(T.libraries.title, style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.weight(1f))
            if (state.canShuffle) PlezyIconButton(PlezyIcons.Shuffle, T.libraries.shuffleLibrary, onClick = store::shuffle)
            PlezyIconButton(PlezyIcons.Search, T.common.search, onClick = { app.navigator.navigate(Route.Search) })
            PlezyIconButton(PlezyIcons.Refresh, T.common.refresh, onClick = store::refresh)
            PlezyIconButton(PlezyIcons.Tune, T.libraries.manageLibraries, onClick = { app.navigator.navigate(Route.SettingsPage(SettingsPageId.MANAGE_LIBRARIES)) })
        }
        if (state.tabs.isNotEmpty()) {
            val tabRow = rememberLazyListState()
            LazyRow(
                state = tabRow,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.tabs, key = { it.name }) { tab ->
                    PlezyChip(tab.label, selected = state.tab == tab, onClick = { store.selectTab(tab) }, tab = true)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { ClassicTabContent(store, state) }
    }
}

/** The selected tab's content: each tab's own store, through the classic views of 2.26's tab screens. */
@Composable
private fun ClassicTabContent(store: LibrariesScreenStore, state: LibrariesUiState) {
    when (state.load) {
        LibrariesLoad.LOADING -> LoadingState()
        LibrariesLoad.ERROR -> ErrorState(state.error.orEmpty(), onRetry = store::refresh)
        LibrariesLoad.NO_LIBRARIES -> EmptyState(T.libraries.noLibrariesFound)
        LibrariesLoad.ALL_HIDDEN -> EmptyState(T.libraries.allLibrariesHidden)
        LibrariesLoad.CONTENT -> when (state.tab) {
            LibraryTab.RECOMMENDED -> ClassicRecommendedTab(store)
            LibraryTab.BROWSE -> store.browse()?.let { ClassicBrowseTab(store, it) }
            LibraryTab.COLLECTIONS -> store.collections()?.let { ClassicPagedTab(store, it, T.libraries.noCollections) }
            LibraryTab.PLAYLISTS -> store.playlists()?.let { ClassicPagedTab(store, it, T.playlists.noPlaylists) }
            LibraryTab.GENRES -> ClassicGenresTab(store)
        }
    }
}

/** Recommended: the library's hubs as shelves, as 2.26's recommended tab. */
@Composable
private fun ClassicRecommendedTab(store: LibrariesScreenStore) {
    val recommended = remember(store) { store.recommended() } ?: return
    val state by recommended.state.collectAsState()
    when (state.load) {
        LoadState.LOADING -> LoadingState()
        LoadState.ERROR -> ErrorState(state.error.orEmpty(), onRetry = recommended::reload)
        LoadState.EMPTY -> EmptyState(T.libraries.noRecommendations)
        LoadState.CONTENT -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 8.dp)) {
            items(state.items, key = { it.id }) { hub ->
                ClassicHubRow(hub, { store.open(it.id) }, { store.menu(it.id) }, { store.openHub(hub.id) })
            }
        }
    }
}

/**
 * Browse: the library's cards as 2.26's paginated grid — 3.0's [MediaGrid] at its poster columns; the pages around the
 * viewport are asked for as they scroll in, as 2.26's `media_grid_delegate` did. The filters, sort and alphabet chips
 * are 3.0's own for now (not restyled in P3a).
 */
@Composable
private fun ClassicBrowseTab(store: LibrariesScreenStore, browse: LibraryBrowseStore) {
    val state by browse.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        if (state.load != LoadState.LOADING && state.grouping != BrowseGrouping.FOLDERS &&
            (state.groupings.size > 1 || state.showsFilters || state.showsSort)
        ) {
            ClassicBrowseControls(browse, state)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.load == LoadState.ERROR -> ErrorState(state.error.orEmpty(), onRetry = browse::reload)
                state.grouping == BrowseGrouping.FOLDERS -> ClassicFolderList(store, browse, state)
                state.load == LoadState.LOADING -> LoadingState()
                state.load == LoadState.EMPTY && state.emptyLetter != null ->
                    EmptyState(T.libraries.noTitlesStartWith(state.emptyLetter.orEmpty()), icon = PlezyIcons.SearchOff)
                state.load == LoadState.EMPTY && state.filtersActive ->
                    EmptyState(T.libraries.noItemsMatchFilters, icon = PlezyIcons.FilterAlt) {
                        PlezyButton(T.libraries.resetFilters, onClick = { browse.applyFilters(emptyList()) }, icon = PlezyIcons.ClearAll)
                    }
                state.load == LoadState.EMPTY -> EmptyState(T.libraries.thisLibraryIsEmpty, icon = PlezyIcons.Folder)
                else -> ClassicItemsGrid(state, browse, store)
            }
        }
    }
}

/** The chips over Browse: grouping where there is more than one, Filters, Sort. */
@Composable
private fun ClassicBrowseControls(browse: LibraryBrowseStore, state: BrowseUiState) {
    LazyRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.groupings.size > 1) item {
            var open by remember { mutableStateOf(false) }
            Box {
                PlezyChip(state.grouping.label, selected = state.grouping != BrowseGrouping.ALL, onClick = { open = true })
                ChoiceMenu(
                    expanded = open,
                    onDismiss = { open = false },
                    title = state.grouping.label,
                    choices = state.groupings.map { MenuChoice(it.label, it == state.grouping) },
                    onPick = { browse.setGrouping(state.groupings[it]) },
                    probe = "classic.libraries.grouping",
                )
            }
        }
        if (state.showsFilters) item {
            var open by remember { mutableStateOf(false) }
            PlezyChip(state.filtersLabel, selected = state.filtersActive, onClick = { open = true })
            if (open) ClassicFiltersSheet(browse) { open = false }
        }
        if (state.showsSort) item {
            var open by remember { mutableStateOf(false) }
            val picks: List<Pair<MenuChoice, () -> Unit>> = buildList {
                if (state.sort != null) add(MenuChoice(T.common.clear, false) to { browse.applySort(null, false) })
                if (state.shownSort != null) {
                    add(MenuChoice(T.libraries.ascending, !state.shownDescending) to { browse.pickDirection(false) })
                    add(MenuChoice(T.libraries.descending, state.shownDescending) to { browse.pickDirection(true) })
                }
                for (sort in state.sorts) add(MenuChoice(sort.title, sort.key == state.shownSort?.key) to { browse.pickSort(sort) })
            }
            Box {
                PlezyChip(state.shownSort?.title ?: T.libraries.sort, selected = state.sort != null, onClick = { open = true })
                ChoiceMenu(
                    expanded = open,
                    onDismiss = { open = false },
                    title = T.libraries.sort,
                    choices = picks.map { it.first },
                    onPick = { picks[it].second() },
                    probe = "classic.libraries.sort",
                )
            }
        }
    }
}

/** The filters staged by the sheet (staged like 3.0's own editor: committed once, as the sheet closes). */
@Composable
private fun ClassicFiltersSheet(browse: LibraryBrowseStore, onDismiss: () -> Unit) {
    val state by browse.state.collectAsState()
    var staged by remember { mutableStateOf(state.selectedFilters) }
    var field by remember { mutableStateOf<MediaFilter?>(null) }
    val libraryKey = remember { browse.libraryKey }
    val latest by rememberUpdatedState(staged)
    DisposableEffect(browse) { onDispose { browse.applyFilters(latest, libraryKey) } }
    PlezySheet(onDismiss = onDismiss, title = field?.title ?: T.libraries.filters, probe = "classic.libraries.filters") {
        field?.let { current ->
            PlezyIconButton(PlezyIcons.ArrowBack, T.common.back, onClick = { field = null })
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (staged.isNotEmpty()) ClassicOptionRow(T.libraries.clearAll, selected = false) { staged = emptyList() }
            val current = field
            if (current == null) {
                for (filter in state.filters) {
                    if (filter.isBoolean) {
                        BooleanFilterRow(
                            filter.title,
                            booleanFilterState(staged, filter.filter),
                            filter.supportsExclusion,
                            onChange = { staged = withBooleanFilter(staged, filter.filter, it) },
                        )
                    } else {
                        ClassicOptionRow(filter.title, selected = false, sub = filterFieldSummary(filter, staged, browse.serverId, browse.libraryKey)) { field = filter }
                    }
                }
            } else {
                when (current.editorKind) {
                    FilterEditorKind.TOGGLE -> BooleanFilterRow(
                        current.title,
                        booleanFilterState(staged, current.filter),
                        current.supportsExclusion,
                        onChange = { staged = withBooleanFilter(staged, current.filter, it) },
                    )
                    FilterEditorKind.VALUE_LIST -> ClassicFilterValuePage(browse, current, staged) { staged = it }
                    else -> Text(T.libraries.advancedFilters.noValues, style = MaterialTheme.typography.bodyMedium, color = PlezyColors.TextMuted, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

/** One field's values: All, Include/Exclude where the field can be negated, then the values. */
@Composable
private fun ClassicFilterValuePage(browse: LibraryBrowseStore, field: MediaFilter, staged: List<LibraryFilter>, onStaged: (List<LibraryFilter>) -> Unit) {
    var values by remember(field) { mutableStateOf<List<MediaFilterValue>?>(null) }
    var failed by remember(field) { mutableStateOf(false) }
    var attempt by remember(field) { mutableIntStateOf(0) }
    LaunchedEffect(field, attempt) {
        failed = false
        values = runCatching { browse.filterValues(field) }.onFailure { failed = true }.getOrNull()
    }
    val selected = selectedFilterValues(staged, field.filter)
    val excluded = isFilterExcluded(staged, field.filter)
    ClassicOptionRow(T.libraries.all, selected = selected.isEmpty()) { onStaged(staged.filterNot { it.field == field.filter }) }
    if (field.supportsExclusion) {
        ClassicOptionRow(T.libraries.advancedFilters.exclude, selected = false, trailing = { RowSwitch(excluded) }) {
            onStaged(withFilterExcluded(staged, field.filter, !excluded))
        }
    }
    when {
        failed -> ClassicOptionRow(T.errors.unableToLoad(field.title), selected = false) { attempt++ }
        values == null -> CircularProgressIndicator(Modifier.padding(16.dp))
        else -> for (value in values!!) {
            val id = browse.valueId(field, value)
            ClassicOptionRow(value.title, selected = id in selected) { onStaged(toggleFilterValue(staged, field.filter, id, exclude = excluded)) }
        }
    }
}

/** One row of the classic filter sheet: a label, an optional sub-line, a check when selected. */
@Composable
private fun ClassicOptionRow(label: String, selected: Boolean, sub: String? = null, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    PlezySurface(onClick = onClick, modifier = Modifier.fillMaxWidth(), color = Color.Transparent, grows = false) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            trailing?.invoke()
            if (selected) Icon(PlezyIcons.CheckCircle, contentDescription = null, Modifier.size(20.dp))
        }
    }
}

/**
 * The cards grid, wired to the browse store's paging exactly as 3.0's grid reports it: its geometry, the visible range
 * (which also drives the alphabet bar's letter), and the store's jumps. When the bar has letters it runs down the
 * grid's end; a name prefix (Jellyfin, Emby) shows as a chip that clears it.
 */
@Composable
private fun ClassicItemsGrid(state: BrowseUiState, browse: LibraryBrowseStore, store: LibrariesScreenStore) {
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(browse, grid) {
        snapshotFlow {
            val info = grid.layoutInfo
            val cell = info.visibleItemsInfo.firstOrNull() ?: return@snapshotFlow null
            info.maxSpan.coerceAtLeast(1) to (info.viewportSize.height / (cell.size.height + info.mainAxisItemSpacing).coerceAtLeast(1)).coerceAtLeast(1)
        }.collect { geometry -> geometry?.let { (columns, rows) -> browse.setLayout(columns, rows) } }
    }
    LaunchedEffect(browse, grid) {
        snapshotFlow { grid.isScrollInProgress }.distinctUntilChanged().collect(browse::setScrolling)
    }
    LaunchedEffect(browse, grid) {
        snapshotFlow { grid.firstVisibleItemIndex to grid.layoutInfo.visibleItemsInfo.size }
            .distinctUntilChanged().collect { (first, count) -> browse.visibleRange(first, count) }
    }
    LaunchedEffect(browse) { browse.jumps.collect { grid.scrollToItem(it) } }
    val dimens = LocalPlezyDimens.current
    val letters = state.alphaLetters
    Box(Modifier.fillMaxSize()) {
        MediaGrid(
            count = state.total,
            card = state::card,
            shape = state.shape,
            padding = PaddingValues(start = dimens.gutter, end = if (letters.isNotEmpty()) dimens.gutter + 28.dp else dimens.gutter, bottom = 8.dp),
            onClick = { card -> store.open(card.id) },
            state = grid,
            onLongClick = { card -> store.menu(card.id) },
            onMissing = browse::ensureIndexLoaded,
        )
        if (letters.isNotEmpty()) {
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 2.dp)) {
                for (letter in letters) {
                    Text(
                        letter,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (letter == state.currentLetter) MaterialTheme.colorScheme.primary else PlezyColors.TextMuted,
                        modifier = Modifier.clickable { browse.selectLetter(letter)?.let { scope.launch { grid.scrollToItem(it) } } }.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
        state.filterLetter?.let { letter ->
            Box(Modifier.align(Alignment.TopCenter).padding(top = 4.dp)) {
                PlezyChip(letter, selected = true, onClick = browse::clearLetter)
            }
        }
    }
}

/** Collections and Playlists: 2.26's paginated card grid over the tab store's pages. */
@Composable
private fun ClassicPagedTab(store: LibrariesScreenStore, tab: LibraryPagedTabStore<*>, empty: String) {
    val state by tab.state.collectAsState()
    when (state.load) {
        LoadState.LOADING -> LoadingState()
        LoadState.ERROR -> ErrorState(state.error.orEmpty(), onRetry = tab::reload)
        LoadState.EMPTY -> EmptyState(empty)
        LoadState.CONTENT -> {
            val dimens = LocalPlezyDimens.current
            MediaGrid(
                count = state.total,
                card = state::card,
                shape = state.shape,
                padding = PaddingValues(start = dimens.gutter, end = dimens.gutter, bottom = 8.dp),
                onClick = { card -> store.open(card.id) },
                onLongClick = { card -> store.menu(card.id) },
                onMissing = tab::ensureIndexLoaded,
            )
        }
    }
}

/** Genres: a tile per genre, art over its accent colour, as 2.26's genres tab; a tile filters Browse to the genre. */
@Composable
private fun ClassicGenresTab(store: LibrariesScreenStore) {
    val genres = remember(store) { store.genres() } ?: return
    val state by genres.state.collectAsState()
    when (state.load) {
        LoadState.LOADING -> LoadingState()
        LoadState.ERROR -> ErrorState(state.error.orEmpty(), onRetry = genres::reload)
        LoadState.EMPTY -> EmptyState(T.libraries.noGenres)
        LoadState.CONTENT -> LazyVerticalGrid(
            GridCells.Adaptive(140.dp),
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(state.items, key = { it.filterValue }) { genre -> ClassicGenreTile(genre, Modifier.fillMaxWidth(), store::openGenre) }
        }
    }
}

@Composable
private fun ClassicGenreTile(genre: GenreTileUi, modifier: Modifier, onOpen: (String) -> Unit) {
    PlezySurface(onClick = { onOpen(genre.filterValue) }, modifier = modifier.height(96.dp), color = Color(genre.accentRgb or 0xFF000000.toInt()), grows = false) {
        Box(Modifier.fillMaxSize()) {
            RemoteImage(genre.art, contentDescription = null, Modifier.fillMaxSize(), blank = Color.Unspecified)
            Text(
                genre.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            )
        }
    }
}

/** Browse grouped by folders: the tree as 2.26's folder list — a row per shown folder or item, indented by depth. */
@Composable
private fun ClassicFolderList(store: LibrariesScreenStore, browse: LibraryBrowseStore, state: BrowseUiState) {
    val tree = state.folders ?: return
    val dimens = LocalPlezyDimens.current
    when (tree.load) {
        LoadState.LOADING -> LoadingState()
        LoadState.ERROR -> ErrorState(tree.error.orEmpty(), onRetry = browse::reload)
        LoadState.EMPTY -> EmptyState(T.libraries.thisLibraryIsEmpty, icon = PlezyIcons.Folder)
        LoadState.CONTENT -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = dimens.gutter, end = dimens.gutter, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(tree.rows, key = { it.id }) { row ->
                ClassicFolderRow(
                    row,
                    Modifier.fillMaxWidth(),
                    onClick = { store.open(row.id) },
                    onMenu = { store.menu(row.id) },
                    playable = store.canPlayFolders,
                    onPlay = { shuffle -> store.playFolder(row.id, shuffle) },
                )
            }
        }
    }
}

/** One row of the folder tree, indented by its depth; a folder toggles in place, an item opens. A folder that plays
 * ends in Play and Shuffle, and its long press opens the same as a menu. */
@Composable
private fun ClassicFolderRow(row: FolderRowUi, modifier: Modifier, onClick: () -> Unit, onMenu: () -> Unit, playable: Boolean, onPlay: (shuffle: Boolean) -> Unit) {
    val folderMenu = row.folder && playable
    var menu by remember { mutableStateOf(false) }
    val openMenu = { if (folderMenu) menu = true else if (!row.folder) onMenu() }
    Box {
        PlezySurface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            color = Color.Transparent,
            onLongClick = openMenu.takeIf { folderMenu || !row.folder },
            grows = false,
        ) {
            Row(
                Modifier.padding(start = (row.depth * 24).dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (row.folder || row.expandable) {
                    Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                        if (row.loading) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(if (row.expanded) PlezyIcons.ArrowDropDown else PlezyIcons.ChevronRight, contentDescription = null, tint = PlezyColors.TextMuted)
                        }
                    }
                }
                if (row.folder) {
                    Icon(PlezyIcons.Folder, contentDescription = null, Modifier.size(24.dp))
                    Text(row.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (playable) {
                        PlezyIconButton(PlezyIcons.PlayArrow, T.common.play, onClick = { onPlay(false) })
                        PlezyIconButton(PlezyIcons.Shuffle, T.common.shuffle, onClick = { onPlay(true) })
                    }
                } else {
                val thumb = if (row.wide) Modifier.size(128.dp, 72.dp) else Modifier.size(48.dp, 72.dp)
                RemoteImage(
                    row.thumb,
                    contentDescription = null,
                    modifier = thumb,
                    blank = PlezyColors.SurfaceHigh,
                    blurred = row.blurred,
                    error = { ArtworkPlaceholder(row.placeholder) },
                )
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    row.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1) }
                    row.metadata?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1) }
                }
                if (row.watched) Icon(PlezyIcons.CheckCircle, contentDescription = null, Modifier.size(20.dp))
                }
            }
        }
        if (folderMenu) {
            ItemMenu(
                expanded = menu,
                onDismiss = { menu = false },
                entries = listOf(
                    ItemMenuEntry(T.common.play, icon = PlezyIcons.PlayArrow, onClick = { onPlay(false) }),
                    ItemMenuEntry(T.common.shuffle, icon = PlezyIcons.Shuffle, onClick = { onPlay(true) }),
                ),
                probe = "classic.libraries.folderMenu",
                title = row.title,
                contentTitle = true,
            )
        }
    }
}
