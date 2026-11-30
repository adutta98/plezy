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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.presentation.browse.HubUi
import com.edde746.plezy.presentation.browse.LoadState
import com.edde746.plezy.presentation.browse.MediaCardUi
import com.edde746.plezy.presentation.home.HomeStore
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.app.RouteContent
import com.edde746.plezy.ui.components.EmptyState
import com.edde746.plezy.ui.components.ErrorState
import com.edde746.plezy.ui.components.HeaderHeight
import com.edde746.plezy.ui.components.LoadingShelf
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PosterCard
import com.edde746.plezy.ui.components.SeeAllCard
import com.edde746.plezy.ui.components.SectionTitle
import com.edde746.plezy.ui.components.ShelfRow
import com.edde746.plezy.ui.components.TimedToast
import com.edde746.plezy.ui.components.vector
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * Home as 2.26 drew it (`discover_screen.dart`): a plain app bar (the app name, Search and Refresh as its actions)
 * over the rows in 2.26's order — Continue Watching first, then the servers' hubs — each a shelf headed by the hub's
 * icon, its title and its server ([ShelfRow], [PosterCard], [SeeAllCard]: the mapping doc's primitives). Like 2.26's
 * mobile layout every row ends in the View All card, on any device; while the hubs load it shows the three skeleton
 * shelves. The hero carousel (2.26's `showHeroSection`, the mapping's PART) is not ported yet, so Continue Watching
 * always rides the top as a shelf, as it does on 2.26 with the hero off. Content comes from 3.0's [HomeStore].
 * Anything else keeps 3.0's own screen ([RouteContent]).
 */
@Composable
fun ClassicHome(app: AppSession, route: Route) {
    val store = app.home(route)
    if (store == null) {
        RouteContent(app, route)
        return
    }
    val state by store.state.collectAsState()
    val refreshing by store.refreshing.collectAsState()
    val dimens = LocalPlezyDimens.current
    Column(Modifier.fillMaxSize()) {
        // 2.26's mobile app bar: the Plezy name, with Search as its action (the profile menu and server-activity
        // button are the UserMenu/ServerTasks rows, not scheduled yet).
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(T.app.name, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.weight(1f))
            if (refreshing) Icon(PlezyIcons.Refresh, contentDescription = null, Modifier.size(20.dp), tint = PlezyColors.TextMuted)
            PlezyIconButton(PlezyIcons.Search, T.common.search, onClick = { app.navigator.navigate(Route.Search) })
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = dimens.sectionSpacing),
                verticalArrangement = Arrangement.spacedBy(dimens.sectionSpacing),
            ) {
                val cw = state.continueWatching
                when {
                    cw != null -> item(key = "cw") { ClassicHubRow(cw, { store.open(cw.id, it.id) }, { store.menu(cw.id, it.id) }, { store.openHub(cw.id) }) }
                    state.load == LoadState.LOADING -> items(LOADING_SHELVES, key = { index -> "loading$index" }) {
                        LoadingShelf(T.discover.continueWatching, shape = state.loadingShape)
                    }
                }
                when (state.load) {
                    LoadState.ERROR -> item(key = "state") {
                        ErrorState(state.error.orEmpty(), Modifier.fillParentMaxHeight(0.6f), onRetry = store::retry)
                    }
                    LoadState.EMPTY -> item(key = "state") {
                        EmptyState(
                            T.discover.addMediaToLibraries,
                            Modifier.fillParentMaxHeight(0.6f),
                            title = T.discover.noContentAvailable,
                        )
                    }
                    else -> {
                        itemsIndexed(state.hubs, key = { _, hub -> hub.id }, contentType = { _, _ -> "shelf" }) { _, hub ->
                            ClassicHubRow(hub, { store.open(hub.id, it.id) }, { store.menu(hub.id, it.id) }, { store.openHub(hub.id) })
                        }
                        if (state.hubsLoading) items(LOADING_SHELVES, key = { index -> "hubs-loading$index" }) { LoadingShelf("") }
                    }
                }
            }
            state.message?.let {
                TimedToast(it, "classic.home.message", store::messageShown, Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        }
    }
}

/**
 * One hub as 2.26's HubSection: the heading carries the hub's icon before its title (3.0's [HubRow] heading has none),
 * the server after it, and the row ends in [SeeAllCard] wherever it has more — on 2.26's phone layout the card is the
 * row's only View All, whatever the device. Shared by the classic Home and Libraries' Recommended tab.
 */
@Composable
internal fun ClassicHubRow(
    hub: HubUi,
    onOpen: (MediaCardUi) -> Unit,
    onMenu: (MediaCardUi) -> Unit,
    onViewAll: (() -> Unit)?,
) {
    val viewAll = if (hub.more) onViewAll else null
    ShelfRow(
        title = hub.title,
        items = hub.items,
        key = { it.id },
        header = {
            Row(
                Modifier.fillMaxWidth().height(HeaderHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(hub.icon.vector, contentDescription = null, Modifier.size(20.dp), tint = PlezyColors.TextMuted)
                SectionTitle(hub.title, Modifier.weight(1f, fill = false))
                hub.serverName?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = PlezyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                hub.totalResults?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = PlezyColors.TextMuted, maxLines = 1)
                }
            }
        },
        end = viewAll?.let { open -> { SeeAllCard(hub.shape, open) } },
    ) { _, card ->
        PosterCard(
            card,
            onClick = { onOpen(card) },
            shape = hub.shape,
            onLongClick = { onMenu(card) },
        )
    }
}

/** Skeleton shelves while the rows load, as 2.26's loading state. */
private const val LOADING_SHELVES = 3
