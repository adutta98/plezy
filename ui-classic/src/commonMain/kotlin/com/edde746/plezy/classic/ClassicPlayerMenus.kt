package com.edde746.plezy.classic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edde746.plezy.input.PlayerCommand
import com.edde746.plezy.input.PlayerMenu
import com.edde746.plezy.playback.TrackKind
import com.edde746.plezy.presentation.player.DelayState
import com.edde746.plezy.presentation.player.FileInfoCard
import com.edde746.plezy.presentation.player.FileInfoSections
import com.edde746.plezy.presentation.player.OptionChoice
import com.edde746.plezy.presentation.player.PlayerOption
import com.edde746.plezy.presentation.player.PlayerUiState
import com.edde746.plezy.presentation.player.SpeedControl
import com.edde746.plezy.presentation.player.TrackItem
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.app.LocalPlezyPlatform
import com.edde746.plezy.ui.components.Badge
import com.edde746.plezy.ui.components.ConfirmDialog
import com.edde746.plezy.ui.components.GroupHeader
import com.edde746.plezy.ui.components.PlezySheet
import com.edde746.plezy.ui.components.PlezyToggleSurface
import com.edde746.plezy.ui.components.RowSwitch
import com.edde746.plezy.ui.components.SheetOption
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * The classic player's menus: [PlayerUiState.menu] rendered as a [PlezySheet] over the same [PlayerStore] 3.0's player
 * drives (P3d: 3.0's `PlayerMenuSheet`/`PlayerMenuPanel` are internal to ui-compose, so this rebuilds the menu sheet on
 * the public components — [PlezySheet], [SheetOption], [ConfirmDialog]). The store owns every decision (pages, Back,
 * picks), so this only draws its [PlayerUiState] and sends [PlayerCommand]s. Watch Together and the chapters-and-queue
 * strip keep 3.0's player: classic has no entry point for them, so their option row is not drawn.
 */
@Composable
fun ClassicPlayerMenus(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    val menu = state.menu ?: return
    PlezySheet(
        onDismiss = { send(PlayerCommand.CloseMenu) },
        title = state.menuTitle(menu),
        probe = "classic.player.menu",
        onBack = { send(PlayerCommand.Back) },
        dockInLandscape = true,
    ) {
        when (menu) {
            PlayerMenu.AUDIO -> AudioMenu(state, send)
            PlayerMenu.SUBTITLES -> SubtitleMenu(state, send)
            PlayerMenu.TRACKS -> Unit // As 3.0: the player opens Audio and Subtitles, each its own list, in place of it.
            PlayerMenu.SPEED -> ChoiceMenu(state.openOption?.choices.orEmpty(), send, contentLabels = false)
            PlayerMenu.CUSTOM_SPEED -> SpeedControlPage(state.customSpeed, send)
            PlayerMenu.SUBTITLE_DELAY -> DelayControlPage(state.subtitleDelay, send)
            PlayerMenu.AUDIO_DELAY -> DelayControlPage(state.audioDelay, send)
            PlayerMenu.MORE_SUBTITLES -> MenuList {
                items(state.moreSubtitles) { language ->
                    SheetOption(
                        language.label,
                        onClick = { send(PlayerCommand.OpenSubtitleLanguage(language.key)) },
                        detail = language.count,
                        choice = false,
                    )
                }
            }
            PlayerMenu.SUBTITLE_LANGUAGE -> ChoiceMenu(state.subtitleLanguage?.subtitles.orEmpty(), send, contentLabels = true)
            PlayerMenu.OPTIONS -> OptionMenu(state, send)
            PlayerMenu.AUDIO_OUTPUT -> {
                val outputs = state.openOption?.choices.orEmpty()
                if (outputs.isEmpty()) {
                    Text(T.videoControls.noAudioDevicesAvailable, color = PlezyColors.TextMuted, modifier = Modifier.padding(16.dp))
                } else {
                    ChoiceMenu(outputs, send, contentLabels = true)
                }
            }
            PlayerMenu.VIDEO_FIT, PlayerMenu.ZOOM, PlayerMenu.AUDIO_CHANNELS, PlayerMenu.DOLBY_VISION_CONVERSION, PlayerMenu.HTTP_STATUS ->
                ChoiceMenu(state.openOption?.choices.orEmpty(), send, contentLabels = false)
            PlayerMenu.SLEEP_TIMER -> SleepTimerMenu(state, send)
            PlayerMenu.SHADERS -> ShaderMenu(state, send)
            PlayerMenu.WATCH_TOGETHER -> Unit // Stays 3.0's (P4): its row is not offered in the classic options.
            PlayerMenu.SUBTITLE_SEARCH -> SubtitleSearchMenu(state, send)
            PlayerMenu.VERSIONS -> VersionsMenu(state, send)
            PlayerMenu.FILE_INFO -> FileInfoMenu(state)
            PlayerMenu.CHAPTERS -> MenuList {
                if (state.chapters.isEmpty()) {
                    item { Text(T.videoControls.noChaptersAvailable, color = PlezyColors.TextMuted, modifier = Modifier.padding(16.dp)) }
                } else {
                    items(state.chapters) { chapter ->
                        SheetOption(
                            chapter.title,
                            onClick = { chapter.command?.let(send) },
                            selected = chapter.current,
                            detail = chapter.start,
                            contentLabel = true,
                        )
                    }
                }
            }
            PlayerMenu.QUEUE -> MenuList {
                if (state.queue.isEmpty()) {
                    item { Text(T.videoControls.noQueueItems, color = PlezyColors.TextMuted, modifier = Modifier.padding(16.dp)) }
                } else {
                    items(state.queue) { entry ->
                        SheetOption(
                            entry.title,
                            onClick = { send(PlayerCommand.PlayQueueItem(entry.key)) },
                            selected = entry.current,
                            detail = entry.subtitle,
                            contentLabel = true,
                        )
                    }
                }
            }
            PlayerMenu.CONTENT_STRIP -> Unit // Stays 3.0's: its D-pad/swipe entry has no classic gesture surface.
        }
    }
}

