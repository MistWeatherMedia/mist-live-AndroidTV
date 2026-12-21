package com.mistwx.mistlive.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mistwx.mistlive.R
import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.domain.RowItem
import com.mistwx.mistlive.domain.buildRow
import com.mistwx.mistlive.ui.theme.MistColors
import com.mistwx.mistlive.ui.theme.MistLiveTheme
import com.mistwx.mistlive.ui.theme.Ui
import com.mistwx.mistlive.ui.theme.ui
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

private const val ROW_CONTAINER_Y = 100
private const val ROW_CONTAINER_HEIGHT = 160

fun Modifier.rowEdgeFades(
    fadePx: Float,
    showLeft: Boolean = true,
    showRight: Boolean = true
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val stops = (0..8).map { i ->
            val t = i / 8f
            t to Color.Black.copy(alpha = 0.5f * (1f + cos(PI.toFloat() * (1f - t))))
        }
        if (showLeft) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = stops.toTypedArray(),
                    startX = 0f,
                    endX = fadePx
                ),
                size = Size(fadePx, size.height),
                blendMode = BlendMode.DstIn
            )
        }
        if (showRight) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = stops.reversed().map { (1f - it.first) to it.second }.toTypedArray(),
                    startX = size.width - fadePx,
                    endX = size.width
                ),
                topLeft = Offset(size.width - fadePx, 0f),
                size = Size(fadePx, size.height),
                blendMode = BlendMode.DstIn
            )
        }
    }

@Composable
fun ChannelRow(
    items: List<RowItem>,
    hasFavorites: Boolean,
    focusedIndex: Int,
    onItemClick: (Int, RowItem) -> Unit,
    onSetFocusedIndex: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fadePx = with(density) { Ui.FADE_W.ui().toPx() }
    val stepPx = with(density) { (Ui.ICON + Ui.ICON_GAP).ui().toPx() }
    val focusInRowX = Ui.FOCUS_X - Ui.ROW_CLIP_LEFT
    val focusInRowPx = with(density) { focusInRowX.ui().toPx() }
    val firstNormalIndex = items.indexOfFirst { it is RowItem.Normal }
    val scrollAnim = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var hasInitializedScroll by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(focusedIndex, items.size, stepPx) {
        if (!isDragging && items.isNotEmpty() && focusedIndex in items.indices && stepPx > 0f) {
            val targetPx = focusedIndex * stepPx
            if (!hasInitializedScroll) {
                scrollAnim.snapTo(targetPx)
                hasInitializedScroll = true
            } else {
                scrollAnim.animateTo(
                    targetValue = targetPx,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val clipWidth = Ui.ROW_CLIP_RIGHT - Ui.ROW_CLIP_LEFT
    val iconTopInContainer = Ui.ROW_Y - ROW_CONTAINER_Y
    val maxScrollPx = ((items.size - 1).coerceAtLeast(0)) * stepPx

    Box(
        modifier = modifier
            .offset(x = Ui.ROW_CLIP_LEFT.ui(), y = ROW_CONTAINER_Y.ui())
            .size(width = clipWidth.ui(), height = ROW_CONTAINER_HEIGHT.ui())
            .clipToBounds()
            .pointerInput(stepPx, items.size) {
                if (stepPx <= 0f || items.isEmpty()) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                    },
                    onDragEnd = {
                        val targetIndex = (scrollAnim.value / stepPx)
                            .roundToInt()
                            .coerceIn(0, items.lastIndex)
                        isDragging = false
                        onSetFocusedIndex(targetIndex)
                        scope.launch {
                            scrollAnim.animateTo(
                                targetValue = targetIndex * stepPx,
                                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                            )
                        }
                    },
                    onDragCancel = {
                        val targetIndex = (scrollAnim.value / stepPx)
                            .roundToInt()
                            .coerceIn(0, items.lastIndex)
                        isDragging = false
                        onSetFocusedIndex(targetIndex)
                        scope.launch {
                            scrollAnim.animateTo(
                                targetValue = targetIndex * stepPx,
                                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                            )
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val nextOffset = (scrollAnim.value - dragAmount).coerceIn(0f, maxScrollPx)
                        scope.launch {
                            scrollAnim.snapTo(nextOffset)
                        }
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rowEdgeFades(fadePx = fadePx, showLeft = true, showRight = true)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Ui.ICON_GAP.ui()),
                modifier = Modifier
                    .wrapContentWidth(unbounded = true, align = Alignment.Start)
                    .offset(y = iconTopInContainer.ui())
                    .graphicsLayer {
                        translationX = focusInRowPx - scrollAnim.value
                    }
            ) {
                items.forEachIndexed { index, item ->
                    key(item.key) {
                        val showDividerBefore = hasFavorites && index == firstNormalIndex
                        RowCell(
                            item = item,
                            showDividerBefore = showDividerBefore,
                            onClick = { onItemClick(index, item) }
                        )
                    }
                }
            }
        }

        val ringOutset = Ui.FOCUS_RING_OUTSET
        val ringSize = Ui.ICON + ringOutset * 2
        Box(
            modifier = Modifier
                .offset(
                    x = (focusInRowX - ringOutset).ui(),
                    y = (iconTopInContainer - ringOutset).ui()
                )
                .size(ringSize.ui())
                .border(
                    width = Ui.FOCUS_RING_STROKE.ui(),
                    color = Color.White,
                    shape = RoundedCornerShape(Ui.FOCUS_RING_CORNER.ui())
                )
        )
    }
}

@Composable
private fun RowCell(
    item: RowItem,
    showDividerBefore: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(Ui.ICON.ui())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (showDividerBefore) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-11).ui())
                    .width(2.ui())
                    .height(Ui.ICON.ui())
                    .background(MistColors.RowDivider)
            )
        }

        when (item) {
            is RowItem.AddTile -> {
                Image(
                    painter = painterResource(id = R.drawable.add_channel),
                    contentDescription = "Enter Channel ID",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is RowItem.Favorite -> ChannelIcon(item.channel)
            is RowItem.Normal -> ChannelIcon(item.channel)
            is RowItem.Divider -> Unit
        }
    }
}

@Composable
private fun ChannelIcon(channel: Channel) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.fallback_icon)
    if (channel.iconUrl == null) {
        Image(
            painter = fallback,
            contentDescription = channel.title,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        AsyncImage(
            model = ImageRequest.Builder(context)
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

@Preview(
    name = "M2 Channel Row (With Favorites & Divider)",
    device = "spec:width=1280dp,height=720dp,dpi=240"
)
@Composable
private fun ChannelRowPreview() {
    val sampleChannels = listOf("Rukasu", "Epic Channel", "The Best Channel", "Better Than The Other Channel Channel", "The Channel That's Clealy Better Than The Other Channel Channels Channel", "Another Channel", "yo").map { name ->
        Channel(
            id = name.lowercase(),
            title = name,
            viewers = 12,
            description = "",
            iconUrl = null,
            thumbnailUrl = "",
            streamUrl = ""
        )
    }
    val row = buildRow(sampleChannels, setOf("Rukasu", "The Best Channel"))
    val focusable = row.filterNot { it is RowItem.Divider }
    MistLiveTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            ChannelRow(
                items = focusable,
                hasFavorites = true,
                focusedIndex = 1,
                onItemClick = { _, _ -> }
            )
        }
    }
}
