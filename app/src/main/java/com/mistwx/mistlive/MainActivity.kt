package com.mistwx.mistlive

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.ui.home.HomeScreen
import com.mistwx.mistlive.ui.home.HomeViewModel
import com.mistwx.mistlive.ui.player.PlayerScreen
import com.mistwx.mistlive.ui.theme.MistLiveTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val deepLinkUri = MutableStateFlow<Uri?>(null)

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
                if (playing != null) {
                    PlayerScreen(
                        channel = playing,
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
