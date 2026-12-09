// app/src/main/java/com/klutz/phonelauncher/ui/HomeViewModel.kt
// Holds the home screen's state: the installed apps, which ones are hidden, and the search text.
// It also reloads the list when apps are installed or removed, and opens apps.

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
import com.klutz.phonelauncher.data.AppRepository
import com.klutz.phonelauncher.data.HiddenAppsStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val hiddenStore = HiddenAppsStore(application)

    private val iconSizePx = (LauncherDimens.IconSize.value * application.resources.displayMetrics.density).toInt()

    /** All installed apps, A–Z. Null until the first load finishes, so we don't flash "No apps found". */
    private val _apps = MutableStateFlow<List<AppEntry>?>(null)
    val apps: StateFlow<List<AppEntry>?> = _apps.asStateFlow()

    val hiddenKeys: StateFlow<Set<String>> = hiddenStore.hiddenKeys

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
        loadJob = viewModelScope.launch { _apps.value = repository.loadApps(iconSizePx) }
    }

    fun onQueryChange(text: String) {
        query = text
    }

    fun clearQuery() = onQueryChange("")

    fun hide(app: AppEntry) = hiddenStore.hide(app.key)

    fun show(app: AppEntry) = hiddenStore.show(app.key)

    fun launch(app: AppEntry) {
        // Shaky or double taps would otherwise open the same app twice.
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchAt < LAUNCH_DEBOUNCE_MS) return
        lastLaunchAt = now

        try {
            repository.launch(app)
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
