package com.edde746.plezy.classic

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.presentation.navigation.BackStackLayout
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.presentation.navigation.ShellBack
import com.edde746.plezy.presentation.navigation.TopLevelDestination
import com.edde746.plezy.ui.adaptive.LocalWindowLayout
import com.edde746.plezy.ui.adaptive.NavigationKind
import com.edde746.plezy.ui.app.LocalPlezyPlatform
import com.edde746.plezy.ui.app.RouteContent

/**
 * The classic app frame: 2.26's chrome — [ClassicBottomBar] on phones held upright, [ClassicRail] beside wider
 * windows — over the same [AppSession] and its [com.edde746.plezy.presentation.navigation.PlezyNavigator] back stack
 * 3.0's own chrome drives, so the skin switch keeps navigation and saved state. Its tabs follow [ClassicTabs]' 2.26
 * rules, Live TV included as its own tab pushed over Home. The chrome is the P2 deliverable: every screen still opens
 * as 3.0's own ([RouteContent]) until its classic screen lands in P3.
 */
@Composable
fun ClassicShell(app: AppSession) {
    val platform = LocalPlezyPlatform.current
    val stacks by app.navigator.stacks.collectAsState()
    val shell by app.shell.state.collectAsState()
    val backStack = stacks.current
    val layout = remember(backStack) { BackStackLayout.of(backStack) }
    val screen = layout.screens.last()
    val tabs = remember(shell.destinations, shell.liveTv, shell.offline) {
        ClassicTabs.visible(shell.destinations, shell.liveTv, shell.offline)
    }
    val selected = remember(layout.screens, shell.destinations, shell.selected) {
        ClassicTabs.highlighted(layout.screens, shell.destinations) ?: ClassicTab.of(shell.selected)
    }
    // As 3.0's chrome: the bar and rail show for a destination's stack and hide for the players.
    val showChrome = screen != Route.Player && screen != Route.NowPlaying && TopLevelDestination.of(backStack.first()) != null
    val bar = LocalWindowLayout.current.navigation == NavigationKind.BAR
    val pick: (ClassicTab) -> Unit = { tab ->
        if (tab == ClassicTab.LIVE_TV) {
            // 2.26's Live TV tab: Home's stack with Live TV pushed over it, as 3.0's startup does.
            if (app.shell.state.value.selected != TopLevelDestination.HOME) app.shell.select(TopLevelDestination.HOME)
            app.shell.openLiveTv()
        } else {
            app.shell.select(tab.destination)
        }
    }
    Box(Modifier.fillMaxSize()) {
        // The navigation container hands Back on only at a stack's root; at a root the shell arms the exit.
        BackHandler(enabled = backStack.size == 1) {
            if (app.shell.back() == ShellBack.EXIT) platform.exit()
        }
        Row(Modifier.fillMaxSize()) {
            if (showChrome && !bar) ClassicRail(tabs, selected, onSelect = pick)
            Column(Modifier.weight(1f).fillMaxSize()) {
                NavDisplay(
                    backStack = layout.screens,
                    modifier = Modifier.fillMaxSize(),
                    onBack = { app.navigator.back() },
                    entryProvider = { route ->
                        NavEntry(route) {
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                // The classic screens land one by one (P3); everything else keeps 3.0's own.
                                when (route) {
                                    Route.Home -> ClassicHome(app, route)
                                    Route.Libraries -> ClassicLibraries(app, route)
                                    Route.Explore -> ClassicExplore(app, route)
                                    Route.Search -> ClassicSearch(app, route)
                                    Route.Downloads -> ClassicDownloads(app)
                                    Route.LiveTv -> ClassicLiveTv(app)
                                    Route.Player -> ClassicPlayer(app)
                                    else -> RouteContent(app, route)
                                }
                            }
                        }
                    },
                )
                if (showChrome && bar) ClassicBottomBar(tabs, selected, labels = true, onSelect = pick)
            }
        }
    }
}
