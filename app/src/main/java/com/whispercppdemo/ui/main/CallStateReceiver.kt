package com.whispercppdemo.ui.main

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log

class CallStateReceiver : BroadcastReceiver() {
    companion object {
        var onIncomingRing: (() -> Unit)? = null
        var onCallConnected: (() -> Unit)? = null
        var onCallEnded: (() -> Unit)? = null
        private var lastState = TelephonyManager.CALL_STATE_IDLE
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val state = when (stateStr) {
            TelephonyManager.EXTRA_STATE_RINGING -> TelephonyManager.CALL_STATE_RINGING
            TelephonyManager.EXTRA_STATE_OFFHOOK -> TelephonyManager.CALL_STATE_OFFHOOK
            else -> TelephonyManager.CALL_STATE_IDLE
        }

        if (state == lastState) return
        lastState = state

        Log.i("SawtDZCallReceiver", "Phone state changed to: $stateStr")
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> onIncomingRing?.invoke()
            TelephonyManager.CALL_STATE_OFFHOOK -> onCallConnected?.invoke()
            TelephonyManager.CALL_STATE_IDLE -> onCallEnded?.invoke()
        }
    }
}
