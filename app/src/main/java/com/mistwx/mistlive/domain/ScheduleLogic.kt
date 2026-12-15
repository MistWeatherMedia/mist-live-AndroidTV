package com.mistwx.mistlive.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun nowNext(programs: List<Program>, nowSec: Long): Pair<Program?, Program?> {
    var now: Program? = null
    var next: Program? = null
    for (p in programs) {
        if (p.endSec > nowSec) {
            if (p.startSec <= nowSec) {
                if (now == null) now = p
            } else {
                next = p
                break
            }
        }
    }
    return now to next
}

fun formatTime(epochSec: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
    val formatter = SimpleDateFormat("h:mm a", Locale.US).apply {
        this.timeZone = timeZone
    }
    return formatter.format(Date(epochSec * 1000L))
}

fun formatNowLine(program: Program, timeZone: TimeZone = TimeZone.getDefault()): String {
    val subtitlePart = if (program.subtitle.isNotBlank() && program.subtitle != program.title) {
        ": ${program.subtitle}"
    } else {
        ""
    }
    return "Now: ${program.title}$subtitlePart  (until ${formatTime(program.endSec, timeZone)})"
}

fun formatNextLine(program: Program, timeZone: TimeZone = TimeZone.getDefault()): String {
    return "Next: ${program.title}  (${formatTime(program.startSec, timeZone)})"
}

fun parseIsoUtcSeconds(iso: String): Long? {
    val trimmed = iso.trim()
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
    )
    for (pattern in patterns) {
        try {
            val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val parsed = fmt.parse(trimmed)
            if (parsed != null) return parsed.time / 1000L
        } catch (_: Exception) {
            // Try next pattern
        }
    }
    return null
}
