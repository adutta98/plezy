package com.edde746.plezy.classic

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.edde746.plezy.image.Artwork
import com.edde746.plezy.presentation.livetv.LiveTvStore
import com.edde746.plezy.presentation.livetv.ReorderFavoriteRow
import com.edde746.plezy.presentation.livetv.ReorderFavoritesUiState
import com.edde746.plezy.presentation.livetv.GuideSearchUiState
import com.edde746.plezy.presentation.livetv.details.ProgramActionKind
import com.edde746.plezy.presentation.livetv.details.ProgramDetailsStore
import com.edde746.plezy.presentation.livetv.details.ProgramDetailsUiState
import com.edde746.plezy.presentation.livetv.recordings.RecordOptionsStore
import com.edde746.plezy.presentation.livetv.recordings.RecordSettingRow
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.cast.CastButton
import com.edde746.plezy.ui.components.ButtonStyle
import com.edde746.plezy.ui.components.ChoiceMenu
import com.edde746.plezy.ui.components.ConfirmDialog
import com.edde746.plezy.ui.components.GroupRow
import com.edde746.plezy.ui.components.MenuChoice
import com.edde746.plezy.ui.components.PlezyButton
import com.edde746.plezy.ui.components.PlezyChip
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PlezySheet
import com.edde746.plezy.ui.components.PlezySurface
import com.edde746.plezy.ui.components.PlezyToggleSurface
import com.edde746.plezy.ui.components.RowSwitch
import com.edde746.plezy.ui.components.groupShape
import com.edde746.plezy.ui.components.RowGroup
import com.edde746.plezy.ui.focus.OnTextChange
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * The Live TV sheets in the classic look: a program's details, Record Options, the guide search and the favourite
 * reorder. All four run on 3.0's stores unchanged; they skip only the remote's focus wiring (there is no D-pad here),
 * and the reorder list moves rows with up/down buttons instead of a drag handle.
 */

/**
 * A program's details ([ProgramDetailsStore]): its poster beside the title with its NEW and LIVE pills, the channel and
 * times, the summary (four lines until tapped), then its actions (Play or Watch channel, Record or Manage recording).
 * Over it the Record Options sheet and the delete-rule question.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClassicProgramDetailsSheet(store: ProgramDetailsStore, onDismiss: () -> Unit) {
    val state by store.state.collectAsState()
    PlezySheet(onDismiss = onDismiss, probe = "classic.liveTv.details", label = state.title) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            state.poster?.let {
                com.edde746.plezy.ui.image.RemoteImage(it, contentDescription = null, Modifier.width(80.dp).height(120.dp).clip(MaterialTheme.shapes.small), blank = PlezyColors.SurfaceHigh)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(state.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
                    state.premiereBadge?.let { ClassicStatusPill(it, MaterialTheme.colorScheme.primary) }
                    state.liveBadge?.let { ClassicStatusPill(it, PlezyColors.Live) }
                    state.endedBadge?.let { ClassicStatusPill(it, PlezyColors.TextMuted) }
                }
                if (state.info.isNotEmpty()) Text(state.info, style = MaterialTheme.typography.bodyMedium, color = PlezyColors.TextMuted)
                state.summary?.let { summary ->
                    var expanded by remember(summary) { mutableStateOf(false) }
                    Text(
                        summary,
                        Modifier.pointerInput(Unit) { detectTapGestures { expanded = !expanded } },
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (state.actions.isNotEmpty()) {
            FlowRow(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val castAfter = state.actions.indexOfFirst { it.kind == ProgramActionKind.PLAY || it.kind == ProgramActionKind.WATCH_CHANNEL }
                state.actions.forEachIndexed { index, action ->
                    val icon = when (action.kind) {
                        ProgramActionKind.PLAY -> PlezyIcons.PlayArrow
                        ProgramActionKind.WATCH_CHANNEL -> PlezyIcons.LiveTv
                        ProgramActionKind.RECORD -> PlezyIcons.Record
                        ProgramActionKind.MANAGE -> PlezyIcons.Record
                    }
                    PlezyButton(action.label, { store.act(action.kind) }, style = if (action.filled) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY, icon = icon)
                    // The cast button beside what plays.
                    if (index == castAfter) CastButton()
                }
            }
        }
    }
    state.recordOptions?.let { ClassicRecordOptionsSheet(it) }
    state.confirmation?.let {
        ConfirmDialog(it.title, it.message, it.confirmText, store::confirm, store::dismissConfirmation, "classic.liveTv.details.confirm")
    }
}

/**
 * Record Options or Edit rule ([RecordOptionsStore]): the template's entries as chips when there are several, the
 * library it saves to, one row per setting (a switch, a picker or a field), then Cancel and Save (disabled while
 * saving). Back cancels.
 */
