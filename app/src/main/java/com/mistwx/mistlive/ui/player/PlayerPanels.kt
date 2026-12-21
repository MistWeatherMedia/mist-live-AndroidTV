package com.mistwx.mistlive.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.mistwx.mistlive.ui.theme.GeistFontFamily
import com.mistwx.mistlive.ui.theme.MistColors
import com.mistwx.mistlive.ui.theme.MistLiveTheme
import com.mistwx.mistlive.ui.theme.Ui
import com.mistwx.mistlive.ui.theme.ui
import com.mistwx.mistlive.ui.theme.uiSp
import kotlin.math.ceil

@Composable
fun SettingsPanel(
    state: PlayerOsdState,
    onRowClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!state.settingsOpen) return

    val favoriteText = if (state.isFavorite) "Remove from favorites" else "Add to favorites"
    val sleepText = if (state.sleepMinutes == 0) {
        "Sleep Timer: Off"
    } else {
        val leftMin = ceil(state.sleepRemainingSec / 60.0).toInt().coerceAtLeast(1)
        "Sleep Timer: ${state.sleepMinutes} min  ($leftMin left)"
    }
    val streamInfoText = if (state.streamInfoOn) "Stream Info: On" else "Stream Info: Off"
    val rows = listOf(favoriteText, sleepText, streamInfoText)

    Box(
        modifier = modifier
            .offset(x = Ui.SETTINGS_X.ui(), y = Ui.SETTINGS_Y.ui())
            .size(width = Ui.SETTINGS_W.ui(), height = Ui.SETTINGS_H.ui())
            .background(MistColors.SettingsPanelBg)
    ) {
        // Highlight bar: 384x44 at (8, 8 + 48*row)
        Box(
            modifier = Modifier
                .offset(x = 8.ui(), y = (8 + 48 * state.settingsRow).ui())
                .size(width = 384.ui(), height = 44.ui())
                .background(MistColors.SettingsHighlight)
        )

        rows.forEachIndexed { index, label ->
            val selected = index == state.settingsRow
            Box(
                modifier = Modifier
                    .offset(x = 8.ui(), y = (8 + 48 * index).ui())
                    .size(width = 384.ui(), height = 44.ui())
                    .clickable { onRowClick(index) },
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = label,
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 20.uiSp(),
                    color = if (selected) Color.White else MistColors.UnselectedRowText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .offset(x = 12.ui())
                        .width(360.ui())
                )
            }
        }
    }
}

@Composable
fun StreamInfoPanel(
    snapshot: StreamInfoSnapshot,
    modifier: Modifier = Modifier
) {
    val lines = listOf(
        snapshot.channelId,
        snapshot.stateText,
        snapshot.resolutionText,
        snapshot.frameRateText,
        snapshot.bitrateText,
        snapshot.bandwidthText,
        snapshot.memoryText,
        snapshot.uptimeText,
        snapshot.deviceText,
        snapshot.appText
    )

    Box(
        modifier = modifier
            .offset(x = Ui.STATS_X.ui(), y = Ui.STATS_Y.ui())
            .size(width = Ui.STATS_W.ui(), height = Ui.STATS_H.ui())
            .background(MistColors.StreamInfoBg)
    ) {
        lines.forEachIndexed { i, line ->
            Text(
                text = line,
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.uiSp(),
                letterSpacing = -0.5.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset(x = 16.ui(), y = (12 + 24 * i).ui())
                    .width(368.ui())
            )
        }
    }
}

@Composable
fun SleepBanner(
    remainingSec: Int,
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .offset(x = Ui.SLEEP_X.ui(), y = Ui.SLEEP_Y.ui())
            .size(width = Ui.SLEEP_W.ui(), height = Ui.SLEEP_H.ui())
            .background(MistColors.SettingsPanelBg)
            .clickable(onClick = onCancel),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Sleep timer: stopping in ${remainingSec}s - press any button to cancel",
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 20.uiSp(),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Preview(
    name = "M6 Settings, Stream Info & Sleep Banner",
    device = "spec:width=1280dp,height=720dp,dpi=240"
)
@Composable
private fun PlayerPanelsPreview() {
    MistLiveTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1D3B53))
        ) {
            SettingsPanel(
                state = PlayerOsdState(
                    settingsOpen = true,
                    settingsRow = 1,
                    isFavorite = true,
                    sleepMinutes = 60,
                    sleepRemainingSec = 47 * 60,
                    streamInfoOn = true
                )
            )
            StreamInfoPanel(
                snapshot = StreamInfoSnapshot(
                    channelId = "Channel: wlce",
                    stateText = "State: ready",
                    resolutionText = "Resolution: 1280x720",
                    frameRateText = "Frame rate: 60 fps",
                    bitrateText = "Bitrate: 3.5 Mbps",
                    bandwidthText = "Measured bandwidth: 8.2 Mbps",
                    memoryText = "Memory: normal",
                    uptimeText = "Uptime: 1h 05m 09s",
                    deviceText = "Device: Google TV   OS 14",
                    appText = "App: v2.0.0"
                )
            )
            SleepBanner(remainingSec = 27)
        }
    }
}
