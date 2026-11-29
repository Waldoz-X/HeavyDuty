# Contract: fuente de versiones

## Petición

```
GET https://api.github.com/repos/Waldoz-X/HeavyDuty/releases/latest
Accept: application/vnd.github+json
User-Agent: HeavyDuty
```

Sin token, sin cookies, sin parámetros: no viaja ningún dato del usuario (FR-008).

## Campos usados de la respuesta (el resto se ignora)

```json
{
  "tag_name": "v0.2.1",
  "body": "**Arreglos y mejoras**\n- ...",
  "assets": [{ "name": "HeavyDuty.apk", "browser_download_url": "https://github.com/Waldoz-X/HeavyDuty/releases/download/v0.2.1/HeavyDuty.apk" }]
}
```

## Resultado (core-domain)

```kotlin
sealed interface UpdateCheck {
    data class Found(val release: AppRelease) : UpdateCheck
    data object UpToDate : UpdateCheck       // la publicada no es más nueva
    data object Unavailable : UpdateCheck    // sin red, timeout, HTTP ≠ 200, JSON raro, enlace no oficial
}

interface UpdateRepository {
    /** Consulta en el momento. Nunca lanza: cualquier fallo es Unavailable. */
    suspend fun latestRelease(): AppRelease?
}
```

## Reglas de validación

- `tag_name` debe leerse como AppVersion; si no → Unavailable.
- El asset debe llamarse `HeavyDuty.apk` y su `browser_download_url` cumplir FR-012
  (`https`, host `github.com`, ruta `/Waldoz-X/HeavyDuty/releases/download/`); si no → Unavailable.
- `body` → texto plano ≤ 400 caracteres (FR-013).
