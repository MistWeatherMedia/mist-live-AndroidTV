package com.mistwx.mistlive.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class ScheduleLogicTest {

    @Test
    fun `nowNext finds current and next program`() {
        val programs = listOf(
            Program("Past", "", 100, 200, 100),
            Program("Current", "Ep 2", 200, 400, 200),
            Program("Upcoming", "", 400, 600, 200)
        )
        val (now, next) = nowNext(programs, 250)
        assertEquals("Current", now?.title)
        assertEquals("Upcoming", next?.title)
    }

    @Test
    fun `nowNext handles gap with only next program`() {
        val programs = listOf(
            Program("Past", "", 100, 200, 100),
            Program("Later", "", 300, 400, 100)
        )
        val (now, next) = nowNext(programs, 250)
        assertNull(now)
        assertEquals("Later", next?.title)
    }

    @Test
    fun `nowNext returns nulls when all programs ended`() {
        val programs = listOf(Program("Past", "", 100, 200, 100))
        val (now, next) = nowNext(programs, 200)
        assertNull(now)
        assertNull(next)
    }

    @Test
    fun `formatTime uses 12-hour format with no leading zero`() {
        val utc = TimeZone.getTimeZone("UTC")
        // 2026-10-25T18:23:27Z -> 6:23 PM UTC
        val epochSec = parseIsoUtcSeconds("2026-10-25T18:23:27Z")!!
        assertEquals("6:23 PM", formatTime(epochSec, utc))
        // 2026-10-25T09:05:00Z -> 9:05 AM UTC
        val morningSec = parseIsoUtcSeconds("2026-10-25T09:05:00Z")!!
        assertEquals("9:05 AM", formatTime(morningSec, utc))
    }

    @Test
    fun `formatNowLine and formatNextLine match display rules`() {
        val utc = TimeZone.getTimeZone("UTC")
        val start = parseIsoUtcSeconds("2026-10-25T17:58:56Z")!!
        val end = parseIsoUtcSeconds("2026-10-25T18:23:27Z")!!

        val withSub = Program("Persona 4", "Ep 1", start, end, 1471)
        assertEquals("Now: Persona 4: Ep 1  (until 6:23 PM)", formatNowLine(withSub, utc))
        assertEquals("Next: Persona 4  (5:58 PM)", formatNextLine(withSub, utc))

        val sameSub = Program("Persona 4", "Persona 4", start, end, 1471)
        assertEquals("Now: Persona 4  (until 6:23 PM)", formatNowLine(sameSub, utc))

        val blankSub = Program("Persona 4", "", start, end, 1471)
        assertEquals("Now: Persona 4  (until 6:23 PM)", formatNowLine(blankSub, utc))
    }

    @Test
    fun `parseIsoUtcSeconds returns null on invalid string`() {
        assertNull(parseIsoUtcSeconds("not-a-date"))
    }
}
