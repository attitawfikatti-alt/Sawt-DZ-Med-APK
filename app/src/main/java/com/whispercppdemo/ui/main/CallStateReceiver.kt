package com.whispercppdemo.ui.main

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log

class CallStateReceiver : BroadcastReceiver() {
    companion object {
        var onIncomingRing: ((String?) -> Unit)? = null
        var onCallConnected: (() -> Unit)? = null
        var onCallEnded: (() -> Unit)? = null
        var lastIncomingNumber: String? = null
        private var lastState = TelephonyManager.CALL_STATE_IDLE
    }

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

        if (!incomingNumber.isNullOrBlank()) {
            lastIncomingNumber = incomingNumber
        }

        val state = when (stateStr) {
            TelephonyManager.EXTRA_STATE_RINGING -> TelephonyManager.CALL_STATE_RINGING
            TelephonyManager.EXTRA_STATE_OFFHOOK -> TelephonyManager.CALL_STATE_OFFHOOK
            else -> TelephonyManager.CALL_STATE_IDLE
        }

        if (state == lastState) return
        lastState = state

        Log.i("SawtDZCallReceiver", "Phone state: $stateStr | Number: ${lastIncomingNumber ?: "Unknown"}")
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> onIncomingRing?.invoke(lastIncomingNumber)
            TelephonyManager.CALL_STATE_OFFHOOK -> onCallConnected?.invoke()
            TelephonyManager.CALL_STATE_IDLE -> {
                onCallEnded?.invoke()
                lastIncomingNumber = null
            }
        }
    }
}
