package com.mistwx.mistlive.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mistwx.mistlive.R
import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.ui.theme.GeistFontFamily
import com.mistwx.mistlive.ui.theme.LocalUiScale
import com.mistwx.mistlive.ui.theme.MistColors
import com.mistwx.mistlive.ui.theme.MistLiveTheme
import com.mistwx.mistlive.ui.theme.TasaOrbiterFontFamily
import com.mistwx.mistlive.ui.theme.Ui
import com.mistwx.mistlive.ui.theme.overlayShadow
import com.mistwx.mistlive.ui.theme.ui
import com.mistwx.mistlive.ui.theme.uiSp
import kotlin.math.pow

private fun topShadeBrush(): Brush {
    val stops = (0..10).map { i ->
        val t = i / 10f
        t to Color.Black.copy(alpha = (1f - t).pow(1.6f))
    }
    return Brush.verticalGradient(colorStops = stops.toTypedArray())
}

private fun cornerShadeBrush(wPx: Float, hPx: Float): Brush {
    val e = (wPx + hPx) / 2f
    val stops = buildList {
        add(0f to Color.Transparent)
        add(0.45f to Color.Transparent)
        for (i in 1..10) {
            val t = 0.45f + 0.55f * i / 10f
            add(t to Color.Black.copy(alpha = ((t - 0.45f) / 0.55f).pow(1.4f)))
        }
    }
    return Brush.linearGradient(
        colorStops = stops.toTypedArray(),
        start = Offset.Zero,
        end = Offset(e, e)
    )
}

