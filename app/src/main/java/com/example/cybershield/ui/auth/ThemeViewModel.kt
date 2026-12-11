package com.example.cybershield.ui.auth

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.cybershield.core.theme.AppAppearance
import com.example.cybershield.core.worker.DailyTipWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.dataStore by preferencesDataStore(name = "settings")

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = application.dataStore
    private val preferences = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    companion object {
        val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        val DAILY_TIPS_KEY = booleanPreferencesKey("daily_tips_enabled")
        private val APPEARANCE_KEY = stringPreferencesKey("appearance")
        private val LAST_LESSON_KEY = stringPreferencesKey("last_opened_lesson")
    }

    val onboardingCompleted: StateFlow<Boolean?> = preferences
        .map { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] ?: false
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val dailyTipsEnabled: StateFlow<Boolean> = preferences
        .map { preferences ->
            preferences[DAILY_TIPS_KEY] ?: false
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val appearance: StateFlow<AppAppearance?> = preferences
        .map { settings ->
            AppAppearance.entries.firstOrNull { it.name == settings[APPEARANCE_KEY] } ?: AppAppearance.DARK
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lastOpenedLessonId: StateFlow<String?> = preferences
        .map { it[LAST_LESSON_KEY] }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setAppearance(appearance: AppAppearance) {
        viewModelScope.launch {
            dataStore.edit { it[APPEARANCE_KEY] = appearance.name }
        }
    }

    fun rememberLesson(id: String) {
        viewModelScope.launch {
            dataStore.edit { it[LAST_LESSON_KEY] = id }
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[ONBOARDING_COMPLETED_KEY] = completed
            }
        }
    }

    fun setDailyTipsEnabled(enabled: Boolean, context: Context) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[DAILY_TIPS_KEY] = enabled
            }
            if (enabled) {
                val workRequest = PeriodicWorkRequestBuilder<DailyTipWorker>(24, TimeUnit.HOURS)
                    .addTag("DailySecurityTipWork")
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    "DailySecurityTipWork",
                    ExistingPeriodicWorkPolicy.KEEP,
                    workRequest
                )
            } else {
                WorkManager.getInstance(context).cancelUniqueWork("DailySecurityTipWork")
            }
        }
    }
}