/** A scrolling menu list: the sheet's entries, with room at its edges. */
@Composable
private fun ColumnScope.MenuList(content: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxWidth().weight(1f, fill = false),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/** The audio tracks — the server's source tracks while it transcodes — then the delay and the audio settings. */
@Composable
private fun ColumnScope.AudioMenu(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    val source = state.sourceAudioTracks.isNotEmpty()
    MenuList {
        items(if (source) state.sourceAudioTracks else state.audioTracks) { track ->
            TrackRow(track, second = false, select = {
                send(if (source) PlayerCommand.SelectSourceTrack(TrackKind.AUDIO, it.id?.toInt()) else PlayerCommand.SelectTrack(TrackKind.AUDIO, it.id))
            }, send)
        }
        item {
            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = PlezyColors.Hairline)
            DelayEntry(state.audioDelay, send)
            state.audioOptions.forEach { option -> OptionEntry(option, send) }
        }
    }
}

/** The subtitle tracks, then More subtitles, the search and the delay. */
@Composable
private fun ColumnScope.SubtitleMenu(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    MenuList {
        items(state.subtitleTracks) { track ->
            TrackRow(track, second = true, select = { send(PlayerCommand.SelectTrack(TrackKind.SUBTITLE, it.id)) }, send)
        }
        item {
            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = PlezyColors.Hairline)
            if (state.moreSubtitles.isNotEmpty()) {
                SheetOption(
                    T.player.menu.moreSubtitles,
                    onClick = { send(PlayerCommand.OpenMenu(PlayerMenu.MORE_SUBTITLES)) },
                    detail = state.moreSubtitlesCount,
                    choice = false,
                )
            }
            if (state.subtitleSearch != null) {
                SheetOption(T.videoControls.searchSubtitles, onClick = { send(PlayerCommand.OpenMenu(PlayerMenu.SUBTITLE_SEARCH)) }, choice = false)
            }
            DelayEntry(state.subtitleDelay, send)
        }
    }
}

