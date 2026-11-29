package com.example.heavyduty.core.data.di

import com.example.heavyduty.core.data.repository.BackupRepositoryImpl
import com.example.heavyduty.core.data.repository.BodyWeightRepositoryImpl
import com.example.heavyduty.core.data.repository.CalendarRepositoryImpl
import com.example.heavyduty.core.data.repository.ExerciseRepositoryImpl
import com.example.heavyduty.core.data.repository.RoutineRepositoryImpl
import com.example.heavyduty.core.data.repository.TrainingHistoryRepositoryImpl
import com.example.heavyduty.core.data.repository.TrainingStatsRepositoryImpl
import com.example.heavyduty.core.data.repository.UserPreferencesRepositoryImpl
import com.example.heavyduty.core.data.repository.WorkoutRepositoryImpl
import com.example.heavyduty.core.data.update.GitHubUpdateRepository
import com.example.heavyduty.core.domain.repository.BackupRepository
import com.example.heavyduty.core.domain.repository.BodyWeightRepository
import com.example.heavyduty.core.domain.repository.CalendarRepository
import com.example.heavyduty.core.domain.repository.ExerciseRepository
import com.example.heavyduty.core.domain.repository.RoutineRepository
import com.example.heavyduty.core.domain.repository.TrainingHistoryRepository
import com.example.heavyduty.core.domain.repository.TrainingStatsRepository
import com.example.heavyduty.core.domain.repository.UpdateRepository
import com.example.heavyduty.core.domain.repository.UserPreferencesRepository
import com.example.heavyduty.core.domain.repository.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Suppress("unused")
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindRoutineRepository(impl: RoutineRepositoryImpl): RoutineRepository

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindTrainingHistoryRepository(impl: TrainingHistoryRepositoryImpl): TrainingHistoryRepository

    @Binds
    @Singleton
    abstract fun bindTrainingStatsRepository(impl: TrainingStatsRepositoryImpl): TrainingStatsRepository

    @Binds
    abstract fun bindUpdateRepository(impl: GitHubUpdateRepository): UpdateRepository

    @Binds
    @Singleton
    abstract fun bindCalendarRepository(impl: CalendarRepositoryImpl): CalendarRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(userPreferencesRepositoryImpl: UserPreferencesRepositoryImpl): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindBodyWeightRepository(impl: BodyWeightRepositoryImpl): BodyWeightRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
