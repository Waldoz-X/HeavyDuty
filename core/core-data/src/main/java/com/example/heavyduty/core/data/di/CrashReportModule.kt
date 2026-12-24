package com.example.heavyduty.core.data.di

import com.example.heavyduty.core.data.crash.FileCrashReportStore
import com.example.heavyduty.core.domain.repository.CrashReportRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Crash reports kept on the phone until the user sends or discards them. */
@Module
@InstallIn(SingletonComponent::class)
abstract class CrashReportModule {

    @Binds
    abstract fun bindCrashReportRepository(impl: FileCrashReportStore): CrashReportRepository
}
