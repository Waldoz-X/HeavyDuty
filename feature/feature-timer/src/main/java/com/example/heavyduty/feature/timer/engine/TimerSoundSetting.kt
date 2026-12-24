package com.example.heavyduty.feature.timer.engine

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether a rest (or any countdown) ends with a sound as well as the buzz. On unless turned off. */
interface TimerSoundSetting {
    val enabled: StateFlow<Boolean>
    fun setEnabled(enabled: Boolean)
}

@Singleton
class PrefsTimerSoundSetting @Inject constructor(@param:ApplicationContext context: Context) : TimerSoundSetting {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND, true))
    override val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    override fun setEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SOUND, enabled) }
        _enabled.value = enabled
    }

    private companion object {
        const val PREFS = "timer_settings"
        const val KEY_SOUND = "finishedSound"
    }
}
