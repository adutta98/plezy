package com.edde746.plezy.classic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.app.playDownloaded
import com.edde746.plezy.model.MediaItem
import com.edde746.plezy.model.MediaKind
import com.edde746.plezy.model.ServerId
import com.edde746.plezy.presentation.browse.Artwork
import com.edde746.plezy.presentation.browse.MediaCardUi
import com.edde746.plezy.presentation.browse.PlaceholderKind
import com.edde746.plezy.presentation.downloads.DownloadsContent
import com.edde746.plezy.presentation.downloads.DownloadsStore
import com.edde746.plezy.presentation.downloads.DownloadsTab
import com.edde746.plezy.presentation.downloads.MusicRow
import com.edde746.plezy.presentation.downloads.downloadsFolderMenuEntries
import com.edde746.plezy.presentation.downloads.isDownloadsFolder
import com.edde746.plezy.presentation.layout.CardShape
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.components.ButtonStyle
import com.edde746.plezy.ui.components.CardArtwork
import com.edde746.plezy.ui.components.EmptyState
import com.edde746.plezy.ui.components.FilterChip
import com.edde746.plezy.ui.components.ItemMenu
import com.edde746.plezy.ui.components.ItemMenuEntry
import com.edde746.plezy.ui.components.MenuChip
import com.edde746.plezy.ui.components.MenuChoice
import com.edde746.plezy.ui.components.PlezyButton
import com.edde746.plezy.ui.components.PlezyChip
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PlezySurface
import com.edde746.plezy.ui.components.PosterCard
import com.edde746.plezy.ui.components.TimedToast
import com.edde746.plezy.ui.components.mediaGridCells
import com.edde746.plezy.ui.components.rememberHeaderGridState
import com.edde746.plezy.ui.components.rememberHeaderListState
import com.edde746.plezy.ui.downloads.DownloadTreeView
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.LocalAppearance
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * Downloads as 2.26 drew it (`downloads_screen.dart`): the screen title in the app bar with Retry failed and Active
 * sync rules as its actions, the four tabs (Manage, TV Shows, Movies, Music) as chips and, on a titles tab, its
 * grouping, sort and filters as dropdown chips under them (2.26's options chip bar), then the background-restriction
 * banner and the selected tab: Manage's tree ([DownloadTreeView], reused as-is), the downloaded titles in the poster
 * grid with collection folders (a long press their menu), library sections, albums with their tracks, the empty state.
 * Everything runs through 3.0's [DownloadsStore].
 *
 * Deviations (accepted for P3b): the grid always draws posters, ignoring the appearance view mode; the filters are one
 * flat dropdown menu ([MenuChoice] has no submenus) instead of 2.26's option sheet.
 */
@Composable
fun ClassicDownloads(app: AppSession) {
    val store = app.downloadsStore() ?: return
    val state by store.state.collectAsState()
    val dimens = LocalPlezyDimens.current
    val openRoute: (MediaItem) -> Unit = { item ->
        val screen = classicDownloadedScreen(item)
        when {
            screen != null -> app.navigator.navigate(screen)
            // A downloaded album opens its screen, which shows its downloaded tracks while offline.
            item.kind == MediaKind.ALBUM -> app.musicScreens.open(item)
            else -> app.playDownloaded(item)
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // 2.26's app bar: the title, Retry failed while a download failed, and Active sync rules.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(state.title, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f))
                if (state.retryFailed) {
                    PlezyIconButton(PlezyIcons.Refresh, state.retryFailedLabel, store::retryFailed)
                }
                PlezyIconButton(PlezyIcons.Sync, state.syncRulesLabel, { app.navigator.navigate(Route.SyncRules) })
            }
            // 2.26's chip bar: the tabs, then the tab's grouping, sort and filters as dropdown menus.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DownloadsTab.entries.forEach { tab ->
                    PlezyChip(tab.label, selected = tab == state.selected, onClick = { store.select(tab) }, tab = true)
                }
            }
            val tabState = state.tab
            if (tabState != null) {
                val options = tabState.options
                val tabOptions = store.options[tabState.tab]
                val sorts = tabOptions?.sortOptions.orEmpty()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MenuChip(
                        FilterChip(T.libraries.groupings.title, options.grouping.label, spoken = "${T.libraries.groupings.title}: ${options.grouping.label}"),
                        choices = tabState.tab.groupings.map { MenuChoice(it.label, it == options.grouping) },
                        onPick = { tabOptions?.selectGrouping(tabState.tab.groupings[it]) },
                        probe = "classic.downloads.grouping",
                    )
                    MenuChip(
                        FilterChip(T.libraries.sortBy, options.sortLabel, narrowed = options.sort != null),
                        choices = sorts.map { MenuChoice(it.title, it.key == options.sort?.key) } +
                            listOfNotNull(MenuChoice(T.common.clear, selected = false).takeIf { options.sort != null }),
                        onPick = { index ->
                            if (index < sorts.size) tabOptions?.selectSort(sorts[index]) else tabOptions?.clearSort()
                        },
                        probe = "classic.downloads.sort",
                        leadingIcon = PlezyIcons.Sort,
                    )
                    // The filters flat in one menu: no submenu, so Clear all, Unwatched (a tap on/off) and a tick per
                    // library holding downloads.
                    MenuChip(
                        FilterChip(T.libraries.filters, options.filtersLabel, narrowed = options.hasActiveFilters),
                        choices = buildList {
                            if (options.hasActiveFilters) add(MenuChoice(T.libraries.resetFilters, false))
                            add(MenuChoice(T.libraries.filterCategories.unwatched, options.unwatchedFilter != null))
                            state.libraryFilterValues.forEach { value ->
                                add(MenuChoice(value.title, options.libraryFilter?.values?.contains(value.key) == true))
                            }
                        },
                        onPick = { index ->
                            val offset = if (options.hasActiveFilters) 1 else 0
                            when {
                                index == 0 && options.hasActiveFilters -> tabOptions?.resetFilters()
                                index == offset -> tabOptions?.setUnwatchedFilter(options.unwatchedFilter?.let { false } ?: true)
                                else -> state.libraryFilterValues.getOrNull(index - offset - 1)
                                    ?.let { value -> tabOptions?.toggleLibraryFilterValue(value.key) }
                            }
                        },
                        probe = "classic.downloads.filters",
                        leadingIcon = PlezyIcons.FilterAlt,
                    )
                }
            }
            state.banner?.let { banner ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(PlezyIcons.WarningAmber, contentDescription = null, Modifier.size(20.dp), tint = if (banner.blocked) PlezyColors.Error else LocalContentColor.current)
                    Text(banner.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    PlezyButton(banner.actionLabel, onClick = store::showBackgroundDetails, style = ButtonStyle.TEXT)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (tabState == null) {
                    DownloadTreeView(
                        state.tree,
                        onToggle = store::toggle,
                        onOpen = openRoute,
                        onAction = store::perform,
                    )
                } else {
                    ClassicDownloadsContent(app, tabState.tab, tabState.content, store, openRoute)
                }
            }
        }
        state.message?.let { feedback ->
            TimedToast(
                feedback.message,
                "classic.downloads.message",
                onShown = store::messageShown,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = dimens.sectionSpacing),
                isError = feedback.isError,
            )
        }
    }
}

