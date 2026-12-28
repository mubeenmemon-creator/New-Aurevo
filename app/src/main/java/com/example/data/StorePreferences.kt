package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aurevoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aurevo_preferences"
)

class StorePreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OWNER_WHATSAPP = stringPreferencesKey("owner_whatsapp")
        val SUPPORT_EMAIL = stringPreferencesKey("support_email")
        val SUPPORT_PHONE = stringPreferencesKey("support_phone")
        val SALES_ALERTS = booleanPreferencesKey("sales_alerts")
        val SHIPPING_ALERTS = booleanPreferencesKey("shipping_alerts")
    }

    val settings: Flow<StoreSettings> = context.aurevoDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]
            ?.let { raw -> ThemeMode.entries.firstOrNull { it.name == raw } }
            ?: ThemeMode.DARK
        StoreSettings(
            themeMode = mode,
            ownerWhatsApp = prefs[Keys.OWNER_WHATSAPP] ?: "+15550192834",
            supportEmail = prefs[Keys.SUPPORT_EMAIL] ?: "concierge@aurevo.studio",
            supportPhone = prefs[Keys.SUPPORT_PHONE] ?: "+1 (555) 019-2834",
            salesAlertsEnabled = prefs[Keys.SALES_ALERTS] ?: true,
            shippingAlertsEnabled = prefs[Keys.SHIPPING_ALERTS] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.aurevoDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateContacts(whatsApp: String, email: String, phone: String) {
        context.aurevoDataStore.edit { prefs ->
            prefs[Keys.OWNER_WHATSAPP] = whatsApp.trim()
            prefs[Keys.SUPPORT_EMAIL] = email.trim()
            prefs[Keys.SUPPORT_PHONE] = phone.trim()
        }
    }

    suspend fun setSalesAlerts(enabled: Boolean) {
        context.aurevoDataStore.edit { it[Keys.SALES_ALERTS] = enabled }
    }

    suspend fun setShippingAlerts(enabled: Boolean) {
        context.aurevoDataStore.edit { it[Keys.SHIPPING_ALERTS] = enabled }
    }
}
