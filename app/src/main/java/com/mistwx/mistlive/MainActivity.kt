package com.mistwx.mistlive

import android.app.PictureInPictureParams
import android.app.UiModeManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.annotation.RequiresApi
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.ui.home.HomeScreen
import com.mistwx.mistlive.ui.home.HomeViewModel
import com.mistwx.mistlive.ui.player.PlayerScreen
import com.mistwx.mistlive.ui.theme.MistLiveTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {
    private val deepLinkUri = MutableStateFlow<Uri?>(null)

    private val _inPip = MutableStateFlow(false)
    val inPip: StateFlow<Boolean> = _inPip.asStateFlow()

    @Volatile
    private var playerActive = false

    private val pipSupported: Boolean by lazy {
        val pm = packageManager
        val uiMode = getSystemService(UI_MODE_SERVICE) as? UiModeManager
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                pm.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
                !pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) &&
                uiMode?.currentModeType != Configuration.UI_MODE_TYPE_TELEVISION
    }

    fun setPlayerActive(active: Boolean) {
        playerActive = active
        if (pipSupported) updatePipParams()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updatePipParams() {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(playerActive)
            builder.setSeamlessResizeEnabled(false)
        }
        runCatching { setPictureInPictureParams(builder.build()) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (pipSupported &&
            playerActive &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        ) {
            runCatching {
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                )
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        _inPip.value = isInPictureInPictureMode
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkUri.value = intent?.data

        setContent {
            MistLiveTheme {
                val homeViewModel: HomeViewModel = viewModel()
                var activeChannel by remember { mutableStateOf<Channel?>(null) }

                LaunchedEffect(Unit) {
                    deepLinkUri.collect { uri ->
                        if (uri != null) {
                            homeViewModel.handleDeepLink(uri)
                            deepLinkUri.value = null
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    homeViewModel.playChannelEvents.collect { channel ->
                        activeChannel = channel
                    }
                }

                val playing = activeChannel
                val pipActive by inPip.collectAsStateWithLifecycle()

                LaunchedEffect(playing != null) {
                    setPlayerActive(playing != null)
                }

                if (playing != null) {
                    PlayerScreen(
                        channel = playing,
                        inPip = pipActive,
                        onBack = {
                            homeViewModel.focusChannel(playing.id)
                            activeChannel = null
                        }
                    )
                } else {
                    HomeScreen(
                        viewModel = homeViewModel,
                        onPlayChannel = { channel ->
                            activeChannel = channel
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkUri.value = intent.data
    }
}