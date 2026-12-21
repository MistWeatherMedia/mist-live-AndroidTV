package com.mistwx.mistlive.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

@Immutable
data class UiScale(val factor: Float)

val LocalUiScale = compositionLocalOf { UiScale(1f) }
@Composable
fun UiRoot(content: @Composable () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val factor = minOf(constraints.maxWidth / 1280f, constraints.maxHeight / 720f)
        val density = LocalDensity.current
        val widthDp = with(density) { (1280f * factor).toDp() }
        val heightDp = with(density) { (720f * factor).toDp() }

        Box(
            modifier = Modifier
                .size(width = widthDp, height = heightDp)
                .clipToBounds()
        ) {
            CompositionLocalProvider(LocalUiScale provides UiScale(factor)) {
                content()
            }
        }
    }
}

@Composable
fun Int.ui(): Dp = with(LocalDensity.current) {
    (this@ui * LocalUiScale.current.factor).toDp()
}

@Composable
fun Int.uiSp(): TextUnit = with(LocalDensity.current) {
    (this@uiSp * LocalUiScale.current.factor).toSp()
}

object Ui {
    // Home screen
    const val ROW_Y = 120
    const val ICON = 120
    const val ICON_GAP = 20
    const val FOCUS_X = 130
    const val ROW_CLIP_LEFT = 30
    const val ROW_CLIP_RIGHT = 1180
    const val FADE_W = 100
    const val FOCUS_RING_OUTSET = 10
    const val FOCUS_RING_STROKE = 6
    const val FOCUS_RING_CORNER = 8
    const val THUMB_X = 130
    const val THUMB_Y = 320
    const val THUMB_W = 640
    const val THUMB_H = 360
    const val TITLE_X = 128
    const val TITLE_Y = 270
    const val TITLE_W = 650
    const val VIEWERS_X = 1060
    const val VIEWERS_Y = 268
    const val VIEWERS_W = 110
    const val DESC_X = 810
    const val DESC_Y = 315
    const val DESC_W = 360
    const val DESC_LINES = 7
    const val DESC_LINE_HEIGHT = 36
    const val NOW_Y = 590
    const val NEXT_Y = 620

    // Player overlay
    const val OSD_ICON_X = 64
    const val OSD_ICON_Y = 32
    const val OSD_ICON = 72
    const val OSD_TEXT_X = 152
    const val OSD_TEXT_W = 820
    const val OSD_TITLE_Y = 36
    const val OSD_DESC_Y = 78
    const val OSD_NOW_Y = 108
    const val OSD_NEXT_Y = 132
    const val OSD_CLOCK_RIGHT = 1216
    const val OSD_CAPTION_STATUS_Y = 598
    const val CC_X = 1116
    const val CC_Y = 630
    const val CC_W = 80
    const val CC_H = 70
    const val COG_X = 1170
    const val COG_Y = 632
    const val COG = 66
    const val SETTINGS_X = 816
    const val SETTINGS_Y = 424
    const val SETTINGS_W = 400
    const val SETTINGS_H = 160
    const val STATS_X = 64
    const val STATS_Y = 190
    const val STATS_W = 400
    const val STATS_H = 274
    const val SLEEP_X = 260
    const val SLEEP_Y = 330
    const val SLEEP_W = 760
    const val SLEEP_H = 56
}
