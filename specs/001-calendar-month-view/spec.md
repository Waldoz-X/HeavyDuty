# Feature Specification: Vista mensual o semanal en los calendarios

**Feature Branch**: `001-calendar-month-view`

**Created**: 2026-11-28

**Status**: Draft

**Input**: User description: "Vista mensual o semanal en los calendarios de la app, a elección del usuario. Hoy hay dos vistas semanales: (1) la pantalla Calendario, que es el plan fijo de Lunes a Domingo donde se asignan rutinas a cada día de la semana (varias por día), y (2) la franja "Esta semana" en Inicio, que muestra los días de la semana actual con puntos de días entrenados/planeados, navegable a semanas anteriores/siguientes. Los usuarios piden poder ver el mes completo. Ambos calendarios deben permitir alternar entre vista semanal y mensual; la vista mensual muestra el mes con lo planeado (según el plan semanal) y lo entrenado en cada día, permite navegar entre meses y tocar un día para ver/gestionar lo de ese día. La elección de vista se recuerda. No debe perderse nada de lo que hoy hace la vista semanal."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver el mes en Inicio (Priority: P1)

En Inicio, la persona cambia la franja "Esta semana" a vista de mes y ve de un vistazo todos los
días del mes: cuáles entrenó, cuáles tenía planeados y no entrenó, cuáles están por venir y cuáles
son de descanso. Puede ir a meses anteriores y siguientes y volver al actual.

**Why this priority**: es lo primero que se ve al abrir la app y lo que los usuarios piden: ver su
constancia del mes completo, no solo de la semana.

**Independent Test**: con historial de varias semanas, cambiar a vista mensual en Inicio y comprobar
que cada día del mes muestra el mismo estado que mostraría la vista semanal para ese día.

**Acceptance Scenarios**:

1. **Given** la franja de Inicio en vista semanal, **When** la persona elige "Mes", **Then** ve el
   mes actual completo, con hoy resaltado y cada día marcado como entrenado, perdido, pendiente,
   próximo o descanso con las mismas marcas que la vista semanal.
2. **Given** la vista mensual, **When** pasa al mes anterior o al siguiente, **Then** ve ese mes
   con su título (por ejemplo "Octubre 2026") y puede volver al mes actual en un solo toque.
3. **Given** la vista mensual, **When** toca un día, **Then** ve qué rutinas tenía planeadas ese
   día, cuáles completó y qué entrenamientos hizo, aunque no estuvieran planeados.
4. **Given** la persona eligió "Mes", **When** cierra y vuelve a abrir la app, **Then** Inicio sigue
   en vista mensual.

---

### User Story 2 - Ver el plan en el mes en la pantalla Calendario (Priority: P2)

En la pantalla Calendario, la persona cambia a vista de mes y ve cómo cae su plan semanal sobre las
fechas reales del mes, junto con lo que ya entrenó, para planear el mes de un vistazo.

**Why this priority**: es la otra mitad de la petición. Depende menos de la constancia diaria y
más de planear, por eso va después de Inicio.

**Independent Test**: con un plan de Lun–Vie de dos rutinas por día, cambiar a vista mensual en
Calendario y comprobar que cada lunes del mes muestra las rutinas del lunes, etc.

**Acceptance Scenarios**:

1. **Given** un plan semanal con rutinas en algunos días, **When** la persona elige "Mes" en
   Calendario, **Then** cada fecha del mes muestra que tiene rutinas planeadas (cuántas) según su
   día de la semana, y los días entrenados se distinguen de los no entrenados.
2. **Given** la vista mensual de Calendario, **When** toca una fecha, **Then** ve las rutinas de
   ese día: las que vienen de su plan semanal y las que se agregaron solo para esa fecha.
3. **Given** la persona eligió "Mes" en Calendario, **When** vuelve más tarde, **Then** Calendario
   sigue en vista mensual, independiente de la vista elegida en Inicio.

---

### User Story 3 - Cambiar el plan de un día concreto (Priority: P2)

Desde la vista mensual de Calendario, la persona ajusta una fecha sin tocar su plan semanal: agrega
una rutina solo para ese día (por ejemplo, recuperar un entrenamiento perdido) o quita una rutina
del plan solo ese día (por ejemplo, descansar el martes 9 porque viaja). Las demás semanas siguen
igual.

