package com.edde746.plezy.classic

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.image.Artwork
import com.edde746.plezy.image.ImageKind
import com.edde746.plezy.model.MediaHub
import com.edde746.plezy.model.MediaItem
import com.edde746.plezy.model.ServerId
import com.edde746.plezy.presentation.browse.HubUi
import com.edde746.plezy.presentation.browse.MediaCardUi
import com.edde746.plezy.presentation.browse.PlaceholderKind
import com.edde746.plezy.presentation.layout.CardShape
import com.edde746.plezy.presentation.livetv.LiveTvAction
import com.edde746.plezy.presentation.livetv.LiveTvActionUi
import com.edde746.plezy.presentation.livetv.LiveTvBody
import com.edde746.plezy.presentation.livetv.LiveTvMessage
import com.edde746.plezy.presentation.livetv.LiveTvStore
import com.edde746.plezy.presentation.livetv.LiveTvTab
import com.edde746.plezy.presentation.livetv.LiveTvUiState
import com.edde746.plezy.presentation.livetv.recordings.GrabRow
import com.edde746.plezy.presentation.livetv.recordings.RecordingsBody
import com.edde746.plezy.presentation.livetv.recordings.RecordingsStore
import com.edde746.plezy.presentation.livetv.recordings.RuleAction
import com.edde746.plezy.presentation.livetv.whatson.WhatsOnStore
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.components.ButtonStyle
import com.edde746.plezy.ui.components.EmptyState
import com.edde746.plezy.ui.components.ErrorState
import com.edde746.plezy.ui.components.GroupHeader
import com.edde746.plezy.ui.components.GroupRow
import com.edde746.plezy.ui.components.HubRow
import com.edde746.plezy.ui.components.ItemMenu
import com.edde746.plezy.ui.components.ItemMenuEntry
import com.edde746.plezy.ui.components.LoadingState
import com.edde746.plezy.ui.components.PlezyButton
import com.edde746.plezy.ui.components.PlezyChip
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PlezySurface
import com.edde746.plezy.ui.components.RowGroup
import com.edde746.plezy.ui.components.TimedToast
import com.edde746.plezy.ui.components.groupShape
import com.edde746.plezy.ui.components.menuGestures
import com.edde746.plezy.ui.components.rememberHeaderListState
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.LocalAppearance
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors
import kotlin.time.TimeSource

/**
 * Live TV as 2.26 drew it (`screens/livetv/live_tv_screen.dart`): the title row with the tab's actions at its end, the
 * tab chips under it, and the selected tab below — the guide ([ClassicGuideTab]), What's On as shelves of posters and
 * the Scheduled list of recordings and rules. Every action runs through 3.0's [LiveTvStore] and its per-tab stores;
 * the sheets (search, details, record options, reorder favourites) are the classic ones in this package. There is no
 * D-pad wiring: taps and long presses only.
 */
@Composable
fun ClassicLiveTv(app: AppSession) {
    val clock24 = classicUse24HourClock()
    val stores = remember(app) { app.liveTv(Route.LiveTv, clock24) } ?: return
    LaunchedEffect(clock24) { stores.setUse24HourClock(clock24) }
    DisposableEffect(stores) {
        stores.screen.setShown(true)
        onDispose { stores.screen.setShown(false) }
    }
    val store = stores.screen
    val ui by store.state.collectAsState()
    val details by stores.details.collectAsState()
    val whatsOn by stores.whatsOn.state.collectAsState()
    val recordings by stores.recordings.state.collectAsState()
    val artwork = remember(app) { { serverId: String?, path: String?, kind: ImageKind -> classicLiveTvArtwork(app, serverId, path, kind) } }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        // 2.26's app bar: the title with the tab's actions (search, the favourites filter, reorder favourites,
        // re-evaluate rules, refresh) at its end.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(ui.title, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            ClassicLiveTvActions(ui.actions, store)
        }
        if (ui.body == LiveTvBody.Tabs || ui.body == LiveTvBody.Loading) {
            val tabRow = rememberLazyListState()
            LazyRow(
                state = tabRow,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ui.tabs, key = { it.tab }) { tab ->
                    PlezyChip(tab.label, selected = tab.tab == ui.selectedTab, onClick = { store.selectTab(tab.tab) }, tab = true)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val body = ui.body) {
                LiveTvBody.Loading -> LoadingState()
                is LiveTvBody.Failed -> ErrorState(body.message, onRetry = store::retry, retryLabel = body.retryLabel)
                is LiveTvBody.Empty -> EmptyState(body.message, icon = PlezyIcons.LiveTv)
                LiveTvBody.Tabs -> when (ui.selectedTab) {
                    LiveTvTab.GUIDE -> {
                        val noChannels = ui.guideEmpty
                        val empty = ui.favoritesEmpty
                        when {
                            noChannels != null -> EmptyState(noChannels, icon = PlezyIcons.LiveTv)
                            empty != null -> EmptyState(empty.hint, title = empty.title, icon = PlezyIcons.StarBorder) {
                                PlezyButton(empty.actionLabel, { store.showAllChannels(false) }, style = ButtonStyle.PRIMARY, icon = PlezyIcons.ListAll)
                            }
                            else -> ClassicGuideTab(
                                stores.guide,
                                logo = { artwork(it.serverId, it.thumb, ImageKind.THUMB) },
                            )
                        }
                    }
                    LiveTvTab.WHATS_ON -> ClassicWhatsOnTab(stores.whatsOn, artwork)
                    LiveTvTab.RECORDINGS -> ClassicRecordingsTab(stores.recordings)
                }
            }
        }
    }
    // The stores' snackbars, the first pending one at a time.
    ClassicLiveTvMessages(
        listOf(
            ui.message to store::messageShown,
            whatsOn.message to stores.whatsOn::messageShown,
            recordings.message to stores.recordings::messageShown,
        ),
        Modifier.align(Alignment.BottomCenter),
    )
    }

    ui.search?.let { ClassicGuideSearchSheet(it, store) { serverId, thumb -> artwork(serverId, thumb, ImageKind.THUMB) } }
    ui.reorder?.let { ClassicReorderFavoritesSheet(it, store) { serverId, thumb -> artwork(serverId, thumb, ImageKind.THUMB) } }
    details?.let { ClassicProgramDetailsSheet(it, stores::closeDetails) }
}

