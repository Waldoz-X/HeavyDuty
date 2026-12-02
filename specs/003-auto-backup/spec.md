# Feature Specification: Respaldo automático

**Feature Branch**: `003-auto-backup`

**Created**: 2026-12-01

**Status**: Draft

**Input**: User description: "Respaldo automático de los datos. Hoy los datos de HeavyDuty (rutinas, entrenamientos, peso corporal, calendario) solo viven en el teléfono: se protegen si el usuario exporta a mano (Perfil → Tus datos → Exportar, un archivo JSON) o si tiene activada la copia de seguridad de Google, que no todos tienen. Si alguien pierde, rompe o cambia de teléfono sin haber exportado, pierde meses de entrenamiento. Queremos que la app haga sola una copia periódica (por defecto semanal) en una carpeta que el usuario elige una vez (por ejemplo una carpeta sincronizada con Drive o la de Descargas), con el mismo formato que Exportar para poder restaurarla con Importar, conservando solo las últimas copias para no llenar el almacenamiento. Debe poder activarse, desactivarse y cambiar de carpeta desde Perfil, mostrar cuándo fue la última copia y avisar de forma discreta si la última copia falló (por ejemplo, si la carpeta ya no existe o se perdió el permiso). Nunca debe borrar ni sobrescribir datos del usuario dentro de la app, no debe enviar nada a ningún servidor propio, debe funcionar sin conexión, no debe gastar batería de forma notable, y los textos deben estar en español e inglés. Mencionar que el archivo no está cifrado."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Activar la copia automática (Priority: P1)

En Perfil → Tus datos, quien usa la app activa "Copia automática", elige una carpeta una sola vez
(por ejemplo una carpeta que su teléfono sincroniza con Drive) y la app hace en ese momento la
primera copia. Desde entonces, cada semana deja ahí un archivo nuevo, sin que tenga que hacer nada.

**Why this priority**: es el objetivo: que nadie pierda meses de entrenamiento por no acordarse de
exportar.

**Independent Test**: activar la copia eligiendo una carpeta, comprobar que aparece un archivo de
respaldo en ella y que Perfil muestra la fecha de la última copia.

**Acceptance Scenarios**:

1. **Given** la copia desactivada, **When** el usuario la activa y elige una carpeta, **Then** se
   crea de inmediato un archivo de respaldo en esa carpeta y Perfil muestra "Última copia: hoy, HH:MM".
2. **Given** la copia activada y hecha hace 7 días o más, **When** el teléfono está encendido,
   **Then** la app hace una copia nueva ese mismo día sin abrirse ni avisar.
3. **Given** el teléfono apagado o sin batería el día que tocaba, **When** vuelve a encenderse,
   **Then** la copia pendiente se hace en cuanto se pueda (no se salta la semana).
4. **Given** el usuario cancela la elección de carpeta, **When** vuelve a Perfil, **Then** la copia
   sigue desactivada y nada cambia.

---

### User Story 2 - Restaurar desde una copia (Priority: P1)

En un teléfono nuevo (o tras reinstalar), el usuario instala HeavyDuty y en Perfil → Importar
elige el último archivo de la carpeta de respaldos. Recupera sus rutinas, entrenamientos, peso y
calendario.

**Why this priority**: una copia que no se puede restaurar no sirve; debe valer el mismo Importar
que ya existe.

**Independent Test**: con una copia automática generada, importarla en una instalación limpia y
comprobar que aparecen los mismos datos.

**Acceptance Scenarios**:

1. **Given** un archivo de copia automática, **When** se importa con Perfil → Importar, **Then** se
   recuperan rutinas, entrenamientos, peso corporal y calendario, igual que con un archivo exportado
   a mano.
2. **Given** datos ya presentes en la app, **When** se importa una copia, **Then** no se borra ni se
   duplica nada (comportamiento actual de Importar).

---

### User Story 3 - Saber si algo falló, sin molestias (Priority: P2)

