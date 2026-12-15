package com.mistwx.mistlive.ui.player

import androidx.compose.runtime.Immutable

enum class OsdControl {
    CC,
    COG
}

enum class OsdKey {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    OK,
    BACK,
    OTHER
}

sealed interface OsdAction {
    data object None : OsdAction
    data object CycleCaptions : OsdAction
    data object ToggleFavorite : OsdAction
    data class StepSleepTimer(val delta: Int) : OsdAction
    data object ToggleStreamInfo : OsdAction
    data object CancelSleepTimer : OsdAction
    data object ExitPlayer : OsdAction
}

val SLEEP_TIMER_VALUES_MIN = listOf(0, 30, 60, 90, 120, 180, 240)

@Immutable
data class PlayerOsdState(
    val visible: Boolean = true,
    val focusedControl: OsdControl? = null,
    val settingsOpen: Boolean = false,
    val settingsRow: Int = 0,
    val isFavorite: Boolean = false,
    val sleepMinutes: Int = 0,
    val sleepRemainingSec: Int = 0,
    val sleepBannerVisible: Boolean = false,
    val streamInfoOn: Boolean = false,
    val captionStatus: String = "",
    val clockText: String = "",
    val nowLine: String? = null,
    val nextLine: String? = null
)

/**
 * Pure OSD state reducer matching 03-stream-player-osd.md.
 * Returns the updated state and an optional side-effect action.
 */
fun reduceOsdKey(state: PlayerOsdState, key: OsdKey): Pair<PlayerOsdState, OsdAction> {
    if (state.sleepBannerVisible) {
        return state.copy(
            sleepBannerVisible = false,
            sleepMinutes = 0,
            sleepRemainingSec = 0
        ) to OsdAction.CancelSleepTimer
    }

    if (key == OsdKey.BACK) {
        return if (state.settingsOpen) {
            state.copy(settingsOpen = false) to OsdAction.None
        } else {
            state to OsdAction.ExitPlayer
        }
    }

    if (state.settingsOpen) {
        return when (key) {
            OsdKey.UP -> state.copy(settingsRow = (state.settingsRow - 1).coerceAtLeast(0)) to OsdAction.None
            OsdKey.DOWN -> state.copy(settingsRow = (state.settingsRow + 1).coerceAtMost(2)) to OsdAction.None
            OsdKey.LEFT -> {
                val action = if (state.settingsRow == 1) OsdAction.StepSleepTimer(-1) else OsdAction.None
                state to action
            }
            OsdKey.RIGHT -> {
                val action = if (state.settingsRow == 1) OsdAction.StepSleepTimer(1) else OsdAction.None
                state to action
            }
            OsdKey.OK -> {
                val action = when (state.settingsRow) {
                    0 -> OsdAction.ToggleFavorite
                    1 -> OsdAction.StepSleepTimer(1)
                    else -> OsdAction.ToggleStreamInfo
                }
                state to action
            }
            OsdKey.OTHER, OsdKey.BACK -> state to OsdAction.None
        }
    }

    if (!state.visible) {
        return state.copy(visible = true) to OsdAction.None
    }

    return when (key) {
        OsdKey.DOWN -> {
            val next = state.focusedControl ?: OsdControl.CC
            state.copy(focusedControl = next) to OsdAction.None
        }
        OsdKey.LEFT -> {
            state.copy(focusedControl = OsdControl.CC) to OsdAction.None
        }
        OsdKey.RIGHT -> {
            val next = when (state.focusedControl) {
                null -> OsdControl.CC
                OsdControl.CC, OsdControl.COG -> OsdControl.COG
            }
            state.copy(focusedControl = next) to OsdAction.None
        }
        OsdKey.UP -> {
            state.copy(focusedControl = null) to OsdAction.None
        }
        OsdKey.OK -> {
            when (state.focusedControl) {
                OsdControl.CC -> state to OsdAction.CycleCaptions
                OsdControl.COG -> state.copy(settingsOpen = true, settingsRow = 0) to OsdAction.None
                null -> state to OsdAction.None
            }
        }
        OsdKey.OTHER, OsdKey.BACK -> state to OsdAction.None
    }
}
