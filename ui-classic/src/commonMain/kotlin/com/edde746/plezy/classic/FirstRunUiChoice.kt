package com.edde746.plezy.classic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edde746.plezy.settings.UiMode
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * The first-run choice of the interface, shown over the app while the `ui_mode` setting is unset (the platform root's
 * call to [AppSettings.uiMode]). [onPick] saves the choice — [UiMode.NATIVE] for 3.0's own chrome, [UiMode.CLASSIC]
 * for this skin — and the screen parts.
 */
@Composable
fun FirstRunUiChoice(onPick: (UiMode) -> Unit, modifier: Modifier = Modifier) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f)).then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.widthIn(max = 480.dp).padding(24.dp),
        ) {
            Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(T.classic.firstRunTitle, style = MaterialTheme.typography.headlineSmall)
                Text(T.classic.firstRunBody, style = MaterialTheme.typography.bodyMedium, color = PlezyColors.TextMuted)
                Button(onClick = { onPick(UiMode.NATIVE) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Column {
                        Text(T.classic.nativeTitle)
                        Text(T.classic.nativeDescription, style = MaterialTheme.typography.labelSmall, color = PlezyColors.TextMuted)
                    }
                }
                OutlinedButton(onClick = { onPick(UiMode.CLASSIC) }, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(T.classic.classicTitle)
                        Text(T.classic.classicDescription, style = MaterialTheme.typography.labelSmall, color = PlezyColors.TextMuted)
                    }
                }
            }
        }
    }
}
