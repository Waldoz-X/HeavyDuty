# Research: Vista mensual o semanal en los calendarios

Todas las incógnitas del Technical Context quedaron resueltas aquí. Cada decisión se tomó leyendo
el código actual (rama `master`, Room v19).

## R1. Dónde vive la regla "qué toca este día"

- **Decision**: una función pura en `core-domain` (`effectiveRoutineIds(date, weekSchedule,
  dateChanges)`) y un calculador de días compartido (`planDays(dates, …)`) que devuelve, por fecha,
  las rutinas planeadas, cuáles se completaron y el `DayStatus`. Inicio, Calendario y el
  recordatorio usan solo eso.
- **Rationale**: hoy la regla está repetida en `GetWeeklyScheduleOverviewUseCase` (dashboard) y en
  `pendingRoutinesOn` (recordatorio). Con cambios por fecha habría que corregirla en tres sitios;
  la constitución (Principio I) pide una sola capa dueña. Los features no pueden depender entre sí,
  así que va en `core-domain`.
- **Alternatives considered**: dejar la lógica en el dashboard y copiarla en el calendario
  (rechazado: duplicación); calcularla en SQL (rechazado: el estado depende de "hoy" y de
  sesiones, más difícil de probar).

## R2. Cómo guardar los cambios de una fecha

- **Decision**: tabla nueva `calendar_date_changes` (id, `epochDay`, `routineId`, `kind` ADDED |
  REMOVED), índice único (`epochDay`, `routineId`), FK a `routines` con `ON DELETE CASCADE`.
  Migración aditiva 19 → 20 que solo crea la tabla.
- **Rationale**: las excepciones son pocas filas; guardar diferencias (no una copia del plan por
  fecha) hace que editar el plan semanal se refleje en todas las fechas sin cambios y que las
  fechas con cambios conserven los suyos (FR-006c). El cascade cumple "rutina borrada desaparece de
  las fechas". `epochDay` evita zonas horarias y ordena bien. La migración no toca tablas
  existentes (Principio VI).
- **Alternatives considered**: copiar el plan completo en la fecha al primer cambio (rechazado: los
  cambios posteriores del plan semanal no llegarían a esa fecha y se duplican datos); reutilizar
  `calendar_entries` con una columna de fecha (rechazado: mezcla plantilla y excepciones y complica
  todas las consultas actuales).

## R3. Agregar una rutina que ya está en el plan, o quitar una agregada

- **Decision**: operaciones idempotentes en el repositorio: agregar una rutina que el plan semanal
  ya trae borra un REMOVED previo (si lo hay) en vez de crear ADDED; quitar una rutina que solo
  estaba ADDED borra ese ADDED en vez de crear REMOVED. "Volver al plan semanal" borra todas las
  filas de la fecha.
- **Rationale**: no hay duplicados (caso borde de la spec) y el número de filas nunca crece por
  toques repetidos.
- **Alternatives considered**: guardar el historial de toques (innecesario).

## R4. Recordar la vista elegida

- **Decision**: dos preferencias en `UserPreferencesRepository` (DataStore):
  `dashboardCalendarView` y `calendarScreenView`, de tipo `CalendarViewMode { WEEK, MONTH }`, por
  defecto WEEK.
- **Rationale**: FR-007/FR-008; las preferencias ya viven ahí y no entran en el respaldo.
- **Alternatives considered**: una sola preferencia compartida (la spec pide independencia).

## R5. Cuadrícula del mes compartida

- **Decision**: un componente `HdMonthGrid` en `core-ui` (7 columnas lunes→domingo, 5 o 6 filas,
  días de meses vecinos atenuados, celda con número + marca de estado + indicador "varias rutinas"
  + indicador "cambio propio") y un selector `HdViewModeToggle` (Semana | Mes). Ambos features lo
  usan.
- **Rationale**: Principio I (componente compartido, no dos copias). Las marcas usan los mismos
  colores que la franja semanal.
- **Alternatives considered**: una librería de calendario externa (rechazado: dependencia nueva para
  una cuadrícula simple y menos control de accesibilidad y tema).

## R6. Respaldo (Exportar/Importar)

- **Decision**: añadir al JSON dos listas opcionales: `weeklyPlan` (día de la semana + rutina) y
  `dateChanges` (fecha ISO + rutina + tipo). Las rutinas se referencian por `name` + `createdAt`,
  la misma clave con la que el import ya deduplica rutinas. `BACKUP_FORMAT_VERSION` sigue en 1:
  los campos son opcionales, una app anterior los ignora sin fallar.
- **Rationale**: FR-006d. Hoy ni siquiera el plan semanal se respalda; respaldar cambios por fecha
  sin su plan base no tendría sentido. Import sigue siendo aditivo y sin duplicados.
- **Alternatives considered**: subir a formato 2 (rechazado: las versiones viejas rechazarían
  archivos nuevos sin necesidad).

## R7. Rendimiento del mes

- **Decision**: para el mes visible se leen las sesiones del rango (`getSessionsByDateRange`, ya
  existe) y los cambios del rango; nada de leer todo el historial por mes.
- **Rationale**: SC-003 (cambio inmediato con un año de historial). Un mes son ≤ 42 celdas.

## R8. Recordatorio

- **Decision**: `pendingRoutinesOn` pasa a recibir el plan efectivo del día (vía R1) y el receptor
  lee los cambios de la fecha de hoy.
- **Rationale**: FR-006b. Sin esto, quitar la rutina de hoy seguiría disparando el aviso.
