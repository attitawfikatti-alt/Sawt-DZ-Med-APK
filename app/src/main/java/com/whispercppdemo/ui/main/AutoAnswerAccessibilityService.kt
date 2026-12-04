package com.whispercppdemo.ui.main

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Path
import android.os.Build
import android.telecom.TelecomManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat

class AutoAnswerAccessibilityService : AccessibilityService() {
    companion object {
        var isAutoAnswerActive: Boolean = false
        private var lastAnswerTimestamp: Long = 0L
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i("SawtDZAutoAnswer", "Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isAutoAnswerActive) return
        val pkg = event?.packageName?.toString()?.lowercase() ?: ""
        val isDialerWindow = pkg.contains("dialer") || pkg.contains("telecom") || pkg.contains("incallui") || pkg.contains("phone")

        val now = System.currentTimeMillis()
        if (now - lastAnswerTimestamp < 4500L) return

        if (isDialerWindow && tryTelecomAcceptCall()) {
            lastAnswerTimestamp = now
            Log.i("SawtDZAutoAnswer", "Answered via TelecomManager on dialer window: $pkg")
            return
        }

        val root = rootInActiveWindow ?: return
        val keywords = listOf("answer", "accept", "رد", "إجابة", "الرد", "répondre", "décrocher")

        for (kw in keywords) {
            val nodes = root.findAccessibilityNodeInfosByText(kw)
            for (node in nodes) {
                if (clickNodeOrParent(node)) {
                    lastAnswerTimestamp = now
                    Log.i("SawtDZAutoAnswer", "Clicked answer node via text: $kw")
                    return
                }
            }
        }

        if (findAndClickAnswerByIdOrDesc(root, keywords)) {
            lastAnswerTimestamp = now
            return
        }

        if (isDialerWindow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            performSwipeUpToAnswer()
            lastAnswerTimestamp = now
        }
    }

    @Suppress("DEPRECATION")
    private fun tryTelecomAcceptCall(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED
            ) {
                val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                if (tm.isInCall) return false
                tm.acceptRingingCall()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("SawtDZAutoAnswer", "Telecom accept failed", e)
            false
        }
    }

    private fun performSwipeUpToAnswer() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        try {
            val dm = resources.displayMetrics
            val x = dm.widthPixels / 2f
            val startY = dm.heightPixels * 0.82f
            val endY = dm.heightPixels * 0.35f
            val path = Path().apply {
                moveTo(x, startY)
                lineTo(x, endY)
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 320L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, null)
            Log.i("SawtDZAutoAnswer", "Dispatched swipe-up gesture to answer call")
        } catch (e: Exception) {
            Log.e("SawtDZAutoAnswer", "Swipe gesture failed", e)
        }
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo?): Boolean {
        var current = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            depth++
        }
        return false
    }

    private fun findAndClickAnswerByIdOrDesc(node: AccessibilityNodeInfo?, keywords: List<String>): Boolean {
        if (node == null) return false
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        if (viewId.contains("answer") || viewId.contains("accept") || viewId.contains("incoming_call") ||
            keywords.any { desc.contains(it) }
        ) {
            if (clickNodeOrParent(node)) {
                Log.i("SawtDZAutoAnswer", "Clicked answer node via id/desc: $viewId | $desc")
                return true
            }
        }
        for (i in 0 until node.childCount) {
            if (findAndClickAnswerByIdOrDesc(node.getChild(i), keywords)) return true
        }
        return false
    }

    override fun onInterrupt() {}
}
