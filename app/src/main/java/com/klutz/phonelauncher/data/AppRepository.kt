// app/src/main/java/com/klutz/phonelauncher/data/AppRepository.kt
// Reads every launchable app from Android (via LauncherApps), opens apps, and reports installs/uninstalls.
// LauncherApps is the official API for home-screen apps: it handles work profiles and app updates for us.

package com.klutz.phonelauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

/** One app tile on the home screen. [key] is stable across restarts, so it is what we save when hiding. */
data class AppEntry(
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
)

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)

    /** Loads all launchable apps sorted A–Z. Icons are rendered at [iconSizePx] once here, not on every scroll. */
    suspend fun loadApps(iconSizePx: Int): List<AppEntry> = withContext(Dispatchers.Default) {
        // PRIMARY strength ignores case and accents, so "eBay" sits next to "Email", not after "Zoom".
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }

        launcherApps.getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != context.packageName }
            .map { info ->
                AppEntry(
                    key = info.componentName.flattenToString(),
                    label = info.label.toString().trim(),
                    component = info.componentName,
                    user = info.user,
                    icon = info.getBadgedIcon(0).toBitmap(iconSizePx, iconSizePx).asImageBitmap(),
                )
            }
            .sortedWith(compareBy(collator) { it.label })
    }

    /** Opens the app. Throws if it was uninstalled or disabled a moment ago; the caller shows a message. */
    fun launch(app: AppEntry) {
        launcherApps.startMainActivity(app.component, app.user, null, null)
    }

    /** Opens Android's own App info page (Uninstall, Force stop, Storage). Throws like [launch]. */
    fun openAppInfo(app: AppEntry) {
        launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
    }

    /** Calls [onChange] whenever an app is installed, removed or updated. Returns a function that stops listening. */
    fun observeChanges(onChange: () -> Unit): () -> Unit {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) = onChange()
            override fun onPackageRemoved(packageName: String, user: UserHandle) = onChange()
            override fun onPackageChanged(packageName: String, user: UserHandle) = onChange()
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        return { launcherApps.unregisterCallback(callback) }
    }
}
