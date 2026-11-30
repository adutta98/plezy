package com.edde746.plezy.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.edde746.plezy.app.AppSession

/**
 * Which chrome draws the app over an [AppSession], set by the platform root that hosts [PlezyRoot]: null (the default)
 * keeps 3.0's own navigation chrome ([ChromeContent]); a composable — the classic (2.26) skin's, from `ui-classic` —
 * draws its chrome over the same [com.edde746.plezy.presentation.navigation.PlezyNavigator] back stack instead. The
 * saved `ui_mode` setting decides which the root provides.
 */
val LocalClassicChrome = staticCompositionLocalOf<(@Composable (AppSession) -> Unit)?> { null }

/** A first-run screen to lie over the app while something must be chosen first (the UI mode); null for none. */
val LocalFirstRunChoice = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }
