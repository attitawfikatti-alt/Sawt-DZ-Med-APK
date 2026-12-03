package com.whispercppdemo.ui.main

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AutoAnswerAccessibilityService : AccessibilityService() {
    companion object {
        var isAutoAnswerActive: Boolean = false
        private var lastAnswerTimestamp: Long = 0L
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isAutoAnswerActive) return
        val now = System.currentTimeMillis()
        if (now - lastAnswerTimestamp < 5000L) return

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

        if (findAndClickAnswerById(root)) {
            lastAnswerTimestamp = now
        }
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo?): Boolean {
        var current = node
        var depth = 0
        while (current != null && depth < 5) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            depth++
        }
        return false
    }

    private fun findAndClickAnswerById(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val viewId = node.viewIdResourceName?.lowercase() ?: ""
        if (viewId.contains("answer") || viewId.contains("accept") || viewId.contains("incoming_call")) {
            if (clickNodeOrParent(node)) {
                Log.i("SawtDZAutoAnswer", "Clicked answer node via viewId: $viewId")
                return true
            }
        }
        for (i in 0 until node.childCount) {
            if (findAndClickAnswerById(node.getChild(i))) return true
        }
        return false
    }

    override fun onInterrupt() {}
}