/** The tab's content in the classic poster grid, album and track rows; loading's empty in its place. */
@Composable
private fun ClassicDownloadsContent(app: AppSession, tab: DownloadsTab, content: DownloadsContent, store: DownloadsStore, openRoute: (MediaItem) -> Unit) {
    val side = LocalPlezyDimens.current.screenPadding
    val padding = PaddingValues(start = side, end = side, top = 4.dp, bottom = 24.dp)
    when (content) {
        is DownloadsContent.Empty -> EmptyState(
            content.description ?: content.title,
            title = content.title.takeIf { content.description != null },
            icon = PlezyIcons.Download,
            action = content.actionLabel?.let { label -> { store.options[tab]?.resetFilters() } },
        )
        is DownloadsContent.Grid -> classicDownloadsGrid(store, openRoute, padding) {
            content.items.forEach { item -> classicDownloadCard(item, store, openRoute) }
        }
        is DownloadsContent.Sections -> classicDownloadsGrid(store, openRoute, padding) {
            content.sections.forEach { section ->
                item(key = "section.${section.key}", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                        Text(section.title, style = MaterialTheme.typography.titleMedium)
                        section.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted) }
                    }
                }
                section.items.forEach { item -> classicDownloadCard(item, store, openRoute, section.key) }
            }
        }
        is DownloadsContent.Albums -> LazyColumn(Modifier.fillMaxSize(), rememberHeaderListState(), contentPadding = padding) {
            items(content.rows, key = { row -> if (row is MusicRow.Album) "album.${row.album.globalKey}" else (row as MusicRow.Track).item.globalKey }) { row ->
                when (row) {
                    is MusicRow.Album -> ClassicAlbumHeader(row.album, row.artworkPath ?: store.artworkOf(row.album), openRoute)
                    is MusicRow.Track -> ClassicTrackRow(row.item, { app.musicScreens.playDownloaded(row.tracks, row.index, true) })
                }
            }
        }
        is DownloadsContent.Tracks -> LazyColumn(Modifier.fillMaxSize(), rememberHeaderListState(), contentPadding = padding) {
            items(content.tracks.size, key = { content.tracks[it].globalKey }) { index ->
                ClassicTrackRow(content.tracks[index], { app.musicScreens.playDownloaded(content.tracks, index, false) }, showAlbum = true)
            }
        }
    }
}

