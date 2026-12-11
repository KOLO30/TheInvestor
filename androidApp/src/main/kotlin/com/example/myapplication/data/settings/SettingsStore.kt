package com.example.myapplication.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.myapplication.BuildConfig
import com.example.myapplication.data.market.FxRates
import com.example.myapplication.data.net.AppJson
import com.example.myapplication.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {

    private val finnhubKeyPref = stringPreferencesKey("finnhub_key")
    private val localGuestPref = booleanPreferencesKey("local_guest")
    private val fxPref = stringPreferencesKey("fx_cache")
    private val explanationsPref = booleanPreferencesKey("show_explanations")

    val finnhubKey: Flow<String?> = context.settingsStore.data.map { p ->
        p[finnhubKeyPref]?.takeIf { it.isNotBlank() } ?: BuildConfig.FINNHUB_API_KEY.takeIf { it.isNotBlank() }
    }

    suspend fun setFinnhubKey(key: String) {
        context.settingsStore.edit { it[finnhubKeyPref] = key.trim() }
    }

    /** User chose to play without a cloud account. */
    val localGuest: Flow<Boolean> = context.settingsStore.data.map { it[localGuestPref] ?: false }

    suspend fun setLocalGuest(value: Boolean) {
        context.settingsStore.edit { it[localGuestPref] = value }
    }

    val showExplanations: Flow<Boolean> = context.settingsStore.data.map { it[explanationsPref] ?: true }

    suspend fun setShowExplanations(value: Boolean) {
        context.settingsStore.edit { it[explanationsPref] = value }
    }

    private val termsVersionPref = intPreferencesKey("terms_version")
    private val termsAcceptedAtPref = longPreferencesKey("terms_accepted_at")
    private val browseOnlyPref = booleanPreferencesKey("browse_only")

    /** Version of terms/privacy the user accepted; 0 = never. */
    val acceptedTermsVersion: Flow<Int> = context.settingsStore.data.map { it[termsVersionPref] ?: 0 }
    val termsAcceptedAt: Flow<Long?> = context.settingsStore.data.map { it[termsAcceptedAtPref] }

    suspend fun acceptTerms(version: Int) {
        context.settingsStore.edit {
            it[termsVersionPref] = version
            it[termsAcceptedAtPref] = System.currentTimeMillis()
        }
    }

    /** Browse-only mode: markets and analyses without a simulator account. */
    val browseOnly: Flow<Boolean> = context.settingsStore.data.map { it[browseOnlyPref] ?: false }

    suspend fun setBrowseOnly(value: Boolean) {
        context.settingsStore.edit { it[browseOnlyPref] = value }
    }

    /** Removes everything except the visual theme. */
    suspend fun clearAll() {
        context.settingsStore.edit { p ->
            val theme = p[themePref]
            p.clear()
            theme?.let { p[themePref] = it }
        }
    }

    private val themePref = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.settingsStore.data.map { p ->
        p[themePref]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { it[themePref] = mode.name }
    }

    suspend fun cachedFx(): FxRates? = context.settingsStore.data.first()[fxPref]?.let {
        runCatching { AppJson.decodeFromString<FxRates>(it) }.getOrNull()
    }

    suspend fun saveFx(rates: FxRates) {
        context.settingsStore.edit { it[fxPref] = AppJson.encodeToString(FxRates.serializer(), rates) }
    }
}
