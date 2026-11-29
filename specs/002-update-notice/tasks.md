---

description: "Task list for 002-update-notice"
---

# Tasks: Aviso de nueva versión

**Input**: Design documents from `/specs/002-update-notice/`

**Tests**: incluidas (Principio II).

## Path Conventions

`…` = `src/main/java/com/example/heavyduty`, `…t` = `src/test/java/com/example/heavyduty` dentro del
módulo indicado.

## Phase 1: Setup

- [X] T001 Textos es/en del contrato UI (tarjeta, Perfil, errores) en core/core-common/src/main/res/values/strings_screens.xml y core/core-common/src/main/res/values-en/strings_screens.xml

## Phase 2: Foundational

- [X] T002 `AppVersion` (parseo de `vX.Y.Z`, orden), `AppRelease`, `UpdateCheck`, `safeDownloadUrl` (FR-012) y `plainNotes` (FR-013, ≤ 400) en core/core-domain/…/core/domain/model/AppUpdate.kt según data-model.md (AppVersion.major/minor/patch, AppRelease.notes, AppRelease.downloadUrl)
- [X] T003 Reglas puras `shouldCheckNow` y `noticeToShow` en core/core-domain/…/core/domain/model/AppUpdate.kt según data-model.md (UpdateNoticeState.lastCheckAt, UpdateNoticeState.snoozedUntil, UpdateNoticeState.skippedVersion)
- [X] T004 [P] Pruebas de T002–T003 (orden 0.10 > 0.9, sufijos, texto ilegible, enlaces ajenos/http/otro repo, markdown, 24 h, 3 días, omitida, debug) en core/core-domain/…t/core/domain/model/AppUpdateTest.kt
- [X] T005 `UpdateRepository` (latestRelease, estado del aviso, app instalada) en core/core-domain/…/core/domain/repository/UpdateRepository.kt y su fake en core/core-testing/src/main/java/com/example/heavyduty/core/testing/FakeRepositories.kt
- [X] T006 `GitHubUpdateRepository` (HttpURLConnection, timeouts, Gson, validación según contracts/update-source.md; nunca lanza), estado del aviso y app instalada (en el mismo GitHubUpdateRepository.kt) en core/core-data/…/core/data/update/ y binding en core/core-data/…/core/data/di/RepositoryModule.kt
- [X] T007 [P] Prueba de parseo de `GitHubUpdateRepository` con respuestas guardadas (válida, sin asset, enlace ajeno, JSON roto) en core/core-data/…t/core/data/update/GitHubReleaseParsingTest.kt
- [X] T008 `CheckForUpdate` compartido (automático: respeta reglas y guarda estado; manual: las ignora) en core/core-domain/…/core/domain/model/AppUpdate.kt como función sobre `UpdateRepository`

## Phase 3: US1 + US2 — Aviso en Inicio que no molesta (P1) 🎯 MVP

- [X] T009 [US1] `UpdateNoticeViewModel` propio (Más tarde, Omitir; no engorda DashboardViewModel) en feature/feature-dashboard/…/feature/dashboard/presentation/UpdateNoticeViewModel.kt; comprobación en IO tras cargar, nunca bloquea
- [X] T010 [US1] Tarjeta `UpdateNoticeCard` bajo el saludo y apertura del enlace validado en feature/feature-dashboard/…/feature/dashboard/presentation/UpdateNoticeCard.kt y DashboardScreen.kt
- [X] T011 [P] [US2] Pruebas del VM: aviso con versión nueva, nada si al día / sin red / debug, "Más tarde" 3 días, "Omitir" en feature/feature-dashboard/…t/feature/dashboard/presentation/UpdateNoticeTest.kt

## Phase 4: US3 — Comprobar desde Perfil (P2)

- [X] T012 [US3] "Buscar actualización" con resultado (al día / nueva con Descargar / no se pudo) en feature/feature-profile/…/feature/profile/presentation/ (UpdateCheckViewModel.kt, UpdateCheckSection.kt; tarjeta compartida core-ui HdReleaseNotice.kt)
- [X] T013 [P] [US3] Prueba del VM de Perfil para los tres resultados en feature/feature-profile/…t/feature/profile/ProfileUpdateCheckTest.kt

## Phase 5: Polish

- [X] T014 Proceso de release documentado (tag `vX.Y.Z`, asset `HeavyDuty.apk`) en README.md o specs/002-update-notice/quickstart.md
- [X] T015 `spotlessApply testDebugUnitTest detekt :app:lintDebug :app:assembleDebug :app:assembleRelease` en verde
- [X] T016 Validar quickstart.md en el emulador (adb `-s emulator-5554`) y dejarlo como estaba

## Dependencies

Setup → Foundational (T002–T008) → US1+US2 → US3 → Polish. T004, T007, T011, T013 en paralelo con
su implementación una vez definidas las firmas.

## Implementation Strategy

MVP = Fases 1–3 (el aviso). Perfil después. Todo junto en la 0.2.2 con el endurecimiento de
privacidad (fuera de esta spec): imágenes fijadas a un commit, reglas de copia de Android, aviso al
exportar y sección de privacidad en el README.
