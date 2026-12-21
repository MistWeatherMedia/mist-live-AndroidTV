package com.mistwx.mistlive.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import com.mistwx.mistlive.ui.common.touchClick
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.mistwx.mistlive.ui.theme.GeistFontFamily
import com.mistwx.mistlive.ui.theme.MistColors
import com.mistwx.mistlive.ui.theme.MistLiveTheme
import com.mistwx.mistlive.ui.theme.TasaOrbiterFontFamily
import com.mistwx.mistlive.ui.theme.ui
import com.mistwx.mistlive.ui.theme.uiSp

@Composable
fun ChannelIdDialog(
    state: PrivateDialogState,
    onInputChange: (String) -> Unit,
    onWatch: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!state.isOpen) return

    val inputFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.isOpen) {
        inputFocusRequester.requestFocus()
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(560.ui())
                .background(MistColors.PlusTileFill, shape = RoundedCornerShape(12.ui()))
                .border(2.ui(), MistColors.PlusTileBorder, shape = RoundedCornerShape(12.ui()))
                .padding(28.ui())
        ) {
            Text(
                text = "Enter channel ID",
                fontFamily = TasaOrbiterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.uiSp(),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(12.ui()))
            Text(
                text = state.message,
                fontFamily = GeistFontFamily,
                fontSize = 18.uiSp(),
                color = MistColors.OverlayDescription
            )
            Spacer(modifier = Modifier.height(20.ui()))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF12161E), shape = RoundedCornerShape(8.ui()))
                    .border(1.ui(), MistColors.PlusTileBorder, shape = RoundedCornerShape(8.ui()))
                    .padding(horizontal = 16.ui(), vertical = 14.ui()),
                contentAlignment = Alignment.CenterStart
            ) {
                if (state.inputText.isEmpty()) {
                    Text(
                        text = "e.g. 'mist-info', 'wilb', 'wlce'",
                        fontFamily = GeistFontFamily,
                        fontSize = 20.uiSp(),
                        color = MistColors.Viewers
                    )
                }
                BasicTextField(
                    value = state.inputText,
                    onValueChange = onInputChange,
                    enabled = !state.isChecking,
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    textStyle = TextStyle(
                        fontFamily = GeistFontFamily,
                        fontSize = 20.uiSp(),
                        color = Color.White
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onWatch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester)
                )
            }

            Spacer(modifier = Modifier.height(24.ui()))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    enabled = !state.isChecking,
                    modifier = Modifier.touchClick(enabled = !state.isChecking, onClick = onDismiss)
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = GeistFontFamily,
                        fontSize = 18.uiSp()
                    )
                }
                Spacer(modifier = Modifier.width(16.ui()))
                Button(
                    onClick = onWatch,
                    enabled = !state.isChecking,
                    modifier = Modifier.touchClick(enabled = !state.isChecking, onClick = onWatch)
                ) {
                    Text(
                        text = if (state.isChecking) "Checking..." else "Watch",
                        fontFamily = GeistFontFamily,
                        fontSize = 18.uiSp()
                    )
                }
            }
        }
    }
}

@Preview(
    name = "M7 Enter Channel ID Dialog",
    device = "spec:width=1280dp,height=720dp,dpi=240"
)
@Composable
private fun ChannelIdDialogPreview() {
    MistLiveTheme {
        ChannelIdDialog(
            state = PrivateDialogState(
                isOpen = true,
                inputText = "wlce",
                message = PrivateDialogState.DEFAULT_PRIVATE_MSG
            ),
            onInputChange = {},
            onWatch = {},
            onDismiss = {}
        )
    }
}