package com.edde746.plezy.classic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * The classic phone bar: 2.26's plain Material 3 bottom navigation bar — every tab with its icon and one-line label,
 * in 2.26's order — where 3.0's own chrome takes the expressive short items and a More menu.
 */
@Composable
fun ClassicBottomBar(
    tabs: List<ClassicTab>,
    selected: ClassicTab?,
    labels: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (ClassicTab) -> Unit,
) {
    NavigationBar(modifier) {
        for (tab in tabs) {
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon(), contentDescription = if (labels) null else tab.label) },
                label = if (labels) {
                    { Text(tab.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                } else {
                    null
                },
            )
        }
    }
}

/** The classic side rail: 2.26's 80 dp edge rail — icons over one-line labels, a pill behind the selected one. */
@Composable
fun ClassicRail(
    tabs: List<ClassicTab>,
    selected: ClassicTab?,
    modifier: Modifier = Modifier,
    onSelect: (ClassicTab) -> Unit,
) {
    Column(
        modifier.width(RailWidth).fillMaxHeight().padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        for (tab in tabs) {
            val isSelected = tab == selected
            Column(
                Modifier.fillMaxWidth().selectable(selected = isSelected, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) PlezyColors.Text.copy(alpha = 0.16f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon(),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = if (isSelected) PlezyColors.Text else PlezyColors.TextMuted,
                    )
                }
                Text(
                    tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isSelected) PlezyColors.Text else PlezyColors.TextMuted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** 2.26's rail width, as 3.0's own rail keeps it. */
private val RailWidth = 80.dp

/** The classic tab's icon. */
private fun ClassicTab.icon(): ImageVector = when (this) {
    ClassicTab.HOME -> PlezyIcons.Home
    ClassicTab.EXPLORE -> PlezyIcons.Explore
    ClassicTab.LIBRARIES -> PlezyIcons.VideoLibrary
    ClassicTab.LIVE_TV -> PlezyIcons.LiveTv
    ClassicTab.SEARCH -> PlezyIcons.Search
    ClassicTab.DOWNLOADS -> PlezyIcons.Download
    ClassicTab.SETTINGS -> PlezyIcons.Settings
}
