# Data Model: Respaldo automático

Nada nuevo en la base de datos ni en el formato de Exportar.

## AutoBackupState (core-domain; guardado en DataStore `auto_backup`)

| Campo | Tipo | Reglas |
|---|---|---|
| `folderUri` | String? | null = copia desactivada (FR-001) |
| `folderName` | String? | Nombre de la carpeta para mostrar en Perfil |
| `lastSuccessAt` | Long? (epoch ms) | Última copia correcta (FR-008) |
| `lastFailure` | BackupFailure? | Último fallo; se borra con la siguiente copia correcta (FR-009) |
| `failureNoticeDismissed` | Boolean | Aviso de Inicio cerrado para el fallo actual |
| `suggestionDismissed` | Boolean | Sugerencia de Inicio descartada para siempre (FR-012) |

## BackupFailure

| Campo | Tipo |
|---|---|
| `at` | Long (epoch ms) |
| `reason` | `FOLDER_MISSING` \| `NO_PERMISSION` \| `NO_SPACE` \| `OTHER` |

## Reglas puras (core-domain)

- `isBackupDue(now, state)` = carpeta elegida y (`lastSuccessAt` null o `now − lastSuccessAt ≥ 7 días`).
- `backupFileName(dateTime)` = `HeavyDuty-respaldo-AAAA-MM-DD-HHMMSS.json`.
- `isAutoBackupFile(name)` = coincide exactamente con ese patrón.
- `backupsToDelete(names, keep = 5)` = de los nombres que cumplen el patrón, todos menos los 5 más
  recientes; los demás nombres nunca.
- `shouldSuggest(finishedWorkouts, state)` = `folderUri == null && !suggestionDismissed && finishedWorkouts ≥ 3`.
- `showFailureNotice(state)` = `lastFailure != null && !failureNoticeDismissed`.

## BackupFolder (core-domain, interfaz; implementación en core-data)

- `write(name, content): Result` — falla con un `BackupFailure.reason`.
- `list(): List<String>` — nombres de archivos en la carpeta.
- `delete(name)`.
