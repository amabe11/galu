# Fase 1: Base del proyecto

**Objetivo:** dejar listo el esqueleto completo de la app:
- dependencias, tema y navegación con todas las pestañas (por ahora vacías);
- base de datos con **todas** las tablas y sus datos iniciales;
- utilidades de dominio con tests;
- componentes de interfaz que se reutilizan.

Las funciones de cada pestaña se hacen en las fases siguientes.

**Requisito previo:** Fase 0 terminada (el proyecto vacío compila).

**Referencias:** ESPECIFICACION §3 (navegación), §4 (modelo de datos), §5.1 a §5.4 (dinero, fechas, horas, unidades), §6 (datos iniciales) y §7 (ajustes).

## Tareas
Compilar al terminar cada bloque.

### 1. Dependencias (en `gradle/libs.versions.toml`)
- **Bibliotecas:**
  - Room: runtime, ktx y compiler (con KSP), más el plugin de Gradle de Room con `room { schemaDirectory("$projectDir/schemas") }`;
  - Hilt: android y compiler (con KSP), más el artefacto de AndroidX que trae `hiltViewModel()` para Compose (según la versión, `hilt-lifecycle-viewmodel-compose` o `hilt-navigation-compose`);
  - Navigation Compose, kotlinx-serialization (plugin y `kotlinx-serialization-json`), `lifecycle-runtime-compose`, DataStore Preferences, Coil 3 (`coil-compose`) y coroutines.
- **Tests:** junit, kotlinx-coroutines-test, turbine, robolectric, `androidx.test:core`, `androidx.room:room-testing`.
- En `testOptions`, poner `unitTests.isIncludeAndroidResources = true`.
- Activar `buildFeatures { buildConfig = true }`.
- **Versiones:**
  - usar las estables más recientes que sean compatibles con el Kotlin y el AGP que ya trae el proyecto;
  - KSP tiene que ser compatible con la versión de Kotlin;
  - no cambiar AGP ni Kotlin;
  - con AGP 9 o posterior, no agregar `org.jetbrains.kotlin.android`.

### 2. Aplicación
- `GaluApp : Application` con `@HiltAndroidApp`, registrada en el manifest.
- `MainActivity` con `@AndroidEntryPoint`.
- Un módulo de Hilt que provea `Clock.systemDefaultZone()`, para que toda la lógica use el `Clock` inyectado.

### 3. Tema (`core/ui/theme`)
- Paleta cálida: primario rojo ladrillo o terracota, secundario mostaza, fondos color crema.
- Un esquema oscuro equivalente y sin dynamic color.
- Textos fáciles de leer: `bodyLarge` de 16 sp o más, y los montos en `titleLarge` o `headlineSmall`.

### 4. Navegación (`navigation/`)
- `Scaffold` con una `NavigationBar` de 5 destinos: **Hoy, Pedidos, Finanzas, Personal, Platos**, cada uno con su ícono.
- Rutas type-safe con `@Serializable`. Al cambiar de pestaña se guarda y se recupera el estado (`saveState`/`restoreState`).
- **Finanzas:** pestañas de arriba **Resumen · Ingresos · Gastos**. Dentro de Gastos, un selector segmentado **Insumos · Sueldos · Otros**.
- **Personal:** pestañas de arriba **Asistencia · Empleados**.
- Todo lo que todavía no está implementado muestra `EstadoVacio` con el texto «Disponible en la Fase N». Fases: Hoy 6, Pedidos 5, Resumen/Ingresos/Otros 6, Insumos 3, Sueldos 4, Asistencia/Empleados 4, Platos 2.
- En Hoy, el botón ⚙ abre `AjustesScreen` (por ahora vacía).

### 5. Base de datos (`core/data/db` y `feature/*/data`)
- Todas las entidades de ESPECIFICACION §4.2, con sus enums (§4.3), índices y claves foráneas.
- `Converters` para `LocalDate`↔`Long` (epochDay), `LocalTime`↔`Int` (minuto del día), `YearMonth`↔`String` y enums↔`String`.
- `AppDatabase`: archivo `galu.db`, versión 1, `exportSchema = true` y, por ahora, `fallbackToDestructiveMigration(dropAllTables = true)` (ver CLAUDE.md §6).
- Un DAO por tabla, con lo básico: insertar, actualizar, borrar, obtener por id y observar todos. Las consultas especiales se agregan en cada fase.
- `DatabaseModule` de Hilt que provea la base de datos y todos los DAO.

