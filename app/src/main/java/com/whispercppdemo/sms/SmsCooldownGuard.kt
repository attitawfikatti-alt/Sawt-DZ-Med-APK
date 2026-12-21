package com.whispercppdemo.sms

import android.content.Context
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

object SmsCooldownGuard {
    private const val PREFS_NAME = "sawt_sms_cooldown_v107"
    private const val COOLDOWN_MS = 120_000L
    private val lock = ReentrantLock()

    fun normalizePhoneKey(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("00213") -> "0" + digits.removePrefix("00213")
            digits.startsWith("213") -> "0" + digits.removePrefix("213")
            else -> digits
        }
    }

    fun tryAcquire(context: Context, rawAddress: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        lock.withLock {
            val key = "last_${normalizePhoneKey(rawAddress)}"
            if (key == "last_") return false
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastMs = prefs.getLong(key, 0L)
            if (lastMs > 0L && (nowMs - lastMs) < COOLDOWN_MS) {
                return false
            }
            prefs.edit().putLong(key, nowMs).commit()
            return true
        }
}
