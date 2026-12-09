package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyCode
import com.example.data.model.ExchangeRates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.clearLedgerPrefs by preferencesDataStore(name = "clearledger_prefs")

data class AppPreferencesState(
    val selectedCurrency: CurrencyCode = CurrencyCode.AED,
    val isPrivacyHidden: Boolean = false,
    val exchangeRates: ExchangeRates = ExchangeRates()
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_CURRENCY = stringPreferencesKey("selected_currency")
        val IS_PRIVACY_HIDDEN = booleanPreferencesKey("is_privacy_hidden")
        val AED_TO_INR = doublePreferencesKey("aed_to_inr")
        val AED_TO_USD = doublePreferencesKey("aed_to_usd")
        val RATES_UPDATED_AT = longPreferencesKey("rates_updated_at")
        val RATES_IS_LIVE = booleanPreferencesKey("rates_is_live")
    }

    val preferencesFlow: Flow<AppPreferencesState> = context.clearLedgerPrefs.data.map { prefs ->
        AppPreferencesState(
            selectedCurrency = CurrencyCode.fromCode(prefs[Keys.SELECTED_CURRENCY]),
            isPrivacyHidden = prefs[Keys.IS_PRIVACY_HIDDEN] ?: false,
            exchangeRates = ExchangeRates(
                aedToInr = prefs[Keys.AED_TO_INR] ?: 23.15,
                aedToUsd = prefs[Keys.AED_TO_USD] ?: 0.272294,
                updatedAtMillis = prefs[Keys.RATES_UPDATED_AT] ?: 0L,
                isLiveOnline = prefs[Keys.RATES_IS_LIVE] ?: false
            )
        )
    }

    suspend fun setSelectedCurrency(currency: CurrencyCode) {
        context.clearLedgerPrefs.edit { it[Keys.SELECTED_CURRENCY] = currency.code }
    }

    suspend fun setPrivacyHidden(hidden: Boolean) {
        context.clearLedgerPrefs.edit { it[Keys.IS_PRIVACY_HIDDEN] = hidden }
    }

    suspend fun updateExchangeRates(
        aedToInr: Double,
        aedToUsd: Double,
        updatedAtMillis: Long,
        isLiveOnline: Boolean
    ) {
        context.clearLedgerPrefs.edit { prefs ->
            prefs[Keys.AED_TO_INR] = aedToInr
            prefs[Keys.AED_TO_USD] = aedToUsd
            prefs[Keys.RATES_UPDATED_AT] = updatedAtMillis
            prefs[Keys.RATES_IS_LIVE] = isLiveOnline
        }
    }
}
