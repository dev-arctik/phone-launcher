// app/src/main/java/com/klutz/phonelauncher/ui/Theme.kt
// The launcher's only look: white text on solid black for maximum contrast, plus the shared sizes for the grid.
// Sizes live here so the clock block and the app cells always agree on what "one row" is.

package com.klutz.phonelauncher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object LauncherColors {
    val Background = Color.Black
    val Text = Color.White
    val SubtleText = Color(0xFFD0D0D0)
    val Field = Color(0xFF262626)
    val Accent = Color(0xFFFFD54F) // warm yellow: stands out on black for buttons and the focused search bar
}

object LauncherDimens {
    const val GRID_COLUMNS = 4
    val IconSize = 72.dp
    // About two rows of app cells tall, kept compact so Pinned, Recent and the start of All apps fit on screen.
    val ClockHeight = 232.dp
    // Minimum on-screen size for app names; see AppLabel for how it holds even at a small system font size.
    val LabelSize = 18.sp
    val BodyTextSize = 20.sp
    val TitleTextSize = 26.sp
    val HintTextSize = 17.sp
    val SectionTitleSize = 20.sp
    val ButtonHeight = 64.dp
}

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = LauncherColors.Background,
            onBackground = LauncherColors.Text,
            surface = Color(0xFF1A1A1A),
            onSurface = LauncherColors.Text,
            surfaceContainerHigh = Color(0xFF1A1A1A),
            primary = LauncherColors.Accent,
            onPrimary = Color.Black,
        ),
        content = content,
    )
}
