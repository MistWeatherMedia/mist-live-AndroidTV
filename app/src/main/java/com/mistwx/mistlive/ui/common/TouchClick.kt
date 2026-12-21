package com.mistwx.mistlive.ui.common

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Makes a TV Material Button respond to touch taps.
 * The TV Button only reacts to D-pad/remote input, so this adds tap handling
 * without touching key handling (no double-firing with the remote's OK button).
 */
fun Modifier.touchClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val latest by rememberUpdatedState(onClick)
    if (!enabled) {
        Modifier
    } else {
        Modifier.pointerInput(Unit) {
            detectTapGestures { latest() }
        }
    }
}
