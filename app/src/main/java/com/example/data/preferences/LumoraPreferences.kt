package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.AppThemeMode
import com.example.data.local.BookLanguage
import com.example.data.local.ReaderThemeMode
import com.example.data.reader.ReadingNavigationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumoraDataStore by preferencesDataStore(name = "lumora_prefs")

data class UserPreferences(
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val readerThemeMode: ReaderThemeMode = ReaderThemeMode.LIGHT,
    val readerFontSizeSp: Float = 17f,
    val readerUseSerif: Boolean = true,
    val readerFullScreen: Boolean = true,
    val preferredReadingLanguage: BookLanguage = BookLanguage.ENGLISH,
    val readingNavigationMode: ReadingNavigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    // Admin credential stored strictly as salted PBKDF2 hash — never plaintext, never hardcoded
    val adminPassphraseSalt: String = "",
    val adminPassphraseHash: String = "",
) {
    val isAdminPassphraseConfigured: Boolean
        get() = adminPassphraseSalt.isNotBlank() && adminPassphraseHash.isNotBlank()
}

class LumoraPreferences(private val context: Context) {
    private object Keys {
        val APP_THEME = stringPreferencesKey("app_theme")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_USE_SERIF = booleanPreferencesKey("reader_use_serif")
        val READER_FULL_SCREEN = booleanPreferencesKey("reader_full_screen")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_reading_language")
        val READING_NAVIGATION_MODE = stringPreferencesKey("reading_navigation_mode")
        val ADMIN_SALT = stringPreferencesKey("admin_passphrase_salt")
        val ADMIN_HASH = stringPreferencesKey("admin_passphrase_hash")
    }

    val preferencesFlow: Flow<UserPreferences> = context.lumoraDataStore.data.map { prefs ->
        UserPreferences(
            appThemeMode = prefs[Keys.APP_THEME]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.SYSTEM,
            readerThemeMode = prefs[Keys.READER_THEME]?.let {
                runCatching { ReaderThemeMode.valueOf(it) }.getOrNull()
            } ?: ReaderThemeMode.LIGHT,
            readerFontSizeSp = (prefs[Keys.READER_FONT_SIZE] ?: 17f).coerceIn(13f, 28f),
            readerUseSerif = prefs[Keys.READER_USE_SERIF] ?: true,
            readerFullScreen = prefs[Keys.READER_FULL_SCREEN] ?: true,
            preferredReadingLanguage = prefs[Keys.PREFERRED_LANGUAGE]?.let {
                runCatching { BookLanguage.valueOf(it) }.getOrNull()
            } ?: BookLanguage.ENGLISH,
            readingNavigationMode = prefs[Keys.READING_NAVIGATION_MODE]?.let {
                runCatching { ReadingNavigationMode.valueOf(it) }.getOrNull()
            } ?: ReadingNavigationMode.NORMAL_PAGE_SWIPE,
            adminPassphraseSalt = prefs[Keys.ADMIN_SALT] ?: "",
            adminPassphraseHash = prefs[Keys.ADMIN_HASH] ?: "",
        )
    }

    suspend fun setAppTheme(mode: AppThemeMode) {
        context.lumoraDataStore.edit { it[Keys.APP_THEME] = mode.name }
    }

    suspend fun setReaderTheme(mode: ReaderThemeMode) {
        context.lumoraDataStore.edit { it[Keys.READER_THEME] = mode.name }
    }

    suspend fun setReaderFontSize(sizeSp: Float) {
        context.lumoraDataStore.edit { it[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(13f, 28f) }
    }

    suspend fun setReaderUseSerif(useSerif: Boolean) {
        context.lumoraDataStore.edit { it[Keys.READER_USE_SERIF] = useSerif }
    }

    suspend fun setReaderFullScreen(fullScreen: Boolean) {
        context.lumoraDataStore.edit { it[Keys.READER_FULL_SCREEN] = fullScreen }
    }

    suspend fun setPreferredReadingLanguage(language: BookLanguage) {
        context.lumoraDataStore.edit { it[Keys.PREFERRED_LANGUAGE] = language.name }
    }

    suspend fun setReadingNavigationMode(mode: ReadingNavigationMode) {
        context.lumoraDataStore.edit { it[Keys.READING_NAVIGATION_MODE] = mode.name }
    }

    suspend fun saveAdminCredential(saltBase64: String, hashBase64: String) {
        context.lumoraDataStore.edit {
            it[Keys.ADMIN_SALT] = saltBase64
            it[Keys.ADMIN_HASH] = hashBase64
        }
    }
}
