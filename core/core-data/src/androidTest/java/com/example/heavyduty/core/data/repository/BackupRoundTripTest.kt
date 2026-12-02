package com.example.heavyduty.core.data.repository

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.heavyduty.core.data.database.HeavyDutyDatabase
import com.example.heavyduty.core.data.database.entity.BodyWeightEntity
import com.example.heavyduty.core.data.database.entity.CalendarEntryEntity
import com.example.heavyduty.core.data.database.entity.ExerciseEntity
import com.example.heavyduty.core.data.database.entity.RoutineEntity
import com.example.heavyduty.core.data.database.entity.RoutineExerciseEntity
import com.example.heavyduty.core.data.database.entity.WorkoutSessionEntity
import com.example.heavyduty.core.data.database.entity.WorkoutSetEntity
import com.example.heavyduty.core.domain.model.AutoBackupResult
import com.example.heavyduty.core.domain.model.AutoBackupState
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.runAutoBackup
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A backup exported from one install must restore completely on another — including one whose
 * exercise catalog was translated differently (a later app version), since catalog exercises
 * are matched by their stable English name.
 */
@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var source: HeavyDutyDatabase
    private lateinit var target: HeavyDutyDatabase

    @Before
    fun createDatabases() {
        source = Room.inMemoryDatabaseBuilder(context, HeavyDutyDatabase::class.java).build()
        target = Room.inMemoryDatabaseBuilder(context, HeavyDutyDatabase::class.java).build()
    }

    @After
    fun closeDatabases() {
        source.close()
        target.close()
    }

    private fun HeavyDutyDatabase.backups() =
        BackupRepositoryImpl(this, exerciseDao(), routineDao(), workoutDao(), bodyWeightDao(), calendarDao(), Clock.System)

    @Test
    fun exportThenImport_restoresEverythingOnAnotherInstall() = runTest {
        val bench = source.exerciseDao().insertExercise(
            ExerciseEntity(
                name = "Press de banca con barra",
                nameEn = "barbell bench press",
                muscleGroup = "CHEST",
                exerciseType = "STRENGTH"
            )
        )
        val custom = source.exerciseDao().insertExercise(
            ExerciseEntity(name = "Mi press raro", muscleGroup = "CHEST", exerciseType = "STRENGTH", isCustom = true)
        )
        val routineId = source.routineDao().insertRoutine(RoutineEntity(name = "Torso"))
        source.routineDao().insertRoutineExercise(
            RoutineExerciseEntity(
                routineId = routineId,
                exerciseId = bench,
                orderIndex = 0,
                targetSets = 4,
                targetReps = 6,
                targetWeight = 61.23f,
                weightUnit = "LB"
            )
        )
        source.routineDao().insertRoutineExercise(
            RoutineExerciseEntity(routineId = routineId, exerciseId = custom, orderIndex = 1, supersetGroupId = "A")
        )
        val sessionId = source.workoutDao().insertSession(
            WorkoutSessionEntity(sessionName = "Torso", startTime = 1_000, endTime = 5_000, totalDurationSecs = 4, status = "COMPLETED")
        )
        source.workoutDao().insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = bench,
                setNumber = 1,
                reps = 10,
                weight = 40f,
                isCompleted = true,
                completedAt = 2_000,
                isWarmup = true
            )
        )
        source.workoutDao().insertSet(
            WorkoutSetEntity(
                sessionId = sessionId, exerciseId = bench, setNumber = 2, reps = 6, weight = 61.23f, isCompleted = true,
                completedAt = 3_000, effortType = "RIR", effortValue = 2f, weightUnit = "LB"
            )
        )
        source.bodyWeightDao().insertEntry(BodyWeightEntity(weightKg = 82.5f, loggedAt = 1_000))

        // The new install's catalog calls the same exercise something else in Spanish.
        target.exerciseDao().insertExercise(
            ExerciseEntity(
                name = "Press banca con barra",
                nameEn = "barbell bench press",
                muscleGroup = "CHEST",
                exerciseType = "STRENGTH"
            )
        )

        val result = target.backups().importSnapshot(source.backups().exportSnapshot())

        assertEquals(1, result.customExercisesImported)
        assertEquals(1, result.routinesImported)
        assertEquals(1, result.sessionsImported)
        assertEquals(1, result.bodyWeightEntriesImported)
        assertEquals(0, result.skippedReferences)

        val routine = target.routineDao().getAllRoutines().first().single()
        val entries = routine.routineExercises.sortedBy { it.routineExercise.orderIndex }
        assertEquals(listOf("Press banca con barra", "Mi press raro"), entries.map { it.exercise.name })
        assertEquals("LB", entries[0].routineExercise.weightUnit)
        assertEquals(61.23f, entries[0].routineExercise.targetWeight, 0.001f)
        assertEquals("A", entries[1].routineExercise.supersetGroupId)

        val sets = target.workoutDao().getAllLoggedSets().first().sortedBy { it.setNumber }
        assertEquals(2, sets.size)
        assertTrue(sets[0].isWarmup)
        assertEquals("RIR", sets[1].effortType)
        assertEquals("LB", sets[1].weightUnit)
        assertEquals(82.5f, target.bodyWeightDao().getAllEntries().first().single().weightKg)
    }

    @Test
    fun backupTakenMidWorkout_restoresThatWorkoutAsFinished() = runTest {
        val bench = source.exerciseDao().insertExercise(
            ExerciseEntity(
                name = "Press de banca con barra",
                nameEn = "barbell bench press",
                muscleGroup = "CHEST",
                exerciseType = "STRENGTH"
            )
        )
        val sessionId = source.workoutDao().insertSession(
            WorkoutSessionEntity(sessionName = "Torso", startTime = 1_000, status = "IN_PROGRESS")
        )
        source.workoutDao().insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = bench,
                setNumber = 1,
                reps = 8,
                weight = 60f,
                isCompleted = true,
                completedAt = 61_000
            )
        )
        target.exerciseDao().insertExercise(
            ExerciseEntity(
                name = "Press de banca con barra",
                nameEn = "barbell bench press",
                muscleGroup = "CHEST",
                exerciseType = "STRENGTH"
            )
        )

        target.backups().importSnapshot(source.backups().exportSnapshot())

        // An imported "running" workout would take over the workout screen on the new install.
        assertNull(target.workoutDao().getActiveSession().first())
        val session = target.workoutDao().getAllSessions().first().single()
        assertEquals("COMPLETED", session.status)
        assertEquals(61_000L, session.endTime)
        assertEquals(60, session.totalDurationSecs)
        assertEquals(1, target.workoutDao().getAllLoggedSets().first().size)
    }

    private suspend fun seedSource() {
        val bench = source.exerciseDao().insertExercise(
            ExerciseEntity(
                name = "Press de banca con barra",
                nameEn = "barbell bench press",
                muscleGroup = "CHEST",
                exerciseType = "STRENGTH"
            )
        )
        source.exerciseDao().insertExercise(
            ExerciseEntity(name = "Mi press raro", muscleGroup = "CHEST", exerciseType = "STRENGTH", isCustom = true)
        )
        val routineId = source.routineDao().insertRoutine(RoutineEntity(name = "Torso", createdAt = 500))
        source.routineDao().insertRoutineExercise(RoutineExerciseEntity(routineId = routineId, exerciseId = bench, orderIndex = 0))
        val sessionId = source.workoutDao().insertSession(
            WorkoutSessionEntity(sessionName = "Torso", startTime = 1_000, endTime = 5_000, totalDurationSecs = 4, status = "COMPLETED")
        )
        source.workoutDao().insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = bench,
                setNumber = 1,
                reps = 8,
                weight = 60f,
                isCompleted = true,
                completedAt = 2_000
            )
        )
        source.bodyWeightDao().insertEntry(BodyWeightEntity(weightKg = 82.5f, loggedAt = 1_000))
    }

    private suspend fun HeavyDutyDatabase.counts() = listOf(
        exerciseDao().getAllExercises().first().size,
        routineDao().getAllRoutines().first().size,
        workoutDao().getAllSessions().first().size,
        workoutDao().getAllLoggedSets().first().size,
        bodyWeightDao().getAllEntries().first().size
    )

    @Test
    fun importingTheSameBackupTwiceAddsNothingTheSecondTime() = runTest {
        seedSource()
        target.exerciseDao().insertExercise(
            ExerciseEntity(
                name = "Press de banca con barra",
                nameEn = "barbell bench press",
                muscleGroup = "CHEST",
                exerciseType = "STRENGTH"
            )
        )
        val backup = source.backups().exportSnapshot()

        target.backups().importSnapshot(backup)
        val afterFirst = target.counts()
        val second = target.backups().importSnapshot(backup)

        assertEquals(afterFirst, target.counts())
        assertEquals(
            listOf(0, 0, 0, 0),
            listOf(second.customExercisesImported, second.routinesImported, second.sessionsImported, second.bodyWeightEntriesImported)
        )
        assertEquals(3, second.alreadyPresent) // the routine, the workout and the weigh-in
    }

    @Test
    fun theWeeklyPlanAndItsDateChangesTravelAndNeverDuplicate() = runTest {
        val legs = source.routineDao().insertRoutine(RoutineEntity(name = "Pierna", createdAt = 100, updatedAt = 100))
        val upper = source.routineDao().insertRoutine(RoutineEntity(name = "Torso", createdAt = 200, updatedAt = 200))
        val calendar = source.calendarDao()
        calendar.insertEntry(CalendarEntryEntity(routineId = legs, dayOfWeek = 1))
        calendar.insertEntry(CalendarEntryEntity(routineId = upper, dayOfWeek = 3))
        val monday = LocalDate.of(2026, 12, 7)
        calendar.removeRoutineOnDate(monday.toEpochDay(), 1, legs) // legs off that Monday only
        calendar.addRoutineOnDate(monday.plusDays(5).toEpochDay(), 6, upper) // upper on that Saturday only
        val backup = source.backups().exportSnapshot()

        val first = target.backups().importSnapshot(backup)

        val idByName = target.routineDao().getAllRoutines().first().associate { it.routine.name to it.routine.id }
        assertEquals(
            setOf(1 to idByName.getValue("Pierna"), 3 to idByName.getValue("Torso")),
            target.calendarDao().getAllEntries().first().map { it.dayOfWeek to it.routineId }.toSet()
        )
        assertEquals(
            setOf(
                Triple(monday.toEpochDay(), idByName.getValue("Pierna"), "REMOVED"),
                Triple(monday.plusDays(5).toEpochDay(), idByName.getValue("Torso"), "ADDED")
            ),
            target.calendarDao().getAllDateChanges().map { Triple(it.epochDay, it.routineId, it.kind) }.toSet()
        )
        assertEquals(4, first.calendarEntriesImported)

        val second = target.backups().importSnapshot(backup)

        assertEquals(0, second.calendarEntriesImported)
        assertEquals(2, target.calendarDao().getAllEntries().first().size)
        assertEquals(2, target.calendarDao().getAllDateChanges().size)
    }

    @Test
    fun restoringABackupOntoThePhoneItCameFromDuplicatesNothing() = runTest {
        seedSource()
        val before = source.counts()

        val result = source.backups().importSnapshot(source.backups().exportSnapshot())

        assertEquals(before, source.counts())
        assertEquals(3, result.alreadyPresent)
    }

    @Test
    fun anExerciseWithLoggedSetsCantBeDeletedSoItsHistoryStays() = runTest {
        seedSource()
        val bench = source.exerciseDao().getAllExercises().first().first { it.nameEn == "barbell bench press" }

        val deletion = runCatching { source.exerciseDao().deleteExercise(bench) }

        assertTrue("deleting it must fail", deletion.isFailure)
        assertEquals(1, source.workoutDao().getAllLoggedSets().first().size)
        assertEquals(1, source.routineDao().getAllRoutines().first().single().routineExercises.size)
    }

    /** The automatic backup's file (spec 003, SC-003) restores like an exported one. */
    @Test
    fun automaticCopy_restoresOnAnotherInstall() = runTest {
        val custom = source.exerciseDao().insertExercise(
            ExerciseEntity(name = "Mi press raro", muscleGroup = "CHEST", exerciseType = "STRENGTH", isCustom = true)
        )
        source.routineDao().insertRoutine(RoutineEntity(name = "Torso"))
        val sessionId = source.workoutDao().insertSession(
            WorkoutSessionEntity(sessionName = "Torso", startTime = 1_000, endTime = 5_000, totalDurationSecs = 4, status = "COMPLETED")
        )
        source.workoutDao().insertSet(
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = custom,
                setNumber = 1,
                reps = 8,
                weight = 62.5f,
                isCompleted = true,
                completedAt = 2_000
            )
        )
        source.bodyWeightDao().insertEntry(BodyWeightEntity(weightKg = 82.35f, loggedAt = 1_000))
        val files = linkedMapOf<String, String>()
        val folder = object : BackupFolder {
            override suspend fun adopt(folderUri: String) = "Respaldos"
            override suspend fun release(folderUri: String) = Unit
            override suspend fun list(folderUri: String) = files.keys.toList()
            override suspend fun write(folderUri: String, name: String, content: String) {
                files[name] = content
            }
            override suspend fun delete(folderUri: String, name: String) {
                files -= name
            }
        }
        val state = object : AutoBackupRepository {
            override val state = MutableStateFlow(AutoBackupState(folderUri = "content://tree/Respaldos"))
            override suspend fun update(change: (AutoBackupState) -> AutoBackupState) = state.update(change)
            override fun scheduleChecks(enabled: Boolean) = Unit
        }

        val saved = runAutoBackup(source.backups(), folder, state, Clock.System, ZoneId.systemDefault(), force = false)

        assertTrue(saved is AutoBackupResult.Saved)
        val result = target.backups().importSnapshot(files.values.single())
        assertEquals(1, result.customExercisesImported)
        assertEquals(1, result.routinesImported)
        assertEquals(1, result.sessionsImported)
        assertEquals(1, result.bodyWeightEntriesImported)
        assertEquals(62.5f, target.workoutDao().getAllLoggedSets().first().single().weight)
    }
}
