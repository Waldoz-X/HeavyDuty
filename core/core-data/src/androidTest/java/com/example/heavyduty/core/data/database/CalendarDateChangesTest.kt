package com.example.heavyduty.core.data.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.heavyduty.core.data.database.entity.CalendarEntryEntity
import com.example.heavyduty.core.data.database.entity.RoutineEntity
import com.example.heavyduty.core.data.repository.CalendarRepositoryImpl
import com.example.heavyduty.core.domain.model.DatePlanChange
import com.example.heavyduty.core.domain.model.DatePlanChangeKind
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Date changes against a real database: the write rules never stack rows up, editing the weekly
 * plan keeps them, and deleting a routine takes them with it.
 */
@RunWith(AndroidJUnit4::class)
class CalendarDateChangesTest {

    private lateinit var database: HeavyDutyDatabase
    private lateinit var repository: CalendarRepositoryImpl

    // Monday 7 December 2026; "chest" is planned every Monday, "back" never.
    private val monday = LocalDate.of(2026, 12, 7)
    private val chest = 1L
    private val back = 2L

    @Before
    fun setUp() = runTest {
        database =
            Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, HeavyDutyDatabase::class.java).build()
        repository = CalendarRepositoryImpl(database.calendarDao())
        database.routineDao().insertRoutine(
            RoutineEntity(id = chest, name = "Pecho", description = "", type = "GYM", createdAt = 1, updatedAt = 1)
        )
        database.routineDao().insertRoutine(
            RoutineEntity(id = back, name = "Espalda", description = "", type = "GYM", createdAt = 2, updatedAt = 2)
        )
        database.calendarDao().insertEntry(CalendarEntryEntity(routineId = chest, dayOfWeek = 1))
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun changes() = repository.getDateChanges(monday.minusDays(30), monday.plusDays(30)).first()

    @Test
    fun repeatedTapsNeverStackRows() = runTest {
        repeat(3) { repository.removeRoutineOnDate(monday, chest) }
        repeat(3) { repository.addRoutineOnDate(monday, back) }

        assertEquals(
            setOf(DatePlanChange(monday, chest, DatePlanChangeKind.REMOVED), DatePlanChange(monday, back, DatePlanChangeKind.ADDED)),
            changes().toSet()
        )
    }

    @Test
    fun undoingAChangeLeavesNoRowBehind() = runTest {
        repository.removeRoutineOnDate(monday, chest)
        repository.addRoutineOnDate(monday, chest) // the weekly routine is back: nothing left to store
        repository.addRoutineOnDate(monday, back)
        repository.removeRoutineOnDate(monday, back) // an added routine removed: gone

        assertTrue(changes().isEmpty())
    }

    @Test
    fun backToTheWeeklyPlanDropsOnlyThatDate() = runTest {
        repository.removeRoutineOnDate(monday, chest)
        repository.removeRoutineOnDate(monday.plusWeeks(1), chest)

        repository.resetDate(monday)

        assertEquals(listOf(DatePlanChange(monday.plusWeeks(1), chest, DatePlanChangeKind.REMOVED)), changes())
    }

    @Test
    fun editingTheWeeklyPlanKeepsDateChanges() = runTest {
        repository.addRoutineOnDate(monday.plusDays(5), back) // Saturday 12: back, that day only
        repository.removeRoutineOnDate(monday, chest)

        val dao = database.calendarDao()
        dao.insertEntry(CalendarEntryEntity(routineId = back, dayOfWeek = 3)) // weekly plan grows
        dao.getAllEntries().first().filter { it.dayOfWeek == 1 }.forEach { dao.deleteEntry(it) } // and loses Monday

        assertEquals(2, changes().size)
    }

    @Test
    fun deletingARoutineTakesItsDateChanges() = runTest {
        repository.addRoutineOnDate(monday.plusDays(5), back)
        repository.removeRoutineOnDate(monday, chest)

        database.routineDao().deleteRoutine(RoutineEntity(id = back, name = "Espalda", createdAt = 2, updatedAt = 2))

        assertEquals(listOf(DatePlanChange(monday, chest, DatePlanChangeKind.REMOVED)), changes())
    }
}
