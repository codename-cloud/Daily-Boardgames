package com.example.common

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Container-aware landscape flag provided by the root BoxWithConstraints in MainActivity.
 * When null (e.g. in standalone previews or tests), falls back to LocalConfiguration.
 */
val LocalContainerIsLandscape = compositionLocalOf<Boolean?> { null }

/**
 * Returns true when the current window container is wider than it is tall and wide enough
 * for a side-by-side layout. Responds accurately to split-screen and foldable resizing.
 */
@Composable
fun rememberIsLandscapeLayout(): Boolean {
    return LocalContainerIsLandscape.current
        ?: (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE)
}
