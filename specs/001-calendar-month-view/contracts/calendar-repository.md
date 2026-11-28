# Contract: CalendarRepository (core-domain) — additions

Existing members stay unchanged (weekly plan). New members:

```kotlin
/** Date changes with epochDay in [fromEpochDay, toEpochDay], kept up to date. */
fun getDateChanges(fromEpochDay: Long, toEpochDay: Long): Flow<List<DatePlanChange>>

/** Plans [routineId] on [date] only. Idempotent; see data-model "Reglas de escritura". */
suspend fun addRoutineOnDate(date: LocalDate, routineId: Long)

/** Takes [routineId] off [date] only. Idempotent. */
suspend fun removeRoutineOnDate(date: LocalDate, routineId: Long)

/** Drops every change of [date]: it follows the weekly plan again. */
suspend fun resetDate(date: LocalDate)
```

```kotlin
data class DatePlanChange(val date: LocalDate, val routineId: Long, val kind: DatePlanChangeKind)
enum class DatePlanChangeKind { ADDED, REMOVED }
```

Core-domain pure functions (single owner of the rule, Principle I):

```kotlin
fun effectiveRoutineIds(date: LocalDate, weekSchedule: Map<Int, List<CalendarEntry>>,
                        changes: List<DatePlanChange>): List<Long>

fun planDays(dates: List<LocalDate>, today: LocalDate, weekSchedule: Map<Int, List<CalendarEntry>>,
             changes: List<DatePlanChange>, routines: List<Routine>,
             sessions: List<WorkoutSession>, zone: ZoneId): List<PlanDay>
```

Guarantees:
- Changing the weekly plan never deletes date changes.
- Deleting a routine removes its date changes (database cascade).
- No call here modifies sessions or the weekly plan, except the existing weekly-plan members.
- `FakeCalendarRepository` (core-testing) implements the same rules for unit tests.
