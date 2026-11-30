package com.edde746.plezy.classic

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edde746.plezy.image.Artwork
import com.edde746.plezy.livetv.LiveTvChannel
import com.edde746.plezy.presentation.browse.PlaceholderKind
import com.edde746.plezy.presentation.livetv.guide.GuideCellTone
import com.edde746.plezy.presentation.livetv.guide.GuideHorizontalScroll
import com.edde746.plezy.presentation.livetv.guide.GuideLayout
import com.edde746.plezy.presentation.livetv.guide.GuideMenu
import com.edde746.plezy.presentation.livetv.guide.GuideProgramCell
import com.edde746.plezy.presentation.livetv.guide.GuideRow
import com.edde746.plezy.presentation.livetv.guide.GuideStore
import com.edde746.plezy.presentation.livetv.guide.GuideTimeNavItem
import com.edde746.plezy.presentation.livetv.guide.GuideTiming
import com.edde746.plezy.presentation.livetv.guide.GuideUiState
import com.edde746.plezy.presentation.livetv.guide.guideBlockTextInset
import com.edde746.plezy.presentation.livetv.guide.guideBlockVisible
import com.edde746.plezy.presentation.livetv.guide.guideProgramScrollOffset
import com.edde746.plezy.presentation.livetv.guide.guideRowScrollOffset
import com.edde746.plezy.presentation.livetv.guide.guideScrollToNowOffset
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.components.ArtworkPlaceholder
import com.edde746.plezy.ui.components.ItemMenu
import com.edde746.plezy.ui.components.ItemMenuEntry
import com.edde746.plezy.ui.components.LoadingState
import com.edde746.plezy.ui.components.PlezyChip
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PlezySurface
import com.edde746.plezy.ui.components.menuGestures
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.image.LogoRecolour
import com.edde746.plezy.ui.image.RemoteImage
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors
import kotlin.math.roundToInt

/**
 * The Guide tab as 2.26 drew it (`screens/livetv/tabs/guide_tab.dart`): the time choices (the day chip with the
 * window's start time between two shift buttons), the time ruler over the channels — each a row of its airings laid out
 * on the window's time, the one on air a step lighter, a line at now — the channel column its logo, name and number.
 * Touch only: a tap on the channel tunes it, a tap on an airing opens its details (an airing on now tunes it), a long
 * press opens the channel's or the airing's menu. The airings scroll sideways under the ruler (a drag), the rows up and
 * down beside their channels; only the airings near the view are composed.
 *
 * @param logo a channel's logo; null without one (its placeholder shows).
 */
@Composable
internal fun ClassicGuideTab(
    guide: GuideStore,
    logo: (LiveTvChannel) -> Artwork?,
) {
    val state by guide.state.collectAsState()
    if (state.showsFullSpinner) {
        LoadingState()
        return
    }
    val scroll = remember { ClassicGuideScrollState() }
    val list = rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ClassicTimeChoices(state, guide)
            ClassicGuideGrid(state, guide, scroll, list, logo, Modifier.weight(1f))
        }
        if (state.showsReloadOverlay) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = GuideLayout.RELOAD_SCRIM_ALPHA.toFloat())), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(GuideLayout.RELOAD_SPINNER_SIZE.dp), strokeWidth = 3.dp)
            }
        }
    }
}

/**
 * The airings' sideways scroll in [GuideLayout] points, 0…[max] over a [viewport] as many points wide; [pxPerPoint] px
 * a point (a dp). The ruler, the airings and the now line read it while laying out and drawing.
 */
@Stable
private class ClassicGuideScrollState {
    var offset by mutableFloatStateOf(0f)
    var max by mutableFloatStateOf(0f)
    var viewport by mutableFloatStateOf(0f)
    var pxPerPoint = 1f

    val scrollable = ScrollableState { delta ->
        val before = offset
        offset = (offset + delta / pxPerPoint).coerceIn(0f, max)
        (offset - before) * pxPerPoint
    }
}

