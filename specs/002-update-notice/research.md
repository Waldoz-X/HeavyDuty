# Research: Aviso de nueva versión

## R1. De dónde sale "la última versión"

- **Decision**: la API pública de GitHub `GET https://api.github.com/repos/Waldoz-X/HeavyDuty/releases/latest`
  (sin token). De la respuesta se usan `tag_name` (`v0.2.1`), `body` (notas) y el asset
  `HeavyDuty.apk` → `browser_download_url`.
- **Rationale**: es donde ya se publica (sin servidor propio); devuelve solo la última versión no
  preliminar; anónima: no se envía nada del usuario. Límite anónimo 60 peticiones/hora por IP
  (comprobado: `x-ratelimit-limit: 60`), sobrado para 1 al día.
- **Alternatives considered**: leer el README o la página HTML de releases (frágil); un JSON propio
  en el repo (otro paso manual en cada release que se olvidaría).

## R2. Cliente HTTP

- **Decision**: `HttpURLConnection` de la plataforma, con timeouts cortos (5 s conexión, 10 s
  lectura), cabeceras `Accept: application/vnd.github+json` y un `User-Agent` fijo ("HeavyDuty"),
  y Gson (ya en core-data) para leer los tres campos.
- **Rationale**: una sola petición al día no justifica una dependencia nueva (Retrofit/Ktor);
  menos superficie y menos tamaño. HTTPS obligatorio (sin cleartext).
- **Alternatives considered**: OkHttp (llega transitivamente por Coil, pero depender de un detalle
  de otra librería es frágil); Retrofit (excesivo).

## R3. Comparar versiones

- **Decision**: `AppVersion(major, minor, patch)` en core-domain, parseado de `v0.2.1` / `0.2.1`
  (se ignora cualquier sufijo tras un `-`); comparación numérica campo a campo. Un texto que no
  se puede leer → no hay versión (no se avisa).
- **Rationale**: "más nueva" por número, no por fecha (spec, Assumptions). `0.10.0 > 0.9.0`.

## R4. Seguridad del enlace (FR-012) y de las notas (FR-013)

- **Decision**: el enlace se acepta solo si es `https`, host exactamente `github.com` y la ruta
  empieza por `/Waldoz-X/HeavyDuty/releases/download/`. Si no, la versión se descarta como "no se
  pudo comprobar". Las notas se pasan a texto plano: se quitan `**`, `#`, `` ` `` y viñetas
  markdown, se recortan a 400 caracteres y se muestran en un `Text` (nunca enlaces clicables).
- **Rationale**: aunque alguien manipule la respuesta, la app nunca manda a descargar otro APK; y
  Android de todos modos solo instala encima si la firma coincide con la tuya.

## R5. Cuándo comprobar y qué recordar

- **Decision**: al abrir Inicio, si pasaron ≥ 24 h desde la última comprobación y no es la versión
  de prueba. Se guardan en preferencias locales: `lastCheckAt`, `snoozedUntil`, `skippedVersion`
  y la última versión encontrada (para mostrar el aviso sin volver a consultar ese día).
- **Rationale**: FR-004/FR-005/FR-010. La regla "mostrar o no" es una función pura en core-domain
  (probada sin red).

## R6. Versión instalada y si es de prueba

- **Decision**: `PackageManager.getPackageInfo` (versionName) y `ApplicationInfo.FLAG_DEBUGGABLE`,
  leídos en core-data (`InstalledAppProvider`).
- **Rationale**: no hace falta BuildConfig; es lo que ya hace el pie de versión de Perfil.

## R7. Abrir la descarga

- **Decision**: `Intent.ACTION_VIEW` con el enlace ya validado; si no hay navegador, mensaje "No se
  pudo abrir el navegador".
- **Rationale**: FR-003; la app no descarga ni instala nada por sí misma.
