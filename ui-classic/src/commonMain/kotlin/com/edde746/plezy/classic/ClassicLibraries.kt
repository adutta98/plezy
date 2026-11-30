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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.presentation.browse.LoadState
import com.edde746.plezy.presentation.browse.MediaCardUi
import com.edde746.plezy.presentation.libraries.BrowseGrouping
import com.edde746.plezy.presentation.libraries.BrowseUiState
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
import com.edde746.plezy.ui.components.EmptyState
import com.edde746.plezy.ui.components.ErrorState
import com.edde746.plezy.ui.components.ItemMenu
import com.edde746.plezy.ui.components.ItemMenuEntry
import com.edde746.plezy.ui.components.LoadingState
import com.edde746.plezy.ui.components.MediaGrid
import com.edde746.plezy.ui.components.PlezyButton
import com.edde746.plezy.ui.components.PlezyChip
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PlezySurface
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
    when {
        state.load == LoadState.ERROR -> ErrorState(state.error.orEmpty(), onRetry = browse::reload)
        state.grouping == BrowseGrouping.FOLDERS -> ClassicFolderList(store, browse, state)
        state.load == LoadState.LOADING -> LoadingState()
        state.load == LoadState.EMPTY && state.filtersActive ->
            EmptyState(T.libraries.noItemsMatchFilters, icon = PlezyIcons.FilterAlt) {
                PlezyButton(T.libraries.resetFilters, onClick = { browse.applyFilters(emptyList()) }, icon = PlezyIcons.ClearAll)
            }
        state.load == LoadState.EMPTY -> EmptyState(T.libraries.thisLibraryIsEmpty, icon = PlezyIcons.Folder)
        else -> ClassicItemsGrid(state, browse, store)
    }
}

/** The cards grid, wired to the browse store's paging exactly as 3.0's grid reports it. */
@Composable
private fun ClassicItemsGrid(state: BrowseUiState, browse: LibraryBrowseStore, store: LibrariesScreenStore) {
    val grid = rememberLazyGridState()
    LaunchedEffect(browse, grid) {
        snapshotFlow { grid.layoutInfo.visibleItemsInfo }.collect { shown ->
            if (shown.isNotEmpty()) browse.visibleRange(shown.first().index, shown.size)
        }
    }
    val dimens = LocalPlezyDimens.current
    MediaGrid(
        count = state.total,
        card = state::card,
        shape = state.shape,
        padding = PaddingValues(start = dimens.gutter, end = dimens.gutter, bottom = 8.dp),
        onClick = { card -> store.open(card.id) },
        state = grid,
        onLongClick = { card -> store.menu(card.id) },
        onMissing = browse::ensureIndexLoaded,
    )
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
                )
            }
        }
    }
}

/** One row of the folder tree, indented by its depth; a folder toggles in place, an item opens. */
@Composable
private fun ClassicFolderRow(row: FolderRowUi, modifier: Modifier, onClick: () -> Unit, onMenu: () -> Unit) {
    PlezySurface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        onLongClick = if (row.folder) null else onMenu,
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
}
