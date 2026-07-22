package com.example.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ChargingHistory
import com.example.data.ChargerRepository
import com.example.data.UserSettings
import com.example.util.Exporter
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ChargerViewModel(
    private val repository: ChargerRepository,
    application: Application
) : AndroidViewModel(application) {

    // Realtime live battery telemetry
    private val _liveBatteryState = MutableStateFlow(LiveBatteryState())
    val liveBatteryState: StateFlow<LiveBatteryState> = _liveBatteryState.asStateFlow()

    // Database Flows
    val hositoryList: StateFlow<List<ChargingHistory>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .map { it ?: UserSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    // Filter controls for History Screen
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _historyFilter = MutableStateFlow<HistoryFilter>(HistoryFilter.All)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    val filteredHistory: StateFlow<List<ChargingHistory>> = combine(
        hositoryList,
        _searchQuery,
        _historyFilter
    ) { list, query, filter ->
        var result = list

        // Apply textual search
        if (query.isNotBlank()) {
            result = result.filter {
                it.eventType.contains(query, ignoreCase = true) ||
                it.chargingType.contains(query, ignoreCase = true) ||
                it.date.contains(query, ignoreCase = true) ||
                it.time.contains(query, ignoreCase = true)
            }
        }

        // Apply duration filters
        val now = System.currentTimeMillis()
        result = when (val currentFilter = filter) {
            is HistoryFilter.All -> result
            is HistoryFilter.Today -> {
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))
                result.filter { it.date == todayStr }
            }
            is HistoryFilter.Last7Days -> {
                val cutoff = now - (7L * 24 * 60 * 60 * 1000)
                result.filter { it.timestamp >= cutoff }
            }
            is HistoryFilter.Last30Days -> {
                val cutoff = now - (30L * 24 * 60 * 60 * 1000)
                result.filter { it.timestamp >= cutoff }
            }
            is HistoryFilter.CustomRange -> {
                result.filter { it.timestamp in currentFilter.start..currentFilter.end }
            }
        }

        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Computed Dashboard Analytics
    val dashboardAnalytics: StateFlow<DashboardAnalytics> = hositoryList.map { list ->
        val totalSessions = list.count { it.eventType == "Connected" }
        
        val now = System.currentTimeMillis()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))
        val todaySessions = list.count { it.eventType == "Connected" && it.date == todayStr }
        
        val last7DaysCutoff = now - (7L * 24 * 60 * 60 * 1000)
        val weekSessions = list.count { it.eventType == "Connected" && it.timestamp >= last7DaysCutoff }
        
        val lastConnection = list.firstOrNull { it.eventType == "Connected" }
        val lastTimeStr = lastConnection?.time ?: "Never"
        val lastDateStr = lastConnection?.date ?: ""
        val lastSessionDisplay = if (lastDateStr.isNotEmpty()) "$lastDateStr $lastTimeStr" else "Never"

        // Average per day
        val uniqueDays = list.map { it.date }.distinct().size
        val avgPerDay = if (uniqueDays > 0) totalSessions.toFloat() / uniqueDays else 0f

        DashboardAnalytics(
            totalSessions = totalSessions,
            todaySessions = todaySessions,
            weekSessions = weekSessions,
            lastChargingTime = lastSessionDisplay,
            avgSessionsPerDay = avgPerDay
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardAnalytics())

    // Receiver to keep live status values updated
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0

                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL

                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
                val chargeType = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "AC"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                    else -> "None"
                }

                val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val currentMicro = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
                val currentMA = if (Math.abs(currentMicro) > 10000) currentMicro / 1000 else currentMicro

                val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                val tempRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                val temperature = tempRaw / 10f

                val healthRaw = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
                val health = when (healthRaw) {
                    BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                    BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                    BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                    BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                    BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Unspecified Fail"
                    BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                    else -> "Healthy"
                }

                val technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

                val statusText = when (status) {
                    BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                    BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                    BatteryManager.BATTERY_STATUS_FULL -> "Full"
                    BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
                    else -> "Unknown"
                }

                _liveBatteryState.value = LiveBatteryState(
                    percentage = pct,
                    isCharging = isCharging,
                    chargeType = chargeType,
                    voltage = voltage,
                    currentNow = currentMA,
                    temperature = temperature,
                    health = health,
                    technology = technology,
                    statusText = statusText
                )
            }
        }
    }

    init {
        // Register standard runtime battery monitoring receiver
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        application.registerReceiver(batteryReceiver, filter)

        // Live ticker to poll real-time charging current every second
        viewModelScope.launch {
            while (true) {
                try {
                    val bm = application.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                    if (bm != null) {
                        val currentMicro = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                        val currentMA = if (Math.abs(currentMicro) > 10000) currentMicro / 1000 else currentMicro
                        _liveBatteryState.update { state ->
                            state.copy(currentNow = currentMA)
                        }
                    }
                } catch (e: Exception) {
                    // Safe ignore
                }
                kotlinx.coroutines.delay(1000L)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
            // Safe ignore if unregistered
        }
    }

    // Dynamic filtering interface methods
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    // Database Modifiers
    fun deleteRecord(id: Int) {
        viewModelScope.launch {
            repository.deleteHistoryById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.deleteAllHistory()
        }
    }

    fun updateSettings(settings: UserSettings) {
        viewModelScope.launch {
            repository.saveSettings(settings)
        }
    }

    // Export Trigger actions
    fun exportLogsAsCsv(context: Context, onExported: (String) -> Unit) {
        viewModelScope.launch {
            val list = repository.getAllHistoryListSync()
            val file = Exporter.exportToCsv(context, list)
            if (file != null) {
                Exporter.shareFile(context, file, "text/csv")
                onExported("CSV Exported successfully")
            } else {
                onExported("Failed to export CSV")
            }
        }
    }

    fun exportLogsAsPdf(context: Context, onExported: (String) -> Unit) {
        viewModelScope.launch {
            val list = repository.getAllHistoryListSync()
            val file = Exporter.exportToPdf(context, list)
            if (file != null) {
                Exporter.shareFile(context, file, "application/pdf")
                onExported("PDF Exported successfully")
            } else {
                onExported("Failed to export PDF")
            }
        }
    }
}

// Support definitions
sealed class HistoryFilter {
    object All : HistoryFilter()
    object Today : HistoryFilter()
    object Last7Days : HistoryFilter()
    object Last30Days : HistoryFilter()
    data class CustomRange(val start: Long, val end: Long) : HistoryFilter()
}

data class LiveBatteryState(
    val percentage: Int = 100,
    val isCharging: Boolean = false,
    val chargeType: String = "None",
    val voltage: Int = 4120, // values in mV
    val currentNow: Int = 0, // values in mA
    val temperature: Float = 28.5f, // values in °C
    val health: String = "Good",
    val technology: String = "Li-ion",
    val statusText: String = "Discharging"
)

data class DashboardAnalytics(
    val totalSessions: Int = 0,
    val todaySessions: Int = 0,
    val weekSessions: Int = 0,
    val lastChargingTime: String = "Never",
    val avgSessionsPerDay: Float = 0.0f
)

// Main Factory for ViewModel Initialization
class ChargerViewModelFactory(
    private val repository: ChargerRepository,
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChargerViewModel::class.java)) {
            return ChargerViewModel(repository, application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
