package com.subtkr.collector.domain.srt

import java.util.Locale

data class SrtLine(
    val sequenceNumber: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String
) {
    val startTimestamp: String
        get() = formatMsToTimestamp(startMs)

    val endTimestamp: String
        get() = formatMsToTimestamp(endMs)
}

fun formatMsToTimestamp(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
