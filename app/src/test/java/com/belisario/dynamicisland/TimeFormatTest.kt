package com.belisario.dynamicisland

import com.belisario.dynamicisland.model.Chronometer
import com.belisario.dynamicisland.util.TimeFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    @Test
    fun formatsMinutesAndHours() {
        assertEquals("0:00", TimeFormat.duration(0))
        assertEquals("1:05", TimeFormat.duration(65_000))
        assertEquals("1:02:05", TimeFormat.duration(3_725_000))
    }

    @Test
    fun chronometerCountsUpAndDownWithoutGoingNegative() {
        assertEquals("0:30", TimeFormat.chronometer(Chronometer(baseMillis = 0, countDown = false), now = 30_000))
        assertEquals("0:10", TimeFormat.chronometer(Chronometer(baseMillis = 40_000, countDown = true), now = 30_000))
        assertEquals("0:00", TimeFormat.chronometer(Chronometer(baseMillis = 10_000, countDown = true), now = 30_000))
    }
}
