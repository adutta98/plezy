package com.edde746.plezy.classic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.edde746.plezy.app.AppSession
import com.edde746.plezy.presentation.layout.CardShape
import com.edde746.plezy.presentation.navigation.Route
import com.edde746.plezy.presentation.search.SearchFilter
import com.edde746.plezy.presentation.search.SearchPhase
import com.edde746.plezy.presentation.search.SearchResultUi
import com.edde746.plezy.presentation.search.SearchStore
import com.edde746.plezy.presentation.search.SearchUiState
import com.edde746.plezy.strings.T
import com.edde746.plezy.ui.app.RouteContent
import com.edde746.plezy.ui.components.ButtonStyle
import com.edde746.plezy.ui.components.EmptyState
import com.edde746.plezy.ui.components.LoadingState
import com.edde746.plezy.ui.components.MediaRow
import com.edde746.plezy.ui.components.PlezyButton
import com.edde746.plezy.ui.components.PlezyChip
import com.edde746.plezy.ui.components.PlezyIconButton
import com.edde746.plezy.ui.components.PlezySurface
import com.edde746.plezy.ui.components.RemoteImage
import com.edde746.plezy.ui.components.SectionTitle
import com.edde746.plezy.ui.components.SourceLine
import com.edde746.plezy.ui.components.TimedToast
import com.edde746.plezy.ui.components.rowArtworkWidth
import com.edde746.plezy.ui.icons.PlezyIcons
import com.edde746.plezy.ui.theme.LocalAppearance
import com.edde746.plezy.ui.theme.LocalPlezyDimens
import com.edde746.plezy.ui.theme.PlezyColors

/**
 * Search as 2.26 drew it (`search_screen.dart`): the search field itself in the header (not behind an app-bar icon),
 * the kind chips under it when the results span several kinds, and the results as list rows — titles exactly as the
 * library list rows ([MediaRow]: select opens, long press the menu), people with a round photo. Everything runs
 * through 3.0's [SearchStore] (debounced query, aggregation across servers, the same open/menu actions). Deviations:
 * 3.0's [com.edde746.plezy.ui.components.SearchField] is internal to ui-compose, so the classic header uses a plain
 * text field ([ClassicSearchField]) with the same hint, spinner and clear button; the field is not auto-focused (the
 * phone keyboard rising on open is 3.0's own TV/keyboard concern).
 */
@Composable
fun ClassicSearch(app: AppSession, route: Route) {
    val store = app.search(route)
    if (store == null) {
        RouteContent(app, route)
        return
    }
    val state by store.state.collectAsState()
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(store) { store.messages.collect { toast = it } }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ClassicSearchField(
                state.query,
                T.search.hint,
                onText = store::setQuery,
                searching = state.searching,
                onSubmit = { store.submit(); false },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (state.filters.isNotEmpty()) {
                LazyRow(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.filters, key = { it.toString() }) { filter ->
                        PlezyChip(filter.label, selected = filter == state.filter, onClick = { store.selectFilter(filter) }, tab = true)
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                ClassicSearchBody(state, store, signInAgain = app::signInAgain, open = { app.navigator.navigate(it) })
            }
        }
        toast?.let { text ->
            TimedToast(text, "classic.search.toast", onShown = { toast = null }, Modifier.align(Alignment.BottomCenter).padding(bottom = LocalPlezyDimens.current.sectionSpacing))
        }
    }
}

/** What the screen shows under the field and chips for [state]'s phase; a running search with nothing to show yet is the spinner. */
@Composable
private fun ClassicSearchBody(state: SearchUiState, store: SearchStore, signInAgain: () -> Unit, open: (Route) -> Unit) {
    val expired = state.sessionExpired
    when {
        state.phase == SearchPhase.IDLE -> EmptyState(T.search.enterTitleActorOrKeyword, title = T.search.searchYourMedia, icon = PlezyIcons.Search)
        state.phase == SearchPhase.FAILED && expired != null -> EmptyState(expired, title = T.search.sessionExpired, icon = PlezyIcons.Lock) {
            PlezyButton(T.connections.signInAgain, signInAgain, style = ButtonStyle.PRIMARY)
        }
        state.phase == SearchPhase.FAILED -> EmptyState(T.explore.searchFailed, icon = PlezyIcons.Error) {
            PlezyButton(T.nav.retry, store::refresh, style = ButtonStyle.PRIMARY, icon = PlezyIcons.Refresh)
        }
        state.phase == SearchPhase.EMPTY -> EmptyState(T.search.tryDifferentTerm, title = T.messages.noResultsFound, icon = PlezyIcons.Search)
        state.results.isEmpty() -> LoadingState()
        else -> {
            val density = LocalAppearance.current.libraryDensity
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = LocalPlezyDimens.current.screenPadding, end = LocalPlezyDimens.current.screenPadding, bottom = 16.dp),
            ) {
                state.groups.forEachIndexed { groupIndex, group ->
                    group.title?.let { title ->
                        item(key = "group/$title", contentType = "heading") {
                            SectionTitle(title, Modifier.padding(top = if (groupIndex == 0) 0.dp else LocalPlezyDimens.current.sectionSpacing, bottom = LocalPlezyDimens.current.shelfHeaderGap))
                        }
                    }
                    items(group.results, key = { it.key }, contentType = { "row" }) { result ->
                        when (result) {
                            is SearchResultUi.Media -> MediaRow(
                                result.card,
                                onClick = { store.open(result.key) },
                                onLongClick = { store.menu(result.key) },
                                density = density,
                                source = result.source,
                                backend = result.backend,
                                label = result.label,
                            )
                            is SearchResultUi.Person -> ClassicPersonRow(result) { open(result.route) }
                        }
                    }
                }
            }
        }
    }
}

/** A person in the results, as 2.26's people row: a round photo, the name, the credit, the server after its backend mark. */
@Composable
private fun ClassicPersonRow(person: SearchResultUi.Person, onClick: () -> Unit) {
    PlezySurface(onClick = onClick, modifier = Modifier.fillMaxWidth(), color = Color.Transparent, grows = false) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RemoteImage(person.image, contentDescription = null, Modifier.size(rowArtworkWidth(CardShape.POSTER)).clip(CircleShape))
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                person.credit?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = PlezyColors.TextMuted, maxLines = 1) }
            }
            person.source?.let { SourceLine(person.backend, it) }
        }
    }
}

/** The classic search field: hint, text, a spinner while a search runs, clear once it holds text. */
@Composable
internal fun ClassicSearchField(
    text: String,
    hint: String,
    onText: (String) -> Unit,
    modifier: Modifier = Modifier,
    searching: Boolean = false,
    onSubmit: () -> Boolean = { false },
) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.large)
            .background(PlezyColors.SurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(PlezyIcons.Search, contentDescription = null, Modifier.size(20.dp), tint = PlezyColors.TextMuted)
            BasicTextField(
                value = text,
                onValueChange = onText,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = PlezyColors.Text),
                cursorBrush = SolidColor(PlezyColors.Primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = PlezyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        inner()
                    }
                },
            )
            if (searching) androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            if (text.isNotEmpty()) PlezyIconButton(PlezyIcons.Close, T.common.clear, onClick = { onText("") })
        }
    }
}
