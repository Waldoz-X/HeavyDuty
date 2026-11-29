# Quickstart: validar el aviso de nueva versión

## Checks automáticos

```
gradlew.bat spotlessApply testDebugUnitTest detekt :app:lintDebug :app:assembleDebug :app:assembleRelease
```

Pruebas puras: orden de versiones, parseo de `tag_name`, validación del enlace (sitios ajenos,
http, otro repo), notas a texto plano, reglas de "comprobar ahora" y "mostrar aviso" (24 h,
3 días, omitida). Prueba del repositorio con respuestas guardadas (válida, sin asset, enlace ajeno,
JSON roto, HTTP 403).

## En el emulador (`emulator-5554`, `adb devices -l` primero)

1. **Versión vieja → aviso**: instalar un APK release con `versionName` menor que la última
   publicada (compilado solo para la prueba, sin publicar). Abrir: aparece la tarjeta con la
   versión y sus novedades. "Descargar" abre el navegador en `github.com/Waldoz-X/HeavyDuty/releases/download/...`.
2. **Más tarde / Omitir**: tocar "Más tarde", reabrir: no aparece. Limpiar el estado guardado del
   aviso (desde la prueba), repetir con "Omitir esta versión".
3. **Al día**: instalar la release publicada: no hay tarjeta; Perfil → "Buscar actualización" →
   "Tienes la última versión".
4. **Sin conexión**: modo avión; abrir la app (nada visible, ningún error); Perfil → "No se pudo
   comprobar…".
5. **Privacidad**: revisar en logcat/red que la única petición es la de la fuente de versiones,
   sin parámetros.
6. **Versión de prueba**: la app debug no muestra la tarjeta sola.

## Limpieza

Reinstalar la release publicada vigente sobre la de prueba (misma firma, conserva datos).

## Requisito para cada release (T014)

El aviso solo funciona si cada release se publica como hasta ahora: etiqueta `vX.Y.Z` igual al
`versionName`, asset llamado exactamente `HeavyDuty.apk`, y notas en español en el cuerpo (se muestran
como texto plano, primeras ~4 líneas). Una release preliminar (pre-release) no se anuncia.

## Resultado en emulador (2026-11-28)

- APK de prueba 0.2.0 → Inicio muestra "Hay una versión nueva: 0.2.1" con las notas reales.
- "Descargar" abre Chrome en github.com/Waldoz-X/HeavyDuty/releases/download/….
- "Más tarde": la tarjeta no vuelve al reabrir.
- Perfil sin red: "No se pudo comprobar. Revisa tu conexión."; con red: la versión y "Descargar".
- Build 0.2.1 de la rama: sin tarjeta; Perfil "Tienes la última versión". Sin crashes.
- "Omitir" y la build debug, cubiertos por pruebas (el estado del aviso de la release no se puede
  reiniciar sin borrar datos).
