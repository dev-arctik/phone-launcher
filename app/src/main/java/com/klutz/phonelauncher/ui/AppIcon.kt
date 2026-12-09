// app/src/main/java/com/klutz/phonelauncher/ui/AppIcon.kt
// Draws one app's icon, loading it in the background the first time and from the cache after that.
// Shared by the home grid and both pop-ups so every icon goes through the same small cache.

package com.klutz.phonelauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.klutz.phonelauncher.data.AppEntry
import com.klutz.phonelauncher.data.AppIcons

@Composable
fun AppIcon(app: AppEntry, icons: AppIcons, size: Dp) {
    // Start from the cache, so an icon seen before appears in the first frame instead of blinking in.
    val icon by produceState(initialValue = icons.cached(app), app.iconKey) {
        if (value == null) value = icons.load(app)
    }
    // A same-size box while loading, so the label below never jumps.
    Box(Modifier.size(size)) {
        icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}
