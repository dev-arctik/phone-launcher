// app/src/main/java/com/klutz/phonelauncher/data/AppIcons.kt
// Loads app icons on demand, off the main thread, at exactly the size they are drawn, and keeps a small cache.
// Icons are the launcher's biggest memory cost, so each one is decoded once and stored only in GPU memory.

package com.klutz.phonelauncher.data

import android.content.pm.LauncherActivityInfo
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppIcons(private val sizePx: Int) {

    // Keyed by AppEntry.iconKey (app + last update time), so an updated app gets its new icon automatically.
    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * BYTES_PER_PIXEL
    }

    // Where each icon comes from; replaced whenever the app list is reloaded.
    @Volatile
    private var sources: Map<String, LauncherActivityInfo> = emptyMap()

    /** Called after every list load: remembers the new sources and drops icons of apps that are gone or updated. */
    internal fun update(newSources: Map<String, LauncherActivityInfo>, liveIconKeys: Set<String>) {
        sources = newSources
        cache.snapshot().keys.filter { it !in liveIconKeys }.forEach(cache::remove)
    }

    /** The icon if it is already loaded, so a cell scrolled back into view draws it in the very first frame. */
    fun cached(app: AppEntry): ImageBitmap? = cache.get(app.iconKey)

    /** Loads the icon in the background (or returns the cached one). Null if the app vanished meanwhile. */
    suspend fun load(app: AppEntry): ImageBitmap? = cached(app) ?: withContext(Dispatchers.IO) {
        val info = sources[app.key] ?: return@withContext null
        val drawn = runCatching { info.getBadgedIcon(0).toBitmap(sizePx, sizePx) }.getOrNull() ?: return@withContext null
        // A HARDWARE bitmap lives only on the GPU; a normal one would be kept twice (in RAM and as a GPU texture).
        val gpuOnly = drawn.copy(Bitmap.Config.HARDWARE, false)
        if (gpuOnly != null) drawn.recycle()
        (gpuOnly ?: drawn).asImageBitmap().also { cache.put(app.iconKey, it) }
    }

    private companion object {
        const val BYTES_PER_PIXEL = 4
        // Room for about 80 icons at 72dp on this phone (~155 KB each): every app plus some slack.
        const val MAX_CACHE_BYTES = 12 * 1024 * 1024
    }
}