/** The choices row: two hours back, the day chip (the day picker) with the window's start time beside it, two hours on. */
@Composable
private fun ClassicTimeChoices(state: GuideUiState, guide: GuideStore) {
    val dimens = LocalPlezyDimens.current
    val unfocusable = Modifier.focusProperties { canFocus = false }
    Row(
        Modifier.fillMaxWidth().padding(start = dimens.screenPadding, end = dimens.screenPadding, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ClassicShiftButton(guide, GuideTimeNavItem.EARLIER, PlezyIcons.ChevronLeft, "−", unfocusable)
        Box {
            PlezyChip(
                state.dayLabel,
                selected = false,
                onClick = { guide.selectTimeNav(GuideTimeNavItem.DAY) },
                modifier = unfocusable,
                dropdown = true,
            )
            ClassicDayMenu(state.menu, guide)
        }
        ClassicShiftButton(guide, GuideTimeNavItem.LATER, PlezyIcons.ChevronRight, "+", unfocusable)
        state.timeLabel?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = PlezyColors.TextMuted, maxLines = 1) }
    }
}

/** ◀ or ▶ as a round button of a chip's height. */
@Composable
private fun ClassicShiftButton(guide: GuideStore, item: GuideTimeNavItem, icon: ImageVector, sign: String, modifier: Modifier) {
    PlezyIconButton(
        icon,
        sign + T.liveTv.durationHours(n = GuideLayout.SHIFT_HOURS.toString()),
        { guide.selectTimeNav(item) },
        modifier,
        size = LocalPlezyDimens.current.chipHeight,
    )
}

/** The day picker: "Now" and the days, then the picked day's time slots under a back entry. */
@Composable
private fun ClassicDayMenu(menu: GuideMenu?, guide: GuideStore) {
    val entries = when (menu) {
        is GuideMenu.Days -> menu.choices.map { choice ->
            ItemMenuEntry(choice.label, selected = choice.selected, keepsOpen = choice.epochDay != null) { guide.pickDay(choice) }
        }
        is GuideMenu.Slots -> listOf(ItemMenuEntry(menu.header, probe = "back", icon = PlezyIcons.ChevronLeft, keepsOpen = true, onClick = guide::backToDays)) +
            menu.slots.mapIndexed { index, slot -> ItemMenuEntry(slot.label, probe = "slot.$index") { guide.pickSlot(slot) } }
        null -> emptyList()
    }
    ItemMenu(menu != null, onDismiss = guide::dismissMenu, entries = entries, probe = "classic.guide.dayMenu", title = (menu as? GuideMenu.Slots)?.header)
}

@Composable
private fun ClassicGuideGrid(state: GuideUiState, guide: GuideStore, scroll: ClassicGuideScrollState, list: LazyListState, logo: (LiveTvChannel) -> Artwork?, modifier: Modifier) {
    val dimens = LocalPlezyDimens.current
    val density = LocalDensity.current
    scroll.pxPerPoint = with(density) { 1.dp.toPx() }
    val channelWidth = GuideLayout.CHANNEL_COLUMN_WIDTH.dp
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(horizontal = dimens.screenPadding)
            .clipToBounds()
            .scrollable(scroll.scrollable, Orientation.Horizontal, reverseDirection = true),
    ) {
        val viewport = (maxWidth - channelWidth).value.coerceAtLeast(0f)
        scroll.viewport = viewport
        scroll.max = (GuideLayout.GRID_WIDTH.toFloat() - viewport).coerceAtLeast(0f)
        if (scroll.offset > scroll.max) scroll.offset = scroll.max
        ClassicPerformScroll(state, scroll, list)
        // The store names what is in view (the day pill and the time beside it); after the scroll asked for, so the
        // window's opening scroll is what it hears first.
        LaunchedEffect(guide) {
            snapshotFlow { scroll.offset to scroll.viewport }.collect { (start, width) -> if (width > 0f) guide.setView(start.toDouble(), width.toDouble()) }
        }
        Column(Modifier.fillMaxSize()) {
            ClassicRuler(state, scroll, channelWidth)
            LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = dimens.sectionSpacing)) {
                itemsIndexed(state.rows, key = { index, row -> classicRowKey(index, row) }) { _, row ->
                    when (row) {
                        is GuideRow.SourceHeader -> ClassicSourceHeaderRow(row.label)
                        is GuideRow.Channel -> ClassicChannelRow(state, row, guide, scroll, channelWidth, logo)
                    }
                }
            }
        }
    }
}

private fun classicRowKey(index: Int, row: GuideRow): String = when (row) {
    is GuideRow.SourceHeader -> "header:$index"
    is GuideRow.Channel -> "channel:${row.channelIndex}"
}

