# Data Model: Aviso de nueva versión

Nada se guarda en la base de datos ni entra en Exportar/Importar.

## AppVersion (core-domain)

| Campo | Tipo | Reglas |
|---|---|---|
| `major`, `minor`, `patch` | Int ≥ 0 | Se leen de `vX.Y.Z` o `X.Y.Z`; un sufijo tras `-` se ignora; otro formato → sin versión |

Orden: numérico por `major`, luego `minor`, luego `patch`.

## AppRelease (core-domain)

| Campo | Tipo | Reglas |
|---|---|---|
| `version` | AppVersion | De `tag_name` |
| `notes` | String | Texto plano (markdown quitado), ≤ 400 caracteres |
| `downloadUrl` | String | `https://github.com/Waldoz-X/HeavyDuty/releases/download/…`; si no cumple, no hay release (FR-012) |

## UpdateNoticeState (preferencias locales)

| Campo | Tipo | Uso |
|---|---|---|
| `lastCheckAt` | Long (epoch ms) | Una comprobación automática cada ≥ 24 h |
| `snoozedUntil` | Long (epoch ms) | "Más tarde" = ahora + 3 días |
| `skippedVersion` | String? | "Omitir esta versión" (`0.2.2`) |
| `lastFound` | AppRelease? | La última encontrada, para mostrar el aviso sin consultar otra vez |

## InstalledApp

| Campo | Tipo |
|---|---|
| `version` | AppVersion? |
| `isDebugBuild` | Boolean |

## Reglas (funciones puras en core-domain)

- `shouldCheckNow(now, lastCheckAt, isDebugBuild)` = !isDebugBuild && now − lastCheckAt ≥ 24 h.
- `noticeToShow(found, installed, snoozedUntil, skippedVersion, now)` = `found` si
  `found.version > installed`, `now ≥ snoozedUntil` y `found.version ≠ skippedVersion`; si no, null.
- Comprobación manual: ignora `lastCheckAt`, `snoozedUntil` y `skippedVersion`.
