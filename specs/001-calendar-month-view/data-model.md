# Data Model: Vista mensual o semanal en los calendarios

## Existentes (no cambian)

- **CalendarEntry** (`calendar_entries`): plan semanal. `routineId`, `dayOfWeek` (1 = lunes … 7 =
  domingo), `isActive`. Varias por día.
- **WorkoutSession** (`workout_sessions`): `startTime`, `status`, `routineId?`. Un entrenamiento
  cuenta en el día en que empezó.
- **Routine** (`routines`): `id`, `name`, `createdAt`.

## Nuevo: DatePlanChange (`calendar_date_changes`, Room v20)

| Campo | Tipo | Reglas |
|---|---|---|
| `id` | Long, PK autogenerada | — |
| `epochDay` | Long | Fecha local (`LocalDate.toEpochDay()`), sin zona horaria; en dominio se expone como `date: LocalDate` |
| `routineId` | Long | FK → `routines.id`, `ON DELETE CASCADE`, indexada |
| `kind` | Text | `ADDED` (rutina solo ese día) o `REMOVED` (rutina del plan semanal quitada ese día) |

- Índice único (`epochDay`, `routineId`): una rutina tiene como mucho un cambio por fecha.
- Migración 19 → 20: `CREATE TABLE` + índices. No modifica ninguna tabla existente.

### Reglas de escritura (repositorio, idempotentes)

| Operación en la fecha D | Si la rutina R está en el plan semanal de D | Si no lo está |
|---|---|---|
| Agregar R | Borra un REMOVED (D, R) si existe; si no, nada | Inserta ADDED (D, R) si no existe |
| Quitar R | Inserta REMOVED (D, R) | Borra ADDED (D, R) |
| Volver al plan semanal | Borra todas las filas de D | Igual |

## Nuevo (dominio): plan efectivo y día planeado

- **effectiveRoutineIds(D)** = (rutinas del plan semanal de `D.dayOfWeek` activas − REMOVED de D)
  ∪ ADDED de D, sin duplicados, en el orden: primero las del plan semanal, luego las agregadas.
- **PlanDay**: `date`, `routines: List<PlannedRoutine(routineId, name, isCompleted, isAddedForDate)>`,
  `trainedSessions: Int`, `hasDateChanges: Boolean`, `isToday`, `status: DayStatus`.
- **DayStatus** (se mueve de `feature-dashboard` a `core-domain`, mismas reglas que hoy):
  - REST: sin rutinas efectivas y sin entrenamientos.
  - COMPLETED: entrenó en un día sin rutinas efectivas, o completó todas.
  - MISSED: fecha pasada con rutinas sin completar.
  - TODAY_PENDING: hoy con rutinas sin completar.
  - UPCOMING: fecha futura con rutinas.

## Nuevo (preferencias)

- **CalendarViewMode** `{ WEEK, MONTH }`, dos valores guardados: `dashboardCalendarView`,
  `calendarScreenView`. Por defecto WEEK. No se respaldan.

## Respaldo (JSON, formato 1, campos opcionales nuevos)

- `weeklyPlan: [{ dayOfWeek, routineName, routineCreatedAt }]`
- `dateChanges: [{ date: "YYYY-MM-DD", routineName, routineCreatedAt, kind }]`
- Import: resuelve la rutina por (`name`, `createdAt`); si no existe, cuenta como referencia
  omitida. Una fila igual ya presente no se duplica. Nunca borra nada.
