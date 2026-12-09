// app/src/main/java/com/klutz/phonelauncher/ui/HomeScreen.kt
// The whole home screen as ONE vertical scroll: clock → search → Pinned → Recent → All apps A–Z → "Hidden apps".
// Everything lives in a single grid so there are no pages or drawers to get lost in.

package com.klutz.phonelauncher.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.klutz.phonelauncher.R
import com.klutz.phonelauncher.data.AppEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

// Grid position of the search bar (the clock is item 0).
private const val SEARCH_ITEM_INDEX = 1

/**
 * @param resetRequests emits when Home or Back is pressed while the launcher is showing,
 * so the screen can return to its starting state (top of list, empty search).
 */
@Composable
fun HomeScreen(resetRequests: Flow<Unit>, viewModel: HomeViewModel = viewModel()) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val hiddenKeys by viewModel.hiddenKeys.collectAsStateWithLifecycle()
    val pinnedKeys by viewModel.pinnedKeys.collectAsStateWithLifecycle()
    val recentKeys by viewModel.recentKeys.collectAsStateWithLifecycle()
    val query = viewModel.query
    val isSearching = query.isNotBlank()

    // Null while the first load runs, so "No apps found" never flashes on start-up.
    val sections = remember(apps, hiddenKeys, pinnedKeys, recentKeys, query) {
        apps?.let { buildHomeSections(it, hiddenKeys, pinnedKeys, recentKeys, query) }
    }
    val hiddenApps = sections?.hidden.orEmpty()

    var optionsFor by remember { mutableStateOf<AppEntry?>(null) }
    var showHiddenList by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(resetRequests) {
        resetRequests.collect {
            viewModel.clearQuery()
            focusManager.clearFocus()
            optionsFor = null
            showHiddenList = false
            gridState.animateScrollToItem(0)
        }
    }

    // Close the keyboard as soon as the user drags the list (a "tap outside" for a scrolling screen).
    // Only finger drags count, so our own scroll-to-search animation doesn't close it.
    val closeKeyboardOnDrag = remember(focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) focusManager.clearFocus()
                return Offset.Zero
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(LauncherColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        val viewportHeight = maxHeight
        // Bottom padding grows with the keyboard, so the last results can always scroll above it.
        val bottomInset = WindowInsets.navigationBars.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding()

        LazyVerticalGrid(
            columns = GridCells.Fixed(LauncherDimens.GRID_COLUMNS),
            state = gridState,
            modifier = Modifier.fillMaxSize().nestedScroll(closeKeyboardOnDrag),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = bottomInset + 24.dp),
        ) {
            fullWidthItem("clock") { ClockBlock() }

            fullWidthItem("search") {
                SearchBar(
                    query = query,
                    onQueryChange = viewModel::onQueryChange,
                    // Lift the search bar to the top so results show above the keyboard, not under it.
                    onFocused = { scope.launch { gridState.animateScrollToItem(SEARCH_ITEM_INDEX) } },
                )
            }

            if (sections != null) {
                val openApp: (AppEntry) -> Unit = viewModel::launch
                val showOptions: (AppEntry) -> Unit = { optionsFor = it }

                if (isSearching) {
                    // Search shows only the matches, with no section headings.
                    if (sections.all.isEmpty()) {
                        fullWidthItem("empty") {
                            Text(
                                text = stringResource(R.string.no_apps_found),
                                color = LauncherColors.SubtleText,
                                fontSize = LauncherDimens.TitleTextSize,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            )
                        }
                    }
                    appCells("result", sections.all, openApp, showOptions)
                } else {
                    appSection("pinned", R.string.section_pinned, sections.pinned, openApp, showOptions)
                    appSection("recent", R.string.section_recent, sections.recent, openApp, showOptions)
                    appSection("all", R.string.section_all, sections.all, openApp, showOptions)
                }
            }

            if (hiddenApps.isNotEmpty()) {
                fullWidthItem("hidden-apps") {
                    BigButton(
                        text = stringResource(R.string.hidden_apps_button, hiddenApps.size),
                        onClick = { focusManager.clearFocus(); showHiddenList = true },
                        outlined = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    )
                }
            }

            // While searching, a screen-tall spacer lets the search bar stay pinned at the top
            // even when only one or two apps match (otherwise the list would snap back down).
            if (query.isNotEmpty()) {
                fullWidthItem("search-spacer") { Spacer(Modifier.height(viewportHeight)) }
            }
        }
    }

    optionsFor?.let { app ->
        val isPinned = app.key in pinnedKeys
        AppOptionsDialog(
            app = app,
            isPinned = isPinned,
            onTogglePin = {
                if (isPinned) viewModel.unpin(app) else viewModel.pin(app)
                optionsFor = null
            },
            onHide = { viewModel.hide(app); optionsFor = null },
            onDismiss = { optionsFor = null },
        )
    }

    // Close the list by itself once the last hidden app has been brought back.
    if (showHiddenList && hiddenApps.isNotEmpty()) {
        HiddenAppsDialog(
            hiddenApps = hiddenApps,
            onShow = viewModel::show,
            onDismiss = { showHiddenList = false },
        )
    }
}

