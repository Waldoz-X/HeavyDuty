# Feature Specification: Aviso de nueva versión

**Feature Branch**: `002-update-notice`

**Created**: 2026-11-28

**Status**: Draft

**Input**: User description: "Aviso de nueva versión dentro de la app. HeavyDuty se distribuye como APK desde GitHub Releases (repositorio público Waldoz-X/HeavyDuty, el README enlaza a releases/latest/download/HeavyDuty.apk); hoy los usuarios (amigos del dueño) no se enteran de que hay una versión nueva si no se les avisa. La app debe comprobar, sin cuenta ni servidor propio, si existe una versión publicada más reciente que la instalada y, si la hay, avisar al usuario de forma discreta con qué trae de nuevo y un botón para descargarla (abriendo el enlace de descarga en el navegador). El usuario puede posponer el aviso o ignorar esa versión. No debe molestar: sin conexión no pasa nada, no comprueba en cada apertura, y nunca bloquea el uso de la app. También debe poder comprobarse manualmente desde Perfil. Debe respetar la privacidad (no enviar datos del usuario)."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Enterarse de que hay una versión nueva (Priority: P1)

Quien usa la app abre Inicio y, si hay una versión publicada más nueva que la suya, ve un aviso
discreto: "Hay una versión nueva (0.2.2)", con un resumen de lo que trae y un botón "Descargar"
que abre la descarga del APK en el navegador. Instala encima y sigue con sus datos.

**Why this priority**: es el objetivo: que los amigos reciban arreglos y novedades sin que el dueño
tenga que avisar a cada uno.

**Independent Test**: con una versión instalada anterior a la última publicada, abrir la app y
comprobar que aparece el aviso con la versión y sus novedades, y que "Descargar" abre el enlace de
descarga.

**Acceptance Scenarios**:

1. **Given** una versión instalada más vieja que la última publicada, **When** se abre la app y
   toca comprobar, **Then** Inicio muestra un aviso con el número de la versión nueva, un resumen
   de sus novedades y "Descargar".
2. **Given** el aviso visible, **When** toca "Descargar", **Then** se abre el navegador en la
   descarga del APK de esa versión.
3. **Given** la versión instalada es la última, **When** se comprueba, **Then** no aparece ningún
   aviso.

---

### User Story 2 - Posponer o ignorar sin que moleste (Priority: P1)

El aviso nunca estorba: se puede cerrar con "Más tarde" (vuelve en unos días) o con "Omitir esta
versión" (no vuelve a avisar de esa, solo de una más nueva). La comprobación no ocurre en cada
apertura y, sin internet, no pasa nada visible.

**Why this priority**: un aviso que molesta hace que la gente lo ignore o desinstale; tiene que ser
tan importante como el aviso mismo.

**Independent Test**: con una versión nueva disponible, tocar "Más tarde" y reabrir la app varias
veces el mismo día sin que reaparezca; tocar "Omitir esta versión" y comprobar que esa versión no
vuelve a anunciarse.

**Acceptance Scenarios**:

1. **Given** el aviso visible, **When** toca "Más tarde", **Then** desaparece y no vuelve a
   mostrarse durante 3 días aunque se abra la app.
2. **Given** el aviso visible, **When** toca "Omitir esta versión", **Then** no vuelve a avisar de
   esa versión; sí avisará cuando se publique una más nueva.
3. **Given** la app ya comprobó hoy, **When** se vuelve a abrir el mismo día, **Then** no vuelve a
   consultar.
4. **Given** el teléfono sin conexión, **When** toca comprobar, **Then** no aparece ningún error ni
   aviso y la app funciona igual.

---

### User Story 3 - Comprobar a mano desde Perfil (Priority: P2)

En Perfil, junto al número de versión, un botón "Buscar actualización" consulta en el momento y dice
el resultado: "Tienes la última versión", "Hay una versión nueva (…)" con "Descargar", o "No se pudo
comprobar" si no hay conexión.

**Why this priority**: útil para quien quiere asegurarse, o tras omitir una versión y cambiar de
idea; menos crítico que el aviso automático.

**Independent Test**: desde Perfil, tocar "Buscar actualización" con y sin conexión y con la versión
al día o atrasada; comprobar los tres mensajes.

**Acceptance Scenarios**:

1. **Given** Perfil, **When** toca "Buscar actualización" y hay una versión nueva, **Then** ve la
   versión, sus novedades y "Descargar", aunque la hubiera omitido antes.
2. **Given** Perfil al día, **When** comprueba, **Then** ve "Tienes la última versión".
3. **Given** sin conexión, **When** comprueba, **Then** ve "No se pudo comprobar. Revisa tu
   conexión." y nada más cambia.

---

### Edge Cases

