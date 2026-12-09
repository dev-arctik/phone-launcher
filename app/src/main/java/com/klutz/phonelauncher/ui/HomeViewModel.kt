// app/src/main/java/com/klutz/phonelauncher/ui/HomeViewModel.kt
// Holds the home screen's state: the installed apps, the Hidden / Pinned / Recent lists, and the search text.
// It also reloads the list when apps are installed or removed, and opens apps (recording them as Recent).

package com.klutz.phonelauncher.ui

import android.app.Application
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.klutz.phonelauncher.R
import com.klutz.phonelauncher.data.AppEntry
import com.klutz.phonelauncher.data.AppIcons
import com.klutz.phonelauncher.data.AppKeyListStore
import com.klutz.phonelauncher.data.AppRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    // Icons are drawn at 72dp, so they are decoded at exactly that many pixels and never bigger.
    private val iconSizePx = (LauncherDimens.IconSize.value * application.resources.displayMetrics.density).toInt()
    private val repository = AppRepository(application, iconSizePx)
    private val hiddenStore = AppKeyListStore(application, "hidden_apps")
    private val pinnedStore = AppKeyListStore(application, "pinned_apps")
    // Keep a few more than we show, so Recent still fills its rows when some recent apps are also pinned.
    private val recentStore = AppKeyListStore(application, "recent_apps", maxSize = SECTION_LIMIT * 3)

    /** Loads and caches app icons for the tiles and dialogs. */
    val icons: AppIcons = repository.icons

    /** All installed apps, A–Z. Null until the first load finishes, so we don't flash "No apps found". */
    private val _apps = MutableStateFlow<List<AppEntry>?>(null)
    val apps: StateFlow<List<AppEntry>?> = _apps.asStateFlow()

    val hiddenKeys: StateFlow<List<String>> = hiddenStore.keys
    val pinnedKeys: StateFlow<List<String>> = pinnedStore.keys
    val recentKeys: StateFlow<List<String>> = recentStore.keys

    // Plain Compose state (not a Flow) so the text field never lags or jumps the cursor while typing.
    var query by mutableStateOf("")
        private set

    private var loadJob: Job? = null
    private var lastLaunchAt = 0L
    private val stopObserving: () -> Unit

    init {
        reload()
        stopObserving = repository.observeChanges(::reload)
    }

    private fun reload() {
        // An app update fires several callbacks in a row; only the newest load matters.
        loadJob?.cancel()
        loadJob = viewModelScope.launch { _apps.value = repository.loadApps() }
    }

    fun onQueryChange(text: String) {
        query = text
    }

    fun clearQuery() = onQueryChange("")

    fun hide(app: AppEntry) {
        hiddenStore.add(app.key)
        // A hidden app shouldn't quietly come back as pinned or recent after it is un-hidden.
        pinnedStore.remove(app.key)
        recentStore.remove(app.key)
    }

    fun show(app: AppEntry) = hiddenStore.remove(app.key)

    /** Pins [app] unless Pinned is already full. Returns false when it was refused. */
    fun pin(app: AppEntry): Boolean {
        // Count only installed apps: a pinned app that was uninstalled shouldn't use up a slot.
        val installed = _apps.value.orEmpty().mapTo(HashSet()) { it.key }
        if (pinnedStore.keys.value.count { it in installed } >= SECTION_LIMIT) return false
        pinnedStore.add(app.key)
        return true
    }

    fun unpin(app: AppEntry) = pinnedStore.remove(app.key)

    fun launch(app: AppEntry) {
        // Shaky or double taps would otherwise open the same app twice.
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchAt < LAUNCH_DEBOUNCE_MS) return
        lastLaunchAt = now

        openOrExplain(app) {
            repository.launch(app)
            recentStore.moveToFront(app.key)
        }
    }

    // Uninstall from there is a deliberate two-step path; the list refreshes itself when the app goes away.
    fun openAppInfo(app: AppEntry) = openOrExplain(app) { repository.openAppInfo(app) }

    private inline fun openOrExplain(app: AppEntry, open: () -> Unit) {
        try {
            open()
        } catch (e: Exception) {
            // Uninstalled or disabled between the list loading and the tap: tell the user, don't crash.
            val context = getApplication<Application>()
            Toast.makeText(context, context.getString(R.string.cannot_open_app, app.label), Toast.LENGTH_LONG).show()
            reload()
        }
    }

    override fun onCleared() {
        stopObserving()
    }

    private companion object {
        const val LAUNCH_DEBOUNCE_MS = 1_000L
    }
}
