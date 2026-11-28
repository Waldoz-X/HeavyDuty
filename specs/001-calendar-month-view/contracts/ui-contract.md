# Contract: UI (Inicio y Calendario)

## Selector de vista (`HdViewModeToggle`, core-ui)

- Dos opciones: "Semana" / "Mes" (`Week` / `Month`). Estado seleccionado anunciado a TalkBack.
- Inicio: dentro de la tarjeta "Esta semana", arriba a la derecha del encabezado.
- Calendario: debajo del título "Calendario".

## Cuadrícula del mes (`HdMonthGrid`, core-ui)

Entrada: mes (`YearMonth`), `Map<LocalDate, PlanDay>`, fecha seleccionada opcional, `onDayClick`.

- Encabezado: "‹  Noviembre 2026  ›" + botón "Hoy" cuando el mes mostrado no es el actual.
- Fila de iniciales L M M J V S D (según idioma), lunes primero.
- 5 o 6 filas; días de meses vecinos atenuados y sin estado.
- Celda: número del día; hoy con círculo de color primario; marca de estado con los colores de la
  franja semanal (completado = primario, perdido = error, pendiente/próximo = gris tenue, descanso =
  sin marca); punto doble si hay 2+ rutinas; borde punteado si la fecha tiene cambios propios.
- Celda mínima 40 dp de alto, toque en toda la celda.
- Accesibilidad: "martes 4 de noviembre, entrenado, 2 rutinas" / "…, cambiado solo este día".

## Inicio — vista Mes

- Reemplaza la fila semanal dentro de la misma tarjeta; flechas cambian de mes.
- Tocar un día abre una hoja inferior: fecha, rutinas planeadas (✓ si se completaron) y
  entrenamientos hechos ese día. Si es hoy, cada rutina pendiente tiene "Iniciar", como la tarjeta
  "Hoy".
- La tarjeta "Hoy" y el resto de Inicio no cambian.

## Calendario — vista Mes

- Tocar una fecha muestra debajo de la cuadrícula su lista de rutinas:
  - Rutinas del plan semanal con "Quitar solo este día".
  - Rutinas agregadas a esa fecha (etiqueta "Solo este día") con "Quitar".
  - Botón "Agregar rutina a este día" (abre el mismo selector de rutinas que hoy).
  - Si la fecha tiene cambios: "Volver al plan semanal".
- Mensajes de confirmación con Deshacer al quitar (snackbar), igual que en el resto de la app.

## Vista Semana

- Ambas pantallas exactamente como hoy (FR-009).

## Textos nuevos (es / en)

Semana/Week, Mes/Month, Hoy/Today, Agregar rutina a este día/Add a routine to this day, Solo este
día/This day only, Quitar solo este día/Remove for this day only, Volver al plan semanal/Back to
the weekly plan, Entrenamientos de este día/Workouts this day, más las descripciones de
accesibilidad de la celda.
