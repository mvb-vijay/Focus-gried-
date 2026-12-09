package com.focusguard.app.data

import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

data class BlockSchedule(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val targetPackages: Set<String> = emptySet(),
    val isEnabled: Boolean = true
) {
    fun isActiveNow(now: LocalDateTime = LocalDateTime.now()): Boolean {
        if (!isEnabled || targetPackages.isEmpty()) return false

        val start = LocalTime.of(startHour, startMinute)
        val end = LocalTime.of(endHour, endMinute)
        val currentTime = now.toLocalTime()
        val today = now.dayOfWeek.value
        val yesterday = now.dayOfWeek.minus(1).value

        return if (start <= end) {
            today in daysOfWeek && !currentTime.isBefore(start) && currentTime.isBefore(end)
        } else {
            (today in daysOfWeek && !currentTime.isBefore(start)) ||
                    (yesterday in daysOfWeek && currentTime.isBefore(end))
        }
    }

    fun formattedTimeRange(): String {
        return String.format("%02d:%02d – %02d:%02d", startHour, startMinute, endHour, endMinute)
    }
}

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val totalTimeMillis: Long
)
