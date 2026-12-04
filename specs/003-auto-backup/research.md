# Research: Respaldo automático

## R1. Cuándo se hace la copia sin abrir la app

- **Decision**: WorkManager, un trabajo periódico diario (`enqueueUniquePeriodicWork`, KEEP) con la
  restricción "batería no baja". Cada día comprueba si toca (≥ 7 días desde la última copia
  correcta) y solo entonces copia; si falla, lo reintenta al día siguiente.
- **Rationale**: es la herramienta de Android para trabajo diferible garantizado: sobrevive a
  reinicios, se pone al día si el teléfono estuvo apagado (FR-003), respeta Doze y la batería
  (SC-006) y no necesita la app abierta (FR-014). Comprobar a diario y copiar semanal da la
  recuperación tras un fallo sin esperar otra semana.
- **Alternatives considered**: AlarmManager + receptor de arranque (como el recordatorio): hay que
  reprogramar a mano tras reiniciar y es más fácil que MagicOS lo mate; copiar al abrir la app: no
  cumple FR-014.
- **Dependencia nueva**: `androidx.work:work-runtime-ktx`. El worker obtiene sus dependencias con un
  `EntryPoint` de Hilt (sin `hilt-work` ni cambiar el inicializador de WorkManager).

## R2. Escribir en la carpeta elegida

- **Decision**: selector de carpetas del sistema (`OpenDocumentTree`) + permiso persistente sobre
  esa carpeta (`takePersistableUriPermission`). Crear, listar y borrar archivos con
  `DocumentsContract` sobre el árbol.
- **Rationale**: funciona en Android 7+ sin permisos de almacenamiento, en cualquier proveedor
  (almacenamiento interno, tarjeta, Drive si lo expone) y la app solo ve esa carpeta (privacidad).
  Sin dependencia nueva (`DocumentsContract` es de la plataforma).
- **Permiso perdido**: se detecta comparando con `contentResolver.persistedUriPermissions` y por el
  error al escribir; se informa como "sin permiso" (FR-009).

## R3. Contenido y coherencia de la copia

- **Decision**: el mismo `BackupRepository.exportSnapshot()` que Exportar (FR-004), leyendo todas
  las tablas dentro de una sola transacción de lectura.
- **Rationale**: hoy lee tabla por tabla; una serie registrada a mitad de la copia podría quedar a
  medias entre sesiones y series. Una transacción da una foto de un solo momento (caso borde) y
  mejora también Exportar manual.

## R4. Nombres y limpieza

- **Decision**: `HeavyDuty-respaldo-AAAA-MM-DD-HHMMSS.json` (hora local). Limpieza: de los archivos
  de la carpeta que cumplan exactamente ese patrón, se conservan los 5 más recientes por nombre;
  nada más se toca (FR-006).
- **Rationale**: el nombre ordena por fecha y deja claro qué es; los segundos evitan choques con
  "Hacer copia ahora" repetido.

## R5. Estado

- **Decision**: DataStore propio `auto_backup` (carpeta, última copia correcta, último fallo con
  motivo, aviso de fallo descartado, sugerencia descartada), excluido explícitamente de la copia de
  Android (`data_extraction_rules.xml` y `backup_rules.xml`) y fuera de Exportar.
- **Rationale**: el permiso sobre la carpeta es de este teléfono; restaurado en otro, apuntaría a una
  carpeta sin permiso. En un teléfono nuevo el usuario vuelve a elegir la carpeta.

## R6. Sugerencia en Inicio

- **Decision**: contar sesiones terminadas con el repositorio de historial existente; mostrar la
  tarjeta si ≥ 3, copia desactivada y no descartada.
