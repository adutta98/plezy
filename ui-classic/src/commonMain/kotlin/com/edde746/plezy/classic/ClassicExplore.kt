package com.edde746.plezy.classic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.catalog.CatalogSourceId
import com.edde746.plezy.catalog.catalogItem
import com.edde746.plezy.model.MediaItem
import com.edde746.plezy.presentation.browse.MediaCardUi
import com.edde746.plezy.presentation.layout.CardShape
import com.edde746.plezy.presentation.explore.CatalogSearchBody
import com.edde746.plezy.presentation.explore.ExploreBody
import com.edde746.plezy.presentation.explore.toCatalogCard
import com.edde746.plezy.presentation.explore.toHubUi
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.app.RouteContent
import com.edde746.plezy.ui.catalog.CatalogCardActions
import com.edde746.plezy.ui.catalog.CatalogMenuHost
import com.edde746.plezy.ui.catalog.CatalogMenuState
import com.edde746.plezy.ui.catalog.rememberCatalogCardActions
import com.edde746.plezy.ui.components.EmptyState
import com.edde746.plezy.ui.components.ErrorState
import com.edde746.plezy.ui.components.FilterChip
import com.edde746.plezy.ui.components.LoadingShelf
import com.edde746.plezy.ui.components.LoadingState
import com.edde746.plezy.ui.components.MenuChip
import com.edde746.plezy.ui.components.MenuChoice
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PosterCard
import com.edde746.plezy.ui.components.TimedToast
import com.edde746.plezy.ui.components.mediaGridCells
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.LocalAppearance
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * Explore as 2.26 drew it (`explore_screen.dart`, touch layout): the active source's name as the app-bar title, the
 * source switcher (a dropdown menu button, shown from two sources up) and Refresh as its actions, the inline search
 * field under the bar, and the source's shelves below as the classic hub rows ([ClassicHubRow]). A live query replaces
 * the shelves with the source's results in a poster grid, as 2.26's inline search did. Everything runs through 3.0's
 * [ExploreStore] and the catalog card actions ([rememberCatalogCardActions]: a card opens its title, a long press
 * opens the same catalog menu). Deviations: the TV toolbar and pull-to-refresh are 3.0's own chrome and not part of the
 * classic phone layout; the switcher's chips carry no source logos (2.26's `catalog_source_logo` widget has no 3.0
 * component to reuse).
 */
