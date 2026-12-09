package com.focusguard.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class BlockRepository(context: Context) {

    private val prefs = context.getSharedPreferences("focusguard_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getSchedules(): List<BlockSchedule> {
        val json = prefs.getString("schedules", null) ?: return emptyList()
        val type = object : TypeToken<List<BlockSchedule>>() {}.type
        return runCatching { gson.fromJson<List<BlockSchedule>>(json, type) }.getOrDefault(emptyList())
    }

    fun saveSchedules(schedules: List<BlockSchedule>) {
        prefs.edit().putString("schedules", gson.toJson(schedules)).apply()
    }

    fun addOrUpdateSchedule(schedule: BlockSchedule) {
        val current = getSchedules().toMutableList()
        val index = current.indexOfFirst { it.id == schedule.id }
        if (index >= 0) {
            current[index] = schedule
        } else {
            current.add(schedule)
        }
        saveSchedules(current)
    }

    fun deleteSchedule(id: String) {
        saveSchedules(getSchedules().filterNot { it.id == id })
    }

    fun getActiveBlockingSchedule(packageName: String): BlockSchedule? {
        if (isBypassActive(packageName)) return null
        return getSchedules().firstOrNull { schedule ->
            packageName in schedule.targetPackages && schedule.isActiveNow()
        }
    }

    fun grantEmergencyBypass(packageName: String, durationMinutes: Int = 15) {
        val expiryMillis = System.currentTimeMillis() + (durationMinutes * 60_000L)
        prefs.edit().putLong("bypass_$packageName", expiryMillis).apply()
    }

    fun isBypassActive(packageName: String): Boolean {
        val expiry = prefs.getLong("bypass_$packageName", 0L)
        return System.currentTimeMillis() < expiry
    }
}
