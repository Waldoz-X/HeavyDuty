package com.example.heavyduty.core.data.di

import com.example.heavyduty.core.data.backup.AutoBackupRepositoryImpl
import com.example.heavyduty.core.data.backup.SafBackupFolder
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The automatic backup (spec 003): its memory and the folder the user chose. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AutoBackupModule {

    @Binds
    abstract fun bindAutoBackupRepository(impl: AutoBackupRepositoryImpl): AutoBackupRepository

    @Binds
    abstract fun bindBackupFolder(impl: SafBackupFolder): BackupFolder
}
