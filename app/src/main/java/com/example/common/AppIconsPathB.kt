package com.example.common

import androidx.compose.ui.graphics.vector.ImageVector

internal object AppIconsPathB {
    private var _folder: ImageVector? = null
    val Folder: ImageVector
        get() {
            _folder?.let { return it }
            return buildMaterialIcon("Folder") {
                moveTo(10.0f, 4.0f)
                horizontalLineTo(4.0f)
                curveToRelative(-1.1f, 0.0f, -1.99f, 0.9f, -1.99f, 2.0f)
                lineTo(2.0f, 18.0f)
                curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                horizontalLineToRelative(16.0f)
                curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                verticalLineTo(8.0f)
                curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                horizontalLineToRelative(-8.0f)
                lineToRelative(-2.0f, -2.0f)
                close()
            }.also { _folder = it }
        }

    private var _folderOpen: ImageVector? = null
    val FolderOpen: ImageVector
        get() {
            _folderOpen?.let { return it }
            return buildMaterialIcon("FolderOpen") {
                moveTo(20.0f, 6.0f)
                horizontalLineToRelative(-8.0f)
                lineToRelative(-2.0f, -2.0f)
                lineTo(4.0f, 4.0f)
                curveToRelative(-1.1f, 0.0f, -1.99f, 0.9f, -1.99f, 2.0f)
                lineTo(2.0f, 18.0f)
                curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                horizontalLineToRelative(16.0f)
                curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                lineTo(22.0f, 8.0f)
                curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                close()
                moveTo(20.0f, 18.0f)
                lineTo(4.0f, 18.0f)
                lineTo(4.0f, 8.0f)
                horizontalLineToRelative(16.0f)
                verticalLineToRelative(10.0f)
                close()
            }.also { _folderOpen = it }
        }

    private var _helpOutline: ImageVector? = null
    val HelpOutline: ImageVector
        get() {
            _helpOutline?.let { return it }
            return buildMaterialIcon("HelpOutline", autoMirror = true) {
                moveTo(11.0f, 18.0f)
                horizontalLineToRelative(2.0f)
                verticalLineToRelative(-2.0f)
                horizontalLineToRelative(-2.0f)
                verticalLineToRelative(2.0f)
                close()
                moveTo(12.0f, 2.0f)
                curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
                close()
                moveTo(12.0f, 20.0f)
                curveToRelative(-4.41f, 0.0f, -8.0f, -3.59f, -8.0f, -8.0f)
                reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
                reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
                reflectiveCurveToRelative(-3.59f, 8.0f, -8.0f, 8.0f)
                close()
                moveTo(12.0f, 6.0f)
                curveToRelative(-2.21f, 0.0f, -4.0f, 1.79f, -4.0f, 4.0f)
                horizontalLineToRelative(2.0f)
                curveToRelative(0.0f, -1.1f, 0.9f, -2.0f, 2.0f, -2.0f)
                reflectiveCurveToRelative(2.0f, 0.9f, 2.0f, 2.0f)
                curveToRelative(0.0f, 2.0f, -3.0f, 1.75f, -3.0f, 5.0f)
                horizontalLineToRelative(2.0f)
                curveToRelative(0.0f, -2.25f, 3.0f, -2.5f, 3.0f, -5.0f)
                curveToRelative(0.0f, -2.21f, -1.79f, -4.0f, -4.0f, -4.0f)
                close()
            }.also { _helpOutline = it }
        }