Si la copia no se pudo hacer (la carpeta se borró, se perdió el permiso o no hay espacio), la app
lo dice en Perfil y con un aviso discreto en Inicio, con un botón para arreglarlo (volver a elegir
carpeta). No hay alertas repetidas.

**Why this priority**: una copia que falla en silencio da una falsa sensación de seguridad.

**Independent Test**: borrar la carpeta elegida o quitar el permiso, esperar a la siguiente copia y
comprobar el aviso en Perfil e Inicio; al elegir otra carpeta, el aviso desaparece tras una copia
correcta.

**Acceptance Scenarios**:

1. **Given** la carpeta ya no existe o no hay permiso, **When** toca hacer la copia, **Then** Perfil
   muestra "La última copia falló: …" con el motivo y "Elegir carpeta", e Inicio muestra un aviso
   breve con el mismo botón.
2. **Given** el aviso de fallo, **When** el usuario elige una carpeta válida, **Then** se hace la
   copia al momento y el aviso desaparece.
3. **Given** el aviso de fallo, **When** el usuario lo cierra en Inicio, **Then** no vuelve hasta el
   siguiente fallo (Perfil sigue mostrando el estado).

---

### User Story 4 - Controlar y entender la copia (Priority: P2)

En Perfil se ve si la copia está activa, la carpeta, la fecha de la última copia correcta, un botón
"Hacer copia ahora", otro para cambiar de carpeta y uno para desactivarla, y una nota: el archivo no
está cifrado.

**Why this priority**: da control y confianza; lo mínimo para que la función sea usable.

**Independent Test**: desde Perfil, hacer una copia manual, cambiar de carpeta y desactivar;
comprobar el estado mostrado tras cada acción.

**Acceptance Scenarios**:

1. **Given** la copia activa, **When** toca "Hacer copia ahora", **Then** se crea un archivo nuevo y
   la fecha de la última copia se actualiza.
2. **Given** la copia activa, **When** la desactiva, **Then** no se hacen más copias y los archivos
   ya hechos se quedan donde están.
3. **Given** la copia activa, **When** cambia de carpeta, **Then** las siguientes copias van a la
   carpeta nueva; las anteriores se quedan en la vieja.

---

### User Story 5 - Sugerirla a quien ya entrena (Priority: P3)

Cuando alguien ya registró algunos entrenamientos y no tiene la copia activa, Inicio le sugiere una
vez activarla. Puede activarla desde ahí o descartar la sugerencia para siempre.

**Why this priority**: la mayoría no entra a Perfil a buscar opciones; sin esto, quien más lo
necesita no se entera.

**Independent Test**: con 3 entrenamientos y la copia desactivada, aparece la sugerencia; al
descartarla no vuelve a aparecer.

**Acceptance Scenarios**:

1. **Given** 3 o más entrenamientos terminados y la copia desactivada, **When** abre Inicio,
   **Then** ve la sugerencia con "Activar" y "Ahora no".
2. **Given** la sugerencia, **When** toca "Ahora no", **Then** no vuelve a aparecer.

---

### Edge Cases

- La carpeta está en un servicio de nube sin conexión: la copia se escribe en el teléfono como
  cualquier archivo; sincronizar es cosa de ese servicio. La app no necesita internet.
- Copia en curso mientras el usuario registra una serie: el archivo refleja los datos de un mismo
  momento, sin mezclar.
- Muchos datos (años de entrenamiento): la copia se completa sin que la app se note lenta.
- La carpeta tiene otros archivos: la app solo crea y limpia sus propios archivos de respaldo,
  nunca toca otros.
- El usuario borra a mano copias viejas: no pasa nada; la siguiente copia se hace igual.
- Dos copias el mismo día ("Hacer copia ahora" varias veces): cada una es un archivo distinto; la
  limpieza mantiene solo las últimas.
- Desinstalar la app: las copias en la carpeta elegida se quedan (son del usuario).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Perfil MUST permitir activar la copia automática eligiendo una carpeta del teléfono;
  sin carpeta elegida, la copia queda desactivada.