@Composable
internal fun ClassicRecordOptionsSheet(store: RecordOptionsStore) {
    val state by store.state.collectAsState()
    PlezySheet(onDismiss = store::cancel, title = state.title, probe = "classic.liveTv.recordOptions") {
        Text(state.subtitle, Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodyMedium, color = PlezyColors.TextMuted)
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = LocalPlezyDimens.current.sectionSpacing),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.entries.size > 1) {
                Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.entries.forEachIndexed { index, entry ->
                        PlezyChip(entry.title, entry.selected, { store.selectEntry(index) }, enabled = !state.saving, tab = true)
                    }
                }
            }
            val rows = (if (state.target != null) 1 else 0) + state.settings.size
            if (rows > 0) {
                RowGroup {
                    var at = 0
                    state.target?.let { target ->
                        val shape = groupShape(at++, rows)
                        if (target.options.isEmpty()) {
                            GroupRow(target.label, onClick = null, shape = shape, value = target.value)
                        } else {
                            ClassicPicker(
                                title = target.label,
                                value = target.value,
                                choices = target.options.map { MenuChoice(it.title, it.selected) },
                                onPick = { store.selectTarget(target.options[it].sectionId) },
                                probe = "classic.liveTv.recordOptions.target",
                                shape = shape,
                            )
                        }
                    }
                    for (setting in state.settings) {
                        ClassicSettingRow(setting, store, groupShape(at++, rows))
                    }
                }
            }
            state.emptyText?.let { Text(it, Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodyMedium, color = PlezyColors.TextMuted) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            PlezyButton(state.cancelLabel, store::cancel, style = ButtonStyle.TEXT, enabled = !state.saving)
            PlezyButton(state.saveLabel, store::save, style = ButtonStyle.PRIMARY, enabled = !state.saving)
        }
    }
}

@Composable
private fun ClassicSettingRow(setting: RecordSettingRow, store: RecordOptionsStore, shape: androidx.compose.ui.graphics.Shape) {
    when (setting) {
        is RecordSettingRow.Toggle -> PlezyToggleSurface(
            setting.checked,
            { store.setToggle(setting.id, it) },
            Modifier.fillMaxWidth(),
            shape = shape,
        ) {
            Row(Modifier.heightIn(min = 56.dp).padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClassicRowText(setting.label, setting.summary, Modifier.weight(1f))
                RowSwitch(checked = setting.checked)
            }
        }
        is RecordSettingRow.Choice -> ClassicPicker(
            title = setting.label,
            value = setting.value,
            choices = setting.options.map { MenuChoice(it.label, it.selected) },
            onPick = { store.setChoice(setting.id, setting.options[it].value) },
            probe = "classic.liveTv.recordOptions.setting.${setting.id}",
            shape = shape,
            subtitle = setting.summary,
        )
        is RecordSettingRow.Field -> Column(
            Modifier.fillMaxWidth().background(PlezyColors.SurfaceHigh, shape).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ClassicRowText(setting.label, setting.summary)
            val text = remember(setting.id) { TextFieldState(setting.text) }
            OnTextChange(text) { store.setText(setting.id, it) }
            // The store refuses what a number can't hold: the field shows what it kept.
            LaunchedEffect(setting.text) { if (text.text.toString() != setting.text) text.edit { replace(0, length, setting.text) } }
            ClassicSearchField(text.text.toString(), "", { store.setText(setting.id, it) }, searching = false)
        }
    }
}

/** A row showing a choice's [value], opening its options ([ChoiceMenu]). */
@Composable
private fun ClassicPicker(title: String, value: String, choices: List<MenuChoice>, onPick: (Int) -> Unit, probe: String, shape: androidx.compose.ui.graphics.Shape, subtitle: String? = null) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        GroupRow(
            title,
            onClick = { open = true },
            shape = shape,
            subtitle = subtitle,
            value = value,
            trailing = { Icon(PlezyIcons.ArrowDropDown, contentDescription = null, tint = PlezyColors.MutedContent) },
        )
        ChoiceMenu(expanded = open, onDismiss = { open = false }, title = title, choices = choices, onPick = onPick, probe = probe)
    }
}

