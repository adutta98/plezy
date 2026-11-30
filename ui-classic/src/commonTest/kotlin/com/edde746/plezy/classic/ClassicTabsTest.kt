package com.edde746.plezy.classic

import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.presentation.navigation.Startup
import com.edde746.plezy.presentation.navigation.TopLevelDestination
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The 2.26 tab rules [ClassicTabs] implements over 3.0's navigation data. */
class ClassicTabsTest {
    private val online = listOf(
        TopLevelDestination.HOME, TopLevelDestination.LIBRARIES, TopLevelDestination.DOWNLOADS,
        TopLevelDestination.EXPLORE, TopLevelDestination.SEARCH, TopLevelDestination.SETTINGS,
    )
    private val offline = listOf(TopLevelDestination.DOWNLOADS, TopLevelDestination.SETTINGS)

    @Test
    fun offlineShowsOnlyDownloadsAndSettings() {
        assertEquals(
            listOf(ClassicTab.DOWNLOADS, ClassicTab.SETTINGS),
            ClassicTabs.visible(offline, hasLiveTv = true, offline = true),
        )
    }

    @Test
    fun liveTvNeverShowsOfflineEvenWithAServer() {
        assertFalse(ClassicTab.LIVE_TV in ClassicTabs.visible(online, hasLiveTv = true, offline = true))
    }

    @Test
    fun liveTvShowsAsItsOwnTabWhenServerHasIt() {
        val tabs = ClassicTabs.visible(online, hasLiveTv = true, offline = false)
        assertEquals(
            listOf(
                ClassicTab.HOME, ClassicTab.EXPLORE, ClassicTab.LIBRARIES, ClassicTab.LIVE_TV,
                ClassicTab.SEARCH, ClassicTab.DOWNLOADS, ClassicTab.SETTINGS,
            ),
            tabs,
        )
    }

    @Test
    fun noLiveTvTabWithoutALiveTvServer() {
        val tabs = ClassicTabs.visible(online, hasLiveTv = false, offline = false)
        assertFalse(ClassicTab.LIVE_TV in tabs)
        assertEquals(6, tabs.size)
    }

    @Test
    fun tabsFollowTheShownDestinations() {
        // No Explore tab where 3.0's shell doesn't show the destination (no catalog source, or its setting off).
        val tabs = ClassicTabs.visible(online - TopLevelDestination.EXPLORE, hasLiveTv = false, offline = false)
        assertFalse(ClassicTab.EXPLORE in tabs)
    }

    @Test
    fun startupGoesToDownloadsOffline() {
        val tabs = ClassicTabs.visible(offline, hasLiveTv = true, offline = true)
        assertEquals(ClassicTab.DOWNLOADS, ClassicTabs.startup(tabs, offline = true, preferred = Startup(TopLevelDestination.HOME)))
    }

    @Test
    fun startupHonoursThePreferredTabWhileItShows() {
        val tabs = ClassicTabs.visible(online, hasLiveTv = true, offline = false)
        assertEquals(ClassicTab.LIBRARIES, ClassicTabs.startup(tabs, offline = false, preferred = Startup(TopLevelDestination.LIBRARIES)))
        assertEquals(ClassicTab.LIVE_TV, ClassicTabs.startup(tabs, offline = false, preferred = Startup.LIVE_TV))
    }

    @Test
    fun startupFallsBackToTheFirstShownTab() {
        val tabs = ClassicTabs.visible(online - TopLevelDestination.EXPLORE, hasLiveTv = false, offline = false)
        // Live TV preferred without a Live TV server: the first shown tab.
        assertEquals(ClassicTab.HOME, ClassicTabs.startup(tabs, offline = false, preferred = Startup.LIVE_TV))
    }

    @Test
    fun liveTvScreensHighlightTheLiveTvTab() {
        val shown = ClassicTabs.visible(online, hasLiveTv = true, offline = false)
        val highlighted = ClassicTabs.highlighted(listOf(Route.Home, Route.LiveTv), shown)
        assertEquals(ClassicTab.LIVE_TV, highlighted)
    }

    @Test
    fun pushedScreensHighlightTheirDestinationAsThreesOwnDoes() {
        val shown = ClassicTabs.visible(online, hasLiveTv = true, offline = false)
        val highlighted = ClassicTabs.highlighted(listOf(Route.Home, Route.Search), shown)
        assertEquals(ClassicTab.SEARCH, highlighted)
        assertTrue(ClassicTab.HOME in shown)
    }
}
