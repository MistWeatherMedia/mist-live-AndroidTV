package com.mistwx.mistlive.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

private val MistDarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    background = MistColors.BackgroundDark,
    onBackground = Color.White,
    surface = MistColors.BackgroundDark,
    onSurface = Color.White
)

@Composable
fun MistLiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MistDarkColorScheme) {
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(letterSpacing = 0.sp)
        ) {
            UiRoot {
                content()
            }
        }
    }
}
