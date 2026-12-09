package kurumi.unshackle.core.common

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).withZone(ZoneId.systemDefault())

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.systemDefault())

private val byteUnits = arrayOf("KB", "MB", "GB", "TB")

fun parseServerTime(value: String?): Instant? {
    if (value.isNullOrBlank()) return null
    return runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: runCatching { LocalDateTime.parse(value).toInstant(ZoneOffset.UTC) }.getOrNull()
}

fun formatDateTime(value: String?): String {
    val instant = parseServerTime(value) ?: return "—"
    return dateTimeFormatter.format(instant)
}

fun formatDate(value: String?): String {
    val instant = parseServerTime(value) ?: return "—"
    return dateFormatter.format(instant)
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    var value = bytes / 1024.0
    var index = 0
    while (value >= 1024 && index < byteUnits.lastIndex) {
        value /= 1024
        index++
    }
    return String.format(Locale.ENGLISH, "%.1f %s", value, byteUnits[index])
}

fun formatEpochMillis(epochMillis: Long?): String {
    if (epochMillis == null) return "—"
    return dateTimeFormatter.format(Instant.ofEpochMilli(epochMillis))
}

fun formatDurationMinutes(minutes: Int): String {
    if (minutes <= 0) return "0 min"
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}

fun formatIntervalMinutes(minutes: Int): String = formatDurationMinutes(minutes)

fun formatDurationSeconds(totalSeconds: Long): String {
    if (totalSeconds <= 0) return "0 min"
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> if (minutes > 0) "$hours h $minutes min" else "$hours h"
        minutes > 0 -> "$minutes min"
        else -> "$seconds sec"
    }
}

fun formatEta(value: String?): String? {
    val text = value?.trim().orEmpty()
    if (text.isEmpty()) return null
    val raw = text.removeSuffix("s")
    val seconds = raw.toLongOrNull()
    if (seconds == null && raw.any(Char::isLetter)) return text
    val totalSeconds = seconds ?: parseClock(raw) ?: return text
    return formatDurationSeconds(totalSeconds)
}

private fun parseClock(value: String): Long? {
    val parts = value.split(":")
    if (parts.size < 2 || parts.size > 3) return null
    val numbers = parts.map { it.toLongOrNull() ?: return null }
    return if (numbers.size == 3) {
        numbers[0] * 3600 + numbers[1] * 60 + numbers[2]
    } else {
        numbers[0] * 60 + numbers[1]
    }
}


