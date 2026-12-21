package com.mistwx.mistlive.ui.home

import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.mistwx.mistlive.domain.RowItem
import com.mistwx.mistlive.domain.buildRow
import com.mistwx.mistlive.ui.theme.GeistFontFamily
import com.mistwx.mistlive.ui.theme.MistColors
import com.mistwx.mistlive.ui.theme.MistLiveTheme
import com.mistwx.mistlive.ui.theme.Ui
import com.mistwx.mistlive.ui.theme.ui
import com.mistwx.mistlive.ui.theme.uiSp
import kotlin.math.roundToInt

private const val ADD_TILE_TITLE = "Enter Channel ID"
private const val ADD_TILE_DESCRIPTION =
    "Watch a private/unlisted channel by typing its channel ID. For example, \"wlce\" is used for WiderScan 24/7"

@Composable
fun DetailsPanel(
    focusedItem: RowItem?,
    scheduleLines: HomeScheduleLines,
    onThumbnailClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (focusedItem == null || focusedItem is RowItem.Divider) return

    val channel = when (focusedItem) {
        is RowItem.Favorite -> focusedItem.channel
        is RowItem.Normal -> focusedItem.channel
        is RowItem.AddTile -> null
        is RowItem.Divider -> return
    }

    val title = channel?.title ?: ADD_TILE_TITLE
    val viewers = channel?.viewers
    val description = channel?.description ?: ADD_TILE_DESCRIPTION

    Box(modifier = modifier.fillMaxSize()) {
        Text(
            text = title,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.uiSp(),
            letterSpacing = -0.7.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .offset(x = Ui.TITLE_X.ui(), y = Ui.TITLE_Y.ui())
                .width(Ui.TITLE_W.ui())
        )

        if (viewers != null) {
            Text(
                text = if (viewers == 1) "1 viewer" else "$viewers viewers",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.uiSp(),
                color = MistColors.Viewers,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier
                    .offset(x = Ui.VIEWERS_X.ui(), y = Ui.VIEWERS_Y.ui())
                    .width(Ui.VIEWERS_W.ui())
            )
        }

        Box(
            modifier = Modifier
                .offset(x = Ui.THUMB_X.ui(), y = Ui.THUMB_Y.ui())
                .size(width = Ui.THUMB_W.ui(), height = Ui.THUMB_H.ui())
                .clickable(onClick = onThumbnailClick),
            contentAlignment = Alignment.Center
        ) {
            if (channel == null) {
                Image(
                    painter = painterResource(id = R.drawable.privatestream),
                    contentDescription = ADD_TILE_TITLE,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val context = LocalContext.current
                val density = LocalDensity.current
                val thumbWPx = with(density) { Ui.THUMB_W.ui().toPx().roundToInt().coerceAtLeast(1) }
                val thumbHPx = with(density) { Ui.THUMB_H.ui().toPx().roundToInt().coerceAtLeast(1) }
                val failPainter = painterResource(id = R.drawable.thumbnailfail)

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(channel.thumbnailUrl)
                        .size(thumbWPx, thumbHPx)
                        .crossfade(false)
                        .build(),
                    contentDescription = channel.title,
                    error = failPainter,
                    fallback = failPainter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (description.isNotEmpty()) {
            Text(
                text = description,
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 20.uiSp(),
                    lineHeight = Ui.DESC_LINE_HEIGHT.uiSp(),
                    letterSpacing = -0.5.sp,
                    color = Color.White
                ),
                maxLines = Ui.DESC_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .offset(x = Ui.DESC_X.ui(), y = Ui.DESC_Y.ui())
                    .width(Ui.DESC_W.ui())
            )
        }

        if (channel != null) {
            scheduleLines.nowLine?.let { nowText ->
                Text(
                    text = nowText,
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.uiSp(),
                    color = Color.White,
                    maxLines = 1,
                    letterSpacing = -0.5.sp,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .offset(x = Ui.DESC_X.ui(), y = Ui.NOW_Y.ui())
                        .width(Ui.DESC_W.ui())
                )
            }
            scheduleLines.nextLine?.let { nextText ->
                Text(
                    text = nextText,
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 18.uiSp(),
                    color = MistColors.NextLine,
                    maxLines = 1,
                    letterSpacing = -0.5.sp,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .offset(x = Ui.DESC_X.ui(), y = Ui.NEXT_Y.ui())
                        .width(Ui.DESC_W.ui())
                )
            }
        }
    }
}

@Preview(
    name = "M3 Home Screen (Row + Details Panel)",
    device = "spec:width=1280dp,height=720dp,dpi=240"
)
@Composable
private fun HomeDetailsPreview() {
    val channels = listOf(
        Channel(
            id = "wlce",
            title = "24/7 Music & Weather | WiderScan: Oregon, Ohio",
            viewers = 14,
            description = "The familiar WeatherScan everyone knows and loves, but it's 16:9, and cleverly named WiderScan because it's wider than before.",
            iconUrl = null,
            thumbnailUrl = "",
            streamUrl = ""
        ),
        Channel(
            id = "wilb-tv",
            title = "WILB-TV",
            viewers = 3,
            description = "",
            iconUrl = null,
            thumbnailUrl = "",
            streamUrl = ""
        )
    )
    val row = buildRow(channels, setOf("wlce")).filterNot { it is RowItem.Divider }
    MistLiveTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            ChannelRow(
                items = row,
                hasFavorites = true,
                focusedIndex = 0,
                onItemClick = { _, _ -> }
            )
            DetailsPanel(
                focusedItem = row.first(),
                scheduleLines = HomeScheduleLines(
                    nowLine = "Now: WeatherScanning It: Oregon, OH  (until 11:00 PM)",
                    nextLine = "Next: somthing about OBS Studio crashing...  (11:00 PM)"
                )
            )
        }
    }
}
