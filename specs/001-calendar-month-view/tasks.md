---

description: "Task list for 001-calendar-month-view"
---

# Tasks: Vista mensual o semanal en los calendarios

**Input**: Design documents from `/specs/001-calendar-month-view/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: incluidas. La constitución (Principio II) exige pruebas en cada cambio de comportamiento.

**Organization**: tareas agrupadas por historia de usuario para implementarlas y probarlas por
separado.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede ir en paralelo (otro archivo, sin depender de tareas pendientes)
- **[Story]**: historia a la que pertenece (US1…US4)

## Path Conventions

Proyecto Android multi-módulo. En las rutas, `…` = `src/main/java/com/example/heavyduty` y `…t` =
`src/test/java/com/example/heavyduty` dentro del módulo indicado. Por ejemplo
`core/core-domain/…/core/domain/model/DayPlan.kt` es
`core/core-domain/src/main/java/com/example/heavyduty/core/domain/model/DayPlan.kt`.

---

## Phase 1: Setup

**Purpose**: base compartida sin cambiar comportamiento

- [X] T001 Crear los textos nuevos del contrato UI (Semana, Mes, Hoy, Agregar rutina a este día, Solo este día, Quitar solo este día, Volver al plan semanal, Entrenamientos de este día y descripciones de accesibilidad de la celda) en core/core-common/src/main/res/values/strings_screens.xml y core/core-common/src/main/res/values-en/strings_screens.xml
- [X] T002 [P] Crear `CalendarViewMode { WEEK, MONTH }` en core/core-domain/…/core/domain/model/CalendarViewMode.kt (data-model.md: Preferencias)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: la regla única "qué toca este día" y los componentes compartidos

**⚠️ CRITICAL**: ninguna historia empieza hasta terminar esta fase

- [X] T003 Crear `DatePlanChange` y `DatePlanChangeKind { ADDED, REMOVED }` en core/core-domain/…/core/domain/model/DatePlanChange.kt (data-model.md: DatePlanChange.kind, DatePlanChange.epochDay como `LocalDate`)
- [X] T004 Mover `DayStatus` desde feature/feature-dashboard/…/feature/dashboard/domain/model/DayPlanUi.kt y crear `PlanDay`, `PlannedRoutine`, `effectiveRoutineIds` y `planDays` en core/core-domain/…/core/domain/model/DayPlan.kt según data-model.md (PlanDay.status, effectiveRoutineIds) y contracts/calendar-repository.md, con las mismas reglas de estado que hoy tiene GetWeeklyScheduleOverviewUseCase
- [X] T005 [P] Pruebas de `effectiveRoutineIds` y `planDays` (plan semanal solo; quitar; agregar; agregar una que ya está; varias por día; descanso entrenado; pasado/hoy/futuro; sesión que pasa la medianoche) en core/core-domain/…t/core/domain/model/DayPlanTest.kt
- [X] T006 Reescribir `GetWeeklyScheduleOverviewUseCase` sobre `planDays` (sin cambios de comportamiento, cambios por fecha = lista vacía) y adaptar `DayPlanUi` en feature/feature-dashboard/…/feature/dashboard/domain/usecase/GetWeeklyScheduleOverviewUseCase.kt y feature/feature-dashboard/…/feature/dashboard/domain/model/DayPlanUi.kt; las pruebas existentes de feature/feature-dashboard/…t/feature/dashboard/domain/usecase/GetWeeklyScheduleOverviewUseCaseTest.kt deben seguir pasando
- [X] T007 [P] Añadir `dashboardCalendarView` y `calendarScreenView` (por defecto WEEK) a core/core-domain/…/core/domain/repository/UserPreferencesRepository.kt, core/core-data/…/core/data/repository/UserPreferencesRepositoryImpl.kt y el fake en core/core-testing/src/main/java/com/example/heavyduty/core/testing/FakeRepositories.kt (data-model.md: CalendarViewMode)
- [X] T008 [P] Crear `HdViewModeToggle` (Semana | Mes, estado seleccionado accesible) en core/core-ui/…/core/ui/components/HdViewModeToggle.kt según contracts/ui-contract.md
- [X] T009 Crear `HdMonthGrid` (lunes primero, 5–6 filas, días vecinos atenuados, marcas de estado con los colores de la franja semanal, punto doble con 2+ rutinas, borde de "cambio propio", celda ≥ 40 dp, descripción accesible por celda, encabezado con flechas y "Hoy") en core/core-ui/…/core/ui/components/HdMonthGrid.kt según contracts/ui-contract.md
- [X] T010 [P] Añadir a core/core-ui/build.gradle.kts las dependencias de prueba Robolectric y Compose UI test (las mismas que usa feature-history) y escribir la prueba Robolectric de `HdMonthGrid` (mes de 6 filas, hoy marcado, toque en un día, descripción accesible) en core/core-ui/src/test/java/com/example/heavyduty/core/ui/components/HdMonthGridTest.kt

**Checkpoint**: la semana de Inicio funciona igual sobre la regla nueva; hay cuadrícula y selector compartidos

---

## Phase 3: User Story 1 - Ver el mes en Inicio (Priority: P1) 🎯 MVP

**Goal**: Inicio alterna Semana | Mes, navega meses y muestra el detalle de un día

**Independent Test**: con historial, cambiar Inicio a Mes y comprobar que cada día coincide con la
vista semanal; tocar un día; reiniciar la app y seguir en Mes (quickstart.md, escenario 1)

### Tests for User Story 1

- [X] T011 [P] [US1] Prueba del caso de uso del mes (rango de 42 días que cubre el mes, estados iguales a los de la semana para las mismas fechas, usa sesiones del rango) en feature/feature-dashboard/…t/feature/dashboard/domain/usecase/GetMonthScheduleOverviewUseCaseTest.kt
- [X] T012 [P] [US1] Prueba del ViewModel (vista guardada al cambiar, navegación de meses y "Hoy", día seleccionado, y que cambiar de vista o de mes no escribe nada en los repositorios — FR-012) en feature/feature-dashboard/…t/feature/dashboard/presentation/DashboardCalendarViewTest.kt

### Implementation for User Story 1

- [X] T013 [US1] Crear `GetMonthScheduleOverviewUseCase` (fechas visibles del mes, `planDays`, sesiones por `getSessionsByDateRange`; "hoy" se lee del reloj en cada cálculo y se recalcula al volver a la pantalla, para que cambie a medianoche) en feature/feature-dashboard/…/feature/dashboard/domain/usecase/GetMonthScheduleOverviewUseCase.kt
- [X] T014 [US1] Añadir al estado y al ViewModel la vista (desde la preferencia), el mes mostrado, su plan y el día seleccionado, con eventos OnViewModeChange, OnMonthPrev/Next, OnMonthToday, OnDaySelect en feature/feature-dashboard/…/feature/dashboard/presentation/DashboardUiState.kt y DashboardViewModel.kt
- [X] T015 [US1] Poner `HdViewModeToggle` en la tarjeta "Esta semana" y mostrar `HdMonthGrid` en vista Mes, sin tocar el resto de Inicio, en feature/feature-dashboard/…/feature/dashboard/presentation/DashboardScreen.kt
- [X] T016 [US1] Hoja inferior del día (rutinas planeadas con ✓, entrenamientos del día, "Iniciar" si es hoy) en feature/feature-dashboard/…/feature/dashboard/presentation/DayDetailSheet.kt

**Checkpoint**: US1 completa y probada sola

---

## Phase 4: User Story 2 - Ver el plan en el mes en Calendario (Priority: P2)

**Goal**: la pantalla Calendario alterna Semana | Mes y muestra el plan sobre las fechas reales

**Independent Test**: plan Lun–Vie con dos rutinas por día; Calendario → Mes; cada lunes muestra
las del lunes; Inicio conserva su propia vista (quickstart.md, escenario 2)

### Tests for User Story 2

- [X] T017 [P] [US2] Ampliar feature/feature-calendar/…t/feature/calendar/presentation/CalendarViewModelTest.kt con vista guardada aparte de Inicio, navegación de meses, fecha seleccionada y ninguna escritura al cambiar de vista o de mes (FR-012)

### Implementation for User Story 2

- [X] T018 [US2] Crear `GetMonthPlanUseCase` (fechas visibles, `planDays`; "hoy" del reloj en cada cálculo, como T013) en feature/feature-calendar/…/feature/calendar/domain/usecase/GetMonthPlanUseCase.kt
- [X] T019 [US2] Añadir vista, mes, plan del mes y fecha seleccionada al estado y al ViewModel en feature/feature-calendar/…/feature/calendar/presentation/CalendarUiState.kt y CalendarViewModel.kt
- [X] T020 [US2] Selector bajo el título y `HdMonthGrid` en vista Mes, con la lista de rutinas de la fecha tocada (solo lectura en esta fase) en feature/feature-calendar/…/feature/calendar/presentation/CalendarScreen.kt

**Checkpoint**: US1 y US2 funcionan cada una por su lado

---

## Phase 5: User Story 3 - Cambiar el plan de un día concreto (Priority: P2)

**Goal**: agregar o quitar rutinas solo en una fecha, volver al plan semanal, y que todo el app use
el plan de esa fecha

**Independent Test**: quitar "Lun 1 · Pecho" del lunes 8 y agregar una rutina al sábado 13; solo
esas fechas cambian; el plan semanal no; Inicio y el recordatorio usan el plan de la fecha
(quickstart.md, escenarios 3 y 4)

### Tests for User Story 3

- [X] T021 [P] [US3] Prueba de migración 19→20 (crea `calendar_date_changes`, no toca datos existentes) en core/core-data/src/androidTest/java/com/example/heavyduty/core/data/database/MigrationTest.kt
- [X] T022 [P] [US3] Pruebas de las reglas de escritura idempotentes, del cascade al borrar una rutina y de que editar el plan semanal conserva los cambios de las fechas (FR-006c), con base en memoria, en core/core-data/src/androidTest/java/com/example/heavyduty/core/data/database/CalendarDateChangesTest.kt
- [X] T023 [P] [US3] Prueba del recordatorio: una rutina quitada solo hoy no avisa y una agregada hoy sí, en core/core-domain/…t/core/domain/model/TrainingReminderTest.kt

### Implementation for User Story 3

- [X] T024 [US3] Crear `CalendarDateChangeEntity` con FK `ON DELETE CASCADE` e índice único según data-model.md (DatePlanChange.id, DatePlanChange.epochDay, DatePlanChange.routineId, DatePlanChange.kind) en core/core-data/…/core/data/database/entity/CalendarDateChangeEntity.kt y su mapeo en core/core-data/…/core/data/database/mapper/CalendarMappers.kt
- [X] T025 [US3] Registrar la entidad, subir a versión 20 y añadir `MIGRATION_19_20` (solo CREATE TABLE e índices) a `ALL_MIGRATIONS` en core/core-data/…/core/data/database/HeavyDutyDatabase.kt y core/core-data/…/core/data/database/Migrations.kt; generar core/core-data/schemas/com.example.heavyduty.core.data.database.HeavyDutyDatabase/20.json
- [X] T026 [US3] Consultas por rango y escrituras en una transacción con las reglas de data-model.md (Reglas de escritura) en core/core-data/…/core/data/database/dao/CalendarDao.kt
- [X] T027 [US3] Añadir `getDateChanges`, `addRoutineOnDate`, `removeRoutineOnDate`, `resetDate` al contrato y a la implementación en core/core-domain/…/core/domain/repository/CalendarRepository.kt y core/core-data/…/core/data/repository/CalendarRepositoryImpl.kt; el fake en core/core-testing/src/main/java/com/example/heavyduty/core/testing/FakeRepositories.kt con las mismas reglas
- [X] T028 [US3] Pasar los cambios por fecha a `planDays` en Inicio (semana y mes, incluido el conteo `plannedDaysThisWeek` de DashboardViewModel.kt) y en Calendario, en GetWeeklyScheduleOverviewUseCase.kt, GetMonthScheduleOverviewUseCase.kt y GetMonthPlanUseCase.kt
- [X] T029 [US3] El recordatorio usa el plan efectivo de hoy: core/core-domain/…/core/domain/model/ReminderSettings.kt (`pendingRoutinesOn`) y app/src/main/java/com/example/heavyduty/reminder/TrainingReminderReceiver.kt
- [X] T030 [US3] Edición de la fecha en Calendario/Mes: "Quitar solo este día", "Agregar rutina a este día" (selector actual), etiqueta "Solo este día", "Volver al plan semanal", snackbar con Deshacer; eventos en CalendarUiState.kt/CalendarViewModel.kt y UI en feature/feature-calendar/…/feature/calendar/presentation/CalendarScreen.kt
- [X] T031 [P] [US3] Prueba Robolectric de la edición de una fecha en feature/feature-calendar/…t/feature/calendar/presentation/CalendarMonthEditTest.kt

### Respaldo (FR-006d)

- [X] T032 [US3] Añadir `weeklyPlan` y `dateChanges` (opcionales) al DTO, su validación y export/import aditivo según contracts/backup-format.md y data-model.md (Respaldo.weeklyPlan.dayOfWeek, Respaldo.dateChanges.date, Respaldo.dateChanges.kind) en core/core-data/…/core/data/repository/BackupDtos.kt, BackupConversions.kt y BackupRepositoryImpl.kt; actualizar el KDoc de core/core-domain/…/core/domain/repository/BackupRepository.kt
- [X] T033 [P] [US3] Ida y vuelta del respaldo con plan semanal y cambios por fecha, sin duplicar al importar dos veces, en core/core-data/src/androidTest/java/com/example/heavyduty/core/data/repository/BackupRoundTripTest.kt

**Checkpoint**: los cambios por fecha se ven y se respetan en todo el app

---

## Phase 6: User Story 4 - Volver a la vista semanal sin perder nada (Priority: P3)

**Goal**: la vista semanal queda idéntica en ambos calendarios y es la predeterminada

**Independent Test**: sin elección previa ambos abren en Semana; todo lo de hoy sigue funcionando
(quickstart.md, escenario 6)

- [ ] T034 [P] [US4] Prueba Robolectric: por defecto Semana en Inicio y Calendario, y volver de Mes a Semana restaura la vista actual, en feature/feature-dashboard/…t/feature/dashboard/presentation/DashboardCalendarViewTest.kt y feature/feature-calendar/…t/feature/calendar/presentation/CalendarViewModelTest.kt
- [ ] T035 [US4] Revisar que la navegación de semanas, la tarjeta "Hoy" y asignar/quitar en la vista Semana de Calendario no cambiaron (ajustar si alguna prueba existente falla) en feature/feature-dashboard/…/feature/dashboard/presentation/DashboardScreen.kt y feature/feature-calendar/…/feature/calendar/presentation/CalendarScreen.kt

---

## Phase 7: Polish & Cross-Cutting Concerns

- [ ] T036 [P] Revisar textos en inglés, nombres de mes según el idioma y letra grande del sistema en ambas vistas (core/core-common/src/main/res/values-en/strings_screens.xml, core/core-ui/…/core/ui/components/HdMonthGrid.kt)
- [ ] T037 Ejecutar con gradlew.bat `spotlessApply testDebugUnitTest detekt :app:lintDebug :app:assembleDebug` y `:core:core-data:connectedDebugAndroidTest` en verde (detekt en cero, config en config/detekt)
- [ ] T038 Validar en el emulador los 7 escenarios (incluida la medición de SC-003: cambio Semana↔Mes y de mes con un año de sesiones sembradas en la app debug) de specs/001-calendar-month-view/quickstart.md con adb fijado a `emulator-5554` y limpiar los datos de prueba

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (1)** → **Foundational (2)** → historias.
- **US1 (3)** y **US2 (4)** dependen solo de la fase 2; pueden ir en paralelo.
- **US3 (5)** depende de la fase 2 y toca archivos de US1/US2 (T028, T030), así que va después de
  ellas.
- **US4 (6)** después de US1 y US2. **Polish (7)** al final.

### Within Each User Story

- Pruebas primero (fallan), luego dominio → datos → ViewModel → pantalla.
- T024 → T025 → T026 → T027 → T028/T029/T030; T032 después de T027.

### Parallel Opportunities

- Fase 2: T005, T007, T008 y T010 en paralelo tras T003/T004.
- US1 y US2 completas en paralelo.
- US3: T021, T022, T023 en paralelo antes de implementar.

## Parallel Example: User Story 3

```text
T021 MigrationTest 19→20
T022 CalendarDateChangesTest
T023 TrainingReminderTest (cambios por fecha)
```

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Fases 1 y 2.
2. Fase 3 (US1): Inicio con Mes.
3. Validar con quickstart.md escenario 1; se puede publicar sola.

### Incremental Delivery

1. Base → US1 (Inicio Mes) → publicar.
2. US2 (Calendario Mes) → publicar.
3. US3 (cambios por fecha + respaldo) → publicar; es la que agrega la tabla nueva.
4. US4 y pulido.

## Notes

- La migración 19→20 es aditiva (Principio VI); se prueba antes de tocar datos reales.
- Commit al cerrar cada fase o grupo lógico, solo cuando el dueño lo pida.
