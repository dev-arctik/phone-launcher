// app/src/main/java/com/klutz/phonelauncher/ui/HomeScreen.kt
// The whole home screen as ONE vertical scroll: clock → search → Pinned → Recent → All apps A–Z → "Hidden apps".
// Everything lives in a single grid so there are no pages or drawers to get lost in.

package com.klutz.phonelauncher.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.klutz.phonelauncher.R
import com.klutz.phonelauncher.data.AppEntry
import com.klutz.phonelauncher.data.AppIcons
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.math.min

// Grid position of the search bar (the clock is item 0).
private const val SEARCH_ITEM_INDEX = 1

/**
 * @param resetRequests emits when Home or Back is pressed while the launcher is showing,
 * so the screen can return to its starting state (top of list, empty search).
 */
@OptIn(ExperimentalLayoutApi::class)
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

    var searchFocused by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val messages = remember { SnackbarHostState() }

    // Back to the normal home view: empty search, keyboard closed, scrolled to the top.
    fun showHomeTop() {
        viewModel.clearQuery()
        focusManager.clearFocus()
        scope.launch { gridState.animateScrollToItem(0) }
    }

    fun showMessage(text: String) {
        scope.launch {
            messages.currentSnackbarData?.dismiss()
            messages.showSnackbar(text)
        }
    }

    LaunchedEffect(resetRequests) {
        resetRequests.collect {
            optionsFor = null
            showHiddenList = false
            showHomeTop()
        }
    }

    // Back while typing never reaches us: Android hides the keyboard and swallows that press. So when the keyboard
    // closes while the search box still has focus, treat it as "done searching". Our own keyboard closes (Search key,
    // dragging the list, long-press) clear focus first, so they keep the results on screen.
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) {
        if (!imeVisible && searchFocused) showHomeTop()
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
            // Keep everything inside the status bar, cutout and navigation bar. The black background shows through
            // behind the 3-button nav bar, so icons never scroll under the buttons and the buttons stay readable.
            .windowInsetsPadding(
                WindowInsets.safeDrawing
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    .union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
            ),
    ) {
        val viewportHeight = maxHeight
        // The keyboard covers the nav bar area too; only the part above it needs extra room, so the last
        // results can always scroll above the keyboard.
        val keyboardInset = WindowInsets.ime.exclude(WindowInsets.navigationBars).asPaddingValues().calculateBottomPadding()

        LazyVerticalGrid(
            columns = GridCells.Fixed(LauncherDimens.GRID_COLUMNS),
            state = gridState,
            modifier = Modifier.fillMaxSize().nestedScroll(closeKeyboardOnDrag),
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = keyboardInset + 24.dp),
        ) {
            fullWidthItem("clock") { ClockBlock() }

            fullWidthItem("search") {
                SearchBar(
                    query = query,
                    onQueryChange = viewModel::onQueryChange,
                    // Lift the search bar to the top so results show above the keyboard, not under it.
                    onFocusChange = { focused ->
                        if (focused && !searchFocused) scope.launch { gridState.animateScrollToItem(SEARCH_ITEM_INDEX) }
                        searchFocused = focused
                    },
                )
            }

            if (sections != null) {
                val openApp: (AppEntry) -> Unit = viewModel::launch
                val showOptions: (AppEntry) -> Unit = { focusManager.clearFocus(); optionsFor = it }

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
                    appCells("result", sections.all, viewModel.icons, openApp, showOptions)
                } else {
                    appSection("pinned", R.string.section_pinned, sections.pinned, viewModel.icons, openApp, showOptions)
                    appSection("recent", R.string.section_recent, sections.recent, viewModel.icons, openApp, showOptions)
                    appSection("all", R.string.section_all, sections.all, viewModel.icons, openApp, showOptions)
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

        SnackbarHost(
            hostState = messages,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        ) { data -> ConfirmationBanner(data.visuals.message) }
    }

    optionsFor?.let { app ->
        val isPinned = app.key in pinnedKeys
        AppOptionsDialog(
            app = app,
            icons = viewModel.icons,
            isPinned = isPinned,
            onTogglePin = {
                optionsFor = null
                if (isPinned) {
                    viewModel.unpin(app)
                    showMessage(context.getString(R.string.unpinned_message, app.label))
                } else if (viewModel.pin(app)) {
                    // Pinned sits near the top, often off-screen: go there so the user sees where the app went.
                    showHomeTop()
                    showMessage(context.getString(R.string.pinned_message, app.label))
                } else {
                    showMessage(context.getString(R.string.pinned_full_message, SECTION_LIMIT))
                }
            },
            onHide = { viewModel.hide(app); optionsFor = null },
            onAppInfo = { optionsFor = null; viewModel.openAppInfo(app) },
            onDismiss = { optionsFor = null },
        )
    }

    // Close the list by itself once the last hidden app has been brought back.
    if (showHiddenList && hiddenApps.isNotEmpty()) {
        HiddenAppsDialog(
            hiddenApps = hiddenApps,
            icons = viewModel.icons,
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
    icons: AppIcons,
    onOpen: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
) {
    if (apps.isEmpty()) return
    fullWidthItem("$id-title") { SectionTitle(stringResource(title)) }
    appCells(id, apps, icons, onOpen, onLongPress)
}

/**
 * One grid cell per app. [id] prefixes each key, because the same app can be in Pinned/Recent and in All apps
 * at once, and a lazy grid needs every key to be unique.
 */
private fun LazyGridScope.appCells(
    id: String,
    apps: List<AppEntry>,
    icons: AppIcons,
    onOpen: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
) {
    items(apps, key = { "$id:${it.key}" }) { app ->
        AppCell(
            app = app,
            icons = icons,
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
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 2.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, onFocusChange: (Boolean) -> Unit) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(34.dp)
    val textSize = 22.sp

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .heightIn(min = 68.dp)
            // A bright ring while typing makes it obvious where the text is going.
            .border(3.dp, if (isFocused) LauncherColors.Accent else Color.Transparent, shape)
            .onFocusChanged {
                isFocused = it.isFocused
                onFocusChange(it.isFocused)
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
private fun AppCell(app: AppEntry, icons: AppIcons, onOpen: () -> Unit, onLongPress: () -> Unit, modifier: Modifier = Modifier) {
    // The whole cell (icon + name) is one big tap target; long-press vibrates and opens the options card.
    // No fixed height: each row is as tall as its tallest name, so one-line rows don't leave a gap.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongPress,
                onLongClickLabel = stringResource(R.string.app_options),
            )
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(app, icons, LauncherDimens.IconSize)
        Spacer(Modifier.height(6.dp))
        AppLabel(app.label)
    }
}

/**
 * App name: bold, white, at most two lines, and never split in the middle of a word.
 * It is at least [LauncherDimens.LabelSize] on screen even when the phone's font size is set below normal.
 * A single word too wide for the cell (e.g. "Authenticator") shrinks just that label enough to fit on one line.
 */
@Composable
private fun AppLabel(text: String) {
    val measurer = rememberTextMeasurer()
    // Undo a font scale below 1 (this phone uses 0.86) so names stay big; larger scales still apply.
    val size = LauncherDimens.LabelSize / min(LocalDensity.current.fontScale, 1f)
    val style = TextStyle(
        color = LauncherColors.Text,
        fontSize = size,
        lineHeight = size * 1.2f,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val availablePx = constraints.maxWidth
        val fitted = remember(text, style, availablePx) {
            val widestWordPx = text.split(' ')
                .filter { it.isNotEmpty() }
                .maxOfOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }
                ?: 0
            if (widestWordPx <= availablePx) {
                style
            } else {
                val ratio = availablePx / widestWordPx.toFloat()
                style.copy(fontSize = style.fontSize * ratio, lineHeight = style.lineHeight * ratio)
            }
        }
        Text(text = text, style = fitted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
    }
}

/** The short confirmation that slides up after pinning ("Chrome pinned to top"): big dark text on white. */
@Composable
private fun ConfirmationBanner(text: String) {
    Surface(color = LauncherColors.Text, contentColor = LauncherColors.Background, shape = RoundedCornerShape(20.dp)) {
        Text(
            text = text,
            fontSize = LauncherDimens.BodyTextSize,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
        )
    }
}
