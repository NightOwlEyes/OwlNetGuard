package com.nightowleyes.owlnetguard.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.nightowleyes.owlnetguard.data.PreferencesManager

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (intent.action == ACTION_STOP_SERVICE) {
            PreferencesManager.setPopupEnabled(context, false)
            Toast.makeText(context, "Đã tắt phím nổi và dừng VPN nền", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val ACTION_STOP_SERVICE = "com.nightowleyes.owlnetguard.ACTION_STOP_SERVICE"
    }
}
