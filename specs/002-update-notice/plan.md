# Implementation Plan: Aviso de nueva versión

**Branch**: `002-update-notice` | **Date**: 2026-11-28 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/002-update-notice/spec.md`

## Summary

La app consulta, como mucho una vez al día y en segundo plano, la última release pública del
repositorio en GitHub (anónima, sin datos del usuario). Si su número de versión es mayor que el
instalado, Inicio muestra una tarjeta con las novedades en texto plano y "Descargar" (solo enlaces
del repositorio oficial), "Más tarde" (3 días) y "Omitir esta versión". Perfil permite comprobar a
mano. Toda la lógica de decisión es pura (core-domain) y la red vive en core-data
([research.md](research.md)).

## Technical Context

**Language/Version**: Kotlin 2.4.21, AGP 9.4.1

**Primary Dependencies**: Compose (Material 3), Hilt, Coroutines; `HttpURLConnection` + Gson (sin
dependencias nuevas); SharedPreferences/DataStore para el estado del aviso

**Storage**: preferencias locales (`lastCheckAt`, `snoozedUntil`, `skippedVersion`, `lastFound`);
nada en Room ni en el respaldo

**Testing**: JUnit + coroutines-test (reglas y parseo con respuestas guardadas); Robolectric para la
tarjeta de Inicio y el botón de Perfil

**Target Platform**: Android 7.0+ (minSdk 24)

**Project Type**: mobile-app

**Performance Goals**: la comprobación no añade tiempo a la apertura (corre después, en IO);
timeouts 5 s / 10 s

**Constraints**: sin token ni datos del usuario; HTTPS; enlaces solo de github.com/Waldoz-X/HeavyDuty;
nunca bloquea; textos es/en

**Scale/Scope**: 1 petición/día por teléfono; 2 pantallas tocadas (Inicio, Perfil)

## Constitution Check

| Principio | Cómo se cumple | Estado |
|---|---|---|
| I. Raíz y capa correcta | Reglas puras en core-domain (`AppVersion`, `noticeToShow`, `shouldCheckNow`, `safeDownloadUrl`), red y preferencias en core-data, cada pantalla solo muestra; un `CheckForUpdateUseCase` compartido vía core-domain | ✅ |
| II. Calidad verificable | Pruebas de reglas, parseo con respuestas guardadas (válida, manipulada, rota), y de UI; detekt/lint en cero | ✅ |
| III. Verificado en dispositivo | `quickstart.md`: versión vieja → aviso, posponer/omitir, al día, sin conexión, debug | ✅ |
| IV. Bilingüe | Textos nuevos en `values` y `values-en` | ✅ |
| V. Releases trazables | La propia función depende de publicar como hasta ahora (tag `vX.Y.Z`, asset `HeavyDuty.apk`); se documenta en el proceso de release | ✅ |
| VI. Datos sagrados | No toca datos del usuario ni los envía; el estado del aviso son preferencias | ✅ |

Re-check post-diseño: sin cambios. Sin violaciones.

## Project Structure

### Documentation (this feature)

```text
specs/002-update-notice/
├── plan.md, research.md, data-model.md, quickstart.md
├── contracts/update-source.md, contracts/ui-contract.md
└── tasks.md   (/speckit-tasks)
```

### Source Code

```text
core/core-domain/…/core/domain/
├── model/AppUpdate.kt            # NUEVO: AppVersion, AppRelease, UpdateCheck, safeDownloadUrl, plainNotes, reglas
└── repository/UpdateRepository.kt # NUEVO: latestRelease(), estado del aviso, app instalada

core/core-data/…/core/data/
├── update/GitHubUpdateRepository.kt  # NUEVO: HttpURLConnection + Gson, validación
├── update/UpdatePrefs.kt             # NUEVO: estado del aviso (SharedPreferences)
├── update/InstalledAppProvider.kt    # NUEVO: versionName + debuggable
└── di/RepositoryModule.kt            # binding

feature/feature-dashboard/…           # tarjeta de versión nueva + VM
feature/feature-profile/…             # "Buscar actualización" junto al pie de versión
core/core-common/src/main/res/values*/ # textos es/en
```

**Structure Decision**: módulos existentes; nada nuevo a nivel de módulo.

## Complexity Tracking

No aplica.