/**
 * The guide search: the field, then the matching channels and (two characters typed) programs, each a row that closes
 * the search and shows it in the guide.
 */
@Composable
internal fun ClassicGuideSearchSheet(search: GuideSearchUiState, store: LiveTvStore, logo: (serverId: String?, thumb: String?) -> Artwork?) {
    PlezySheet(onDismiss = store::closeSearch, title = search.title, probe = "classic.liveTv.search") {
        ClassicSearchField(
            search.query,
            search.hint,
            store::setSearchQuery,
            searching = search.programsLoading && search.query.length >= 2,
            onSubmit = { store.submitSearch(); true },
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f, fill = false).heightIn(min = 120.dp), contentPadding = PaddingValues(vertical = LocalPlezyDimens.current.sectionSpacing), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (search.channels.isNotEmpty()) {
                item(key = "channels") { ClassicSheetSectionLabel(search.channelsLabel) }
                itemsIndexed(search.channels, key = { _, row -> "channel:${row.channel.serverId}:${row.channel.key}" }) { _, row ->
                    ClassicSearchResultRow(
                        title = row.title,
                        subtitle = row.subtitle,
                        logo = logo(row.channel.serverId, row.channel.thumb),
                        onClick = { store.selectSearchChannel(row.channel) },
                    )
                }
            }
            if (search.showsPrograms) {
                item(key = "programs") { ClassicSheetSectionLabel(search.programsLabel) }
                if (search.programsLoading) {
                    item(key = "programsLoading") {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp) }
                    }
                }
                itemsIndexed(search.programs, key = { index, _ -> "program:$index" }) { _, row ->
                    ClassicSearchResultRow(
                        title = row.title,
                        subtitle = row.subtitle,
                        logo = null,
                        onClick = { store.selectSearchProgram(row.channel, row.program) },
                    )
                }
            }
            search.noResults?.let { message ->
                item(key = "none") {
                    Text(message, Modifier.fillMaxWidth().padding(24.dp), style = MaterialTheme.typography.bodyLarge, color = PlezyColors.TextMuted, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun ClassicSheetSectionLabel(text: String) {
    Text(text, Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A search result: the channel's logo (or its placeholder), its title and subtitle. */
@Composable
private fun ClassicSearchResultRow(title: String, subtitle: String?, logo: Artwork?, onClick: () -> Unit) {
    PlezySurface(onClick = onClick, modifier = Modifier.fillMaxWidth(), color = Color.Transparent, grows = false) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ClassicChannelLogo(logo, Modifier.size(40.dp))
            ClassicRowText(title, subtitle, Modifier.weight(1f))
        }
    }
}

/**
 * Reorder favourites: the favourites in order, each with its logo, name and number, a remove button and up/down
 * buttons (2.26 dragged a handle; with no pointer-drag plumbing here, buttons do the same to the same store).
 * Removing the last closes the sheet.
 */
@Composable
internal fun ClassicReorderFavoritesSheet(reorder: ReorderFavoritesUiState, store: LiveTvStore, logo: (serverId: String?, thumb: String?) -> Artwork?) {
    PlezySheet(onDismiss = store::closeReorder, title = reorder.title, probe = "classic.liveTv.reorder") {
        LazyColumn(Modifier.weight(1f, fill = false), contentPadding = PaddingValues(vertical = LocalPlezyDimens.current.sectionSpacing), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            itemsIndexed(reorder.rows, key = { _, row -> row.key }) { index, row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PlezySurface(onClick = {}, modifier = Modifier.weight(1f), color = Color.Transparent, grows = false) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ClassicChannelLogo(logo(row.serverId, row.thumb), Modifier.size(40.dp))
                            ClassicRowText(row.title, row.number, Modifier.weight(1f))
                        }
                    }
                    PlezyIconButton(PlezyIcons.KeyboardArrowUp, T.libraries.moveUp, { store.moveFavorite(index, index - 1) }, enabled = index > 0)
                    PlezyIconButton(PlezyIcons.KeyboardArrowDown, T.libraries.moveDown, { store.moveFavorite(index, index + 1) }, enabled = index < reorder.rows.lastIndex)
                    PlezyIconButton(PlezyIcons.Close, T.common.delete, { store.removeFavorite(index) })
                }
            }
        }
    }
}