/** The tab's actions at the header row's end. */
@Composable
private fun ClassicLiveTvActions(actions: List<LiveTvActionUi>, store: LiveTvStore) {
    actions.forEach { action ->
        val (icon, selected) = when (action.action) {
            LiveTvAction.SEARCH -> PlezyIcons.Search to false
            LiveTvAction.FAVORITES_FILTER -> (if (action.active) PlezyIcons.Star else PlezyIcons.StarBorder) to action.active
            LiveTvAction.REORDER_FAVORITES -> PlezyIcons.SwapVert to false
            LiveTvAction.PROCESS_RULES -> PlezyIcons.FlashOn to false
            LiveTvAction.REFRESH -> PlezyIcons.Refresh to false
        }
        PlezyIconButton(icon, action.label, { store.perform(action.action) }, selected = selected)
    }
}

/** What's On: the servers' discover hubs as shelves of posters; a tap tunes an airing, a long press opens details. */
@Composable
private fun ClassicWhatsOnTab(store: WhatsOnStore, artwork: (serverId: String?, path: String?, kind: ImageKind) -> Artwork?) {
    val state by store.state.collectAsState()
    when {
        state.loading -> LoadingState()
        state.emptyText != null -> EmptyState(state.emptyText.orEmpty(), icon = PlezyIcons.LiveTv)
        else -> {
            val hubs = remember(state.hubs) { state.hubs.map { it.toClassicHubUi(artwork) } }
            val appearance = LocalAppearance.current
            LazyColumn(Modifier.fillMaxSize(), rememberHeaderListState(), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(hubs, key = { it.id }) { hub ->
                    HubRow(hub, appearance, Modifier.padding(bottom = 8.dp), cardModifier = { card ->
                        val index = card.id.substringAfterLast('/').toInt()
                        Modifier.classicCardActions({ store.tap(hub.id, index) }, { store.longPress(hub.id, index) })
                    })
                }
            }
        }
    }
    state.details?.let { ClassicProgramDetailsSheet(it, store::closeDetails) }
}

/** [this] hub's items as poster cards: an episode shows its series' poster and title, the episode under it. */
private fun MediaHub.toClassicHubUi(artwork: (serverId: String?, path: String?, kind: ImageKind) -> Artwork?): HubUi =
    HubUi(
        id = id,
        title = title,
        items = items.mapIndexed { index, item -> item.toClassicCard("$id/$index", artwork) },
        shape = CardShape.POSTER,
    )

private fun MediaItem.toClassicCard(id: String, artwork: (serverId: String?, path: String?, kind: ImageKind) -> Artwork?): MediaCardUi {
    val series = grandparentTitle
    return MediaCardUi(
        id = id,
        title = series ?: displayTitle,
        caption = if (series != null) displayTitle else null,
        shape = CardShape.POSTER,
        placeholder = if (series != null || isShow) PlaceholderKind.SHOW else PlaceholderKind.MOVIE,
        artwork = artwork(serverId, grandparentThumbPath ?: thumbPath, ImageKind.POSTER),
    )
}

