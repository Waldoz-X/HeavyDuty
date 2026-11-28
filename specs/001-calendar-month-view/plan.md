# Implementation Plan: Vista mensual o semanal en los calendarios

**Branch**: `001-calendar-month-view` | **Date**: 2026-11-28 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-calendar-month-view/spec.md`

## Summary

Ambos calendarios (franja de Inicio y pantalla Calendario) ganan un selector Semana | Mes que se
recuerda por separado. La vista mensual es una cuadrícula compartida (`core-ui`) que pinta, por
fecha, el plan efectivo y lo entrenado con las mismas reglas de estado que hoy usa la semana. El
plan efectivo de una fecha es el plan semanal más sus excepciones (rutinas agregadas o quitadas
solo ese día), guardadas en una tabla nueva y aditiva (Room 19 → 20). La regla "qué toca este día"
se centraliza en `core-domain` y la usan Inicio, Calendario y el recordatorio; el respaldo pasa a
incluir el plan semanal y las excepciones (ver [research.md](research.md)).

## Technical Context

**Language/Version**: Kotlin 2.4.21, JVM target 11, AGP 9.4.1

**Primary Dependencies**: Jetpack Compose (BOM 2026.09.00, Material 3), Hilt, Room 2.8.5,
DataStore (preferencias), Coroutines/Flow, java.time con desugaring

**Storage**: Room (`heavyduty.db`, v19 → v20, tabla nueva `calendar_date_changes`); DataStore para
las dos preferencias de vista

**Testing**: JUnit 4 + coroutines-test (dominio y ViewModels), Robolectric + Compose UI test
(pantallas), `MigrationTest` y `BackupRoundTripTest` instrumentados en `core-data`

**Target Platform**: Android 7.0+ (minSdk 24), probado en emulador `emulator-5554` y teléfono
Galaxy A14

**Project Type**: mobile-app (Android nativo multi-módulo)

**Performance Goals**: cambio Semana↔Mes y de mes sin carga perceptible (< 100 ms de cálculo para
un mes con un año de historial); la cuadrícula se dibuja a 60 fps al pasar de mes

**Constraints**: sin red; ningún cambio destruye datos (migración aditiva); módulos de feature sin
dependencias entre sí; textos es/en; detekt en cero

**Scale/Scope**: ≤ 42 celdas por mes; plan de hasta 7 × ~3 rutinas; excepciones: decenas de filas;
2 pantallas existentes modificadas, 2 componentes compartidos nuevos

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo se cumple | Estado |
|---|---|---|
| I. Raíz y capa correcta | La regla del día se mueve a `core-domain` (`effectiveRoutineIds`, `planDays`, `DayStatus`) y la usan los tres consumidores; cuadrícula y selector en `core-ui`; features sin depender entre sí | ✅ |
| II. Calidad verificable | Pruebas de dominio (plan efectivo, estados, idempotencia), Robolectric de ambas pantallas, `MigrationTest` 19→20 y round trip del respaldo; detekt y lint en cero | ✅ |
| III. Verificado en dispositivo | `quickstart.md` cubre los 7 escenarios en emulador; adb fijado con `-s`; limpieza al final | ✅ |
| IV. Bilingüe por recursos | Textos nuevos en `values` y `values-en` (ver contrato UI); nombres de mes con `Locale` del idioma de la app | ✅ |
| V. Releases trazables | Sin cambios al proceso; la release que lo publique sigue el principio | ✅ |
| VI. Datos sagrados | Migración solo crea tabla; nada borra ni reescribe historial; editar el plan semanal conserva excepciones; respaldo aditivo y sin duplicados; las excepciones entran al respaldo | ✅ |

Re-check post-diseño (tras Phase 1): sin cambios, todo ✅. No hay violaciones que justificar.

## Project Structure

### Documentation (this feature)

```text
specs/001-calendar-month-view/
├── plan.md              # Este archivo
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   ├── calendar-repository.md
│   ├── ui-contract.md
│   └── backup-format.md
└── tasks.md             # Phase 2 (/speckit-tasks)
```

### Source Code (repository root)

```text
core/core-domain/src/main/java/com/example/heavyduty/core/domain/
├── model/DatePlanChange.kt          # NUEVO: cambio de una fecha (ADDED/REMOVED)
├── model/DayPlan.kt                 # NUEVO: PlanDay, PlannedRoutine, DayStatus (movido), effectiveRoutineIds, planDays
├── model/CalendarViewMode.kt        # NUEVO
├── model/ReminderSettings.kt        # pendingRoutinesOn usa el plan efectivo
└── repository/CalendarRepository.kt # + getDateChanges/addRoutineOnDate/removeRoutineOnDate/resetDate
    repository/UserPreferencesRepository.kt  # + dos preferencias de vista

core/core-data/
├── schemas/…/20.json                # NUEVO (export de Room)
└── src/main/java/com/example/heavyduty/core/data/
    ├── database/entity/CalendarDateChangeEntity.kt   # NUEVO
    ├── database/dao/CalendarDao.kt                   # + consultas por rango y escritura idempotente
    ├── database/HeavyDutyDatabase.kt + Migrations.kt # v20, MIGRATION_19_20
    ├── repository/CalendarRepositoryImpl.kt          # reglas de escritura en @Transaction
    ├── repository/Backup*.kt                         # weeklyPlan + dateChanges
    └── repository/UserPreferencesRepositoryImpl.kt   # dos claves nuevas (DataStore)

core/core-ui/src/main/java/com/example/heavyduty/core/ui/components/
├── HdMonthGrid.kt                   # NUEVO
└── HdViewModeToggle.kt              # NUEVO

feature/feature-dashboard/…          # usa planDays; selector + vista mes + hoja del día
feature/feature-calendar/…           # selector + vista mes + edición de una fecha
app/…/reminder/TrainingReminderReceiver.kt  # lee los cambios de hoy

core/core-testing/…/FakeRepositories.kt     # FakeCalendarRepository con las mismas reglas
```

**Structure Decision**: estructura multi-módulo existente. La lógica compartida va a `core-domain`
y `core-ui`; cada feature solo añade su pantalla. `DayStatus`/`DayPlanUi` salen de
`feature-dashboard` hacia `core-domain` para que Calendario los reutilice.

## Complexity Tracking

No aplica: la Constitution Check no tiene violaciones.
