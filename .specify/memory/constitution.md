# HeavyDuty Constitution

## Core Principles

### I. Raíz y capa correcta

- Todo fallo se corrige en su causa, en la capa dueña de la regla: el caso de uso, el
  repositorio o el componente compartido; nunca con un caso especial en una pantalla.
- La lógica de negocio vive en `core-domain` y en los `domain` de cada feature; las pantallas solo
  muestran estado y envían eventos.
- Antes de crear un componente se reutiliza o se extiende uno compartido (`core-ui`, `core-domain`).
  Copiar un componente para un caso aislado está prohibido.
- Cada cambio deja el código igual o más escalable: sin dependencias entre features, sin
  duplicación nueva y sin funciones que crecen hasta pedir excepciones a detekt.

Razón: la app es multi-módulo y crece; los parches en pantallas la vuelven código espagueti.

### II. Calidad verificable (NON-NEGOTIABLE)

- Cada cambio de comportamiento trae pruebas que fallarían sin él: unitarias en el dominio y de UI
  con Robolectric cuando la regla está en la pantalla.
- detekt MUST terminar con cero hallazgos y sin baseline. Una regla se cumple refactorizando;
  `@Suppress` solo con un comentario que diga por qué la regla no aplica.
- Android lint sin errores y formato con ktlint vía `spotlessApply`.
- Ninguna tarea se da por terminada con pruebas fallando o sin ejecutar.

Razón: sin estas puertas, las regresiones llegan al teléfono de los usuarios.

### III. Verificado en dispositivo

- Todo cambio visible o de comportamiento se prueba en el emulador o en un teléfono real antes de
  publicarse, y una release se prueba con su APK firmado y optimizado, no solo con debug.
- Los fallos reportados se reproducen primero, antes de cambiar código, y se vuelven a probar en el
  mismo caso después del arreglo.
- adb MUST fijarse siempre a un dispositivo con `-s`, y antes de cualquier paso que cambie datos se
  revisa `adb devices -l`: el teléfono real del dueño ya perdió datos una vez.
- Los datos de prueba creados en un dispositivo se borran al terminar.

Razón: el emulador y el teléfono revelan lo que las pruebas no (crashes de servicios, sueño del
dispositivo, permisos).

### IV. Bilingüe por recursos

- Todo texto visible MUST estar en recursos `strings.xml` con versión en español (`values`) y en
  inglés (`values-en`). Nada de texto fijo en el código ni en la UI.
- Los números que el usuario escribe o lee usan punto decimal y se formatean con los helpers
  compartidos, nunca con el `Locale` del teléfono.

Razón: la app se comparte con amigos de distintos idiomas y teclados.

### V. Releases trazables

- Cada release publicada sube `versionName` (semver), y `versionCode` es el número de commits del
  repositorio (automático).
- El APK MUST firmarse con la clave de release (fuera del repositorio, nunca impresa ni
  versionada), y se verifica su firma antes de publicarlo.
- Cada release lleva una nota en GitHub Releases en español, con el APK como `HeavyDuty.apk`, y el
  README muestra la versión vigente. Se comprueba que el enlace de descarga entrega ese mismo APK.

Razón: los usuarios instalan encima; una firma o versión equivocada les impide actualizar.

### VI. Los datos del usuario son sagrados

- Nada borra, sobrescribe ni reinterpreta registros del usuario sin que él lo pida. Importar nunca
  borra; una migración de base de datos conserva todo.
- Los pesos se guardan siempre en kg y se muestran tal como se escribieron, en la unidad en que se
  registraron; solo se redondea al convertir entre kg y lb.
- Editar un registro solo cambia lo que el usuario cambió.
- Antes de tocar datos reales en un dispositivo se hace respaldo y se restaura al terminar.

Razón: el historial de entrenamiento es lo único que el usuario no puede recuperar.

## Restricciones técnicas

- Android nativo: Kotlin, Jetpack Compose (Material 3), Hilt, Room, Coroutines/Flow. minSdk 24.
- Arquitectura multi-módulo: `app`, `core:*` (common, domain, data, ui, testing) y
  `feature:*`. Un feature no depende de otro; se comunican por interfaces de `core-domain`.
- Estado de pantalla con ViewModel + `UiState` inmutable + eventos; efectos de una sola vez por
  `Channel`. Dispatchers inyectados para poder probar.
- La app funciona sin cuenta ni servidor: los datos viven en el teléfono y se respaldan con
  Exportar/Importar.
- Integraciones externas (Health Connect y similares) son opcionales y nunca bloquean el uso.

## Flujo de trabajo y puertas de calidad

1. Las funciones nuevas siguen Spec Kit: `/speckit-specify` → `/speckit-clarify` →
   `/speckit-plan` → `/speckit-tasks` → `/speckit-implement`. Los arreglos pequeños pueden ir
   directo, cumpliendo igualmente esta constitución.
2. Antes de dar un cambio por terminado: `spotlessApply`, `testDebugUnitTest`, `detekt`,
   `lintDebug` y el build correspondiente, todos en verde.
3. Se prueba en dispositivo (Principio III) y se informa con honestidad lo probado y lo no probado.
4. Commit y push solo cuando el dueño lo pide; el trabajo nuevo va en una rama si no es trivial.
5. Una release se publica solo cuando el dueño lo pide, siguiendo el Principio V.

## Governance

- Esta constitución está por encima de cualquier otra práctica del proyecto. Un plan
  (`/speckit-plan`) que la incumpla debe justificarlo en su sección de complejidad o cambiarse.
- Enmiendas: se proponen por escrito, las aprueba el dueño del proyecto y se registran con nueva
  versión y fecha en este archivo.
- Versionado de la constitución: MAJOR al quitar o redefinir un principio, MINOR al añadir uno o
  ampliar su alcance, PATCH para aclaraciones de redacción.
- Cumplimiento: cada spec, plan y revisión de cambios comprueba estos principios; `/speckit-analyze`
  marca como crítico cualquier conflicto con ellos.

**Version**: 1.0.0 | **Ratified**: 2026-11-28 | **Last Amended**: 2026-11-28