/** A card's taps: a tap runs [onTap], a long press or a secondary click runs [onLongPress]. */
@Composable
private fun Modifier.classicCardActions(onTap: () -> Unit, onLongPress: () -> Unit): Modifier {
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLongPress)
    return this
        .menuGestures { long() }
        .pointerInput(Unit) { detectTapGestures(onTap = { tap() }, onLongPress = { long() }) }
}

/** Scheduled: the upcoming recordings and the recording rules; a recording asks to cancel, a rule offers Edit/Delete. */
@Composable
private fun ClassicRecordingsTab(store: RecordingsStore) {
    val state by store.state.collectAsState()
    when (val body = state.body) {
        RecordingsBody.Loading -> LoadingState()
        is RecordingsBody.Empty -> EmptyState(body.text, icon = PlezyIcons.Record)
        is RecordingsBody.Lists -> LazyColumn(
            Modifier.fillMaxSize(),
            rememberHeaderListState(),
            contentPadding = PaddingValues(start = LocalPlezyDimens.current.screenPadding, end = LocalPlezyDimens.current.screenPadding, bottom = 8.dp, top = 8.dp),
        ) {
            if (body.grabs.isNotEmpty()) {
                item(key = "grabsHeader") { GroupHeader(state.scheduledTitle) }
                item(key = "grabs") {
                    RowGroup {
                        body.grabs.forEachIndexed { index, grab ->
                            ClassicGrabTile(grab, groupShape(index, body.grabs.size)) { store.tapGrab(grab.id) }
                        }
                    }
                }
            }
            if (body.rules.isNotEmpty()) {
                item(key = "rulesHeader") { GroupHeader(state.rulesTitle) }
                item(key = "rules") {
                    RowGroup {
                        body.rules.forEachIndexed { index, rule ->
                            Box {
                                GroupRow(
                                    rule.title,
                                    onClick = { store.tapRule(rule.id) },
                                    shape = groupShape(index, body.rules.size),
                                    subtitle = rule.subtitle,
                                )
                                val menu = state.ruleMenu
                                if (menu != null) {
                                    ItemMenu(
                                        expanded = true,
                                        onDismiss = { store.chooseRuleAction(null) },
                                        entries = menu.actions.map { action ->
                                            ItemMenuEntry(
                                                action.label,
                                                destructive = action.action == RuleAction.DELETE,
                                                icon = if (action.action == RuleAction.DELETE) PlezyIcons.Delete else PlezyIcons.Edit,
                                            ) { store.chooseRuleAction(action.action) }
                                        },
                                        probe = "classic.liveTv.ruleMenu",
                                        title = menu.title,
                                        contentTitle = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    state.confirmation?.let {
        com.edde746.plezy.ui.components.ConfirmDialog(it.title, it.message, it.confirmText, store::confirm, store::dismissConfirmation, "classic.liveTv.confirm")
    }
    state.recordOptions?.let { ClassicRecordOptionsSheet(it) }
}

@Composable
private fun ClassicGrabTile(grab: GrabRow, shape: androidx.compose.ui.graphics.Shape, onClick: () -> Unit) {
    PlezySurface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = shape, color = if (grab.recording) PlezyColors.SurfaceHighest else PlezyColors.SurfaceHigh, grows = false) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ClassicRowText(grab.title, grab.subtitle.takeIf { it.isNotEmpty() }, Modifier.weight(1f))
            grab.pill?.let { ClassicStatusPill(it, if (grab.failed) PlezyColors.Error else PlezyColors.Live) }
        }
    }
}

/** A title over its muted [subtitle], as the settings rows set it. */
@Composable
internal fun ClassicRowText(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(modifier) {
        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
    }
}

/** The stores' snackbars, the first pending one at a time. */
@Composable
private fun ClassicLiveTvMessages(messages: List<Pair<LiveTvMessage?, () -> Unit>>, modifier: Modifier) {
    val (message, shown) = messages.firstOrNull { it.first != null } ?: return
    TimedToast(message!!.text, "classic.liveTv.message", shown, modifier.padding(bottom = LocalPlezyDimens.current.sectionSpacing), isError = message.isError)
}

/** A server's image [path] drawn as [kind]; null without a path or a connected server ([liveTvArtwork] is internal to ui-compose; this is its classic copy). */
private fun classicLiveTvArtwork(app: AppSession, serverId: String?, path: String?, kind: ImageKind): Artwork? =
    Artwork.of(ServerId.tryParse(serverId)?.let(app.servers.store::client), path, kind)

/** The system's clock format: the guide's times follow it, as 3.0's [com.edde746.plezy.ui.components.use24HourClock]. */
@Composable
private fun classicUse24HourClock(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
}