/** Performs each scroll the store asks for once: the row into view (animated), the window sideways (at once). */
@Composable
private fun ClassicPerformScroll(state: GuideUiState, scroll: ClassicGuideScrollState, list: LazyListState) {
    val request = state.scroll ?: return
    val density = LocalDensity.current
    val ready = scroll.viewport > 0f
    LaunchedEffect(request.id, ready) {
        if (!ready) return@LaunchedEffect
        when (val horizontal = request.horizontal) {
            is GuideHorizontalScroll.ToNow -> scroll.offset = guideScrollToNowOffset(horizontal.nowOffset, scroll.viewport.toDouble(), scroll.max.toDouble()).toFloat()
            is GuideHorizontalScroll.ToProgram ->
                guideProgramScrollOffset(horizontal.left, scroll.offset.toDouble(), scroll.viewport.toDouble(), scroll.max.toDouble())?.let { scroll.offset = it.toFloat() }
            null -> Unit
        }
        val rowTop = request.rowTop ?: return@LaunchedEffect
        val rows = state.rows
        val info = list.layoutInfo
        val viewportHeight = with(density) { info.viewportSize.height.toDp().value.toDouble() }
        val top = rows.take(list.firstVisibleItemIndex).sumOf { it.height } + with(density) { list.firstVisibleItemScrollOffset.toDp().value.toDouble() }
        val target = guideRowScrollOffset(rowTop, top, viewportHeight, state.contentHeight - viewportHeight) ?: return@LaunchedEffect
        val by = with(density) { (target - top).toFloat().dp.toPx() }
        list.animateScrollBy(by, tween(GuideLayout.VERTICAL_SCROLL_MILLIS, easing = EaseOut))
    }
}

/** The half hours' times over the airings, moving with them; a time never drawn cut. */
@Composable
private fun ClassicRuler(state: GuideUiState, scroll: ClassicGuideScrollState, channelWidth: Dp) {
    Row(Modifier.fillMaxWidth().height(RULER_HEIGHT)) {
        Spacer(Modifier.width(channelWidth))
        Layout(
            content = {
                state.timeMarks.forEach { mark ->
                    Text(mark.label, style = MaterialTheme.typography.labelMedium, color = PlezyColors.TextMuted, maxLines = 1)
                }
            },
            modifier = Modifier.weight(1f).fillMaxHeight().clipToBounds(),
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(Constraints()) }
            val gap = RULER_GAP.roundToPx()
            layout(constraints.maxWidth, constraints.maxHeight) {
                val start = scroll.offset
                val marks = state.timeMarks
                fun at(i: Int) = ((marks[i].left - start) * scroll.pxPerPoint).toFloat()
                placeables.forEachIndexed { i, placeable ->
                    val x = classicRulerLabelX(at(i), if (i < marks.lastIndex) at(i + 1) else Float.MAX_VALUE, placeable.width, gap) ?: return@forEachIndexed
                    if (x < constraints.maxWidth) placeable.place(x.roundToInt(), (constraints.maxHeight - placeable.height) / 2)
                }
            }
        }
    }
}

/** Where a ruler time [width] px wide is drawn: at its mark, or whole at the start until the next comes close. */
private fun classicRulerLabelX(mark: Float, next: Float, width: Int, gap: Int): Float? = when {
    mark >= 0f -> mark
    next - width - gap >= 0f -> 0f
    else -> null
}