    private var _installMobile: ImageVector? = null
    val InstallMobile: ImageVector
        get() {
            _installMobile?.let { return it }
            return buildMultiPathIcon("InstallMobile") {
                solidBlackPath {
                    moveTo(17.0f, 18.0f)
                    horizontalLineTo(7.0f)
                    verticalLineTo(6.0f)
                    horizontalLineToRelative(7.0f)
                    verticalLineTo(1.0f)
                    horizontalLineTo(7.0f)
                    curveTo(5.9f, 1.0f, 5.0f, 1.9f, 5.0f, 3.0f)
                    verticalLineToRelative(18.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-5.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineTo(18.0f)
                    close()
                }
                solidBlackPath {
                    moveTo(18.0f, 14.0f)
                    lineToRelative(5.0f, -5.0f)
                    lineToRelative(-1.41f, -1.41f)
                    lineToRelative(-2.59f, 2.58f)
                    lineToRelative(0.0f, -7.17f)
                    lineToRelative(-2.0f, 0.0f)
                    lineToRelative(0.0f, 7.17f)
                    lineToRelative(-2.59f, -2.58f)
                    lineToRelative(-1.41f, 1.41f)
                    close()
                }
            }.also { _installMobile = it }
        }

    private var _lightbulb: ImageVector? = null
    val Lightbulb: ImageVector
        get() {
            _lightbulb?.let { return it }
            return buildMaterialIcon("Lightbulb") {
                moveTo(9.0f, 21.0f)
                curveToRelative(0.0f, 0.5f, 0.4f, 1.0f, 1.0f, 1.0f)
                horizontalLineToRelative(4.0f)
                curveToRelative(0.6f, 0.0f, 1.0f, -0.5f, 1.0f, -1.0f)
                verticalLineToRelative(-1.0f)
                lineTo(9.0f, 20.0f)
                verticalLineToRelative(1.0f)
                close()
                moveTo(12.0f, 2.0f)
                curveTo(8.1f, 2.0f, 5.0f, 5.1f, 5.0f, 9.0f)
                curveToRelative(0.0f, 2.4f, 1.2f, 4.5f, 3.0f, 5.7f)
                lineTo(8.0f, 17.0f)
                curveToRelative(0.0f, 0.5f, 0.4f, 1.0f, 1.0f, 1.0f)
                horizontalLineToRelative(6.0f)
                curveToRelative(0.6f, 0.0f, 1.0f, -0.5f, 1.0f, -1.0f)
                verticalLineToRelative(-2.3f)
                curveToRelative(1.8f, -1.3f, 3.0f, -3.4f, 3.0f, -5.7f)
                curveToRelative(0.0f, -3.9f, -3.1f, -7.0f, -7.0f, -7.0f)
                close()
            }.also { _lightbulb = it }
        }

    private var _localFireDepartment: ImageVector? = null
    val LocalFireDepartment: ImageVector
        get() {
            _localFireDepartment?.let { return it }
            return buildMultiPathIcon("LocalFireDepartment") {
                solidBlackPath {
                    moveTo(12.0f, 12.9f)
                    lineToRelative(-2.13f, 2.09f)
                    curveTo(9.31f, 15.55f, 9.0f, 16.28f, 9.0f, 17.06f)
                    curveTo(9.0f, 18.68f, 10.35f, 20.0f, 12.0f, 20.0f)
                    reflectiveCurveToRelative(3.0f, -1.32f, 3.0f, -2.94f)
                    curveToRelative(0.0f, -0.78f, -0.31f, -1.52f, -0.87f, -2.07f)
                    lineTo(12.0f, 12.9f)
                    close()
                }
                solidBlackPath {
                    moveTo(16.0f, 6.0f)
                    lineToRelative(-0.44f, 0.55f)
                    curveTo(14.38f, 8.02f, 12.0f, 7.19f, 12.0f, 5.3f)
                    verticalLineTo(2.0f)
                    curveToRelative(0.0f, 0.0f, -8.0f, 4.0f, -8.0f, 11.0f)
                    curveToRelative(0.0f, 2.92f, 1.56f, 5.47f, 3.89f, 6.86f)
                    curveTo(7.33f, 19.07f, 7.0f, 18.1f, 7.0f, 17.06f)
                    curveToRelative(0.0f, -1.32f, 0.52f, -2.56f, 1.47f, -3.5f)
                    lineTo(12.0f, 10.1f)
                    lineToRelative(3.53f, 3.47f)
                    curveToRelative(0.95f, 0.93f, 1.47f, 2.17f, 1.47f, 3.5f)
                    curveToRelative(0.0f, 1.02f, -0.31f, 1.96f, -0.85f, 2.75f)
                    curveToRelative(1.89f, -1.15f, 3.29f, -3.06f, 3.71f, -5.3f)
                    curveTo(20.52f, 10.97f, 18.79f, 7.62f, 16.0f, 6.0f)
                    close()
                }
            }.also { _localFireDepartment = it }
        }

    private var _menuBook: ImageVector? = null
    val MenuBook: ImageVector
        get() {
            _menuBook?.let { return it }
            return buildMultiPathIcon("MenuBook", autoMirror = true) {
                solidBlackPath {
                    moveTo(21.0f, 5.0f)
                    curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
                    curveToRelative(-1.95f, 0.0f, -4.05f, 0.4f, -5.5f, 1.5f)
                    curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                    reflectiveCurveTo(2.45f, 4.9f, 1.0f, 6.0f)
                    verticalLineToRelative(14.65f)
                    curveToRelative(0.0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
                    curveToRelative(0.1f, 0.0f, 0.15f, -0.05f, 0.25f, -0.05f)
                    curveTo(3.1f, 20.45f, 5.05f, 20.0f, 6.5f, 20.0f)
                    curveToRelative(1.95f, 0.0f, 4.05f, 0.4f, 5.5f, 1.5f)
                    curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                    curveToRelative(1.65f, 0.0f, 3.35f, 0.3f, 4.75f, 1.05f)
                    curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
                    curveToRelative(0.25f, 0.0f, 0.5f, -0.25f, 0.5f, -0.5f)
                    verticalLineTo(6.0f)
                    curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21.0f, 5.0f)
                    close()
                    moveTo(21.0f, 18.5f)
                    curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
                    curveToRelative(-1.7f, 0.0f, -4.15f, 0.65f, -5.5f, 1.5f)
                    verticalLineTo(8.0f)
                    curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                    curveToRelative(1.2f, 0.0f, 2.4f, 0.15f, 3.5f, 0.5f)
                    verticalLineTo(18.5f)
                    close()
                }
                solidBlackPath {
                    moveTo(17.5f, 10.5f)
                    curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                    verticalLineTo(9.24f)
                    curveTo(19.21f, 9.09f, 18.36f, 9.0f, 17.5f, 9.0f)
                    curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                    verticalLineToRelative(1.66f)
                    curveTo(14.13f, 10.85f, 15.7f, 10.5f, 17.5f, 10.5f)
                    close()
                }
                solidBlackPath {
                    moveTo(13.0f, 12.49f)
                    verticalLineToRelative(1.66f)
                    curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                    curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                    verticalLineTo(11.9f)
                    curveToRelative(-0.79f, -0.15f, -1.64f, -0.24f, -2.5f, -0.24f)
                    curveTo(15.8f, 11.66f, 14.26f, 11.96f, 13.0f, 12.49f)
                    close()
                }
                solidBlackPath {
                    moveTo(17.5f, 14.33f)
                    curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                    verticalLineToRelative(1.66f)
                    curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                    curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                    verticalLineToRelative(-1.52f)
                    curveTo(19.21f, 14.41f, 18.36f, 14.33f, 17.5f, 14.33f)
                    close()
                }
            }.also { _menuBook = it }
        }

    private var _openInNew: ImageVector? = null
    val OpenInNew: ImageVector
        get() {
            _openInNew?.let { return it }
            return buildMaterialIcon("OpenInNew", autoMirror = true) {
                moveTo(19.0f, 19.0f)
                horizontalLineTo(5.0f)
                verticalLineTo(5.0f)
                horizontalLineToRelative(7.0f)
                verticalLineTo(3.0f)
                horizontalLineTo(5.0f)
                curveToRelative(-1.11f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                verticalLineToRelative(14.0f)
                curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
                horizontalLineToRelative(14.0f)
                curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                verticalLineToRelative(-7.0f)
                horizontalLineToRelative(-2.0f)
                verticalLineToRelative(7.0f)
                close()
                moveTo(14.0f, 3.0f)
                verticalLineToRelative(2.0f)
                horizontalLineToRelative(3.59f)
                lineToRelative(-9.83f, 9.83f)
                lineToRelative(1.41f, 1.41f)
                lineTo(19.0f, 6.41f)
                verticalLineTo(10.0f)
                horizontalLineToRelative(2.0f)
                verticalLineTo(3.0f)
                horizontalLineToRelative(-7.0f)
                close()
            }.also { _openInNew = it }
        }

    private var _openWith: ImageVector? = null
    val OpenWith: ImageVector
        get() {
            _openWith?.let { return it }
            return buildMaterialIcon("OpenWith") {
                moveTo(10.0f, 9.0f)
                horizontalLineToRelative(4.0f)
                lineTo(14.0f, 6.0f)
                horizontalLineToRelative(3.0f)
                lineToRelative(-5.0f, -5.0f)
                lineToRelative(-5.0f, 5.0f)
                horizontalLineToRelative(3.0f)
                verticalLineToRelative(3.0f)
                close()
                moveTo(9.0f, 10.0f)
                lineTo(6.0f, 10.0f)
                lineTo(6.0f, 7.0f)
                lineToRelative(-5.0f, 5.0f)
                lineToRelative(5.0f, 5.0f)
                verticalLineToRelative(-3.0f)
                horizontalLineToRelative(3.0f)
                verticalLineToRelative(-4.0f)
                close()
                moveTo(23.0f, 12.0f)
                lineToRelative(-5.0f, -5.0f)
                verticalLineToRelative(3.0f)
                horizontalLineToRelative(-3.0f)
                verticalLineToRelative(4.0f)
                horizontalLineToRelative(3.0f)
                verticalLineToRelative(3.0f)
                lineToRelative(5.0f, -5.0f)
                close()
                moveTo(14.0f, 15.0f)
                horizontalLineToRelative(-4.0f)
                verticalLineToRelative(3.0f)
                lineTo(7.0f, 18.0f)
                lineToRelative(5.0f, 5.0f)
                lineToRelative(5.0f, -5.0f)
                horizontalLineToRelative(-3.0f)
                verticalLineToRelative(-3.0f)
                close()
            }.also { _openWith = it }
        }

    private var _palette: ImageVector? = null
    val Palette: ImageVector
        get() {
            _palette?.let { return it }
            return buildMaterialIcon("Palette") {
                moveTo(12.0f, 2.0f)
                curveTo(6.49f, 2.0f, 2.0f, 6.49f, 2.0f, 12.0f)
                reflectiveCurveToRelative(4.49f, 10.0f, 10.0f, 10.0f)
                curveToRelative(1.38f, 0.0f, 2.5f, -1.12f, 2.5f, -2.5f)
                curveToRelative(0.0f, -0.61f, -0.23f, -1.2f, -0.64f, -1.67f)
                curveToRelative(-0.08f, -0.1f, -0.13f, -0.21f, -0.13f, -0.33f)
                curveToRelative(0.0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
                horizontalLineTo(16.0f)
                curveToRelative(3.31f, 0.0f, 6.0f, -2.69f, 6.0f, -6.0f)
                curveTo(22.0f, 6.04f, 17.51f, 2.0f, 12.0f, 2.0f)
                close()
                moveTo(17.5f, 13.0f)
                curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
                curveToRelative(0.0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f)
                reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                curveTo(19.0f, 12.33f, 18.33f, 13.0f, 17.5f, 13.0f)
                close()
                moveTo(14.5f, 9.0f)
                curveTo(13.67f, 9.0f, 13.0f, 8.33f, 13.0f, 7.5f)
                curveTo(13.0f, 6.67f, 13.67f, 6.0f, 14.5f, 6.0f)
                reflectiveCurveTo(16.0f, 6.67f, 16.0f, 7.5f)
                curveTo(16.0f, 8.33f, 15.33f, 9.0f, 14.5f, 9.0f)
                close()
                moveTo(5.0f, 11.5f)
                curveTo(5.0f, 10.67f, 5.67f, 10.0f, 6.5f, 10.0f)
                reflectiveCurveTo(8.0f, 10.67f, 8.0f, 11.5f)
                curveTo(8.0f, 12.33f, 7.33f, 13.0f, 6.5f, 13.0f)
                reflectiveCurveTo(5.0f, 12.33f, 5.0f, 11.5f)
                close()
                moveTo(11.0f, 7.5f)
                curveTo(11.0f, 8.33f, 10.33f, 9.0f, 9.5f, 9.0f)
                reflectiveCurveTo(8.0f, 8.33f, 8.0f, 7.5f)
                curveTo(8.0f, 6.67f, 8.67f, 6.0f, 9.5f, 6.0f)
                reflectiveCurveTo(11.0f, 6.67f, 11.0f, 7.5f)
                close()
            }.also { _palette = it }
        }

}
