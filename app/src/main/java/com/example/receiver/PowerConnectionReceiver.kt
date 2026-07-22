package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.service.ChargingTrackerService

class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d("PowerConnectionReceiver", "Force auto-activating tracking service on action: $action")
        
        if (action == Intent.ACTION_POWER_CONNECTED || action == Intent.ACTION_POWER_DISCONNECTED) {
            try {
                val serviceIntent = Intent(context, ChargingTrackerService::class.java).apply {
                    this.action = action
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
                Log.d("PowerConnectionReceiver", "ChargingTrackerService force auto-activated successfully.")
            } catch (e: Exception) {
                Log.e("PowerConnectionReceiver", "Failed to force auto-activate service", e)
            }
        }
    }
}
