---

description: "Task list for 003-auto-backup"
---

# Tasks: Respaldo automático

**Input**: Design documents from `/specs/003-auto-backup/`

**Tests**: incluidas (Principio II).

`…` = `src/main/java/com/example/heavyduty`, `…t` = `src/test/java/com/example/heavyduty`,
`…a` = `src/androidTest/java/com/example/heavyduty`, dentro del módulo indicado.

## Phase 1: Setup

- [X] T001 Dependencia `androidx.work:work-runtime-ktx` en gradle/libs.versions.toml y core/core-data/build.gradle.kts
- [X] T002 [P] Textos es/en del contrato UI (Perfil, motivos, Inicio) en core/core-common/src/main/res/values/strings_screens.xml y core/core-common/src/main/res/values-en/strings_screens.xml

## Phase 2: Foundational

- [X] T003 `AutoBackupState`, `BackupFailure` y reglas puras (`isBackupDue`, `backupFileName`, `isAutoBackupFile`, `backupsToDelete`, `shouldSuggest`, `showFailureNotice`) en core/core-domain/…/core/domain/model/AutoBackup.kt según data-model.md (AutoBackupState.folderUri, AutoBackupState.lastSuccessAt, AutoBackupState.lastFailure, AutoBackupState.failureNoticeDismissed, AutoBackupState.suggestionDismissed, BackupFailure.reason)
- [X] T004 [P] Pruebas de T003 (6/7 días, sin carpeta, nombres, conserva 5, ignora ajenos, sugerencia, aviso) en core/core-domain/…t/core/domain/model/AutoBackupTest.kt
- [X] T005 `AutoBackupRepository` (estado como Flow, guardar, carpeta: adoptar/escribir/listar/borrar, programar/cancelar) en core/core-domain/…/core/domain/repository/AutoBackupRepository.kt y su fake en core/core-testing/src/main/java/com/example/heavyduty/core/testing/FakeRepositories.kt
- [X] T006 `runAutoBackup(force)` (exporta, escribe, limpia, guarda fecha o motivo; nunca importa ni modifica datos) en core/core-domain/…/core/domain/model/AutoBackup.kt
- [X] T007 [P] Pruebas de `runAutoBackup` con carpeta falsa (éxito, cada motivo de fallo, limpieza, no toca la fecha al fallar) en core/core-domain/…t/core/domain/model/RunAutoBackupTest.kt
- [X] T008 Exportar dentro de una transacción de lectura en core/core-data/…/core/data/repository/BackupRepositoryImpl.kt

## Phase 3: US1 + US2 — Activar y restaurar (P1) 🎯 MVP

- [X] T009 [US1] `SafBackupFolder` (persistir permiso, escribir, listar, borrar, traducir errores a motivos) en core/core-data/…/core/data/backup/SafBackupFolder.kt
- [X] T010 [US1] `AutoBackupRepositoryImpl` (DataStore `auto_backup`) y bindings en core/core-data/…/core/data/backup/AutoBackupRepositoryImpl.kt y core/core-data/…/core/data/di/RepositoryModule.kt
- [X] T011 [US1] `AutoBackupWorker` (diario, batería no baja, EntryPoint) y programación al activar/desactivar y al iniciar la app en core/core-data/…/core/data/backup/AutoBackupWorker.kt y app/src/main/java/com/example/heavyduty/HeavyDutyApp.kt
- [X] T012 [US1] Excluir `datastore/auto_backup.preferences_pb` de la copia de Android en app/src/main/res/xml/data_extraction_rules.xml y app/src/main/res/xml/backup_rules.xml
- [X] T013 [US1] Sección "Copia automática" en Perfil (activar con selector de carpetas, estado, copia ahora, cambiar, desactivar, nota de cifrado) en feature/feature-profile/…/feature/profile/presentation/AutoBackupSection.kt y AutoBackupViewModel.kt
- [X] T014 [P] [US1] Pruebas del VM de Perfil en feature/feature-profile/…t/feature/profile/presentation/AutoBackupViewModelTest.kt
- [X] T015 [P] [US2] Prueba instrumentada: una copia generada se importa en una base vacía con los mismos totales en core/core-data/…a/core/data/backup/AutoBackupRestoreTest.kt

## Phase 4: US3 + US5 — Avisos en Inicio (P2/P3)

- [X] T016 [US3] Tarjetas de fallo y sugerencia (fallo con prioridad) con su VM en feature/feature-dashboard/…/feature/dashboard/presentation/AutoBackupNoticeCard.kt y AutoBackupNoticeViewModel.kt, colocadas en DashboardScreen.kt
- [X] T017 [P] [US3] Pruebas del VM (fallo visible/cerrado, sugerencia con 3 entrenamientos, descartada) en feature/feature-dashboard/…t/feature/dashboard/presentation/AutoBackupNoticeTest.kt

## Phase 5: Polish

- [X] T018 README: la copia automática en "Tus datos" y "Privacidad" en README.md
- [X] T019 `spotlessApply testDebugUnitTest detekt :app:lintDebug :app:assembleDebug :app:assembleRelease` en verde
- [X] T020 Validar quickstart.md en el emulador (adb `-s emulator-5554`) y dejarlo como estaba

## Dependencies

Setup → Foundational → US1+US2 → US3+US5 → Polish. Las tareas [P] van en paralelo con su
implementación una vez definidas las firmas. US4 (controlar) está dentro de T013.

## Implementation Strategy

MVP = Fases 1–3 (activar, copia periódica, restaurar). Después los avisos en Inicio. Sale en la
0.2.4, la primera publicada con `tools/release.py`.
