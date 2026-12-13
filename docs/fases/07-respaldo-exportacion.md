# Fase 7: Respaldo, restauración y exportación a CSV

**Objetivo:** que los datos no se pierdan aunque se pierda o se cambie el celular, y poder sacar los números a Excel. **Esta fase es obligatoria antes de usar la app con datos reales.**

**Requisito previo:** Fase 6 terminada.

**Referencias:** ESPECIFICACION §7 (`ultimo_respaldo_millis`) y §8 (respaldo y CSV).

## Tareas

### 1. Copia automática de Android (§8.1)
- En el manifest: `android:allowBackup="true"`, `android:fullBackupContent="@xml/backup_rules"` y `android:dataExtractionRules="@xml/data_extraction_rules"`.
- Las dos reglas incluyen la base de datos (dominio `database`) y, del dominio `file`, las carpetas `fotos/` y `datastore/`. Excluyen la caché y los archivos temporales de la cámara y de los exportes.

### 2. `GestorRespaldo` (`core/data/backup`)
- **`crearRespaldo(destino: Uri)`:**
  1. Ejecutar `PRAGMA wal_checkpoint(FULL)`.
  2. Escribir el ZIP en el `OutputStream` del destino, con `galu.db` (y `-wal`/`-shm` si existen), las carpetas `fotos/` y `datastore/`, y el archivo `respaldo.json` de §8.2 (versión del esquema, versión de la app, fecha y cantidades).
  3. Guardar `ultimo_respaldo_millis`.
- **`crearRespaldoParaCompartir(): Uri`:** genera el mismo ZIP en `cacheDir/exportes/` y lo devuelve como URI del `FileProvider`, para usarlo con `ACTION_SEND`.
- **`leerInfo(origen: Uri): InfoRespaldo?`:** abre el ZIP, lee `respaldo.json` y valida que `app == "galu"` y que `versionEsquema` sea menor o igual a la actual.
- **`restaurar(origen: Uri)`:**
  1. Cerrar la base de datos.
  2. Copiar primero a una carpeta temporal. Si algo falla, no se toca lo que había.
  3. Reemplazar la base de datos, las fotos y el datastore.
  4. Reiniciar la app: relanzar `MainActivity` con `FLAG_ACTIVITY_CLEAR_TASK` y terminar el proceso.
- Todo corre en `Dispatchers.IO` y muestra el progreso y los errores con mensajes claros.

### 3. Ajustes › «Respaldo y exportación»
- «Último respaldo: 13/12/2026 21:30», o «Nunca».
- «Guardar respaldo en…»: `CreateDocument("application/zip")` con el nombre `galu-respaldo-AAAA-MM-DD.zip`.
- «Compartir respaldo»: para mandarlo por WhatsApp o guardarlo en Drive.
- «Restaurar respaldo»:
  1. Se elige el archivo con `OpenDocument`.
  2. Se muestra un diálogo con la fecha y las cantidades del respaldo y la advertencia «Se reemplazarán TODOS los datos actuales».
  3. El usuario confirma y se restaura.
- «Exportar a Excel (CSV)», que abre las opciones de la sección 5.

### 4. Recordatorio en Hoy
Si hay datos y el último respaldo es de hace más de 7 días (o nunca se hizo), se muestra la tarjeta «Hace N días que no respaldas tus datos» con el botón [Respaldar ahora], que lleva a Ajustes › Respaldo.

### 5. `ExportadorCsv` (§8.3)
- Generador puro de texto que se puede testear:
  - UTF-8 con BOM (`﻿`) y separador `;`;
  - decimales con coma, sin «Bs»;
  - fechas `dd/MM/yyyy`;
  - comillas cuando un texto tiene `;`, comillas o saltos de línea.
- **Resumen:** del periodo que se está viendo en Finanzas › Resumen (semana o mes), con las columnas de §8.3 y la fila TOTAL. Se puede exportar desde el menú ⋮ del Resumen y desde Ajustes.
- **Detalle:** se elige el rango de fechas y el tipo (cierres, compras, pagos, otros gastos, pedidos con una fila por ítem, o asistencias).
- Para entregar el archivo, «Compartir» (`ACTION_SEND` con un archivo en `cacheDir/exportes/`, mediante el `FileProvider`) o «Guardar en…» (`CreateDocument("text/csv")`).

## Tests que tienen que existir
- `ExportadorCsv`:
  - el texto empieza con BOM;
  - el encabezado es exacto;
  - una fila del día 1 del escenario: `07/12/2026;1500,00;62,00;645,00;0,00;22,50;667,50;832,50;Sí`;
  - las comillas en una nota con `;`;
  - la fila TOTAL.
- `GestorRespaldo` (Robolectric):
  - el ZIP que se crea tiene `galu.db`, `respaldo.json` y las fotos;
  - `leerInfo` rechaza un ZIP sin `respaldo.json` y uno con `app` distinto;
  - ida y vuelta: insertar datos, respaldar, borrar los datos, restaurar sobre una base de datos de prueba y verificar las cantidades. Si cerrar y volver a abrir la base de datos complica el test, alcanza con verificar el contenido del ZIP y probar la restauración a mano.

## Criterios de aceptación
- Respaldar → desinstalar la app → instalarla de nuevo → restaurar: vuelven todos los datos y las fotos.
- Restaurar un archivo que no es un respaldo de Galu muestra un error y no toca los datos.
- El CSV del resumen semanal se abre en Excel (en español) con las columnas separadas, los acentos bien y los montos como números.
- La tarjeta de recordatorio aparece y desaparece después de respaldar.

## Pruebas a mano
- [ ] Hacer un respaldo y guardarlo en Descargas o en Drive.
- [ ] Mandarse el respaldo por WhatsApp.
- [ ] Desinstalar, reinstalar con `.\gradlew.bat installDebug` y restaurar.
- [ ] Exportar el resumen y el detalle de pedidos y abrirlos en Excel o Google Sheets.
- [ ] (Opcional) Probar la copia automática de Android: `adb shell bmgr backupnow com.galu.restaurante`.

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 7 (respaldo, restauración y CSV) siguiendo docs/fases/07-respaldo-exportacion.md.
La restauración nunca debe dejar datos a medias: copia primero a una carpeta temporal y solo reemplaza si todo salió bien.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