/** A source's header: its server and lineup across the row. */
@Composable
private fun ClassicSourceHeaderRow(label: String) {
    Box(Modifier.fillMaxWidth().height(GuideLayout.SOURCE_HEADER_ROW_HEIGHT.dp), contentAlignment = Alignment.CenterStart) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = PlezyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A channel: its cell (logo, number and name, a star for a favourite), then its airings near the view on the time. */
@Composable
private fun ClassicChannelRow(state: GuideUiState, row: GuideRow.Channel, guide: GuideStore, scroll: ClassicGuideScrollState, channelWidth: Dp, logo: (LiveTvChannel) -> Artwork?) {
    val index = row.channelIndex
    Row(
        Modifier.fillMaxWidth().height(GuideLayout.ROW_HEIGHT.dp).padding(vertical = CELL_GAP / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ClassicChannelCell(row, state.channelMenu == index, logo(row.channel), channelWidth, guide)
        if (row.programs.isEmpty()) {
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(MaterialTheme.shapes.small).background(PlezyColors.SurfaceHigh).padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(T.liveTv.noPrograms, style = MaterialTheme.typography.bodyMedium, color = PlezyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            return@Row
        }
        // Only the airings near the view (a slot of overscan each side); a scroll composes the row again only as an
        // airing comes in or leaves.
        val visible by remember(row) {
            derivedStateOf {
                row.programs.filter { cell -> guideBlockVisible(cell.left, cell.width, scroll.offset.toDouble(), scroll.viewport.toDouble()) }
            }
        }
        val shown = visible
        val nowOffset = state.nowOffset
        val primary = MaterialTheme.colorScheme.primary
        Layout(
            content = {
                for (cell in shown) {
                    key(cell.program) { ClassicProgramCell(row, cell, state.tone(row, cell), guide, scroll, nowOffset) }
                }
            },
            modifier = Modifier.weight(1f).fillMaxHeight().clipToBounds().drawBehind {
                // A line at now behind the airings: it shows between them; the one on air draws its own part.
                val now = nowOffset ?: return@drawBehind
                val x = ((now - scroll.offset) * scroll.pxPerPoint).toFloat()
                if (x in 0f..size.width) drawLine(primary, Offset(x, 0f), Offset(x, size.height), strokeWidth = NOW_LINE.toPx())
            },
        ) { measurables, constraints ->
            val gap = CELL_GAP.roundToPx()
            val placeables = measurables.mapIndexed { n, measurable ->
                val width = (shown[n].width * scroll.pxPerPoint).roundToInt() - gap
                measurable.measure(Constraints.fixed(width.coerceAtLeast(gap), constraints.maxHeight))
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                val start = scroll.offset
                placeables.forEachIndexed { n, placeable -> placeable.place(((shown[n].left - start) * scroll.pxPerPoint).roundToInt(), 0) }
            }
        }
    }
}

/** A channel's cell: a click tunes to it; a long press or a secondary click opens its menu. */
@Composable
private fun ClassicChannelCell(row: GuideRow.Channel, menuOpen: Boolean, logo: Artwork?, channelWidth: Dp, guide: GuideStore) {
    val index = row.channelIndex
    val channel = row.channel
    Box(Modifier.width(channelWidth).fillMaxHeight().padding(end = 10.dp)) {
        PlezySurface(
            onClick = { guide.tapChannel(index) },
            modifier = Modifier
                .fillMaxSize()
                .focusProperties { canFocus = false }
                .menuGestures { guide.openChannelMenu(index) }
                .semantics { contentDescription = channel.displayName },
            shape = MaterialTheme.shapes.small,
            color = Color.Transparent,
            onLongClick = { guide.openChannelMenu(index) },
            contentAlignment = Alignment.CenterStart,
            grows = false,
        ) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClassicChannelLogo(logo, Modifier.size(GUIDE_LOGO_SIZE.dp))
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    channel.number?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = PlezyColors.MutedContent, maxLines = 1) }
                    Text(channel.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (row.isFavorite) {
                Icon(
                    PlezyIcons.Star,
                    contentDescription = null,
                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(12.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        val airing = row.airing
        ItemMenu(
            menuOpen,
            onDismiss = guide::dismissChannelMenu,
            entries = listOfNotNull(
                ItemMenuEntry(T.liveTv.watchChannel, icon = PlezyIcons.PlayArrow) { guide.tapChannel(index) },
                ItemMenuEntry(T.liveTv.favorite, selected = row.isFavorite, icon = PlezyIcons.StarBorder) { guide.toggleFavorite(index) },
                airing?.let { ItemMenuEntry(T.mediaMenu.viewDetails, icon = PlezyIcons.Info) { guide.longPressProgram(index, it) } },
            ),
            probe = "classic.guide.channelMenu",
            title = channel.displayName,
            contentTitle = true,
        )
    }
}

/** A channel's logo fitted in [modifier]'s box, a light mark recoloured on a light theme; without one, its placeholder. */
@Composable
internal fun ClassicChannelLogo(logo: Artwork?, modifier: Modifier) {
    RemoteImage(
        logo,
        contentDescription = null,
        modifier.clip(MaterialTheme.shapes.small),
        contentScale = ContentScale.Fit,
        logo = LogoRecolour.CELL,
        error = { ArtworkPlaceholder(PlaceholderKind.CHANNEL) },
    )
}

/**
 * An airing: a plain fill, the one on air a step lighter, a past one's title as muted as its times. Its text starts
 * where the view does when the airing began before it ([guideBlockTextInset]). Its times are "{start} · {length}", or
 * the start alone where the room can't hold them whole. A tap tunes an airing on now, else opens the details; a long
 * press opens the details.
 */
@Composable
private fun ClassicProgramCell(row: GuideRow.Channel, cell: GuideProgramCell, tone: GuideCellTone, guide: GuideStore, scroll: ClassicGuideScrollState, nowOffset: Double?) {
    val index = row.channelIndex
    val program = cell.program
    val label = listOfNotNull(cell.title, cell.subtitle, cell.timeText).joinToString(", ")
    PlezySurface(
        onClick = { guide.tapProgram(index, program) },
        modifier = Modifier
            .focusProperties { canFocus = false }
            .menuGestures { guide.longPressProgram(index, program) }
            .semantics { contentDescription = label },
        shape = MaterialTheme.shapes.small,
        color = if (tone == GuideCellTone.AIRING) PlezyColors.SurfaceHighest else PlezyColors.SurfaceHigh,
        onLongClick = { guide.longPressProgram(index, program) },
        grows = false,
    ) {
        val content = LocalContentColor.current
        val muted = PlezyColors.MutedContent
        androidx.compose.foundation.layout.Column(
            Modifier
                .fillMaxHeight()
                .drawBehind {
                    if (cell.timing != GuideTiming.AIRING) return@drawBehind
                    val run = (((nowOffset ?: return@drawBehind) - cell.left) * scroll.pxPerPoint).toFloat().coerceIn(0f, size.width)
                    val bar = NOW_LINE.toPx()
                    drawRect(content, Offset(0f, size.height - 2 * bar), Size(run, bar))
                }
                .layout { measurable, constraints ->
                    val inset = guideBlockTextInset(cell.left, cell.width, scroll.offset.toDouble(), CELL_GAP.value.toDouble())
                        ?: return@layout layout(constraints.maxWidth, constraints.minHeight) {}
                    val start = (inset * scroll.pxPerPoint).roundToInt()
                    val room = constraints.maxWidth - start - (GuideLayout.TEXT_PADDING * scroll.pxPerPoint).roundToInt()
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = room.coerceAtLeast(0)))
                    layout(constraints.maxWidth, placeable.height) { placeable.place(start, 0) }
                },
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (cell.isRecordingScheduled) ClassicRecordingDot()
                if (cell.isPremiere) ClassicStatusPill(T.liveTv.premiereBadge, content, dense = true)
                Text(
                    cell.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (tone == GuideCellTone.PAST) muted else content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            cell.subtitle?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            val times = cell.timeText
            val start = cell.startText
            if (times != null && start != null) ClassicTimes(times, start, muted)
        }
    }
}

/** An airing's [times] on one line, or its [start] alone where the room can't hold [times] whole. */
@Composable
private fun ClassicTimes(times: String, start: String, color: Color) {
    val style = MaterialTheme.typography.labelSmall
    Layout(
        content = {
            Text(times, style = style, color = color, maxLines = 1, softWrap = false)
            Text(start, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
    ) { measurables, constraints ->
        val whole = measurables[0].measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        val shown = if (whole.width <= constraints.maxWidth) whole else measurables[1].measure(constraints.copy(minWidth = 0))
        layout(shown.width, shown.height) { shown.place(0, 0) }
    }
}

/** A scheduled recording's red dot, named for screen readers. */
@Composable
private fun ClassicRecordingDot() {
    val name = T.liveTv.recordingScheduled
    Box(Modifier.size(8.dp).background(PlezyColors.Live, CircleShape).semantics { contentDescription = name })
}

/** A tinted status pill (NEW, LIVE, Recording now): [color] text on its 15 % tint; [dense] fits a line of body text. */
@Composable
internal fun ClassicStatusPill(label: String, color: Color, modifier: Modifier = Modifier, dense: Boolean = false) {
    Text(
        label,
        modifier
            .background(color.copy(alpha = 0.15f), CircleShape)
            .padding(horizontal = if (dense) 5.dp else 8.dp, vertical = if (dense) 1.dp else 4.dp),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = color,
        maxLines = 1,
    )
}

private const val GUIDE_LOGO_SIZE = 40
private val RULER_HEIGHT: Dp = 28.dp
private val RULER_GAP: Dp = 8.dp
private val CELL_GAP: Dp = 4.dp
private val NOW_LINE: Dp = 2.dp