/** One track: its label, detail and selected mark; a subtitle track can be held to show it as the second subtitle, and forced and second tracks are badged. */
@Composable
private fun TrackRow(track: TrackItem, second: Boolean, select: (TrackItem) -> Unit, send: (PlayerCommand) -> Unit) {
    SheetOption(
        track.label,
        onClick = { select(track) },
        selected = track.selected,
        detail = track.detail,
        contentLabel = true,
        onLongClick = if (second) {
            { send(PlayerCommand.ToggleSecondSubtitle(track.id)) }
        } else {
            null
        },
        onLongClickLabel = when {
            !second -> null
            track.second || track.id == null -> T.player.track.removeSecond
            track.selected -> null
            else -> T.player.track.showAsSecond
        },
        badge = when {
            track.forced && track.second -> {
                {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Badge(T.player.track.forced)
                        Badge("2", emphasised = true)
                    }
                }
            }
            track.forced -> ({ Badge(T.player.track.forced) })
            track.second -> ({ Badge("2", emphasised = true) })
            else -> null
        },
    )
}

/** A track menu's last entry: its delay, with the delay's value, opening the delay's page. */
@Composable
private fun DelayEntry(delay: DelayState, send: (PlayerCommand) -> Unit) {
    SheetOption(delay.title, onClick = { send(PlayerCommand.OpenMenu(delay.menu)) }, detail = delay.label, choice = false)
}

/** A page of choices — a pick sends the choice's command. */
@Composable
private fun ColumnScope.ChoiceMenu(choices: List<OptionChoice>, send: (PlayerCommand) -> Unit, contentLabels: Boolean) {
    MenuList {
        items(choices) { choice ->
            SheetOption(
                choice.label,
                onClick = { send(choice.command) },
                selected = choice.selected,
                detail = choice.detail,
                contentLabel = contentLabels,
                badge = if (choice.command is PlayerCommand.OpenMenu) ({ Icon(PlezyIcons.ChevronRight, contentDescription = null, Modifier.size(20.dp)) }) else null,
            )
        }
    }
}

/** The settings: first Lock screen where the classic bar has none, then the options in the store's order (Watch Together stays 3.0's). */
@Composable
private fun ColumnScope.OptionMenu(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    MenuList {
        item {
            state.lockLabel?.let { label ->
                SheetOption(label, onClick = { send(PlayerCommand.LockScreen) }, choice = false)
            }
            state.options.filter { it.page != PlayerMenu.WATCH_TOGETHER }.forEach { option -> OptionEntry(option, send) }
        }
    }
}

/** An option's row: a page opens it with its value beside it; a switch flips in place; a row to read does nothing. */
@Composable
private fun OptionEntry(option: PlayerOption, send: (PlayerCommand) -> Unit) {
    val page = option.page
    val toggle = option.toggle
    when {
        page != null -> SheetOption(option.label, onClick = { send(PlayerCommand.OpenMenu(page)) }, detail = option.value, choice = false)
        toggle != null -> PlezyToggleSurface(
            checked = option.on == true,
            onCheckedChange = { send(toggle) },
            color = Color.Transparent,
            enabled = option.enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(option.label, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                    option.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted) }
                }
                RowSwitch(option.on == true, enabled = option.enabled)
            }
        }
        // A row to read (how the system renders the audio): inert.
        else -> SheetOption(option.label, onClick = {}, detail = option.value, choice = false)
    }
}

/** A delay's page: − the delay + and a slider of ±its limit; each change goes to the store. */
@Composable
private fun DelayControlPage(delay: DelayState, send: (PlayerCommand) -> Unit) {
    val subtitles = delay.menu == PlayerMenu.SUBTITLE_DELAY
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Icon(
                PlezyIcons.Remove,
                delay.decreaseLabel,
                tint = if (delay.canDecrease) PlezyColors.Text else PlezyColors.TextMuted,
                modifier = Modifier.size(28.dp).clickable(enabled = delay.canDecrease) { send(delay.decrease) },
            )
            Text(delay.label, fontSize = 22.sp, modifier = Modifier.width(96.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Icon(
                PlezyIcons.Add,
                delay.increaseLabel,
                tint = if (delay.canIncrease) PlezyColors.Text else PlezyColors.TextMuted,
                modifier = Modifier.size(28.dp).clickable(enabled = delay.canIncrease) { send(delay.increase) },
            )
        }
        val limit = delay.limitSeconds.toFloat()
        Slider(
            value = delay.seconds.toFloat().coerceIn(-limit, limit),
            onValueChange = { v -> send(if (subtitles) PlayerCommand.SetSubtitleDelay(v.toDouble()) else PlayerCommand.SetAudioDelay(v.toDouble())) },
            valueRange = -limit..limit,
        )
        Text(
            T.player.menu.reset,
            color = if (delay.canReset) MaterialTheme.colorScheme.primary else PlezyColors.TextMuted,
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 4.dp).clickable(enabled = delay.canReset) { send(delay.reset) },
        )
    }
}