- La versión publicada es igual o más vieja que la instalada (p. ej. la versión de prueba del
  dueño): no se avisa.
- Notas de la versión muy largas: el aviso muestra un resumen recortado; el resto se ve al
  descargar.
- Respuesta inesperada o incompleta del lugar donde se publican las versiones: se trata como "no se
  pudo comprobar", sin errores visibles en Inicio.
- Varias versiones nuevas publicadas desde la instalada: se anuncia solo la más reciente.
- La conexión es lenta: la comprobación nunca retrasa la apertura ni el uso de la app.
- Versión de prueba (debug) del dueño: no comprueba automáticamente (sí a mano).
- Respuesta manipulada (en la red o en el servicio): un enlace de descarga fuera del repositorio
  oficial se descarta; unas novedades con enlaces o formato se muestran como texto tal cual.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: La app MUST saber cuál es la última versión publicada y compararla con la instalada
  por su número de versión.
- **FR-002**: Si la publicada es más nueva, Inicio MUST mostrar un aviso con el número de versión, un
  resumen de sus novedades (como mucho unas pocas líneas) y las acciones "Descargar", "Más tarde" y
  "Omitir esta versión".
- **FR-003**: "Descargar" MUST abrir en el navegador la descarga del APK de esa versión.
- **FR-004**: La comprobación automática MUST ocurrir como mucho una vez al día, en segundo plano,
  sin retrasar la apertura ni el uso de la app.
- **FR-005**: "Más tarde" MUST ocultar el aviso durante 3 días; "Omitir esta versión" MUST ocultarlo
  para esa versión hasta que haya una más nueva.
- **FR-006**: Perfil MUST ofrecer "Buscar actualización", que comprueba en el momento (ignorando el
  límite diario y las versiones omitidas) y muestra el resultado: al día, versión nueva (con
  "Descargar") o no se pudo comprobar.
- **FR-007**: Sin conexión o ante una respuesta que no se entiende, la comprobación automática MUST
  terminar sin mostrar nada; la manual MUST decir "No se pudo comprobar".
- **FR-008**: La comprobación MUST NOT enviar ningún dato del usuario (ni entrenamientos, ni nombre,
  ni identificadores); solo consulta información pública de las versiones.
- **FR-009**: El aviso MUST NOT bloquear nada: no es un diálogo obligatorio y la app funciona igual
  con él visible.
- **FR-010**: La versión de prueba (debug) MUST NOT comprobar automáticamente.
- **FR-011**: Todos los textos nuevos MUST existir en español e inglés.
- **FR-012**: "Descargar" MUST abrir solo enlaces de descarga del repositorio oficial de la app
  (github.com/Waldoz-X/HeavyDuty); una versión cuyo enlace apunte a otro sitio se trata como "no se
  pudo comprobar" y nunca se ofrece.
- **FR-013**: Las novedades de una versión MUST mostrarse como texto plano: nada de lo que traen se
  interpreta como enlace, formato o acción.

### Key Entities

- **Versión publicada**: número de versión, novedades (texto), enlace de descarga del APK, fecha.
- **Estado del aviso** (en el teléfono): última comprobación, "más tarde" hasta cuándo, versión
  omitida. Preferencias locales; no entran en Exportar/Importar.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Con una versión nueva publicada, el aviso aparece en la primera apertura de la app de
  ese día (con conexión) en el 100 % de los casos probados.
- **SC-002**: Desde el aviso, llegar a la descarga de la versión nueva toma 1 toque.
- **SC-003**: La app abre igual de rápido con y sin conexión; la comprobación nunca muestra una
  pantalla de carga.
- **SC-004**: Tras "Más tarde" el aviso no reaparece en 3 días; tras "Omitir esta versión" no
  reaparece hasta la siguiente versión (100 % de los casos probados).
- **SC-005**: Ninguna comprobación envía datos del usuario (verificable revisando lo que se envía).
- **SC-006**: Una respuesta manipulada que apunte a otro sitio nunca llega a mostrarse como
  descarga (100 % de los casos probados).

## Assumptions

- Las versiones se siguen publicando como hasta ahora: en GitHub Releases del repositorio público,
  con el APK como `HeavyDuty.apk`, un número de versión en el título/etiqueta (vX.Y.Z) y notas en
  español.
- "Más nueva" se decide por el número de versión (mayor, menor, parche), no por la fecha.
- El aviso vive en Inicio, debajo del saludo; no se usan notificaciones del sistema para esto.
- La app no descarga ni instala el APK por sí misma: lo hace el navegador y el instalador de Android
  como hoy (instalar encima conserva los datos).
- El límite de consultas del servicio público de versiones es holgado para una comprobación al día
  por teléfono.
