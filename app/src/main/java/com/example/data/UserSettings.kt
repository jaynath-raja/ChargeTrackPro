package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettings(
    @PrimaryKey val id: Int = 1, // Single record pattern
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val autoDeleteOld: Boolean = false,
    val autoDeleteDays: Int = 30,
    val themeMode: String = "System" // "System", "Light", "Dark"
)