/** The custom speed's page: − the speed + over the player's whole range, and Normal. */
@Composable
private fun SpeedControlPage(speed: SpeedControl, send: (PlayerCommand) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Icon(
                PlezyIcons.Remove,
                speed.decreaseLabel,
                tint = if (speed.canDecrease) PlezyColors.Text else PlezyColors.TextMuted,
                modifier = Modifier.size(28.dp).clickable(enabled = speed.canDecrease) { send(speed.decrease) },
            )
            Text(speed.label, fontSize = 22.sp, modifier = Modifier.width(96.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Icon(
                PlezyIcons.Add,
                speed.increaseLabel,
                tint = if (speed.canIncrease) PlezyColors.Text else PlezyColors.TextMuted,
                modifier = Modifier.size(28.dp).clickable(enabled = speed.canIncrease) { send(speed.increase) },
            )
        }
        Slider(
            value = speed.speed.toFloat(),
            onValueChange = { v ->
                val picked = speed.snapped(v.toDouble())
                if (picked != speed.speed) send(PlayerCommand.SetSpeed(picked))
            },
            valueRange = speed.min.toFloat()..speed.max.toFloat(),
        )
        Text(
            T.player.speed.normal,
            color = if (speed.canReset) MaterialTheme.colorScheme.primary else PlezyColors.TextMuted,
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 4.dp).clickable(enabled = speed.canReset) { send(speed.reset) },
        )
    }
}

/** The sleep timer: the running timer's banner (its text, extend and Cancel) over its choices. */
@Composable
private fun ColumnScope.SleepTimerMenu(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    MenuList {
        state.sleepTimer?.let { banner ->
            item {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(T.videoControls.timerActive, style = MaterialTheme.typography.titleMedium)
                    Text(banner.text, color = PlezyColors.TextMuted, fontSize = 14.sp)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        banner.extend?.let { extend ->
                            Text(extend, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp, modifier = Modifier.clickable { send(PlayerCommand.ExtendSleepTimer) })
                        }
                        Text(T.common.cancel, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp, modifier = Modifier.clickable { send(PlayerCommand.CancelSleepTimer) })
                    }
                }
            }
        }
        items(state.openOption?.choices.orEmpty()) { choice ->
            SheetOption(choice.label, onClick = { send(choice.command) }, selected = choice.selected, detail = choice.detail)
        }
    }
}

/** The shaders: its presets, each imported one with a delete button that asks first, and an entry importing a shader. */
@Composable
private fun ColumnScope.ShaderMenu(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    val platform = LocalPlezyPlatform.current
    var deleting by remember { mutableStateOf<OptionChoice?>(null) }
    MenuList {
        items(state.openOption?.choices.orEmpty()) { choice ->
            val delete = choice.delete
            if (delete == null) {
                SheetOption(choice.label, onClick = { send(choice.command) }, selected = choice.selected, detail = choice.detail)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SheetOption(
                        choice.label,
                        onClick = { send(choice.command) },
                        selected = choice.selected,
                        detail = choice.detail,
                        contentLabel = true,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        PlezyIcons.Delete,
                        T.player.options.shader.deleteLabel(choice.label),
                        tint = PlezyColors.TextMuted,
                        modifier = Modifier.size(22.dp).clickable { deleting = choice },
                    )
                }
            }
        }
        state.openOption?.importLabel?.let { label ->
            item {
                SheetOption(
                    label,
                    onClick = {
                        platform.openFile(
                            opened = { name, text -> send(PlayerCommand.ImportShader(name, text)) },
                            failed = { send(PlayerCommand.ShaderImportFailed) },
                        )
                    },
                    icon = PlezyIcons.Add,
                    choice = false,
                )
            }
        }
    }
    deleting?.let { choice ->
        val strings = T.player.options.shader
        ConfirmDialog(
            strings.deleteTitle(choice.label),
            null,
            strings.delete,
            onConfirm = {
                deleting = null
                choice.delete?.let(send)
            },
            onCancel = { deleting = null },
            probe = "classic.player.menu.delete",
            cancelLabel = strings.cancel,
        )
    }
}

