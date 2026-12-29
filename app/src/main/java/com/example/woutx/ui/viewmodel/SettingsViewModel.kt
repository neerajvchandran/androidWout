package com.example.woutx.ui.viewmodel

import androidx.lifecycle.ViewModel
import android.content.Context
import com.example.woutx.util.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel(context: Context) : ViewModel() {
    private val preferences = context.applicationContext.getSharedPreferences("woutx_preferences", Context.MODE_PRIVATE)
    private val _unit = MutableStateFlow(
        runCatching { WeightUnit.valueOf(preferences.getString("weight_unit", WeightUnit.KG.name) ?: WeightUnit.KG.name) }
            .getOrDefault(WeightUnit.KG)
    )
    val unit: StateFlow<WeightUnit> = _unit.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(
        when (preferences.getString("theme", "system")) {
            "dark" -> true
            "light" -> false
            else -> null
        }
    ) // null = system default
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    private val _restTimerSeconds = MutableStateFlow(preferences.getInt("rest_timer_seconds", 90).takeIf { it > 0 })
    val restTimerSeconds: StateFlow<Int?> = _restTimerSeconds.asStateFlow()

    fun setUnit(newUnit: WeightUnit) {
        _unit.value = newUnit
        preferences.edit().putString("weight_unit", newUnit.name).apply()
    }

    fun setDarkTheme(isDark: Boolean?) {
        _isDarkTheme.value = isDark
        preferences.edit().putString("theme", when (isDark) { true -> "dark"; false -> "light"; null -> "system" }).apply()
    }

    fun resetPreferences() {
        preferences.edit().clear().apply()
        _unit.value = WeightUnit.KG
        _isDarkTheme.value = null
        _restTimerSeconds.value = 90
        preferences.edit().putInt("rest_timer_seconds", 90).apply()
    }

    fun setRestTimerSeconds(seconds: Int?) {
        _restTimerSeconds.value = seconds?.coerceIn(30, 600)
        preferences.edit().putInt("rest_timer_seconds", _restTimerSeconds.value ?: 0).apply()
    }
}
