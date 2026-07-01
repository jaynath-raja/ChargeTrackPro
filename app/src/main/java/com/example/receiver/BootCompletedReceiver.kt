package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.service.ChargingTrackerService

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d("BootCompletedReceiver", "Received action: $action")
        
        if (action == Intent.ACTION_BOOT_COMPLETED || action == "android.intent.action.QUICKBOOT_POWERON") {
            try {
                val serviceIntent = Intent(context, ChargingTrackerService::class.java).apply {
                    setAction("START_TRACKING")
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
                Log.d("BootCompletedReceiver", "Service started successfully on boot.")
            } catch (e: Exception) {
                Log.e("BootCompletedReceiver", "Failed to start service on boot", e)
            }
        }
    }
}