@Composable
fun ClassicExplore(app: AppSession, route: Route) {
    val store = app.explore(route)
    if (store == null) {
        RouteContent(app, route)
        return
    }
    val state by store.state.collectAsState()
    LaunchedEffect(store) { store.ensureFresh() }
    val actions = rememberCatalogCardActions(app)
    val menu = remember { CatalogMenuState() }
    var message by remember { mutableStateOf<String?>(null) }
    val dimens = LocalPlezyDimens.current
    val appearance = LocalAppearance.current
    val density = LocalDensity.current
    val posterPx = with(density) { CLASSIC_POSTER_WIDTH.roundToPx() }
    val backdropPx = 0
    val rows = (state.body as? ExploreBody.Rows)?.rows.orEmpty()
    val hubs = remember(rows, posterPx) { rows.map { it.toHubUi(posterPx, backdropPx) } }
    val shelfItems = remember(rows) { rows.flatMap { it.hub.items } }
    val openCard: (MediaCardUi) -> Unit = { card: MediaCardUi ->
        shelfItems.firstOrNull { it.id == card.id }?.catalogItem?.let { actions.open(it) }
    }
    val openMenu: (MediaCardUi) -> Unit = { card: MediaCardUi ->
        shelfItems.firstOrNull { it.id == card.id }?.catalogItem?.let { menu.open(it, card.id) }
    }
    CatalogMenuHostClassic(menu, actions, { message = it }) {
        Column(Modifier.fillMaxSize()) {
            // 2.26's app bar: the source's name, its switcher while there is more than one, and Refresh.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val active = state.sources.firstOrNull { it.selected }
                Text(state.title, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f))
                if (state.refreshing) Icon(PlezyIcons.Refresh, contentDescription = null, Modifier.size(20.dp), tint = PlezyColors.TextMuted)
                if (state.showsSwitcher) {
                    MenuChip(
                        FilterChip(T.explore.selectSource, active?.name ?: state.title),
                        choices = state.sources.map { source -> MenuChoice(source.name, source.selected) },
                        onPick = { store.selectSource(state.sources[it].id) },
                        probe = "classic.explore.switcher",
                    )
                }
                PlezyIconButton(PlezyIcons.Refresh, T.common.refresh, onClick = store::refresh)
            }
            // 2.26's touch builds keep the source's search field inline under the bar.
            ClassicSearchField(
                state.searchText,
                state.searchHint,
                onText = store::setSearchText,
                onSubmit = { store.submitSearch(); false },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val search = state.search
                when {
                    search != null -> ClassicCatalogSearch(search, actions, menu, posterPx, store::submitSearch)
                    else -> when (val body = state.body) {
                        ExploreBody.Loading -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp)) {
                            items(CLASSIC_LOADING_SHELVES, key = { index -> "loading$index" }) { LoadingShelf("") }
                        }
                        is ExploreBody.Failed -> ErrorState(body.text, onRetry = store::retry)
                        is ExploreBody.Empty -> EmptyState(body.text)
                        is ExploreBody.Rows -> LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = dimens.sectionSpacing),
                            verticalArrangement = Arrangement.spacedBy(dimens.sectionSpacing),
                        ) {
                            itemsIndexed(rows, key = { _, row -> row.hub.id }, contentType = { _, _ -> "shelf" }) { index, row ->
                                ClassicHubRow(
                                    hubs[index],
                                    onOpen = openCard,
                                    onMenu = openMenu,
                                    onViewAll = { app.navigator.navigate(Route.ExploreRow(row.hub.id, row.hub.title)) },
                                )
                            }
                        }
                    }
                }
            }
        }
        message?.let { text ->
            TimedToast(text, "classic.explore.message", onShown = { message = null }, Modifier.align(Alignment.BottomCenter).padding(bottom = dimens.sectionSpacing))
        }
    }
}

/** The catalog source's answer to a live query: its titles in the classic poster grid; loading, failure and empty in its place. */
@Composable
private fun ClassicCatalogSearch(body: CatalogSearchBody, actions: CatalogCardActions, menu: CatalogMenuState, posterPx: Int, retry: () -> Unit) {
    when (body) {
        is CatalogSearchBody.Idle -> LoadingState()
        CatalogSearchBody.Loading -> LoadingState()
        is CatalogSearchBody.Failed -> ErrorState(body.text, onRetry = retry)
        is CatalogSearchBody.Empty -> EmptyState(body.text, icon = PlezyIcons.Search)
        is CatalogSearchBody.Results -> {
            val appearance = LocalAppearance.current
            val cards = remember(body.items, posterPx) { body.items.mapNotNull { item -> item.toCatalogCard(posterPx, 0)?.let { Pair(it, item) } } }
            LazyVerticalGrid(
                columns = mediaGridCells(CardShape.POSTER, appearance),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(LocalPlezyDimens.current.gutter),
                verticalArrangement = Arrangement.spacedBy(LocalPlezyDimens.current.gutter),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            ) {
                items(cards, key = { (_, item) -> item.id }) { (card, item) ->
                    PosterCard(
                        card,
                        onClick = { item.catalogItem?.let { actions.open(it) } },
                        modifier = Modifier.fillMaxWidth(),
                        onLongClick = { item.catalogItem?.let { entry -> menu.open(entry, card.id) } },
                    )
                }
            }
        }
    }
}

/**
 * [CatalogMenuHost] without 3.0's Explore focus plumbing: the catalog card menu (watchlist, details) shared by the
 * classic Explore shelves and its search grid.
 */
@Composable
private fun CatalogMenuHostClassic(
    state: CatalogMenuState,
    actions: CatalogCardActions,
    onMessage: (String) -> Unit,
    content: @Composable BoxScope.() -> Unit,
) = CatalogMenuHost(state = state, actions = actions, onMessage = onMessage, modifier = Modifier.fillMaxSize(), content = content)

private val CLASSIC_POSTER_WIDTH = 200.dp

private val CLASSIC_LOADING_SHELVES = (0 until 4).toList()
