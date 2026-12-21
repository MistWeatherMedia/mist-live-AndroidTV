package com.mistwx.mistlive.ui.player

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mistwx.mistlive.ui.common.touchClick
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

private const val MAX_AUTO_RETRIES = 3

private fun isCertificateProblem(error: PlaybackException): Boolean =
    generateSequence<Throwable>(error) { it.cause }.any {
        it is javax.net.ssl.SSLException || it is java.security.cert.CertificateException
    }

private fun friendlyMessage(error: PlaybackException): String = when {
    isCertificateProblem(error) ->
        "Secure connection failed. This device may not trust the server."
    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
        "Can't connect right now. Check your internet connection."
    error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
        "This stream isn't available right now."
    else -> "Something went wrong playing this channel."
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channel: Channel,
    onBack: () -> Unit,
    inPip: Boolean = false,
    playerViewModel: PlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val osdState by playerViewModel.osdState.collectAsStateWithLifecycle()
    val streamInfo by playerViewModel.streamInfo.collectAsStateWithLifecycle()
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var captionIndex by remember { mutableIntStateOf(0) }
    var stoppedForBackground by remember { mutableStateOf(false) }
    var errorDetail by remember { mutableStateOf("") }
    var retryAttempt by remember { mutableIntStateOf(0) }
    var reconnecting by remember { mutableStateOf(false) }
    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
    }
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

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    stoppedForBackground = true
                    exoPlayer.playWhenReady = false
                    exoPlayer.stop()
                }
                Lifecycle.Event.ON_START -> {
                    if (stoppedForBackground && errorMessage == null) {
                        stoppedForBackground = false
                        exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
                        exoPlayer.playWhenReady = true
                        exoPlayer.prepare()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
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
                videoFrameRate = videoFormat?.frameRate ?: 0f,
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

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.e("PlayerScreen", "Playback error: ${error.errorCodeName}", error)
                errorDetail = error.errorCodeName
                if (!isCertificateProblem(error) && retryAttempt < MAX_AUTO_RETRIES) {
                    reconnecting = true
                    retryAttempt += 1
                } else {
                    reconnecting = false
                    errorMessage = friendlyMessage(error)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        reconnecting = false
                        retryAttempt = 0
                    }
                    Player.STATE_ENDED -> {
                        reconnecting = false
                        errorDetail = "STREAM_ENDED"
                        errorMessage = "This stream has ended."
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(retryAttempt, exoPlayer) {
        if (retryAttempt == 0) return@LaunchedEffect
        delay(retryAttempt * 2_000L)
        exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
        exoPlayer.playWhenReady = true
        exoPlayer.prepare()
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
            .pointerInput(errorMessage) {
                if (errorMessage == null) {
                    detectTapGestures {
                        playerViewModel.wakeOrRestartOsd()
                    }
                }
            }
            .onPreviewKeyEvent { event ->
                if (errorMessage != null) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                val osdKey = when (event.key) {
                    Key.DirectionUp -> OsdKey.UP
                    Key.DirectionDown -> OsdKey.DOWN
                    Key.DirectionLeft -> OsdKey.LEFT
                    Key.DirectionRight -> OsdKey.RIGHT
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> OsdKey.OK
                    Key.Back, Key.Escape,
                    Key.VolumeUp, Key.VolumeDown, Key.VolumeMute,
                    Key.AppSwitch -> return@onPreviewKeyEvent false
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

        if (reconnecting && errorMessage == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Reconnecting\u2026",
                    fontFamily = GeistFontFamily,
                    fontSize = 22.uiSp(),
                    color = Color.White
                )
            }
        }

        if (errorMessage == null) {
            if (!inPip) {
                OsdOverlay(
                    channel = channel,
                    state = osdState,
                    onFadeFinished = { playerViewModel.onOsdFadeFinished() },
                    onCcClick = {
                        playerViewModel.wakeOrRestartOsd()
                        cycleCaptions()
                    },
                    onCogClick = { playerViewModel.toggleSettingsFromTouch() },
                    onSettingsRowClick = { row -> playerViewModel.activateSettingsRow(row) }
                )
                if (osdState.streamInfoOn) {
                    StreamInfoPanel(snapshot = streamInfo)
                }
                if (osdState.sleepBannerVisible) {
                    SleepBanner(
                        remainingSec = osdState.sleepRemainingSec,
                        onCancel = { playerViewModel.dismissSleepBanner() }
                    )
                }
            }
        } else {
            val retryFocusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                retryFocusRequester.requestFocus()
            }

            val retryNow: () -> Unit = {
                errorMessage = null
                errorDetail = ""
                retryAttempt = 0
                reconnecting = false
                exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
                exoPlayer.playWhenReady = true
                exoPlayer.prepare()
                playerFocusRequester.requestFocus()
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
                    Spacer(modifier = Modifier.height(8.ui()))
                    Text(
                        text = "$errorDetail \u00b7 App v$appVersion \u00b7 " +
                                "${android.os.Build.MODEL} \u00b7 Android ${android.os.Build.VERSION.RELEASE}",
                        fontFamily = GeistFontFamily,
                        fontSize = 13.uiSp(),
                        color = MistColors.OverlayDescription
                    )
                    Spacer(modifier = Modifier.height(24.ui()))
                    Row(horizontalArrangement = Arrangement.Center) {
                        Button(
                            onClick = retryNow,
                            modifier = Modifier
                                .focusRequester(retryFocusRequester)
                                .touchClick(onClick = retryNow)
                        ) {
                            Text(
                                text = "Retry",
                                fontFamily = GeistFontFamily,
                                fontSize = 20.uiSp()
                            )
                        }
                        Spacer(modifier = Modifier.width(20.ui()))
                        Button(
                            onClick = onBack,
                            modifier = Modifier.touchClick(onClick = onBack)
                        ) {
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