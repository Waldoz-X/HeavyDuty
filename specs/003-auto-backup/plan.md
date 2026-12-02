# Implementation Plan: Respaldo automático

**Branch**: `003-auto-backup` | **Date**: 2026-12-01 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-auto-backup/spec.md`

## Summary

El usuario elige una carpeta (selector del sistema, permiso solo sobre ella). Un trabajo diario de
WorkManager comprueba si toca (≥ 7 días) y escribe el JSON de Exportar como
`HeavyDuty-respaldo-AAAA-MM-DD-HHMMSS.json`, conserva los 5 más recientes y guarda el resultado
(fecha o motivo del fallo). Perfil controla y muestra el estado; Inicio avisa de fallos y sugiere
activarla una vez. Las reglas son puras en core-domain; la carpeta, el estado y el trabajo periódico
en core-data ([research.md](research.md)).

## Technical Context

**Language/Version**: Kotlin 2.4.21, AGP 9.4.1

**Primary Dependencies**: Compose (Material 3), Hilt, Coroutines, DataStore; **nueva**:
`androidx.work:work-runtime-ktx`; `DocumentsContract` de la plataforma

**Storage**: DataStore `auto_backup` (excluido de la copia de Android); archivos en la carpeta del
usuario; nada nuevo en Room

**Testing**: JUnit + coroutines-test (reglas, caso de uso con carpeta falsa); Robolectric para la
sección de Perfil; instrumentada para restaurar una copia (SC-003); verificación en emulador

**Target Platform**: Android 7.0+ (minSdk 24)

**Project Type**: mobile-app

**Performance Goals**: una copia en pocos segundos; un trabajo diario corto con "batería no baja"

**Constraints**: sin red; nunca modifica datos de la app; solo toca sus propios archivos; es/en

**Scale/Scope**: 1 copia/semana; 2 pantallas (Perfil, Inicio)

## Constitution Check

| Principio | Cómo se cumple | Estado |
|---|---|---|
| I. Raíz y capa correcta | Reglas y caso de uso en core-domain; carpeta (SAF), estado y WorkManager en core-data; Exportar lee en una transacción (arreglo en su raíz, sirve también al manual); pantallas solo muestran | ✅ |
| II. Calidad verificable | Pruebas de reglas, del caso de uso, de UI y de restauración; detekt/lint en cero | ✅ |
| III. Verificado en dispositivo | quickstart en emulador; trabajo periódico forzado; Honor cuando esté disponible | ✅ |
| IV. Bilingüe | Textos nuevos en `values` y `values-en` | ✅ |
| V. Releases trazables | Sale en una versión normal con `tools/release.py` | ✅ |
| VI. Datos sagrados | Solo lee los datos (transacción de lectura); limpieza limitada a sus propios archivos por patrón exacto; desactivar no borra copias | ✅ |

Re-check post-diseño: sin violaciones.

## Project Structure

### Documentation

```text
specs/003-auto-backup/
├── plan.md, research.md, data-model.md, quickstart.md
├── contracts/ui-contract.md
└── tasks.md
```

### Source Code

```text
core/core-domain/…/core/domain/
├── model/AutoBackup.kt              # estado, motivos, reglas puras, runAutoBackup()
└── repository/AutoBackupRepository.kt  # estado + carpeta + programar

core/core-data/…/core/data/
├── backup/SafBackupFolder.kt        # DocumentsContract sobre la carpeta elegida
├── backup/AutoBackupRepositoryImpl.kt  # DataStore auto_backup
├── backup/AutoBackupWorker.kt       # CoroutineWorker + EntryPoint; programación diaria
├── repository/BackupRepositoryImpl.kt  # export dentro de una transacción
└── di/                              # bindings

feature/feature-profile/…            # sección "Copia automática" + VM
feature/feature-dashboard/…          # tarjetas de fallo y sugerencia + VM
app/src/main/res/xml/                # excluir auto_backup de la copia de Android
core/core-common/res/values*/        # textos es/en
```

**Structure Decision**: módulos existentes.

## Complexity Tracking

No aplica.
