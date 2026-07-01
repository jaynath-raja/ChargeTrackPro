package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class ChargerRepository(private val chargingDao: ChargingDao) {

    val allHistory: Flow<List<ChargingHistory>> = chargingDao.getAllHistory()
    val settingsFlow: Flow<UserSettings?> = chargingDao.getSettingsFlow()

    suspend fun getSettingsSync(): UserSettings {
        return chargingDao.getSettingsSync() ?: UserSettings().also {
            chargingDao.insertSettings(it)
        }
    }

    suspend fun saveSettings(settings: UserSettings) {
        chargingDao.insertSettings(settings)
    }

    suspend fun insertHistory(history: ChargingHistory): Long {
        val id = chargingDao.insertHistory(history)
        // Perform auto cleanup if setting is enabled
        performAutoCleanup()
        return id
    }

    suspend fun deleteHistoryById(id: Int) {
        chargingDao.deleteHistoryById(id)
    }

    suspend fun deleteAllHistory() {
        chargingDao.deleteAllHistory()
    }

    suspend fun getLastConnectedEvent(): ChargingHistory? {
        return chargingDao.getLastConnectedEvent()
    }

    suspend fun getAllHistoryListSync(): List<ChargingHistory> {
        return chargingDao.getAllHistoryListSync()
    }

    private suspend fun performAutoCleanup() {
        val settings = chargingDao.getSettingsSync()
        if (settings != null && settings.autoDeleteOld) {
            val cutoffTime = System.currentTimeMillis() - (settings.autoDeleteDays * 24L * 60L * 60L * 1000L)
            chargingDao.deleteHistoryOlderThan(cutoffTime)
        }
    }
}
