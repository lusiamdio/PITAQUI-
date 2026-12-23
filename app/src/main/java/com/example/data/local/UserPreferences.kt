package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pitaqui_prefs")

class UserPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SIGNED_IN = booleanPreferencesKey("signed_in")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val FULL_NAME = stringPreferencesKey("full_name")
        val EMAIL = stringPreferencesKey("email")
        val PHONE = stringPreferencesKey("phone")
        val LOCATION = stringPreferencesKey("location")
        val PREFERENCES = stringPreferencesKey("culinary_prefs")
        val NOTIFY_RESERVATIONS = booleanPreferencesKey("notify_reservations")
        val NOTIFY_DAILY = booleanPreferencesKey("notify_daily")
        val NOTIFY_PROMOS = booleanPreferencesKey("notify_promos")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val CURRENCY = stringPreferencesKey("currency_code")
        val LANGUAGE = stringPreferencesKey("app_language")
        val CONSENT_ACCEPTED = booleanPreferencesKey("consent_accepted")
        val TOURIST_MODE = booleanPreferencesKey("tourist_mode")
    }

    val profileFlow: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        UserProfile(
            isOnboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            isSignedIn = prefs[Keys.SIGNED_IN] ?: false,
            isGuest = prefs[Keys.IS_GUEST] ?: true,
            fullName = prefs[Keys.FULL_NAME] ?: "Visitante",
            email = prefs[Keys.EMAIL] ?: "",
            phone = prefs[Keys.PHONE] ?: "",
            preferredLocation = prefs[Keys.LOCATION] ?: "Definir localização",
            culinaryPreferences = prefs[Keys.PREFERENCES] ?: "",
            notifyReservations = prefs[Keys.NOTIFY_RESERVATIONS] ?: true,
            notifyDailyDishes = prefs[Keys.NOTIFY_DAILY] ?: true,
            notifyPromotions = prefs[Keys.NOTIFY_PROMOS] ?: true,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            currency = prefs[Keys.CURRENCY] ?: "AOA",
            language = prefs[Keys.LANGUAGE] ?: "",
            consentAccepted = prefs[Keys.CONSENT_ACCEPTED] ?: false,
            isTouristMode = prefs[Keys.TOURIST_MODE] ?: false
        )
    }

    suspend fun completeOnboardingAsGuest() {
        context.dataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.IS_GUEST] = true
            it[Keys.SIGNED_IN] = false
        }
    }

    suspend fun signInProfile(fullName: String, email: String, phone: String) {
        context.dataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.SIGNED_IN] = true
            it[Keys.IS_GUEST] = false
            it[Keys.FULL_NAME] = fullName.ifBlank { "Utilizador PITAQUI" }
            it[Keys.EMAIL] = email
            it[Keys.PHONE] = phone
        }
    }

    suspend fun updateProfile(
        fullName: String,
        email: String,
        phone: String,
        preferredLocation: String,
        culinaryPreferences: String
    ) {
        context.dataStore.edit {
            it[Keys.FULL_NAME] = fullName
            it[Keys.EMAIL] = email
            it[Keys.PHONE] = phone
            it[Keys.LOCATION] = preferredLocation
            it[Keys.PREFERENCES] = culinaryPreferences
        }
    }

    suspend fun setLocation(location: String) {
        context.dataStore.edit { it[Keys.LOCATION] = location }
    }

    suspend fun setNotificationPrefs(reservations: Boolean, daily: Boolean, promos: Boolean) {
        context.dataStore.edit {
            it[Keys.NOTIFY_RESERVATIONS] = reservations
            it[Keys.NOTIFY_DAILY] = daily
            it[Keys.NOTIFY_PROMOS] = promos
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setCurrency(currencyCode: String) {
        context.dataStore.edit { it[Keys.CURRENCY] = currencyCode }
    }

    suspend fun setLanguage(languageCode: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = languageCode }
    }

    suspend fun setConsentAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.CONSENT_ACCEPTED] = accepted }
    }

    suspend fun setTouristMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TOURIST_MODE] = enabled }
    }

    suspend fun deleteAccount() {
        context.dataStore.edit { it.clear() }
    }
}