/** A track row: its number, its title over its artist (and album), its length. */
@Composable
private fun ClassicTrackRow(track: MediaItem, onClick: () -> Unit, showAlbum: Boolean = false) {
    PlezySurface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        grows = false,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(track.trackNumber?.toString().orEmpty(), style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1, modifier = Modifier.widthIn(min = 24.dp))
            Column(Modifier.weight(1f)) {
                Text(track.displayTitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = if (showAlbum) listOfNotNull(track.trackArtistTitle, track.albumTitle).joinToString(" · ") else track.trackArtistTitle
                detail?.takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            track.durationMs?.let { Text(classicFormatDuration(it), style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted) }
        }
    }
}

/** An album's header: its artwork, title and show. */
@Composable
private fun ClassicAlbumHeader(album: MediaItem, artworkPath: String?, openRoute: (MediaItem) -> Unit) {
    PlezySurface(
        onClick = { openRoute(album) },
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        grows = false,
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CardArtwork(
                MediaCardUi(album.globalKey, album.displayTitle, null, CardShape.SQUARE, placeholder = PlaceholderKind.ALBUM, artwork = Artwork.fixed(artworkPath)),
                Modifier.size(CLASSIC_ALBUM_ART),
            )
            Column(Modifier.weight(1f)) {
                Text(album.displayTitle, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                listOfNotNull(album.parentTitle, album.year?.toString()).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1)
                }
            }
        }
    }
}

/** The classic grid, always posters (the view mode is ignored — an accepted P3b deviation); [body] fills it. */
@Composable
private fun classicDownloadsGrid(store: DownloadsStore, openRoute: (MediaItem) -> Unit, padding: PaddingValues, body: LazyGridScope.() -> Unit) {
    val appearance = LocalAppearance.current
    LazyVerticalGrid(
        columns = mediaGridCells(CardShape.POSTER, appearance),
        state = rememberHeaderGridState(),
        contentPadding = padding,
        horizontalArrangement = Arrangement.spacedBy(LocalPlezyDimens.current.gutter),
        verticalArrangement = Arrangement.spacedBy(LocalPlezyDimens.current.gutter),
        modifier = Modifier.fillMaxSize(),
        content = body,
    )
}

private fun LazyGridScope.classicDownloadCard(item: MediaItem, store: DownloadsStore, openRoute: (MediaItem) -> Unit, keyPrefix: String = "") {
    item(key = "$keyPrefix/${item.globalKey}") {
        var menu by remember { mutableStateOf(false) }
        val folder = item.isDownloadsFolder
        Box {
            PosterCard(
                store.card(item),
                onClick = { openRoute(item) },
                modifier = Modifier.fillMaxWidth(),
                onLongClick = if (folder) ({ menu = true }) else null,
            )
            if (folder) {
                ItemMenu(
                    menu,
                    onDismiss = { menu = false },
                    entries = downloadsFolderMenuEntries(item).map { entry ->
                        ItemMenuEntry(entry.label, probe = entry.id, destructive = entry.destructive) { store.performFolder(item, entry) }
                    },
                    probe = "classic.downloads.folderMenu",
                    title = item.displayTitle,
                    media = true,
                    contentTitle = true,
                )
            }
        }
    }
}

/** The offline screen a downloaded [item] opens on ([downloadedScreen] is internal to ui-compose; this is its classic copy). */
private fun classicDownloadedScreen(item: MediaItem): Route? {
    val serverId = item.serverId?.let { ServerId.tryParse(it) } ?: return null
    return when (item.kind) {
        MediaKind.MOVIE, MediaKind.SHOW, MediaKind.SEASON -> Route.MediaDetail(serverId, item.id, offline = true)
        MediaKind.COLLECTION -> Route.CollectionDetail(serverId, item.id, offline = true)
        else -> null
    }
}

private fun classicFormatDuration(ms: Long): String {
    val seconds = ms / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

/** A downloaded album's header artwork. */
private val CLASSIC_ALBUM_ART = 120.dp