**Why this priority**: es el plus que pidió el dueño: el plan semanal da la base y cada fecha puede
tener excepciones, sin rehacer el plan.

**Independent Test**: con lunes = "Lun 1 · Pecho", quitarla del lunes 8 y agregar "Mar 1 ·
Espalda" al sábado 13; comprobar que solo esas fechas cambian, que los demás lunes siguen con
"Lun 1 · Pecho" y que la vista semanal del plan no cambió.

**Acceptance Scenarios**:

1. **Given** una fecha con rutinas de su plan semanal, **When** la persona quita una de ellas en
   esa fecha, **Then** la rutina desaparece solo de esa fecha y el resto de ese día de la semana
   la conserva.
2. **Given** cualquier fecha, **When** la persona agrega una rutina, **Then** aparece solo en esa
   fecha, marcada como agregada para ese día.
3. **Given** una fecha con cambios propios, **When** la persona elige "Volver al plan semanal",
   **Then** la fecha recupera exactamente las rutinas de su día de la semana.
4. **Given** una fecha con cambios propios, **When** se mira esa fecha en Inicio (semana o mes) o
   llega la hora del recordatorio, **Then** se usa el plan de esa fecha, no el plan semanal.
5. **Given** la vista semanal de Calendario, **When** la persona edita el plan semanal, **Then**
   las fechas con cambios propios mantienen esos cambios y las demás siguen el plan nuevo.

---

### User Story 4 - Volver a la vista semanal sin perder nada (Priority: P3)

Quien prefiera la vista semanal la sigue teniendo exactamente como hoy, en ambos calendarios.

**Why this priority**: protege a quien ya usa la app; no aporta algo nuevo, pero evita regresiones.

**Independent Test**: en vista semanal, repetir todo lo que hoy se hace (navegar semanas en Inicio,
iniciar la rutina de hoy, seleccionar un día en Calendario, asignar y quitar rutinas) y comprobar
que funciona igual.

**Acceptance Scenarios**:

1. **Given** cualquiera de los dos calendarios en vista mensual, **When** la persona elige
   "Semana", **Then** vuelve la vista semanal con todo su comportamiento actual.
2. **Given** una persona que nunca eligió vista, **When** abre la app, **Then** ambos calendarios
   están en vista semanal, como hoy.

---

### Edge Cases

- Meses que empiezan en domingo o tienen 6 filas de semanas: la cuadrícula muestra todas las
  semanas sin cortar días; los días de meses vecinos se ven atenuados o vacíos.
- Un día con varias rutinas planeadas (dos sesiones por día): la vista mensual indica que hay más
  de una sin que el texto desborde la celda.
- Entrenamientos en días sin plan (descanso entrenado): cuentan como entrenados en el mes.
- Un entrenamiento que pasa la medianoche cuenta en el día en que empezó, igual que en la semana.
- Navegar a meses futuros: muestra lo planeado, sin estados de "perdido".
- Meses muy anteriores sin datos: se ven como descanso, sin errores.
- Pantallas pequeñas y letra grande: la cuadrícula de 7 columnas sigue legible y los días se pueden
  tocar.
- Una fecha que queda sin rutinas por los cambios propios cuenta como descanso.
- Agregar en una fecha una rutina que ya tiene por su plan semanal: no se duplica.
- Una rutina agregada a una fecha y luego borrada de la app: la fecha deja de mostrarla.
- Cambio de día con la app abierta: "hoy" se actualiza al pasar la medianoche, como hoy en la
  semana.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Cada uno de los dos calendarios (franja de Inicio y pantalla Calendario) MUST ofrecer
  un control visible para elegir entre vista "Semana" y "Mes".
- **FR-002**: La vista mensual MUST mostrar todos los días del mes elegido en una cuadrícula de 7
  columnas que empieza en lunes, igual que la vista semanal.
- **FR-003**: Cada día de la vista mensual MUST mostrar el mismo estado que la vista semanal le da
  a ese día (entrenado, perdido, pendiente hoy, próximo, descanso) usando las mismas marcas.
- **FR-004**: La vista mensual MUST permitir ir al mes anterior y al siguiente, y volver al mes
  actual en un toque; el título MUST indicar mes y año.
- **FR-005**: En Inicio, tocar un día de la vista mensual MUST mostrar las rutinas planeadas de ese
  día, si se completaron, y los entrenamientos hechos ese día.
