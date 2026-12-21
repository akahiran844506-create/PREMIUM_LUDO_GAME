package com.premiumludo.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.preferences by preferencesDataStore("premium_ludo")
data class Settings(val dark: Boolean = true, val sound: Boolean = true, val vibration: Boolean = true, val language: String = "en")
class SettingsStore(private val context: Context) {
    private val dark = booleanPreferencesKey("dark")
    private val sound = booleanPreferencesKey("sound")
    private val vibration = booleanPreferencesKey("vibration")
    private val language = stringPreferencesKey("language")
    private val savedGame = stringPreferencesKey("saved_game")
    val settings = context.preferences.data.map { p -> Settings(p[dark] ?: true, p[sound] ?: true, p[vibration] ?: true, p[language] ?: "en") }
    val savedGameFlow = context.preferences.data.map { it[savedGame] }
    suspend fun setDark(value: Boolean) { context.preferences.edit { it[dark] = value } }
    suspend fun setSound(value: Boolean) { context.preferences.edit { it[sound] = value } }
    suspend fun setVibration(value: Boolean) { context.preferences.edit { it[vibration] = value } }
    suspend fun setLanguage(value: String) { context.preferences.edit { it[language] = value } }
    suspend fun saveGame(value: String?) { context.preferences.edit { if (value == null) it.remove(savedGame) else it[savedGame] = value } }
}
