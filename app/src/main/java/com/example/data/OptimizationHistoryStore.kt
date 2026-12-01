package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.optimizerDataStore: DataStore<Preferences> by preferencesDataStore(name = "tv_optimizer_history")

@Serializable
data class SavedSettingEntry(
    val table: String,
    val key: String,
    val previousValue: String,
    val appliedValue: String,
    val savedAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class OptimizationHistory(
    val savedSettings: List<SavedSettingEntry> = emptyList(),
    val disabledPackages: List<String> = emptyList(),
    val restrictedPackages: List<String> = emptyList(),
    val dexCompiled: Boolean = false,
    val lastOptimizationSummary: String? = null
)

class OptimizationHistoryStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val historyKey = stringPreferencesKey("history_json")

    val historyFlow: Flow<OptimizationHistory> = context.optimizerDataStore.data.map { prefs ->
        val raw = prefs[historyKey]
        if (raw.isNullOrBlank()) {
            OptimizationHistory()
        } else {
            try {
                json.decodeFromString<OptimizationHistory>(raw)
            } catch (_: Throwable) {
                OptimizationHistory()
            }
        }
    }

    suspend fun current(): OptimizationHistory = historyFlow.first()

    suspend fun recordSettingChange(table: String, key: String, previousValue: String, appliedValue: String) {
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            val existing = current.savedSettings.find { it.table == table && it.key == key }
            val updatedList = if (existing == null) {
                current.savedSettings + SavedSettingEntry(
                    table = table,
                    key = key,
                    previousValue = previousValue,
                    appliedValue = appliedValue
                )
            } else {
                // Keep the original previousValue from before optimizer touched it
                current.savedSettings.map {
                    if (it.table == table && it.key == key) {
                        it.copy(appliedValue = appliedValue)
                    } else {
                        it
                    }
                }
            }
            prefs[historyKey] = json.encodeToString(current.copy(savedSettings = updatedList))
        }
    }

    suspend fun removeSettingRecord(table: String, key: String) {
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            val updated = current.savedSettings.filterNot { it.table == table && it.key == key }
            prefs[historyKey] = json.encodeToString(current.copy(savedSettings = updated))
        }
    }

    suspend fun clearAllSettings() {
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            prefs[historyKey] = json.encodeToString(current.copy(savedSettings = emptyList()))
        }
    }

    suspend fun addDisabledPackages(packages: Collection<String>) {
        if (packages.isEmpty()) return
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            val merged = (current.disabledPackages + packages).distinct().sorted()
            prefs[historyKey] = json.encodeToString(current.copy(disabledPackages = merged))
        }
    }

    suspend fun removeDisabledPackages(packages: Collection<String>) {
        if (packages.isEmpty()) return
        val toRemove = packages.toSet()
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            val updated = current.disabledPackages.filterNot { it in toRemove }
            prefs[historyKey] = json.encodeToString(current.copy(disabledPackages = updated))
        }
    }

    suspend fun addRestrictedPackages(packages: Collection<String>) {
        if (packages.isEmpty()) return
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            val merged = (current.restrictedPackages + packages).distinct().sorted()
            prefs[historyKey] = json.encodeToString(current.copy(restrictedPackages = merged))
        }
    }

    suspend fun removeRestrictedPackages(packages: Collection<String>) {
        if (packages.isEmpty()) return
        val toRemove = packages.toSet()
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            val updated = current.restrictedPackages.filterNot { it in toRemove }
            prefs[historyKey] = json.encodeToString(current.copy(restrictedPackages = updated))
        }
    }

    suspend fun setDexCompiled(compiled: Boolean) {
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            prefs[historyKey] = json.encodeToString(current.copy(dexCompiled = compiled))
        }
    }

    suspend fun setLastOptimizationSummary(summary: String) {
        context.optimizerDataStore.edit { prefs ->
            val current = decode(prefs[historyKey])
            prefs[historyKey] = json.encodeToString(current.copy(lastOptimizationSummary = summary))
        }
    }

    private fun decode(raw: String?): OptimizationHistory {
        if (raw.isNullOrBlank()) return OptimizationHistory()
        return try {
            json.decodeFromString<OptimizationHistory>(raw)
        } catch (_: Throwable) {
            OptimizationHistory()
        }
    }
}
