# Quickstart: validar la vista mensual y los cambios por fecha

## Requisitos

- Rama `001-calendar-month-view`, JDK de Android Studio (ver comando de build del proyecto).
- Emulador `emulator-5554` con la app debug (`com.waldoz.heavyduty.debug`) y datos de demo, o el
  plan PPL × Upper/Lower importado (`HeavyDuty-PPLxUL.json`). Revisar `adb devices -l` antes.

## Checks automáticos

```
gradlew.bat spotlessApply testDebugUnitTest detekt :app:lintDebug :app:assembleDebug
gradlew.bat :core:core-data:connectedDebugAndroidTest   # MigrationTest 19→20, Backup round trip
```

Todos en verde; detekt sin hallazgos.

## Escenarios en el dispositivo

1. **Inicio, mes** (Historia 1): Inicio → "Mes". Comprobar que cada día coincide con la vista
   semanal (cambiar a "Semana" y comparar 2 semanas). Ir 3 meses atrás y volver con "Hoy". Tocar un
   día entrenado: aparecen sus rutinas y entrenamientos. Cerrar y abrir la app: sigue en "Mes".
2. **Calendario, mes** (Historia 2): Calendario → "Mes". Cada lunes muestra las rutinas del lunes.
   Inicio sigue en su propia vista.
3. **Cambio por fecha** (Historia 3): en Calendario/Mes, quitar "Lun 1 · Pecho" solo del próximo
   lunes y agregar una rutina al sábado. Verificar: solo esas fechas cambian y tienen marca; los
   otros lunes siguen igual; la vista Semana del plan no cambió; Inicio muestra el lunes como
   descanso (o con lo que quede). "Volver al plan semanal" lo deshace.
4. **Recordatorio**: con el aviso activado, quitar la rutina de hoy solo para hoy → a la hora del
   aviso no llega notificación (adelantar la hora para probar).
5. **Respaldo**: Exportar; borrar los datos de la app debug (solo en emulador); Importar → plan
   semanal y cambios por fecha vuelven; importar de nuevo → nada se duplica.
6. **Semana sin cambios** (Historia 4): en vista Semana repetir lo de siempre (navegar semanas,
   iniciar la rutina de hoy, asignar y quitar en Calendario).
7. **Bordes**: un mes de 6 filas (p. ej. marzo 2026), letra grande del sistema, idioma inglés.

## Limpieza

Borrar los entrenamientos de prueba y volver a dejar el plan como estaba (Principio III).
