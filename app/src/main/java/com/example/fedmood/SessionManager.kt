package com.example.fedmood

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("FedMoodSession", Context.MODE_PRIVATE)

    fun saveUserId(id: Int) {
        prefs.edit().putInt("USER_ID", id).apply()
    }

    fun getUserId(): Int = prefs.getInt("USER_ID", -1)

    // Add these functions to your existing SessionManager class
    fun saveLastActiveTime(timestamp: Long) {
        prefs.edit().putLong("LAST_ACTIVE", timestamp).apply()
    }

    fun getLastActiveTime(): Long = prefs.getLong("LAST_ACTIVE", System.currentTimeMillis())

    fun logout() {
        prefs.edit().clear().apply()
    }
}