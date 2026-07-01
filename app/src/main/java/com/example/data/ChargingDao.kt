package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChargingDao {

    // --- Charging History Queries ---
    @Query("SELECT * FROM charging_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<ChargingHistory>>

    @Query("SELECT * FROM charging_history ORDER BY timestamp DESC")
    suspend fun getAllHistoryListSync(): List<ChargingHistory>

    @Query("SELECT * FROM charging_history WHERE eventType = 'Connected' ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastConnectedEvent(): ChargingHistory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: ChargingHistory): Long

    @Query("DELETE FROM charging_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Int)

    @Query("DELETE FROM charging_history")
    suspend fun deleteAllHistory()

    @Query("DELETE FROM charging_history WHERE timestamp < :cutoffTimestamp")
    suspend fun deleteHistoryOlderThan(cutoffTimestamp: Long)

    // --- User Settings Queries ---
    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    fun getSettingsFlow(): Flow<UserSettings?>

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsSync(): UserSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: UserSettings)
}
