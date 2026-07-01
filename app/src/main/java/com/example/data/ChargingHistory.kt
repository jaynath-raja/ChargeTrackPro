package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "charging_history")
data class ChargingHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val eventType: String, // "Connected" or "Disconnected"
    val batteryPercentage: Int,
    val chargingType: String, // "AC", "USB", "Wireless", "Unknown", or "None"
    val timestamp: Long,
    val date: String, // "YYYY-MM-DD"
    val time: String, // "HH:mm:ss"
    val voltage: Int = 0, // in mV
    val temperature: Float = 0.0f, // in °C
    val durationSeconds: Long = 0L // duration of connection if disconnected event
)
