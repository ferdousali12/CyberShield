package com.example.cybershield.ui.auth

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.cybershield.core.worker.DailyTipWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private val Context.dataStore by preferencesDataStore(name = "settings")

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = application.dataStore

    companion object {
        val LIGHT_MODE_KEY = booleanPreferencesKey("light_mode")
        val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        val DAILY_TIPS_KEY = booleanPreferencesKey("daily_tips_enabled")
    }

    val lightMode: StateFlow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[LIGHT_MODE_KEY] ?: false
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val onboardingCompleted: StateFlow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] ?: false
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val dailyTipsEnabled: StateFlow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[DAILY_TIPS_KEY] ?: false
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    fun setLightMode(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[LIGHT_MODE_KEY] = enabled
            }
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