/** The subtitle search: the language (its list opening in place), the title searched (each edit goes to the store, which searches once typing pauses; the keyboard's Search searches at once), the results and the outcome. */
@Composable
private fun ColumnScope.SubtitleSearchMenu(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    val search = state.subtitleSearch ?: return
    var picking by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(search.title) }
    MenuList {
        if (picking) {
            items(search.languages) { choice ->
                SheetOption(
                    choice.label,
                    onClick = {
                        picking = false
                        send(choice.command)
                    },
                    selected = choice.selected,
                )
            }
        } else {
            item {
                SheetOption(T.videoControls.language, onClick = { picking = true }, detail = search.language, choice = false)
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        send(PlayerCommand.SearchSubtitles(search.languageCode, it.ifBlank { null }))
                    },
                    singleLine = true,
                    placeholder = { Text(T.common.search) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { send(PlayerCommand.SearchSubtitles(search.languageCode, query.ifBlank { null }, now = true)) }),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                if (search.searching) {
                    Text(T.common.search, color = PlezyColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
                }
            }
            items(search.results) { result ->
                SheetOption(
                    result.label,
                    onClick = { send(result.command) },
                    detail = result.detail,
                    contentLabel = true,
                )
            }
            search.message?.let { message -> item { Text(message, color = PlezyColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp)) } }
        }
    }
}

/** The versions and the qualities, one list, each under its heading where both show. */
@Composable
private fun ColumnScope.VersionsMenu(state: PlayerUiState, send: (PlayerCommand) -> Unit) {
    val menu = state.versions ?: return
    val both = menu.showsVersions && menu.qualities.isNotEmpty()
    MenuList {
        if (menu.showsVersions) {
            if (both) item { GroupHeader(T.videoControls.versionColumnHeader) }
            items(menu.versions) { choice ->
                SheetOption(choice.label, onClick = { send(choice.command) }, selected = choice.selected, detail = choice.detail, contentLabel = true)
            }
        }
        if (menu.qualities.isNotEmpty()) {
            if (both) item { GroupHeader(T.videoControls.qualityColumnHeader) }
            items(menu.qualities) { choice ->
                SheetOption(choice.label, onClick = { send(choice.command) }, selected = choice.selected, detail = choice.detail)
            }
        }
    }
}

/** The file info: every version's overview, files, streams, attachments and delivery, one card at a time. (The 24-hour clock's setting is internal to ui-compose; this always reads 24-hour.) */
@Composable
private fun ColumnScope.FileInfoMenu(state: PlayerUiState) {
    val info = state.fileInfo ?: return
    val page = info.info?.let { FileInfoSections.page(it, info.title, use24HourClock = true) }
    MenuList {
        page?.versions?.forEach { version ->
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
                    version.heading?.let { GroupHeader(it) }
                    version.title?.let { Text(it, style = MaterialTheme.typography.titleMedium, maxLines = 2) }
                    listOfNotNull(version.overview).plus(version.files.flatMap { file -> listOfNotNull(file.card).plus(file.streams) })
                        .plus(listOfNotNull(version.attachments, version.delivery))
                        .forEach { card -> InfoCard(card) }
                }
            }
        }
    }
}

/** One file-info card: its title and subtitle, its path, and its fields as label over value. */
@Composable
private fun InfoCard(card: FileInfoCard) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(card.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        card.subtitle?.let { Text(it, color = PlezyColors.TextMuted, fontSize = 13.sp) }
        card.chips.forEach { Text(it, color = PlezyColors.TextMuted, fontSize = 12.sp) }
        card.path?.let { Text(it, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = PlezyColors.TextMuted) }
        card.fields.forEach { field ->
            Text(field.label, color = PlezyColors.TextMuted, fontSize = 11.sp)
            Text(field.value, fontSize = 13.sp, fontFamily = if (field.monospace) FontFamily.Monospace else FontFamily.Default)
        }
    }
}
