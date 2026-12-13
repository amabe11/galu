# Fase 0: Preparar el entorno (hecha)

**Objetivo:** dejar listos Android Studio, el proyecto vacío, Gradle funcionando desde la terminal, Git con GitHub y Claude Code. En esta fase todavía no se escribe código de la app.

**Estado:** hecha el 13/12/2026. El proyecto se creó en `C:\Users\alejo\Documents\galu-app` con Android Studio (plantilla Empty Activity):
- paquete `com.galu.restaurante`, minSdk 26, compileSdk y targetSdk 37;
- AGP 9.5.3 (con Kotlin integrado), plugin de Compose de Kotlin 2.2.10 y Gradle 9.6.0;
- repositorio en GitHub: https://github.com/amabe11/galu (**público**).

## Lo que quedó configurado
1. **Android Studio**, con el SDK y un emulador o un celular con «Depuración USB».
2. **Java para la terminal:** `JAVA_HOME` apunta a un JDK 25 (Eclipse Adoptium). Si alguna vez Gradle falla por la versión de Java (por ejemplo, «Unsupported class file major version»), usa el Java de Android Studio solo en esa terminal:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   ```
3. **Git:** `.gitignore` con `*.jks`, `*.keystore` y `keystore.properties`; rama `main` conectada a `origin` (GitHub).
4. **Claude Code** abierto en `C:\Users\alejo\Documents\galu-app`. Lee `CLAUDE.md` solo, porque está en la carpeta del proyecto.

## Lista de comprobación
- [ ] «Hello Android!» corre en el emulador o en el celular.
- [ ] `.\gradlew.bat assembleDebug` funciona en PowerShell.
- [ ] El primer commit está en GitHub.
- [ ] Claude Code abre en la carpeta `galu-app`.

## Cómo seguir (vale para todas las fases)
1. Abre `claude` en `C:\Users\alejo\Documents\galu-app` y pide la fase con la frase que está al final de cada archivo de `docs/fases/`.
2. Revisa el plan que te muestra y apruébalo, o pídele cambios.
3. Cuando termine, prueba la app con la lista de pruebas de esa fase (`.\gradlew.bat installDebug` o ▶ en Android Studio).
4. Pide el commit y el push: «haz commit y push de la Fase N». Claude Code solo los hace cuando se lo pides.
5. Antes de pasar a la siguiente fase, usa `/clear` para empezar con el contexto limpio (las reglas de `CLAUDE.md` se vuelven a cargar solas).
6. Si algo salió mal:
   - usa `/rewind` dentro de Claude Code para volver a un punto anterior de la conversación y del código;
   - o vuelve al último commit con Git (pídeselo a Claude Code y revisa qué se va a descartar antes de confirmar).

**Importante:** no uses la app con datos reales hasta terminar la Fase 7 (respaldo). Antes de eso, un cambio en la base de datos puede borrar todo. Y como el repositorio es público, nunca subas respaldos, CSV, llaves de firma ni contraseñas.

Siguiente: `docs/fases/01-base.md`.
