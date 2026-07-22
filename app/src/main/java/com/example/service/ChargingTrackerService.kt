package com.example.service

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.RingtoneManager
import android.os.*
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.data.AppDatabase
import com.example.data.ChargingHistory
import com.example.data.ChargerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ChargingTrackerService : Service() {

    private val job = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + job)
    
    private lateinit var repository: ChargerRepository
    private var powerReceiver: BroadcastReceiver? = null
    
    private val CHANNEL_ID = "chargetrack_foreground_channel"
    private val EVENT_CHANNEL_ID = "chargetrack_event_channel"
    private val FOREGROUND_NOTIFICATION_ID = 8881
    private val EVENT_NOTIFICATION_ID = 8882

    override fun onCreate() {
        super.onCreate()
        Log.d("ChargingTrackerService", "Service onCreate")
        val db = AppDatabase.getDatabase(applicationContext)
        repository = ChargerRepository(db.chargingDao())
        
        createNotificationChannels()
        startForegroundServiceCompat()
        registerChargingReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("ChargingTrackerService", "Service onStartCommand with action: ${intent?.action}")
        val action = intent?.action
        if (action == Intent.ACTION_POWER_CONNECTED || action == Intent.ACTION_POWER_DISCONNECTED) {
            serviceScope.launch {
                handlePowerEvent(applicationContext, action)
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.d("ChargingTrackerService", "onTaskRemoved called - rescheduling service via AlarmManager")
        val restartServiceIntent = Intent(applicationContext, this.javaClass).apply {
            setPackage(packageName)
        }
        val restartServicePendingIntent = PendingIntent.getService(
            applicationContext,
            1,
            restartServiceIntent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmService = applicationContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            alarmService.set(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + 1000,
                restartServicePendingIntent
            )
        } catch (e: Exception) {
            Log.e("ChargingTrackerService", "Alarm setup failed onTaskRemoved", e)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("ChargingTrackerService", "Service onDestroy")
        powerReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (e: Exception) {
                Log.e("ChargingTrackerService", "Unregister receiver fail", e)
            }
        }
        job.cancel()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // Channel for the sticky foreground tracker
            val fgChannel = NotificationChannel(
                CHANNEL_ID,
                "Active Tracker Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps ChargeTrack Pro running reliably in the background."
            }
            manager.createNotificationChannel(fgChannel)
            
            // Channel for connect/disconnect sound alerts
            val eventChannel = NotificationChannel(
                EVENT_CHANNEL_ID,
                "Charging Events",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for charger connection and disconnection events."
            }
            manager.createNotificationChannel(eventChannel)
        }
    }

    private fun startForegroundServiceCompat() {
        val batteryStatus: Intent? = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        
        val plugged = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        val chargeType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Unknown"
        }

        val voltageMV = batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val voltageStr = if (voltageMV > 0) String.format(Locale.US, "%.2fV", voltageMV / 1000.0) else ""

        val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val currentMicro = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        val currentMA = if (Math.abs(currentMicro) > 10000) Math.abs(currentMicro) / 1000 else Math.abs(currentMicro)
        val currentStr = if (currentMA > 0) "${currentMA}mA" else ""

        val notificationIntent = Intent(this, Class.forName("com.example.MainActivity"))
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val metricsText = listOfNotNull(
            if (voltageStr.isNotEmpty()) "Volt: $voltageStr" else null,
            if (currentStr.isNotEmpty()) "Curr: $currentStr" else null
        ).joinToString(" | ")

        val title = if (isCharging) "⚡ Device Charging: Connected" else "🔋 ChargeTrack Active"
        val content = if (isCharging) {
            "Battery: $percent% ($chargeType) ${if (metricsText.isNotEmpty()) "• $metricsText" else ""}"
        } else {
            "Battery: $percent% ${if (metricsText.isNotEmpty()) "• $metricsText" else ""} • Background Active"
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(FOREGROUND_NOTIFICATION_ID, notification)
    }

    private fun updateForegroundNotification(isCharging: Boolean, chargeType: String = "None", batteryPercent: Int = -1) {
        val notificationIntent = Intent(this, Class.forName("com.example.MainActivity"))
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val batteryStatus: Intent? = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val voltageMV = batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val voltageStr = if (voltageMV > 0) String.format(Locale.US, "%.2fV", voltageMV / 1000.0) else ""

        val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val currentMicro = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        val currentMA = if (Math.abs(currentMicro) > 10000) Math.abs(currentMicro) / 1000 else Math.abs(currentMicro)
        val currentStr = if (currentMA > 0) "${currentMA}mA" else ""

        val metricsText = listOfNotNull(
            if (voltageStr.isNotEmpty()) "Volt: $voltageStr" else null,
            if (currentStr.isNotEmpty()) "Curr: $currentStr" else null
        ).joinToString(" | ")

        val title = if (isCharging) "⚡ Device Charging: Connected" else "🔋 ChargeTrack Active"
        val content = if (isCharging) {
            "Battery: $batteryPercent% ($chargeType) ${if (metricsText.isNotEmpty()) "• $metricsText" else ""}"
        } else {
            "Battery: $batteryPercent% ${if (metricsText.isNotEmpty()) "• $metricsText" else ""} • Background Active"
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(FOREGROUND_NOTIFICATION_ID, notification)
    }

    private fun registerChargingReceiver() {
        Log.d("ChargingTrackerService", "Registering receiver")
        powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val action = intent.action ?: return
                Log.d("ChargingTrackerService", "Power action detected: $action")
                
                serviceScope.launch {
                    handlePowerEvent(context, action)
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        registerReceiver(powerReceiver, filter)
    }

    private suspend fun handlePowerEvent(context: Context, action: String) {
        // Collect immediate battery diagnostic values
        val batteryStatus: Intent? = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        
        val voltage = batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val rawTemp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val temperature = if (rawTemp > 0) rawTemp / 10f else 0.0f
        
        val plugged = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        val chargeType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (action == Intent.ACTION_POWER_CONNECTED) "Unknown" else "None"
        }

        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val timestamp = System.currentTimeMillis()
        val dtf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val tmf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val dateString = dtf.format(Date(timestamp))
        val timeString = tmf.format(Date(timestamp))

        val settings = repository.getSettingsSync()

        when (action) {
            Intent.ACTION_POWER_CONNECTED -> {
                val history = ChargingHistory(
                    eventType = "Connected",
                    batteryPercentage = percent,
                    chargingType = chargeType,
                    timestamp = timestamp,
                    date = dateString,
                    time = timeString,
                    voltage = voltage,
                    temperature = temperature,
                    durationSeconds = 0L
                )
                repository.insertHistory(history)
                
                // Keep the persistent notification updated
                updateForegroundNotification(isCharging = true, chargeType = chargeType, batteryPercent = percent)
                
                notifyUser(context, settings, "Charger Connected", "Type: $chargeType | Battery: $percent%")
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                // Calculate charging duration by looking up the last connected event
                val lastConnected = repository.getLastConnectedEvent()
                val durationSec = if (lastConnected != null && lastConnected.timestamp < timestamp) {
                    (timestamp - lastConnected.timestamp) / 1000L
                } else {
                    0L
                }

                val history = ChargingHistory(
                    eventType = "Disconnected",
                    batteryPercentage = percent,
                    chargingType = "None",
                    timestamp = timestamp,
                    date = dateString,
                    time = timeString,
                    voltage = voltage,
                    temperature = temperature,
                    durationSeconds = durationSec
                )
                repository.insertHistory(history)
                
                // Fetch the number of times the phone was charged today
                val todayConnectedCount = repository.getAllHistoryListSync().count {
                    it.date == dateString && it.eventType == "Connected"
                }

                // Update the persistent notification back to non-charging state
                updateForegroundNotification(isCharging = false)

                val summaryText = "Current Battery: $percent%. Charged $todayConnectedCount times today."
                notifyUser(context, settings, "🔌 Charger Disconnected", summaryText)
            }
            Intent.ACTION_BATTERY_CHANGED -> {
                // For regular battery changes, update persistent notification dynamically
                updateForegroundNotification(isCharging = isCharging, chargeType = chargeType, batteryPercent = percent)
            }
        }
    }

    private fun notifyUser(context: Context, settings: com.example.data.UserSettings, title: String, content: String) {
        if (!settings.notificationsEnabled) return

        val notificationIntent = Intent(context, Class.forName("com.example.MainActivity"))
        val pendingIntent = PendingIntent.getActivity(
            context, 1, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, EVENT_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (settings.vibrationEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vibrator.vibrate(300)
            }
        }

        if (settings.soundEnabled) {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(uri)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(EVENT_NOTIFICATION_ID, builder.build())
    }
}
