# Contract: UI

## Perfil → Tus datos → "Copia automática"

Desactivada:
- Texto: "Guarda sola una copia semanal de tus datos en una carpeta que elijas (por ejemplo una que
  se sincronice con Drive)." / en.
- Botón "Activar copia automática" → selector de carpetas del sistema.

Activada:
- "Carpeta: <nombre>".
- "Última copia: <fecha y hora>" o "Aún sin copias".
- Si falló: "La última copia falló: <motivo>" en color de error + "Elegir carpeta".
- Botones: "Hacer copia ahora", "Cambiar carpeta", "Desactivar".
- Nota: "El archivo no está cifrado: guárdalo en un lugar seguro." / en.
- Mientras copia: indicador y botones desactivados.

Motivos: "la carpeta ya no existe" · "la app perdió el permiso sobre la carpeta" · "no hay espacio" ·
"error inesperado" (es/en).

## Inicio

- **Fallo** (FR-009): tarjeta breve "La copia automática falló" + motivo, "Elegir carpeta" y "Cerrar".
- **Sugerencia** (FR-012): "Protege tus entrenamientos: activa la copia automática semanal." con
  "Activar" (abre el selector de carpetas) y "Ahora no".
- Ninguna ocupa espacio si no aplica; nunca las dos a la vez (el fallo tiene prioridad).