### 6. Datos iniciales
- `SeedDatos` en `RoomDatabase.Callback.onCreate`. Corre una sola vez, al crear la base de datos, e inserta con `execSQL`:
  - las 20 unidades de medida de §6.1, con `predefinida = 1` y `activo = 1`;
  - los 53 insumos de §6.2, con la unidad preferida buscada por abreviatura mediante una subconsulta.
- `app/src/main/assets/platos_bolivianos.json` con el contenido exacto de §6.3. **No** se inserta en la base de datos.
- `CatalogoPlatosBolivianos`, que lee ese JSON con kotlinx.serialization y devuelve `List<PlatoCatalogo(nombre, categoria, wiki?)>`.

### 7. Dominio (`core/domain`, funciones puras)
- `Dinero`: `formatear`, `formatearSinSimbolo` y `parsear`, con las reglas y ejemplos exactos de §5.1.
- `Fechas`: `inicioSemana`, `finSemana`, `diasDeLaSemana`, `diasDelMes`, `semanasDelMes` y los formatos en español de §5.2.
- `Horas`: `minutosTrabajados` y `formatearDuracion` (§5.3).
- `Unidades`: `cantidadEnBase`, `precioPorUnidad`, `precioPorBase` y `abreviaturaBase(tipo)` (§5.4).

### 8. Componentes que se reutilizan (`core/ui/components`)
- `CampoDinero`: `TextField` con teclado decimal y prefijo «Bs». Valida con `Dinero.parsear` y devuelve `Long?`.
- `CampoFecha`: abre un `DatePickerDialog` de Material 3. Un parámetro decide si se permiten fechas futuras y hasta cuántos días.
- `CampoHora`: `TimePicker` de Material 3 dentro de un diálogo, con un botón «Ahora» que usa el `Clock`.
- `SelectorBuscable<T>`: campo con lista filtrable y la opción «Crear «texto»».
- `SelectorPeriodo`: «◀ etiqueta ▶» y 📅, en modo Día, Semana o Mes.
- `DialogoConfirmacion`, `EstadoVacio` y `TarjetaResumen` (título, monto grande y subtítulo).

### 9. Ajustes (`core/data/prefs`)
- `AjustesRepository` con las claves de §7: cada una se expone como `Flow` y tiene su función para guardar.

## Tests que tienen que existir
- `DineroTest`: todos los ejemplos de §5.1, tanto de formatear como de parsear.
- `FechasTest`:
  - inicio de semana cuando la semana empieza en lunes y cuando empieza en domingo;
  - días del mes, incluido febrero;
  - formatos: «Domingo 13 de diciembre» para el 2026-12-13, y el rango de semana que cruza de mes.
- `HorasTest`: 08:00–16:00 da 480; 18:00–01:30 da 450 (cruza la medianoche); con un valor nulo da nulo; 450 se formatea como «7 h 30 min».
- `UnidadesTest`: 4 qq a 60000 centavos da 15000 por qq y 326 por kg; 5 qq da 12000 y 261.
- `SeedDatosTest` (Robolectric con Room en memoria y el callback): 20 unidades, 53 insumos, el quintal con factor 46.0, y la papa con unidad preferida «qq».
- `CatalogoPlatosTest`: el JSON carga 51 platos, sin nombres repetidos, y 4 tienen `wiki`.

## Criterios de aceptación
- La app abre en «Hoy». La barra inferior tiene 5 pestañas que navegan y conservan su estado.
- Las sub-pestañas de Finanzas (incluido el selector de Gastos) y de Personal se ven, con su texto «Disponible en la Fase N».
- ⚙ abre Ajustes.
- `.\gradlew.bat testDebugUnitTest assembleDebug` pasa sin errores con todos los tests de arriba.
- Se generó `app/schemas/.../1.json`.

## Pruebas a mano
- [ ] Abrir la app y tocar cada pestaña y cada sub-pestaña.
- [ ] Girar la pantalla: la pestaña elegida se mantiene.
- [ ] Activar el modo oscuro del celular: el tema cambia y todo sigue legible.

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 1 (base del proyecto) siguiendo docs/fases/01-base.md.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
