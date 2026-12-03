package com.clayspeed.tv.data

import android.content.Context
import com.clayspeed.tv.domain.AppSettings
import com.clayspeed.tv.domain.SpeedUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readInitial())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readInitial(): AppSettings {
        val unitName = prefs.getString(KEY_UNIT, SpeedUnit.MBPS.name) ?: SpeedUnit.MBPS.name
        val unit = runCatching { SpeedUnit.valueOf(unitName) }.getOrDefault(SpeedUnit.MBPS)
        val machine = prefs.getString(KEY_SERVER_MACHINE, null)?.takeIf { it.isNotBlank() }
        val reduceAnim = prefs.getBoolean(KEY_REDUCE_ANIM, false)
        val dataSaver = prefs.getBoolean(KEY_DATA_SAVER, false)
        return AppSettings(
            preferredServerMachine = machine,
            speedUnit = unit,
            reduceAnimations = reduceAnim,
            dataSaverMode = dataSaver
        )
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        prefs.edit().putString(KEY_UNIT, unit.name).apply()
        _settings.value = _settings.value.copy(speedUnit = unit)
    }

    fun setPreferredServer(machine: String?) {
        prefs.edit().putString(KEY_SERVER_MACHINE, machine).apply()
        _settings.value = _settings.value.copy(preferredServerMachine = machine)
    }

    fun setReduceAnimations(reduce: Boolean) {
        prefs.edit().putBoolean(KEY_REDUCE_ANIM, reduce).apply()
        _settings.value = _settings.value.copy(reduceAnimations = reduce)
    }

    fun setDataSaverMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
        _settings.value = _settings.value.copy(dataSaverMode = enabled)
    }

    companion object {
        private const val PREFS_NAME = "clay_speed_settings"
        private const val KEY_UNIT = "speed_unit"
        private const val KEY_SERVER_MACHINE = "server_machine"
        private const val KEY_REDUCE_ANIM = "reduce_animations"
        private const val KEY_DATA_SAVER = "data_saver_mode"
    }
}