@Composable
fun OsdOverlay(
    channel: Channel,
    state: PlayerOsdState,
    onFadeFinished: () -> Unit,
    onCcClick: () -> Unit = {},
    onCogClick: () -> Unit = {},
    onSettingsRowClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val alphaState = animateFloatAsState(
        targetValue = if (state.visible) 1f else 0f,
        animationSpec = tween(durationMillis = 500, easing = LinearEasing),
        label = "osdFade"
    )

    LaunchedEffect(state.visible) {
        androidx.compose.runtime.snapshotFlow { alphaState.value }
            .collect { value ->
                if (!state.visible && value == 0f) {
                    onFadeFinished()
                }
            }
    }

    val scale = LocalUiScale.current.factor
    val shadow = overlayShadow(scale)
    val flattenedDesc = channel.description
        .replace('\n', ' ')
        .replace('\r', ' ')
        .trim()
    val topShade = remember { topShadeBrush() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alphaState.value }
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val cornerShade = remember(wPx, hPx) { cornerShadeBrush(wPx, hPx) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cornerShade)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.ui())
                .background(topShade)
        )

        val fallback = painterResource(id = R.drawable.fallback_icon)
        Box(
            modifier = Modifier
                .offset(x = Ui.OSD_ICON_X.ui(), y = Ui.OSD_ICON_Y.ui())
                .size(Ui.OSD_ICON.ui())
        ) {
            if (channel.iconUrl == null) {
                Image(
                    painter = fallback,
                    contentDescription = channel.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(channel.iconUrl)
                        .size(256, 256)
                        .crossfade(false)
                        .build(),
                    contentDescription = channel.title,
                    placeholder = fallback,
                    error = fallback,
                    fallback = fallback,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Title
        Text(
            text = channel.title,
            style = TextStyle(
                fontFamily = TasaOrbiterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.uiSp(),
                letterSpacing = -0.7.sp,
                color = Color.White,
                shadow = shadow
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .offset(x = Ui.OSD_TEXT_X.ui(), y = Ui.OSD_TITLE_Y.ui())
                .width(Ui.OSD_TEXT_W.ui())
        )

        // Description
        if (flattenedDesc.isNotEmpty()) {
            Text(
                text = flattenedDesc,
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.uiSp(),
                    letterSpacing = -0.2.sp,
                    color = MistColors.OverlayDescription,
                    shadow = shadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset(x = Ui.OSD_TEXT_X.ui(), y = Ui.OSD_DESC_Y.ui())
                    .width(Ui.OSD_TEXT_W.ui())
            )
        }

        // Now line
        state.nowLine?.let { nowText ->
            Text(
                text = nowText,
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.uiSp(),
                    letterSpacing = -0.5.sp,
                    color = Color.White,
                    shadow = shadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset(x = Ui.OSD_TEXT_X.ui(), y = Ui.OSD_NOW_Y.ui())
                    .width(Ui.OSD_TEXT_W.ui())
            )
        }

        // Next line
        state.nextLine?.let { nextText ->
            Text(
                text = nextText,
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.uiSp(),
                    letterSpacing = -0.5.sp,
                    color = MistColors.NextLine,
                    shadow = shadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset(x = Ui.OSD_TEXT_X.ui(), y = Ui.OSD_NEXT_Y.ui())
                    .width(Ui.OSD_TEXT_W.ui())
            )
        }

        // el clock
        Text(
            text = state.clockText,
            style = TextStyle(
                fontFamily = TasaOrbiterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.uiSp(),
                color = Color.White,
                textAlign = TextAlign.End,
                shadow = shadow
            ),
            maxLines = 1,
            modifier = Modifier
                .offset(x = (Ui.OSD_CLOCK_RIGHT - 200).ui(), y = Ui.OSD_TITLE_Y.ui())
                .width(200.ui())
        )

        // Caption status for the status of the caption
        if (state.captionStatus.isNotEmpty()) {
            Text(
                text = state.captionStatus,
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.uiSp(),
                    color = Color.White,
                    textAlign = TextAlign.End,
                    shadow = shadow
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset(x = (Ui.OSD_CLOCK_RIGHT - 400).ui(), y = Ui.OSD_CAPTION_STATUS_Y.ui())
                    .width(400.ui())
            )
        }

        // CC button
        Image(
            painter = painterResource(
                id = if (state.focusedControl == OsdControl.CC) R.drawable.caption_select else R.drawable.caption
            ),
            contentDescription = "Closed Captions",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(x = Ui.CC_X.ui(), y = Ui.CC_Y.ui())
                .size(width = Ui.CC_W.ui(), height = Ui.CC_H.ui())
                .clickable(onClick = onCcClick)
        )

        // Settings
        Image(
            painter = painterResource(
                id = if (state.focusedControl == OsdControl.COG) R.drawable.settings_cog_select else R.drawable.settings_cog
            ),
            contentDescription = "Settings",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(x = Ui.COG_X.ui(), y = Ui.COG_Y.ui())
                .size(Ui.COG.ui())
                .clickable(onClick = onCogClick)
        )

        // Settings panel
        SettingsPanel(
            state = state,
            onRowClick = onSettingsRowClick
        )
    }
}

@Preview(
    name = "M5 Player OSD Overlay",
    device = "spec:width=1280dp,height=720dp,dpi=240"
)
@Composable
private fun OsdOverlayPreview() {
    val sampleChannel = Channel(
        id = "wlce",
        title = "24/7 Music & Weather | WiderScan: Oregon, Ohio",
        viewers = 14,
        description = "The familiar WeatherScan everyone knows and loves, but it's 16:9, and cleverly named WiderScan because it's wider than before.",
        iconUrl = null,
        thumbnailUrl = "",
        streamUrl = ""
    )
    MistLiveTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1D3B53))
        ) {
            OsdOverlay(
                channel = sampleChannel,
                state = PlayerOsdState(
                    visible = true,
                    focusedControl = OsdControl.CC,
                    captionStatus = "Captions: Off",
                    clockText = "10:58 PM",
                    nowLine = "Now: WeatherScanning It: Oregon, OH  (until 11:00 PM)",
                    nextLine = "Next: There Is No More... OBS Studio Will Crash!!  (11:00 PM)"
                ),
                onFadeFinished = {}
            )
        }
    }
}