private fun LazyGridScope.fullWidthItem(key: String, content: @Composable LazyGridItemScope.() -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)

/** A heading plus its apps; skipped entirely when there are no apps, so empty sections never show. */
private fun LazyGridScope.appSection(
    id: String,
    @StringRes title: Int,
    apps: List<AppEntry>,
    onOpen: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
) {
    if (apps.isEmpty()) return
    fullWidthItem("$id-title") { SectionTitle(stringResource(title)) }
    appCells(id, apps, onOpen, onLongPress)
}

/**
 * One grid cell per app. [id] prefixes each key, because the same app can be in Pinned/Recent and in All apps
 * at once, and a lazy grid needs every key to be unique.
 */
private fun LazyGridScope.appCells(
    id: String,
    apps: List<AppEntry>,
    onOpen: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
) {
    items(apps, key = { "$id:${it.key}" }) { app ->
        AppCell(
            app = app,
            onOpen = { onOpen(app) },
            onLongPress = { onLongPress(app) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = LauncherColors.SubtleText,
        fontSize = LauncherDimens.SectionTitleSize,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, onFocused: () -> Unit) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(34.dp)
    val textSize = 22.sp

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .heightIn(min = 68.dp)
            // A bright ring while typing makes it obvious where the text is going.
            .border(3.dp, if (isFocused) LauncherColors.Accent else Color.Transparent, shape)
            .onFocusChanged {
                if (it.isFocused && !isFocused) onFocused()
                isFocused = it.isFocused
            },
        textStyle = TextStyle(fontSize = textSize),
        placeholder = { Text(stringResource(R.string.search_hint), fontSize = textSize) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null, modifier = Modifier.size(30.dp)) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(56.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_clear),
                        contentDescription = stringResource(R.string.clear_search),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = shape,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = LauncherColors.Field,
            unfocusedContainerColor = LauncherColors.Field,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = LauncherColors.Accent,
            focusedTextColor = LauncherColors.Text,
            unfocusedTextColor = LauncherColors.Text,
            focusedPlaceholderColor = LauncherColors.SubtleText,
            unfocusedPlaceholderColor = LauncherColors.SubtleText,
            focusedLeadingIconColor = LauncherColors.Text,
            unfocusedLeadingIconColor = LauncherColors.Text,
            focusedTrailingIconColor = LauncherColors.Text,
            unfocusedTrailingIconColor = LauncherColors.Text,
        ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(app: AppEntry, onOpen: () -> Unit, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    // The whole cell (icon + name) is one big tap target; long-press vibrates and asks to hide.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = LauncherDimens.CellMinHeight)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongPress,
                onLongClickLabel = stringResource(R.string.app_options),
            )
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(LauncherDimens.IconSize))
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.label,
            color = LauncherColors.Text,
            fontSize = LauncherDimens.LabelSize,
            lineHeight = LauncherDimens.LabelLineHeight,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            // Long single words ("Authenticator") break with a hyphen instead of leaving one letter on line 2.
            style = TextStyle(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
        )
    }
}
