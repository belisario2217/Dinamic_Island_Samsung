package com.belisario.dynamicisland.util

import com.belisario.dynamicisland.model.Chronometer
import kotlin.math.abs

object TimeFormat {
    /** 65_000 -> "1:05", 3_725_000 -> "1:02:05". */
    fun duration(ms: Long): String {
        val totalSeconds = abs(ms) / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    fun chronometer(c: Chronometer, now: Long): String {
        val value = if (c.countDown) (c.baseMillis - now).coerceAtLeast(0) else (now - c.baseMillis).coerceAtLeast(0)
        return duration(value)
    }
}
