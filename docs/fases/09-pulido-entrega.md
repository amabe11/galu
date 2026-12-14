# Fase 9: Pulido y entrega

**Objetivo:** dejar la app lista para el uso diario en el celular del restaurante:
- con buen aspecto y fácil de usar;
- con la base de datos protegida (desde aquí, migraciones obligatorias);
- con un APK firmado e instalado.

**Requisito previo:** Fases 1 a 7 terminadas. La Fase 8 es opcional.

## Tareas

### 1. Identidad
- Ícono adaptativo con Image Asset Studio: un símbolo de plato u olla sobre el color primario del tema.
- Nombre visible de la app (`app_name`).
- Ajustes › «Acerca de» con la versión.

### 2. Revisión de la interfaz
- Ortografía y tildes de todos los textos; mensajes de error claros y estados vacíos con su acción.
- Zonas táctiles de al menos 48 dp y `contentDescription` en los íconos y botones que solo tienen ícono.
- Probar con la letra del sistema al máximo y con el modo oscuro: nada se corta ni se superpone.
- Ayuda breve en Ajustes («Cómo usar la app»), con 5 o 6 consejos: el cierre del día incluye los pedidos; los sueldos se ven en el resumen del mes; hacer un respaldo cada semana; etc.

### 3. Rendimiento y estabilidad
- `key` estable en todas las listas.
- Imágenes con el tamaño que se muestran (Coil con `size`).
- `StrictMode` solo en debug, para detectar accesos al disco desde el hilo principal.
- Revisar que no haya consultas pesadas en la interfaz.

### 4. Base de datos: congelar el esquema
- **Quitar `fallbackToDestructiveMigration`.**
- La versión actual del esquema pasa a ser la primera versión «real». Su JSON tiene que estar en `app/schemas` y en Git.
- Agregar la infraestructura de pruebas de migración (`MigrationTestHelper`) y un test de ejemplo que abra la versión actual, para los cambios futuros.
- Actualizar `CLAUDE.md` §6 y §15: «Fase 9 completada: migraciones obligatorias».

### 5. Versión release firmada
- `versionCode = 1` y `versionName = "1.0.0"`.
- **Llave de firma:**
  1. Crearla con Build → Generate Signed App Bundle / APK → APK → Create new.
  2. Guardarla **fuera del repositorio**, por ejemplo en `C:\Users\alejo\Documents\llaves\galu-release.jks`.
  3. Guardar las contraseñas en un lugar seguro y hacer una **copia de la llave** en otro sitio (Drive o un USB).
  4. Leer la llave desde `keystore.properties`, que también queda fuera del repositorio.
- Activar la reducción de código de R8 con el DSL que ya trae el proyecto (AGP 9: bloque `optimization { enable = true }` en `release`, reglas en `app/src/main/keepRules/`), con las reglas que hagan falta (kotlinx.serialization y, si existe la Fase 8, Retrofit).
- **Probar el APK release, no solo el debug.** R8 puede romper la lectura del catálogo JSON y la integración con Wikipedia.

#### Configuración local de la firma

Gradle busca `C:\Users\alejo\Documents\llaves\keystore.properties`. Si guardas el archivo en otro lugar, indica su ruta con la variable `GALU_KEYSTORE_PROPERTIES`. Crea el archivo en tu equipo junto a la llave.

```properties
storeFile=galu-release.jks
storePassword=<contraseña del almacén>
keyAlias=galu
keyPassword=<contraseña de la clave>
```

Usa los valores que elegiste en Android Studio. `storeFile` puede ser un nombre relativo al archivo de propiedades. Guarda una segunda copia de la llave y las contraseñas en un lugar seguro. Ejecuta `.\gradlew.bat --no-configuration-cache :app:assembleRelease` y verifica `app/build/outputs/apk/release/app-release.apk` con `apksigner verify --print-certs`. En una máquina sin la configuración de firma, Gradle genera `app-release-unsigned.apk`.

> ⚠ Si se pierde la llave de firma, no se podrá actualizar la app instalada sin desinstalarla, y al desinstalar se borran los datos. Por eso la llave y sus contraseñas se guardan en dos lugares.

### 6. Instalar en el celular del restaurante
- Con cable, usa `adb install -r app-release.apk`. También puedes copiar el APK al celular y abrirlo, permitiendo «instalar apps de origen desconocido».
- Las actualizaciones futuras se instalan **encima** de la versión anterior, subiendo `versionCode` y sin desinstalar, para conservar los datos.
- Si el teléfono tiene una versión firmada con otra llave, Android rechazará la instalación encima. Antes de quitarla, guarda y verifica un respaldo ZIP en un lugar accesible desde la versión release.

## Tests que tienen que existir
- Que todos los tests anteriores sigan pasando.
- El test de migración de ejemplo (`MigrationTestHelper`).
- Si hay emulador disponible, una prueba instrumentada básica que abra la app y recorra las 5 pestañas.

## Criterios de aceptación
- El APK release firmado está instalado en el celular del restaurante.
- Se probó un día completo con el escenario de ESPECIFICACION §11 en ese celular, incluyendo el respaldo y la restauración.
- `fallbackToDestructiveMigration` ya no está en el código y CLAUDE.md lo refleja.
- La llave de firma y las contraseñas están guardadas en dos lugares, fuera de Git.

## Pruebas a mano
- [ ] Recorrer todas las pantallas con la letra al máximo y en modo oscuro.
- [ ] Con el APK release: catálogo de platos, fotos, pedidos, resumen, CSV y respaldo.
- [ ] Instalar una «versión 1.0.1» de prueba encima de la 1.0.0 y comprobar que los datos se conservan.

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 9 (pulido y entrega) siguiendo docs/fases/09-pulido-entrega.md.
No subas llaves de firma ni contraseñas al repositorio; la llave la crearé yo siguiendo tus instrucciones.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
