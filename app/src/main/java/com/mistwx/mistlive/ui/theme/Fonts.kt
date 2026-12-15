package com.mistwx.mistlive.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.mistwx.mistlive.R

val TasaOrbiterFontFamily = FontFamily(
    Font(R.font.tasa_orbiter_bold, FontWeight.Bold)
)

val GeistFontFamily = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_bold, FontWeight.Bold)
)
fun overlayShadow(scale: Float): Shadow = Shadow(
    color = MistColors.TextShadow,
    offset = Offset(2f * scale, 2f * scale),
    blurRadius = 0f
)
