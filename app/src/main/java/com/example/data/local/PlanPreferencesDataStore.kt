package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.planDataStore: DataStore<Preferences> by preferencesDataStore(name = "debt_plan_prefs")

data class PlanSettings(
    val monthlyTarget: Double = 0.0,
    val targetDateMillis: Long? = null,
    val currencySymbol: String = "৳",
    val strategy: RepaymentStrategy = RepaymentStrategy.AVALANCHE,
    val geminiApiKey: String = ""
)

class PlanPreferencesDataStore(private val context: Context) {
    private object Keys {
        val MONTHLY_TARGET = doublePreferencesKey("monthly_target")
        val TARGET_DATE_MILLIS = longPreferencesKey("target_date_millis")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val STRATEGY = stringPreferencesKey("repayment_strategy")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
    }

    val planSettings: Flow<PlanSettings> = context.planDataStore.data.map { prefs ->
        val rawTargetDate = prefs[Keys.TARGET_DATE_MILLIS]
        PlanSettings(
            monthlyTarget = prefs[Keys.MONTHLY_TARGET] ?: 0.0,
            targetDateMillis = if (rawTargetDate != null && rawTargetDate > 0L) rawTargetDate else null,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "৳",
            strategy = RepaymentStrategy.fromRaw(prefs[Keys.STRATEGY] ?: RepaymentStrategy.AVALANCHE.name),
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty()
        )
    }

    suspend fun updatePlan(monthlyTarget: Double, targetDateMillis: Long?) {
        context.planDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_TARGET] = monthlyTarget.coerceAtLeast(0.0)
            if (targetDateMillis != null && targetDateMillis > 0L) {
                prefs[Keys.TARGET_DATE_MILLIS] = targetDateMillis
            } else {
                prefs.remove(Keys.TARGET_DATE_MILLIS)
            }
        }
    }

    suspend fun updateCurrency(symbol: String) {
        context.planDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_SYMBOL] = symbol.ifBlank { "৳" }
        }
    }

    suspend fun updateStrategy(strategy: RepaymentStrategy) {
        context.planDataStore.edit { prefs ->
            prefs[Keys.STRATEGY] = strategy.name
        }
    }

    suspend fun updateGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        context.planDataStore.edit { prefs ->
            if (cleaned.isNotEmpty()) {
                prefs[Keys.GEMINI_API_KEY] = cleaned
            } else {
                prefs.remove(Keys.GEMINI_API_KEY)
            }
        }
    }

    suspend fun clearAll() {
        context.planDataStore.edit { it.clear() }
    }
}
