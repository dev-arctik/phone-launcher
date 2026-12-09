// app/src/main/java/com/klutz/phonelauncher/data/HiddenAppsStore.kt
// Remembers which apps the user hid from the home screen, so the choice survives restarts and reboots.
// A tiny SharedPreferences string set is enough here; DataStore would add a dependency for no gain.

package com.klutz.phonelauncher.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HiddenAppsStore(context: Context) {

    private val prefs = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    // Copy the set: SharedPreferences forbids mutating the instance it hands back.
    private val _hiddenKeys = MutableStateFlow(prefs.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet())
    val hiddenKeys: StateFlow<Set<String>> = _hiddenKeys.asStateFlow()

    fun hide(key: String) = save(_hiddenKeys.value + key)

    fun show(key: String) = save(_hiddenKeys.value - key)

    private fun save(keys: Set<String>) {
        _hiddenKeys.value = keys
        // commit (not apply) so the write is on disk even if the app is killed right after.
        prefs.edit(commit = true) { putStringSet(KEY_HIDDEN, keys) }
    }

    private companion object {
        const val KEY_HIDDEN = "hidden_app_keys"
    }
}