- **FR-002**: Al activarla (o al cambiar de carpeta) la app MUST hacer una copia al momento.
- **FR-003**: Con la copia activa, la app MUST hacer una copia cada 7 días como mínimo; si el
  teléfono no pudo en su momento, MUST hacerla en cuanto pueda.
- **FR-004**: Cada copia MUST ser un archivo nuevo con el mismo contenido y formato que Exportar
  (rutinas, entrenamientos, peso corporal y calendario), restaurable con el Importar actual.
- **FR-005**: Cada archivo MUST tener un nombre que lo identifique como respaldo de HeavyDuty con su
  fecha y hora (por ejemplo `HeavyDuty-respaldo-2026-12-01-0930.json`).
- **FR-006**: La app MUST conservar las 5 copias automáticas más recientes en la carpeta y borrar las
  anteriores; MUST NOT borrar ni modificar ningún otro archivo.
- **FR-007**: Hacer una copia MUST NOT borrar, cambiar ni duplicar datos dentro de la app.
- **FR-008**: Perfil MUST mostrar: estado (activa / desactivada), carpeta, fecha y hora de la última
  copia correcta, y las acciones "Hacer copia ahora", "Cambiar carpeta" y "Desactivar".
- **FR-009**: Si una copia falla, Perfil MUST mostrar el fallo con un motivo comprensible (carpeta no
  encontrada, sin permiso, sin espacio, otro) y "Elegir carpeta"; Inicio MUST mostrar un aviso breve,
  descartable, hasta la siguiente copia correcta.
- **FR-010**: Perfil MUST indicar que el archivo de copia no está cifrado y que conviene guardarlo
  en un lugar seguro.
- **FR-011**: La copia MUST funcionar sin conexión y MUST NOT enviar datos a ningún servidor propio
  ni de terceros (solo escribe en la carpeta elegida).
- **FR-012**: Inicio MUST sugerir una vez activar la copia cuando haya 3 o más entrenamientos
  terminados y la copia esté desactivada; descartarla MUST ocultarla para siempre.
- **FR-013**: Todos los textos nuevos MUST existir en español e inglés.
- **FR-014**: La copia periódica MUST NOT requerir que la app esté abierta ni mostrar notificaciones
  cuando sale bien.

### Key Entities

- **Configuración de copia**: activa o no, carpeta elegida, fecha de la última copia correcta,
  último fallo (fecha y motivo), sugerencia descartada. Preferencias locales; no entran en el
  respaldo.
- **Archivo de copia**: archivo con el contenido de Exportar, nombre con fecha y hora, en la carpeta
  elegida.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Con la copia activa, nunca pasan más de 8 días sin una copia correcta mientras el
  teléfono esté encendido al menos un rato cada día.
- **SC-002**: Activar la copia lleva como mucho 3 toques más la elección de carpeta.
- **SC-003**: El 100 % de las copias automáticas probadas se restauran con Importar y recuperan los
  mismos datos (mismos totales de rutinas, sesiones, series, pesos y calendario).
- **SC-004**: Un fallo de copia se muestra en Perfil e Inicio en la siguiente apertura de la app.
- **SC-005**: La carpeta nunca tiene más de 5 copias automáticas, y ningún otro archivo de ella se
  toca.
- **SC-006**: Las copias no cambian de forma apreciable la duración de la batería (se hacen pocas
  veces y tardan unos segundos).

## Assumptions

- Por defecto, una copia semanal y se guardan las 5 más recientes (más de un mes de margen).
- La copia está desactivada hasta que el usuario elige una carpeta; no se crea ninguna en una carpeta
  por defecto sin preguntar.
- Restaurar es el Importar que ya existe; no se añade una pantalla de restauración nueva.
- El formato es el de Exportar, sin cifrar (como hoy); el cifrado con contraseña queda fuera de esta
  función.
- La sincronización con la nube depende de la carpeta que elija el usuario (por ejemplo una carpeta
  de Drive en el teléfono); la app no se conecta a ninguna nube.
- El estado de la copia (fechas, carpeta) es del teléfono y no entra en Exportar ni en la copia de
  Android.
