package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.insights.ReadingInsightsRepository
import com.example.data.local.AppThemeMode
import com.example.data.local.LumoraDatabase
import com.example.data.preferences.LumoraPreferences
import com.example.data.religious.ReligiousRepository
import com.example.data.repository.LumoraRepository
import com.example.ui.LumoraApp
import com.example.ui.theme.LumoraTheme
import com.example.viewmodel.LumoraViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = LumoraDatabase.getInstance(applicationContext)
        val preferences = LumoraPreferences(applicationContext)
        val repository = LumoraRepository(applicationContext, database.lumoraDao())
        val religiousRepository = ReligiousRepository(applicationContext, database.religiousDao())
        val readingInsightsRepository = ReadingInsightsRepository(database.readingInsightsDao())
        val factory = LumoraViewModel.Factory(
            repository = repository,
            preferences = preferences,
            religiousRepository = religiousRepository,
            readingInsightsRepository = readingInsightsRepository,
        )

        setContent {
            val lumoraViewModel: LumoraViewModel = viewModel(factory = factory)
            val uiState by lumoraViewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.preferences.appThemeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LumoraTheme(darkTheme = darkTheme) {
                LumoraApp(viewModel = lumoraViewModel)
            }
        }
    }
}
