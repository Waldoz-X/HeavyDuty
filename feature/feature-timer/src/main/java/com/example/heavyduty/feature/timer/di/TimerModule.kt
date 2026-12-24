package com.example.heavyduty.feature.timer.di

import android.os.SystemClock
import com.example.heavyduty.core.domain.repository.RestTimerController
import com.example.heavyduty.feature.timer.engine.PrefsTimerSoundSetting
import com.example.heavyduty.feature.timer.engine.PrefsTimerStateStore
import com.example.heavyduty.feature.timer.engine.TimerClock
import com.example.heavyduty.feature.timer.engine.TimerEngine
import com.example.heavyduty.feature.timer.engine.TimerSoundSetting
import com.example.heavyduty.feature.timer.engine.TimerStateStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class TimerModule {
    @Binds
    abstract fun bindRestTimerController(timerEngine: TimerEngine): RestTimerController

    @Binds
    abstract fun bindTimerStateStore(store: PrefsTimerStateStore): TimerStateStore

    @Binds
    abstract fun bindTimerSoundSetting(setting: PrefsTimerSoundSetting): TimerSoundSetting

    companion object {
        @Provides
        fun provideTimerClock(): TimerClock = TimerClock { SystemClock.elapsedRealtime() }
    }
}
