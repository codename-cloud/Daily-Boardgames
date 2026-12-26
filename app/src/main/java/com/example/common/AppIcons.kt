package com.example.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal fun buildMaterialIcon(
    name: String,
    autoMirror: Boolean = false,
    block: PathBuilder.() -> Unit
): ImageVector = buildMultiPathIcon(name, autoMirror) {
    solidBlackPath(block)
}

internal inline fun buildMultiPathIcon(
    name: String,
    autoMirror: Boolean = false,
    block: ImageVector.Builder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).apply(block).build()

internal fun ImageVector.Builder.solidBlackPath(block: PathBuilder.() -> Unit) {
    path(fill = SolidColor(Color.Black), pathBuilder = block)
}

/**
 * Local vector definitions for Material icons outside material-icons-core,
 * allowing removal of the heavyweight material-icons-extended artifact.
 */
object AppIcons {
    val AcUnit: ImageVector get() = AppIconsPathA.AcUnit
    val AutoAwesome: ImageVector get() = AppIconsPathA.AutoAwesome
    val Backspace: ImageVector get() = AppIconsPathA.Backspace
    val BarChart: ImageVector get() = AppIconsPathA.BarChart
    val Celebration: ImageVector get() = AppIconsPathA.Celebration
    val CloudDownload: ImageVector get() = AppIconsPathA.CloudDownload
    val CloudUpload: ImageVector get() = AppIconsPathA.CloudUpload
    val ContentCopy: ImageVector get() = AppIconsPathA.ContentCopy
    val Description: ImageVector get() = AppIconsPathA.Description
    val EmojiEvents: ImageVector get() = AppIconsPathA.EmojiEvents
    val ErrorOutline: ImageVector get() = AppIconsPathA.ErrorOutline
    val Folder: ImageVector get() = AppIconsPathB.Folder
    val FolderOpen: ImageVector get() = AppIconsPathB.FolderOpen
    val HelpOutline: ImageVector get() = AppIconsPathB.HelpOutline
    val InstallMobile: ImageVector get() = AppIconsPathB.InstallMobile
    val Lightbulb: ImageVector get() = AppIconsPathB.Lightbulb
    val LocalFireDepartment: ImageVector get() = AppIconsPathB.LocalFireDepartment
    val MenuBook: ImageVector get() = AppIconsPathB.MenuBook
    val OpenInNew: ImageVector get() = AppIconsPathB.OpenInNew
    val OpenWith: ImageVector get() = AppIconsPathB.OpenWith
    val Palette: ImageVector get() = AppIconsPathB.Palette
    val Pause: ImageVector get() = AppIconsPathC.Pause
    val RadioButtonUnchecked: ImageVector get() = AppIconsPathC.RadioButtonUnchecked
    val RestartAlt: ImageVector get() = AppIconsPathC.RestartAlt
    val Shuffle: ImageVector get() = AppIconsPathC.Shuffle
    val SkipNext: ImageVector get() = AppIconsPathC.SkipNext
    val SportsEsports: ImageVector get() = AppIconsPathC.SportsEsports
    val SystemUpdate: ImageVector get() = AppIconsPathC.SystemUpdate
    val Tune: ImageVector get() = AppIconsPathC.Tune
    val ZoomIn: ImageVector get() = AppIconsPathC.ZoomIn
    val ZoomOut: ImageVector get() = AppIconsPathC.ZoomOut
}
