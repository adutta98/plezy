package com.edde746.plezy.classic

import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.presentation.navigation.Startup
import com.edde746.plezy.presentation.navigation.TopLevelDestination
import com.edde746.plezy.strings.T

/**
 * A tab of the classic (2.26) chrome, in 2.26's display order. Live TV is one of 2.26's tabs of its own; 3.0 has no
 * Live TV destination and pushes it over Home ([Route.LiveTv]), so [LIVE_TV]'s [destination] is Home's.
 */
enum class ClassicTab(val destination: TopLevelDestination) {
    HOME(TopLevelDestination.HOME),
    EXPLORE(TopLevelDestination.EXPLORE),
    LIBRARIES(TopLevelDestination.LIBRARIES),
    LIVE_TV(TopLevelDestination.HOME),
    SEARCH(TopLevelDestination.SEARCH),
    DOWNLOADS(TopLevelDestination.DOWNLOADS),
    SETTINGS(TopLevelDestination.SETTINGS),
    ;

    /** The tab's name in the bar and rail. */
    val label: String
        get() = if (this == LIVE_TV) T.navigation.liveTv else destination.label

    companion object {
        /** The tab of the 3.0 [destination], or null (no tab of its own). */
        fun of(destination: TopLevelDestination): ClassicTab? = entries.firstOrNull { it != LIVE_TV && it.destination == destination }
    }
}

/**
 * The 2.26 tab rules over 3.0's navigation data (docs/reviews/phase-1.md: a pure-logic helper, unit-tested in
 * ClassicTabsTest): which tabs show, where the app starts and which one the chrome highlights.
 */
object ClassicTabs {
    /**
     * The tabs to show, in 2.26's order, from the destinations 3.0 says to show ([destinations], which is already
     * offline-trimmed to Downloads and Settings by [com.edde746.plezy.presentation.navigation.NavigationTabs]):
     * Live TV only online and only while a connected server has it ([hasLiveTv]) and Home shows, since its screen is
     * pushed over Home; everything else exactly where its 3.0 destination shows.
     */
    fun visible(destinations: List<TopLevelDestination>, hasLiveTv: Boolean, offline: Boolean): List<ClassicTab> =
        ClassicTab.entries.filter { tab ->
            when (tab) {
                ClassicTab.LIVE_TV -> !offline && hasLiveTv && TopLevelDestination.HOME in destinations
                else -> tab.destination in destinations
            }
        }

    /**
     * The tab to start on among [visible]: 2.26's offline rule first — offline, Downloads, where the device keeps its
     * titles; else the [preferred] tab (the startup section, with Live TV meaning its own tab) while it shows; else
     * the first shown.
     */
    fun startup(visible: List<ClassicTab>, offline: Boolean, preferred: Startup?): ClassicTab {
        if (offline && ClassicTab.DOWNLOADS in visible) return ClassicTab.DOWNLOADS
        val wanted = preferred?.let { p -> if (p.screen == Route.LiveTv) ClassicTab.LIVE_TV else ClassicTab.of(p.destination) }
        return wanted?.takeIf { it in visible } ?: visible.first()
    }

    /**
     * The tab the chrome highlights over [screens], the shown stack bottom to top: Live TV's own screens, else the tab
     * of the destination of the top-most screen belonging to a shown destination ([TopLevelDestination.owner]).
     */
    fun highlighted(screens: List<Route>, shown: List<TopLevelDestination>): ClassicTab? =
        screens.asReversed().firstNotNullOfOrNull { route ->
            when (route) {
                Route.LiveTv, is Route.LiveTvShowSchedule -> ClassicTab.LIVE_TV
                else -> TopLevelDestination.owner(route)?.let { ClassicTab.of(it) }?.takeIf { it.destination in shown }
            }
        }
}