- **FR-006**: En Calendario, tocar una fecha de la vista mensual MUST mostrar sus rutinas y permitir
  agregar una rutina o quitar una rutina **solo para esa fecha**, sin cambiar el plan semanal; quitar
  ofrece Deshacer, como el resto de la app.
- **FR-006a**: Una fecha con cambios propios MUST distinguirse visualmente en la vista mensual y
  ofrecer "Volver al plan semanal", que borra solo esos cambios.
- **FR-006b**: El plan efectivo de una fecha (plan semanal de su día, menos las rutinas quitadas
  para esa fecha, más las agregadas) MUST usarse en todo lugar que hoy usa el plan del día: estados
  de Inicio (semana y mes), la rutina de "Hoy" y el recordatorio de entrenamiento.
- **FR-006c**: Editar el plan semanal MUST conservar los cambios propios de cada fecha; si una
  rutina se borra de la app, MUST desaparecer también de las fechas que la tenían agregada.
- **FR-006d**: Los cambios propios de las fechas MUST incluirse en Exportar/Importar, sin duplicarse
  al importar dos veces.
- **FR-007**: La vista elegida MUST recordarse por separado para cada calendario y mantenerse al
  cerrar y abrir la app.
- **FR-008**: Sin una elección previa, ambos calendarios MUST abrir en vista semanal.
- **FR-009**: La vista semanal MUST conservar todo su comportamiento actual en ambos calendarios.
- **FR-010**: Todos los textos nuevos (Semana, Mes, nombres de mes, accesibilidad) MUST existir en
  español e inglés.
- **FR-011**: Cada día de la vista mensual MUST tener una descripción accesible que diga la fecha y
  su estado (por ejemplo "martes 4 de noviembre, entrenado").
- **FR-012**: Cambiar de vista o de mes MUST NOT modificar el plan semanal, los cambios de fechas
  ni el historial.

### Key Entities

- **Plan semanal**: las rutinas asignadas a cada día de la semana (puede haber varias por día).
  Ya existe y no cambia.
- **Entrenamiento completado**: un entrenamiento terminado con su fecha de inicio y la rutina que
  siguió, si siguió una. Ya existe.
- **Cambio de una fecha**: para una fecha concreta, una rutina agregada solo ese día o una rutina
  del plan semanal quitada solo ese día. Dato nuevo, guardado en el teléfono.
- **Día del calendario**: una fecha con su plan efectivo (plan semanal más sus cambios), los
  entrenamientos hechos y su estado resultante.
- **Preferencia de vista**: Semana o Mes, una para Inicio y otra para Calendario.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Desde Inicio, una persona ve su mes completo con un solo toque, y llega a cualquier
  mes de los últimos 12 en menos de 15 segundos.
- **SC-002**: Para cualquier día, el estado mostrado en la vista mensual coincide con el de la vista
  semanal en el 100 % de los casos probados.
- **SC-003**: Cambiar entre Semana y Mes se ve inmediato (sin pantalla de carga perceptible) con un
  año de historial.
- **SC-004**: La elección de vista se conserva en el 100 % de los reinicios de la app.
- **SC-005**: Ninguna acción disponible hoy en la vista semanal deja de estar disponible.
- **SC-006**: Cambiar el plan de una fecha toma 3 toques o menos desde la vista mensual, y en el
  100 % de los casos probados solo esa fecha cambia.

## Assumptions

- La semana empieza en lunes en toda la app, como hoy.
- La vista mensual de Inicio sustituye a la franja semanal dentro de la misma tarjeta; el resto de
  Inicio no cambia.
- El plan semanal sigue siendo la base que se repite; los cambios por fecha son excepciones sobre
  él (respuesta del dueño a la aclaración: opción B, 2026-11-28).
- Los cambios por fecha se hacen desde la vista mensual de Calendario; la vista semanal de
  Calendario sigue editando el plan semanal.
- Cambiar fechas pasadas está permitido (por ejemplo, para que un día entrenado fuera de plan no
  figure como perdido).
- Los estados de un día se calculan con las mismas reglas que hoy usa la semana; no hay estados
  nuevos.
- La preferencia de vista es local, como las demás preferencias, y no entra en Exportar/Importar;
  los cambios por fecha sí (FR-006d).
