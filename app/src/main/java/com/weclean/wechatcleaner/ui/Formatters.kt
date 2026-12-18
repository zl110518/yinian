package com.weclean.wechatcleaner.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val value = bytes.toDouble()
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> formatUnit(value / 1024.0, "KB")
        bytes < 1024L * 1024L * 1024L -> formatUnit(value / (1024.0 * 1024.0), "MB")
        else -> formatUnit(value / (1024.0 * 1024.0 * 1024.0), "GB")
    }
}

private fun formatUnit(value: Double, unit: String): String {
    return if (value >= 100.0) {
        "${value.roundToInt()} $unit"
    } else {
        String.format(Locale.CHINA, "%.1f %s", value, unit)
    }
}

fun formatDate(epochMs: Long): String {
    return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate().toString()
}

private val CLOCK_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun formatClock(epochMs: Long): String {
    return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(CLOCK_FORMATTER)
}

fun formatPercent(part: Long, total: Long): String {
    if (total <= 0L || part <= 0L) return "0%"
    val value = part * 100.0 / total
    return if (value >= 10.0) {
        "${value.roundToInt()}%"
    } else {
        String.format(Locale.CHINA, "%.1f%%", value)
    }
}
