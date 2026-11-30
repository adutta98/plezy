package com.edde746.plezy.classic

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.input.PlayerCommand
import com.edde746.plezy.input.PlayerMenu
import com.edde746.plezy.presentation.player.PlayerUiState
import com.edde746.plezy.presentation.player.PlaybackMode
import com.edde746.plezy.presentation.player.TimelineState
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.ui.app.LocalPlezyPlatform
import com.edde746.plezy.ui.icons.PlezyIcons

/**
 * The classic player: 2.26's control layout — a title row and, at the bottom, the progress bar over the transport row —
 * over the same [com.edde746.plezy.presentation.player.PlayerStore] 3.0's player drives. The store owns every decision
 * (the chrome's visibility, seeking, play/pause, the error), so this only renders its [PlayerUiState] and timeline and
 * sends [PlayerCommand]s: tapping the video raises the controls, Back closes the player, the bar seeks. The menus,
 * gestures, PiP and Watch Together keep 3.0's own player (P3d scope: the transport, the timeline, the title).
 */
@Composable
fun ClassicPlayer(app: AppSession) {
    val platform = LocalPlezyPlatform.current
    // Null for the frames the route animates out after its playback ended, as in 3.0's PlayerRoute.
    val playback by app.player.collectAsState()
    val active = playback ?: return
    key(active) {
        val store = active.store
        val state by store.state.collectAsState()
        val timeline by store.timeline.collectAsState()
        // As 3.0's PlayerRoute: the store owns Back while the player is the top route.
        val stack by app.navigator.backStack.collectAsState()
        BackHandler(enabled = stack.lastOrNull() == Route.Player) { store.dispatch(PlayerCommand.Back) }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            platform.VideoSurface(active.engine, Modifier.fillMaxSize().clickable { store.dispatch(PlayerCommand.ShowControls) })
            if (state.controlsVisible) {
                Column(Modifier.fillMaxSize()) {
                    TitleRow(state, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) { store.dispatch(PlayerCommand.Back) }
                    Spacer(Modifier.weight(1f))
                    val error = state.error
                    if (error != null) {
                        // The failed playback: its message and the store's buttons, as 3.0's player shows them.
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(error.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Text(error.message, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                            error.buttons.forEach { button ->
                                Text(
                                    button.label,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(top = 12.dp).clickable { store.dispatch(button.command) },
                                )
                            }
                        }
                    } else {
                        ControlsRow(state, timeline, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { store.dispatch(it) }
                        TransportRow(state, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) { store.dispatch(it) }
                    }
                }
                // The prompt pill (skip / up next) sits above the controls, in their trailing corner, as 3.0 draws it.
                state.prompt?.let { prompt ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                        Text(
                            listOfNotNull(prompt.lead, prompt.text).joinToString(""),
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 16.dp, bottom = 108.dp).background(Color.White.copy(alpha = 0.92f))
                                .clickable { store.dispatch(prompt.command) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            state.status.takeIf { it.isLoading }?.let {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.loadingText ?: "", color = Color.White, fontSize = 14.sp)
                }
            }
        }
        // The menus (P3d): the store's `state.menu` drawn as a classic sheet over the same commands 3.0's player sends.
        if (state.menu != null) ClassicPlayerMenus(state) { store.dispatch(it) }
    }
}

/** 2.26's top row: Back, then the title over the episode/series subtitle. */
@Composable
private fun TitleRow(state: PlayerUiState, modifier: Modifier, onBack: () -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(PlezyIcons.ArrowBack, "back", tint = Color.White, modifier = Modifier.size(28.dp).clickable(onClick = onBack))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(state.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            state.subtitle?.let { Text(it, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** The timeline: position, the bar (the store's scrub range), duration; live without a window shows its label. */
@Composable
private fun ControlsRow(state: PlayerUiState, timeline: TimelineState, modifier: Modifier, send: (PlayerCommand) -> Unit) {
    if (state.mode == PlaybackMode.LIVE && !state.showsTimeline) {
        Text(timeline.liveLabel, color = Color.White, fontSize = 14.sp, modifier = modifier)
        return
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(timeline.position, color = Color.White, fontSize = 13.sp)
        val canScrub = state.canSeek
        Slider(
            value = timeline.scrub?.progress ?: timeline.progressNow().coerceIn(0f, 1f),
            onValueChange = { v -> if (canScrub) send(PlayerCommand.ScrubTo(v.toDouble())) },
            onValueChangeFinished = { if (canScrub) send(PlayerCommand.CommitScrub) },
            valueRange = 0f..1f,
            enabled = canScrub,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        Text(timeline.duration, color = Color.White, fontSize = 13.sp)
    }
}

/** 2.26's transport: back 10, play/pause, forward 10; the series' episode buttons where the store has them; at the end, the buttons opening the subtitle, audio and settings menus. */
@Composable
private fun TransportRow(state: PlayerUiState, modifier: Modifier, send: (PlayerCommand) -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            state.episodes?.takeIf { it.previous }?.let {
                Icon(PlezyIcons.SkipPrevious, it.previousLabel, tint = Color.White, modifier = Modifier.size(36.dp).clickable { send(PlayerCommand.PreviousEpisode) })
            }
            if (state.showsSeekButtons) {
                Spacer(Modifier.width(24.dp))
                // The store's own skip burst (its step, badge on repeats), as 3.0's buttons and the OS controls use.
                Icon(PlezyIcons.FastRewind, "rewind", tint = Color.White, modifier = Modifier.size(40.dp).clickable { send(PlayerCommand.Skip(forward = false)) })
            }
            Spacer(Modifier.width(32.dp))
            val toggle = if (state.paused) PlayerCommand.Play else PlayerCommand.Pause
            Icon(
                if (state.paused) PlezyIcons.PlayArrow else PlezyIcons.Pause,
                state.playPauseLabel,
                tint = Color.White,
                modifier = Modifier.size(56.dp).clickable(enabled = state.canPlayPause) { send(toggle) },
            )
            Spacer(Modifier.width(32.dp))
            if (state.showsSeekButtons) {
                Icon(PlezyIcons.FastForward, "forward", tint = Color.White, modifier = Modifier.size(40.dp).clickable { send(PlayerCommand.Skip(forward = true)) })
            }
            state.episodes?.takeIf { it.next }?.let {
                Spacer(Modifier.width(24.dp))
                Icon(PlezyIcons.SkipNext, it.nextLabel, tint = Color.White, modifier = Modifier.size(36.dp).clickable { send(PlayerCommand.NextEpisode) })
            }
        }
        if (state.showsSubtitleMenu) {
            Spacer(Modifier.width(20.dp))
            Icon(PlezyIcons.Subtitles, "subtitles", tint = Color.White, modifier = Modifier.size(30.dp).clickable { send(PlayerCommand.OpenMenu(PlayerMenu.SUBTITLES)) })
        }
        if (state.showsAudioMenu) {
            Spacer(Modifier.width(20.dp))
            Icon(PlezyIcons.Audiotrack, "audio", tint = Color.White, modifier = Modifier.size(30.dp).clickable { send(PlayerCommand.OpenMenu(PlayerMenu.AUDIO)) })
        }
        Spacer(Modifier.width(20.dp))
        Icon(PlezyIcons.Settings, "settings", tint = Color.White, modifier = Modifier.size(30.dp).clickable { send(PlayerCommand.OpenMenu(PlayerMenu.OPTIONS)) })
    }
}
