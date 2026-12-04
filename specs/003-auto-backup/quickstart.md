# Quickstart: validar el respaldo automático

## Checks automáticos

```
gradlew.bat spotlessApply testDebugUnitTest detekt :app:lintDebug :app:assembleDebug :app:assembleRelease
```

Pruebas puras: `isBackupDue` (6 y 7 días, sin carpeta, sin copias), nombres y `backupsToDelete`
(conserva 5, ignora otros archivos), `shouldSuggest`, `showFailureNotice`. Caso de uso con carpeta
falsa: copia correcta guarda fecha y limpia; fallo guarda motivo y no toca la fecha; nunca llama a
importar ni modifica datos. Instrumentada: la copia generada se importa en una base vacía con los
mismos totales (SC-003).

## En el emulador (`emulator-5554`, `adb devices -l` primero)

1. Perfil → Activar copia automática → crear carpeta "HeavyDutyRespaldos" en Descargas: aparece
   `HeavyDuty-respaldo-….json` y "Última copia: hoy".
2. "Hacer copia ahora" ×6: quedan 5 archivos; un archivo ajeno puesto en la carpeta sigue ahí.
3. Copia periódica: forzar el trabajo (`adb shell cmd jobscheduler run -f <paquete> <id>` o
   `WorkManager` de prueba) con la última copia de hace 8 días (estado de prueba) → nueva copia sin
   abrir la app.
4. Borrar la carpeta desde Archivos → forzar copia → Perfil e Inicio muestran el fallo; elegir otra
   carpeta → copia y el aviso desaparece.
5. Restaurar: app debug limpia → Importar el último archivo → mismos totales.
6. Con 3 entrenamientos y la copia apagada: sugerencia en Inicio; "Ahora no" la oculta para siempre.
7. Inglés y letra 1.3 en la sección de Perfil.

## Resultado en emulador (2026-12-02)

- Inicio con 77 entrenamientos: sugerencia "Protege tus entrenamientos…"; "Activar" → selector →
  carpeta nueva en Descargas → copia al momento.
- Hallado y arreglado: activar escribía dos copias en el mismo segundo (el trabajo periódico corre
  al encolarse). Ahora una copia a la vez (bloqueo), primera comprobación diaria a las 24 h y los
  duplicados renombrados " (1)" también se limpian. Repetido: una sola copia.
- "Hacer copia ahora" ×6 con `mis-notas.txt` en la carpeta: quedan 5 copias y la nota intacta.
- Carpeta borrada → "La última copia falló: la carpeta ya no existe" en Perfil e Inicio; "Elegir
  carpeta" desde Inicio → copia nueva y el aviso desaparece.
- Trabajo programado en JobScheduler: AutoBackupWorker, BATTERY_NOT_LOW, primera ejecución en ~24 h.
  WorkManager no deja forzar un periódico antes de su hora, así que la ejecución periódica real no se
  observó; su lógica es `runAutoBackup`, cubierta por pruebas.
- Instrumentada: una copia automática se importa en otra instalación con los mismos totales; export
  dentro de una transacción sin bloqueos (15/15).
