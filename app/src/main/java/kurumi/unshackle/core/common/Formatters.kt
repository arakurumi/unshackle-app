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

fun formatIntervalMinutes(minutes: Int): String = when {
    minutes % 60 == 0 -> if (minutes == 60) "1h" else "${minutes / 60}h"
    else -> "$minutes min"
}


