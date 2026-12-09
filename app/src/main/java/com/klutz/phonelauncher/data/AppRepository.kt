// app/src/main/java/com/klutz/phonelauncher/data/AppRepository.kt
// Reads every launchable app from Android (via LauncherApps), opens apps, and reports installs/uninstalls.
// LauncherApps is the official API for home-screen apps: it handles work profiles and app updates for us.
// Icons are not loaded here: [icons] decodes them lazily, so the list itself loads in a few milliseconds.

package com.klutz.phonelauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

/**
 * One app tile on the home screen. [key] is stable across restarts, so it is what we save when hiding.
 * [iconKey] also changes when the app is updated, so a new icon replaces the cached old one.
 * Immutable (never changed after creation), which lets Compose skip redrawing tiles that didn't change.
 */
@Immutable
data class AppEntry(
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val iconKey: String,
)

class AppRepository(private val context: Context, iconSizePx: Int) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)

    val icons = AppIcons(iconSizePx)

    /** Loads all launchable apps sorted A–Z, without icons (see [icons]). */
    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.Default) {
        // PRIMARY strength ignores case and accents, so "eBay" sits next to "Email", not after "Zoom".
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
        val updateTimes = HashMap<String, Long>()

        val infos = launcherApps.getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != context.packageName }
        val apps = infos.map { info ->
            val key = info.componentName.flattenToString()
            val updatedAt = updateTimes.getOrPut(info.componentName.packageName) { lastUpdateTime(info) }
            AppEntry(
                key = key,
                label = info.label.toString().trim(),
                component = info.componentName,
                user = info.user,
                iconKey = "$key@$updatedAt",
            )
        }.sortedWith(compareBy(collator) { it.label })

        icons.update(infos.associateBy { it.componentName.flattenToString() }, apps.mapTo(HashSet()) { it.iconKey })
        apps
    }

    private fun lastUpdateTime(info: LauncherActivityInfo): Long =
        runCatching { context.packageManager.getPackageInfo(info.componentName.packageName, 0).lastUpdateTime }
            .getOrDefault(info.firstInstallTime)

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
