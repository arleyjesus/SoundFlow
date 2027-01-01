package com.example.comarleyaetheraudio.domain.library

internal data class Day(val plays: Int = 0, val ms: Long = 0)
internal fun dayIndex(time: Long = System.currentTimeMillis(), zone: java.util.TimeZone = java.util.TimeZone.getDefault()) =
    ((time + zone.getOffset(time)) / 86400000L).toInt()

internal fun encodeActivity(days: Map<Int, Day>) = days.toSortedMap().entries.toList().takeLast(3650)
    .joinToString(";") { "${it.key}:${it.value.plays}:${it.value.ms}" }

internal fun decodeActivity(text: String?): Map<Int, Day> = text.orEmpty().split(';').mapNotNull {
    val fields = it.split(':')
    val day = fields.getOrNull(0)?.toIntOrNull()
    val count = fields.getOrNull(1)?.toIntOrNull()
    val ms = fields.getOrNull(2)?.toLongOrNull()
    if (day != null && day in 0..100000 && count != null && count in 0..1000000 && ms != null && ms in 0..172800000L)
        day to Day(count, ms) else null
}.toMap()
