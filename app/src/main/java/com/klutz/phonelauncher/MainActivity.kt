// app/src/main/java/com/klutz/phonelauncher/MainActivity.kt
// The launcher's only activity: it is what Android shows when Home is pressed (once set as the default home app).
// It draws HomeScreen and turns Home/Back presses into "go back to the top" instead of leaving the launcher.

package com.klutz.phonelauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.klutz.phonelauncher.ui.HomeScreen
import com.klutz.phonelauncher.ui.LauncherTheme
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {

    // Drop-oldest buffer so a press is never lost and never piles up.
    private val resetRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Black background behind light status/nav bar icons, matching the launcher's look.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        // A home screen has nothing "behind" it, so Back just returns to the top instead of closing it.
        onBackPressedDispatcher.addCallback(this) { resetRequests.tryEmit(Unit) }

        setContent {
            LauncherTheme {
                HomeScreen(resetRequests = resetRequests)
            }
        }
    }

    // Android calls this when Home is pressed while the launcher is already open.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        resetRequests.tryEmit(Unit)
    }
}
