package com.focusshield.app

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("focus_shield_prefs", Context.MODE_PRIVATE)

    var blockPorn: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_PORN, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_PORN, value).apply()

    var blockReels: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_REELS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_REELS, value).apply()

    var blockShorts: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_SHORTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_SHORTS, value).apply()

    var antiBypass: Boolean
        get() = prefs.getBoolean(KEY_ANTI_BYPASS, true)
        set(value) = prefs.edit().putBoolean(KEY_ANTI_BYPASS, value).apply()

    var strictLockUntil: Long
        get() = prefs.getLong(KEY_STRICT_LOCK_UNTIL, 0L)
        set(value) = prefs.edit().putLong(KEY_STRICT_LOCK_UNTIL, value).apply()

    var blockedCount: Int
        get() = prefs.getInt(KEY_BLOCKED_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_BLOCKED_COUNT, value).apply()

    fun isStrictLocked(): Boolean {
        return System.currentTimeMillis() < strictLockUntil
    }

    fun lockForMillis(durationMs: Long) {
        strictLockUntil = System.currentTimeMillis() + durationMs
    }

    fun incrementBlockedCount() {
        blockedCount += 1
    }

    companion object {
        private const val KEY_BLOCK_PORN = "block_porn"
        private const val KEY_BLOCK_REELS = "block_reels"
        private const val KEY_BLOCK_SHORTS = "block_shorts"
        private const val KEY_ANTI_BYPASS = "anti_bypass"
        private const val KEY_STRICT_LOCK_UNTIL = "strict_lock_until"
        private const val KEY_BLOCKED_COUNT = "blocked_count"
    }
}
