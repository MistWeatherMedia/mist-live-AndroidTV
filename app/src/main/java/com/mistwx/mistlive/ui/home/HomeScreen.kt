package com.mistwx.mistlive.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mistwx.mistlive.ui.common.touchClick
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.mistwx.mistlive.R
import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.domain.RowItem
import com.mistwx.mistlive.ui.theme.GeistFontFamily
import com.mistwx.mistlive.ui.theme.ui
import com.mistwx.mistlive.ui.theme.uiSp

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onPlayChannel: (Channel) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.isLoading, state.errorMessage, state.privateDialog.isOpen) {
        if (!state.isLoading && state.errorMessage == null && !state.privateDialog.isOpen) {
            focusRequester.requestFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (state.privateDialog.isOpen) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        viewModel.moveFocus(-1)
                        true
                    }
                    Key.DirectionRight -> {
                        viewModel.moveFocus(1)
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        when (val item = state.focusedItem) {
                            is RowItem.Favorite -> onPlayChannel(item.channel)
                            is RowItem.Normal -> onPlayChannel(item.channel)
                            is RowItem.AddTile -> viewModel.openPrivateChannelDialog()
                            else -> Unit
                        }
                        true
                    }
                    Key.Menu -> {
                        viewModel.openPrivateChannelDialog()
                        true
                    }
                    else -> false
                }
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        when {
            state.isLoading -> Unit
            state.errorMessage != null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.errorMessage ?: "Unable to load channels",
                        fontFamily = GeistFontFamily,
                        fontSize = 22.uiSp(),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(20.ui()))
                    Button(
                        onClick = { viewModel.loadChannels() },
                        modifier = Modifier.touchClick { viewModel.loadChannels() }
                    ) {
                        Text(
                            text = "Retry",
                            fontFamily = GeistFontFamily,
                            fontSize = 20.uiSp()
                        )
                    }
                }
            }
            else -> {
                ChannelRow(
                    items = state.focusableItems,
                    hasFavorites = state.hasFavorites,
                    focusedIndex = state.focusedIndex,
                    onSetFocusedIndex = { index -> viewModel.setFocusedIndex(index) },
                    onItemClick = { index, item ->
                        if (index != state.focusedIndex) {
                            viewModel.setFocusedIndex(index)
                        } else {
                            when (item) {
                                is RowItem.Favorite -> onPlayChannel(item.channel)
                                is RowItem.Normal -> onPlayChannel(item.channel)
                                is RowItem.AddTile -> viewModel.openPrivateChannelDialog()
                                is RowItem.Divider -> Unit
                            }
                        }
                    }
                )
                DetailsPanel(
                    focusedItem = state.focusedItem,
                    scheduleLines = state.scheduleLines,
                    onThumbnailClick = {
                        when (val item = state.focusedItem) {
                            is RowItem.Favorite -> onPlayChannel(item.channel)
                            is RowItem.Normal -> onPlayChannel(item.channel)
                            is RowItem.AddTile -> viewModel.openPrivateChannelDialog()
                            else -> Unit
                        }
                    }
                )
            }
        }

        ChannelIdDialog(
            state = state.privateDialog,
            onInputChange = { viewModel.updatePrivateChannelInput(it) },
            onWatch = { viewModel.submitPrivateChannelId() },
            onDismiss = { viewModel.dismissPrivateChannelDialog() }
        )
    }
}