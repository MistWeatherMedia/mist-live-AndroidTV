package com.mistwx.mistlive.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerOsdStateTest {

    @Test
    fun `hidden OSD wakes only on non-back key without highlighting`() {
        val hidden = PlayerOsdState(visible = false, focusedControl = null)
        val (next, action) = reduceOsdKey(hidden, OsdKey.DOWN)
        assertTrue(next.visible)
        assertNull(next.focusedControl)
        assertEquals(OsdAction.None, action)
    }

    @Test
    fun `visible OSD navigates CC and COG and clears on UP`() {
        var state = PlayerOsdState(visible = true, focusedControl = null)

        state = reduceOsdKey(state, OsdKey.DOWN).first
        assertEquals(OsdControl.CC, state.focusedControl)

        state = reduceOsdKey(state, OsdKey.RIGHT).first
        assertEquals(OsdControl.COG, state.focusedControl)

        state = reduceOsdKey(state, OsdKey.RIGHT).first
        assertEquals(OsdControl.COG, state.focusedControl)

        state = reduceOsdKey(state, OsdKey.LEFT).first
        assertEquals(OsdControl.CC, state.focusedControl)

        state = reduceOsdKey(state, OsdKey.UP).first
        assertNull(state.focusedControl)
    }

    @Test
    fun `OK triggers CycleCaptions on CC and opens Settings on COG`() {
        val ccState = PlayerOsdState(visible = true, focusedControl = OsdControl.CC)
        assertEquals(OsdAction.CycleCaptions, reduceOsdKey(ccState, OsdKey.OK).second)

        val cogState = PlayerOsdState(visible = true, focusedControl = OsdControl.COG)
        val (afterCog, cogAction) = reduceOsdKey(cogState, OsdKey.OK)
        assertTrue(afterCog.settingsOpen)
        assertEquals(0, afterCog.settingsRow)
        assertEquals(OsdAction.None, cogAction)
    }

    @Test
    fun `settings panel navigates 3 rows without wrap and routes OK and Left-Right`() {
        var state = PlayerOsdState(visible = true, settingsOpen = true, settingsRow = 0)

        // UP at 0 stays at 0
        state = reduceOsdKey(state, OsdKey.UP).first
        assertEquals(0, state.settingsRow)
        assertEquals(OsdAction.ToggleFavorite, reduceOsdKey(state, OsdKey.OK).second)

        // DOWN to 1 (Sleep Timer)
        state = reduceOsdKey(state, OsdKey.DOWN).first
        assertEquals(1, state.settingsRow)
        assertEquals(OsdAction.StepSleepTimer(1), reduceOsdKey(state, OsdKey.RIGHT).second)
        assertEquals(OsdAction.StepSleepTimer(-1), reduceOsdKey(state, OsdKey.LEFT).second)
        assertEquals(OsdAction.StepSleepTimer(1), reduceOsdKey(state, OsdKey.OK).second)

        // DOWN to 2 (Stream Info), DOWN again stays at 2
        state = reduceOsdKey(state, OsdKey.DOWN).first
        assertEquals(2, state.settingsRow)
        state = reduceOsdKey(state, OsdKey.DOWN).first
        assertEquals(2, state.settingsRow)
        assertEquals(OsdAction.ToggleStreamInfo, reduceOsdKey(state, OsdKey.OK).second)
    }

    @Test
    fun `sleep banner cancels on any key and BACK closes settings then exits`() {
        val withSleep = PlayerOsdState(sleepBannerVisible = true, settingsOpen = true, sleepMinutes = 30, sleepRemainingSec = 20)
        val (afterSleep, sleepAction) = reduceOsdKey(withSleep, OsdKey.OK)
        assertFalse(afterSleep.sleepBannerVisible)
        assertEquals(0, afterSleep.sleepMinutes)
        assertEquals(OsdAction.CancelSleepTimer, sleepAction)

        val (afterSettings, settingsAction) = reduceOsdKey(afterSleep, OsdKey.BACK)
        assertFalse(afterSettings.settingsOpen)
        assertEquals(OsdAction.None, settingsAction)

        val (_, exitAction) = reduceOsdKey(afterSettings, OsdKey.BACK)
        assertEquals(OsdAction.ExitPlayer, exitAction)
    }
}
