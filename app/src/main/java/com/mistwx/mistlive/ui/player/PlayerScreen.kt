package com.mistwx.mistlive.ui.player

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.ui.theme.GeistFontFamily
import com.mistwx.mistlive.ui.theme.MistColors
import com.mistwx.mistlive.ui.theme.TasaOrbiterFontFamily
import com.mistwx.mistlive.ui.theme.ui
import com.mistwx.mistlive.ui.theme.uiSp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private data class CaptionTrackOption(
    val label: String,
    val group: Tracks.Group?,
    val trackIndex: Int
)

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channel: Channel,
    onBack: () -> Unit,
    playerViewModel: PlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val osdState by playerViewModel.osdState.collectAsStateWithLifecycle()
    val streamInfo by playerViewModel.streamInfo.collectAsStateWithLifecycle()
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var captionIndex by remember { mutableIntStateOf(0) }
    val playerFocusRequester = remember { FocusRequester() }

    val bandwidthMeter = remember { DefaultBandwidthMeter.Builder(context).build() }

    val exoPlayer = remember(channel.streamUrl) {
        val dataSourceFactory = DefaultHttpDataSource.Factory()
        val hlsExtractorFactory = DefaultHlsExtractorFactory(0, true)
        val mediaSourceFactory = HlsMediaSource.Factory(dataSourceFactory)
            .setExtractorFactory(hlsExtractorFactory)

        ExoPlayer.Builder(context)
            .setBandwidthMeter(bandwidthMeter)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                trackSelectionParameters = trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                setMediaItem(MediaItem.fromUri(channel.streamUrl))
                playWhenReady = true
                prepare()
            }
    }

    LaunchedEffect(channel.id) {
        playerViewModel.startSession(channel.id)
        playerFocusRequester.requestFocus()
    }

    LaunchedEffect(Unit) {
        playerViewModel.sleepExpired.collect {
            val activity = context as? Activity
            if (activity != null) {
                activity.finishAndRemoveTask()
            } else {
                onBack()
            }
        }
    }

    LaunchedEffect(osdState.streamInfoOn, exoPlayer) {
        if (!osdState.streamInfoOn) return@LaunchedEffect
        while (isActive) {
            val stateLabel = when (exoPlayer.playbackState) {
                Player.STATE_IDLE -> "idle"
                Player.STATE_BUFFERING -> "buffering"
                Player.STATE_READY -> if (exoPlayer.isPlaying) "playing" else "ready"
                Player.STATE_ENDED -> "ended"
                else -> "unknown"
            }
            val bufferedPct = if (exoPlayer.playbackState == Player.STATE_BUFFERING) {
                exoPlayer.bufferedPercentage
            } else {
                null
            }
            val videoFormat = exoPlayer.videoFormat
            playerViewModel.updatePlayerStats(
                playbackStateLabel = stateLabel,
                bufferedPercent = bufferedPct,
                videoWidth = videoFormat?.width ?: 0,
                videoHeight = videoFormat?.height ?: 0,
                videoBitrateBps = videoFormat?.bitrate ?: 0,
                bandwidthBps = bandwidthMeter.bitrateEstimate
            )
            delay(1_000L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            playerViewModel.stopSession()
        }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                errorMessage = error.localizedMessage ?: "Unable to play stream"
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    errorMessage = "Stream ended"
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    fun cycleCaptions() {
        val textTracks = buildList {
            for (group in exoPlayer.currentTracks.groups) {
                if (group.type == C.TRACK_TYPE_TEXT) {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val label = format.label
                            ?: format.language
                            ?: "Track ${size + 1}"
                        add(CaptionTrackOption(label, group, i))
                    }
                }
            }
        }

        val options = listOf(CaptionTrackOption("Off", null, -1)) + textTracks
        captionIndex = (captionIndex + 1) % options.size
        val selected = options[captionIndex]

        val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        if (selected.group == null) {
            paramsBuilder
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            paramsBuilder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(TrackSelectionOverride(selected.group.mediaTrackGroup, selected.trackIndex))
        }
        exoPlayer.trackSelectionParameters = paramsBuilder.build()
        playerViewModel.setCaptionStatus("Captions: ${selected.label}")
    }

    BackHandler {
        if (errorMessage != null) {
            onBack()
        } else if (playerViewModel.onKey(OsdKey.BACK) == OsdAction.ExitPlayer) {
            onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (errorMessage != null) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                val osdKey = when (event.key) {
                    Key.DirectionUp -> OsdKey.UP
                    Key.DirectionDown -> OsdKey.DOWN
                    Key.DirectionLeft -> OsdKey.LEFT
                    Key.DirectionRight -> OsdKey.RIGHT
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> OsdKey.OK
                    Key.Back, Key.Escape -> return@onPreviewKeyEvent false
                    else -> OsdKey.OTHER
                }
                val action = playerViewModel.onKey(osdKey)
                if (action == OsdAction.CycleCaptions) {
                    cycleCaptions()
                }
                true
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    keepScreenOn = true
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (errorMessage == null) {
            OsdOverlay(
                channel = channel,
                state = osdState,
                onFadeFinished = { playerViewModel.onOsdFadeFinished() }
            )
            if (osdState.streamInfoOn) {
                StreamInfoPanel(snapshot = streamInfo)
            }
            if (osdState.sleepBannerVisible) {
                SleepBanner(remainingSec = osdState.sleepRemainingSec)
            }
        } else {
            val retryFocusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                retryFocusRequester.requestFocus()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MistColors.SettingsPanelBg),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = channel.title,
                        fontFamily = TasaOrbiterFontFamily,
                        fontSize = 28.uiSp(),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(12.ui()))
                    Text(
                        text = errorMessage ?: "Playback error",
                        fontFamily = GeistFontFamily,
                        fontSize = 20.uiSp(),
                        color = MistColors.OverlayDescription
                    )
                    Spacer(modifier = Modifier.height(24.ui()))
                    Row(horizontalArrangement = Arrangement.Center) {
                        Button(
                            onClick = {
                                errorMessage = null
                                exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
                                exoPlayer.playWhenReady = true
                                exoPlayer.prepare()
                                playerFocusRequester.requestFocus()
                            },
                            modifier = Modifier.focusRequester(retryFocusRequester)
                        ) {
                            Text(
                                text = "Retry",
                                fontFamily = GeistFontFamily,
                                fontSize = 20.uiSp()
                            )
                        }
                        Spacer(modifier = Modifier.width(20.ui()))
                        Button(onClick = onBack) {
                            Text(
                                text = "Back",
                                fontFamily = GeistFontFamily,
                                fontSize = 20.uiSp()
                            )
                        }
                    }
                }
            }
        }
    }
}
