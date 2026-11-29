package com.ignitescience.academy.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.academyDataStore: DataStore<Preferences> by preferencesDataStore(name = "ignite_academy_prefs")

data class AcademySettings(
    val activeAcademyId: Long = 1L,
    val academyName: String = "Ignite Science Academy",
    val academyContact: String = "+92 300 0000000",
    val academyAddress: String = "Main Science Campus, Lahore",
    val language: String = "en",
    val isDarkMode: Boolean = false,
    val currency: String = "PKR",
    val defaultMonthlyFee: Double = 3500.0,
    val sessionTimeoutMinutes: Int = 10,
    val lastBackupDate: String = "",
    val adminPinHash: String = "",
    val adminPinSalt: String = ""
)

class AcademyPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_ACADEMY_ID = longPreferencesKey("active_academy_id")
        val ACADEMY_NAME = stringPreferencesKey("academy_name")
        val ACADEMY_CONTACT = stringPreferencesKey("academy_contact")
        val ACADEMY_ADDRESS = stringPreferencesKey("academy_address")
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val CURRENCY = stringPreferencesKey("currency")
        val DEFAULT_FEE = doublePreferencesKey("default_monthly_fee")
        val SESSION_TIMEOUT = intPreferencesKey("session_timeout_minutes")
        val LAST_BACKUP = stringPreferencesKey("last_backup_date")
        val ADMIN_HASH = stringPreferencesKey("admin_pin_hash")
        val ADMIN_SALT = stringPreferencesKey("admin_pin_salt")
    }

    val settingsFlow: Flow<AcademySettings> = context.academyDataStore.data.map { prefs ->
        AcademySettings(
            activeAcademyId = prefs[Keys.ACTIVE_ACADEMY_ID] ?: 1L,
            academyName = prefs[Keys.ACADEMY_NAME] ?: "Ignite Science Academy",
            academyContact = prefs[Keys.ACADEMY_CONTACT] ?: "+92 300 0000000",
            academyAddress = prefs[Keys.ACADEMY_ADDRESS] ?: "Main Science Campus, Lahore",
            language = prefs[Keys.LANGUAGE] ?: "en",
            isDarkMode = prefs[Keys.DARK_MODE] ?: false,
            currency = prefs[Keys.CURRENCY] ?: "PKR",
            defaultMonthlyFee = prefs[Keys.DEFAULT_FEE] ?: 3500.0,
            sessionTimeoutMinutes = prefs[Keys.SESSION_TIMEOUT] ?: 10,
            lastBackupDate = prefs[Keys.LAST_BACKUP] ?: "",
            adminPinHash = prefs[Keys.ADMIN_HASH] ?: "",
            adminPinSalt = prefs[Keys.ADMIN_SALT] ?: ""
        )
    }

    suspend fun saveAdminCredentials(hash: String, salt: String) {
        context.academyDataStore.edit { prefs ->
            prefs[Keys.ADMIN_HASH] = hash
            prefs[Keys.ADMIN_SALT] = salt
        }
    }

    suspend fun setActiveAcademyId(academyId: Long) {
        context.academyDataStore.edit { it[Keys.ACTIVE_ACADEMY_ID] = academyId }
    }

    suspend fun updateSettings(
        academyName: String,
        academyContact: String,
        academyAddress: String,
        language: String,
        isDarkMode: Boolean,
        currency: String,
        defaultMonthlyFee: Double,
        sessionTimeoutMinutes: Int,
        activeAcademyId: Long? = null
    ) {
        context.academyDataStore.edit { prefs ->
            if (activeAcademyId != null) prefs[Keys.ACTIVE_ACADEMY_ID] = activeAcademyId
            prefs[Keys.ACADEMY_NAME] = academyName
            prefs[Keys.ACADEMY_CONTACT] = academyContact
            prefs[Keys.ACADEMY_ADDRESS] = academyAddress
            prefs[Keys.LANGUAGE] = language
            prefs[Keys.DARK_MODE] = isDarkMode
            prefs[Keys.CURRENCY] = currency
            prefs[Keys.DEFAULT_FEE] = defaultMonthlyFee
            prefs[Keys.SESSION_TIMEOUT] = sessionTimeoutMinutes
        }
    }

    suspend fun setLanguage(language: String) {
        context.academyDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.academyDataStore.edit { it[Keys.DARK_MODE] = dark }
    }

    suspend fun setLastBackupDate(date: String) {
        context.academyDataStore.edit { it[Keys.LAST_BACKUP] = date }
    }
}
