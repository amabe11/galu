# CLAUDE.md: Galu, contabilidad de un restaurante (Android)

Reglas del proyecto para Claude Code, que escribe el código de la app. Estas reglas están siempre activas.
- Especificación completa: `docs/ESPECIFICACION.md` (leer las secciones que pida la fase).
- Tareas de cada fase: carpeta `docs/fases/` (índice en §14).
- Responder siempre en español.

## 1. El proyecto
App Android para llevar las cuentas de un restaurante de comida boliviana. Se usa en **un solo celular** y funciona **sin internet**, con los datos guardados en el teléfono.

Registra:
- platos, con foto y precio;
- compras de insumos con unidades bolivianas;
- el cierre del día;
- gastos: insumos, sueldos y otros;
- pedidos que se llevan fuera del local;
- asistencia de los empleados;
- resúmenes por día, semana y mes.

«Galu» y `com.galu.restaurante` son nombres provisionales. Si el proyecto se creó con otro paquete, usar ese.

## 2. Decisiones de negocio (no cambiarlas a menos que el usuario lo pida)
- **Un solo celular:** base de datos local con Room. Sin backend, sin login, sin sincronización y sin Firebase.
- **Ingresos del día = monto del cierre del día.** Ese monto YA incluye lo cobrado en los pedidos de afuera. Los pedidos sirven de control: **nunca** se vuelven a sumar a los ingresos.
- **Los empleados cobran por mes.** Lo que «ganó» un empleado en el día es lo que **cobró en pedidos de afuera** (según `cobradoPorId` y `fechaCobro`). Eso es un ingreso del restaurante, no un gasto. Los sueldos son un gasto **en la fecha en que se pagan**.
- **Insumos:** solo un registro general de compras. **No** hay recetas ni costo por plato.
- **Todo lo que se registra se puede editar.**

## 3. Stack obligatorio
- Kotlin, Jetpack Compose y Material 3, con una sola Activity.
- Navigation Compose estable, con rutas type-safe (`@Serializable`).
- MVVM con flujo de datos en un solo sentido: `Screen` (Composable sin lógica) → `ViewModel` (expone `StateFlow<UiState>` y recibe eventos) → `Repository` → `Dao`.
- Hilt para inyección de dependencias, siempre con **KSP**. kapt está prohibido.
- Room con KSP y consultas que devuelven `Flow`. `exportSchema = true`, con los esquemas en `app/schemas` (plugin de Gradle de Room).
- DataStore Preferences para los ajustes.
- Coil 3 para mostrar imágenes. Photo Picker (`PickVisualMedia`) y cámara (`TakePicture` + `FileProvider`) para obtenerlas.
- Retrofit + OkHttp + kotlinx.serialization, **solo desde la Fase 8**.
- Gráficos dibujados con Compose Canvas, sin librerías de gráficos.
- Tests: JUnit4, kotlinx-coroutines-test, Turbine y Robolectric (con room-testing).
- minSdk 26. compileSdk y targetSdk: los que ya trae el proyecto. Todas las versiones van en `gradle/libs.versions.toml`.

## 4. Estructura de paquetes
```
com/galu/restaurante/
  GaluApp.kt (@HiltAndroidApp)   MainActivity.kt (@AndroidEntryPoint)
  core/
    data/db/        AppDatabase, Converters, SeedDatos (callback onCreate)
    data/files/     AlmacenFotos (copiar, reducir y borrar fotos)
    data/prefs/     AjustesRepository (DataStore)
    data/backup/    GestorRespaldo, ExportadorCsv (Fase 7)
    domain/         Dinero, Fechas, Horas, Unidades, CalculadoraResumen, CalculadoraEmpleado...
    ui/components/  CampoDinero, CampoFecha, CampoHora, SelectorBuscable, SelectorPeriodo,
                    DialogoConfirmacion, EstadoVacio, TarjetaResumen
    ui/theme/
    di/             módulos de Hilt
  feature/
    hoy/  platos/  insumos/  personal/  pedidos/  finanzas/  ajustes/
      data/   Entity, Dao, Repository de la feature
      ui/     Screen, ViewModel, UiState
  navigation/       AppNavHost, rutas, barra inferior
```

## 5. Convenciones
- **Nombres:** el dominio va en español y los sufijos técnicos en inglés. Por ejemplo: `PlatoEntity`, `PlatoDao`, `PlatosRepository`, `PlatoEditViewModel`, `PlatoEditScreen`. Los comentarios se escriben en español.
- **Textos de la interfaz:** en español de Bolivia, guardados en `res/values/strings.xml`.
- **Dinero:**
  - Siempre `Long` en **centavos**. Está prohibido usar `Double` o `Float` para dinero.
  - Se muestra como `Bs 1.234,50`.
  - Al escribir, se acepta `12,5`, `12.50` o `1.234,50`.
  - Formatear y parsear SIEMPRE con `core/domain/Dinero.kt` (ver ESPECIFICACION §5.1).
- **Cantidades de insumos:** `Double`. Se muestran sin ceros de más: `4`, `2,5`.
- **Fechas y horas:**
  - `LocalDate` se guarda como `Long` (epochDay).
  - `LocalTime` se guarda como `Int` (minuto del día).
  - `YearMonth` se guarda como `String`, por ejemplo `"2026-12"`.
  - Los enums se guardan como `String`.
  - Está prohibido `java.util.Date` y `Calendar`.
- **«Hoy» y «ahora»:** siempre desde un `java.time.Clock` inyectado. Nunca llamar `LocalDate.now()` directamente en la lógica; así se puede testear.
- **Semana:** empieza el día que se configura en Ajustes (lunes por defecto). Usar `core/domain/Fechas.kt`.
- **IDs:** `Long` autogenerado. `creadoEn` y `actualizadoEn` se guardan en epoch millis.

## 6. Base de datos
- El esquema está en ESPECIFICACION §4. Hay que respetar los nombres de tablas y columnas.
- Las claves foráneas son `RESTRICT`. Las excepciones son `pedido_items.pedidoId` (`CASCADE`) e `insumos.unidadPreferidaId` (`SET NULL`). Las columnas de fecha y las claves foráneas llevan índice.
- Platos, insumos, unidades, empleados y clientes que ya tienen historial **no se borran: se desactivan** (`activo = false`). El repositorio revisa el historial antes de borrar (ESPECIFICACION §4.4).
- Los registros (compras, pedidos, cierres, pagos, asistencias y otros gastos) se borran con confirmación y un Snackbar «Deshacer».
- **Migraciones obligatorias desde la Fase 9.** El esquema inicial de producción es la versión 1. Todo cambio de esquema sube `version` y lleva `AutoMigration` o `Migration`, con su test.
- La app conserva la base cuando falta una migración. Las migraciones deben preservar los datos del usuario.

## 7. Fotos y permisos
- Las fotos se copian a `filesDir/fotos/` con el nombre `plato_<id>_<timestamp>.jpg`:
  - el lado mayor queda en 1024 px o menos y se guardan en JPEG al 80 %;
  - se corrige la orientación con EXIF (`androidx.exifinterface`);
  - al reemplazar o quitar una foto, se borra el archivo anterior.
- En la base de datos solo se guarda la ruta, **nunca** la imagen.
- **No declarar el permiso `CAMERA`.** El intent `TakePicture` no lo necesita; si se declara, Android lo vuelve obligatorio.
- El Photo Picker no necesita permisos. No pedir permisos de almacenamiento.
- `INTERNET` se agrega recién en la Fase 8.
- `FileProvider` usa la autoridad `${applicationId}.fileprovider` y el archivo `res/xml/file_paths.xml`.

## 8. Interfaz
- Material 3 con un tema cálido y buen contraste, sin dynamic color, y con modo oscuro.
- Los usuarios no son técnicos: textos simples, botones de al menos 48 dp y montos grandes.
- **Formularios:**
  - la fecha por defecto es hoy;
  - los montos usan teclado decimal;
  - los campos obligatorios se validan con mensajes claros;
  - el botón «Guardar» está fijo abajo.
- Las listas vacías muestran `EstadoVacio`: un mensaje y un botón para agregar.
- Usar APIs actuales: `rememberLauncherForActivityResult` (nunca `startActivityForResult` ni `onActivityResult`), `collectAsStateWithLifecycle`, `LazyColumn` y `LazyVerticalGrid` con `key`.
- Íconos: elegir una sola fuente (Material Symbols como vector drawables, o `material-icons-extended`) y usarla en todo el proyecto.

## 9. Comandos (Windows, PowerShell, en la raíz del proyecto)
- Tests unitarios (incluye Robolectric): `.\gradlew.bat testDebugUnitTest`
- Compilar: `.\gradlew.bat assembleDebug`
- Las dos cosas juntas: `.\gradlew.bat testDebugUnitTest assembleDebug`
- Instalar en el emulador o en el celular conectado: `.\gradlew.bat installDebug`
- Lint (opcional): `.\gradlew.bat lintDebug`

Proyecto en `C:\Users\alejo\Documents\galu-app`. `JAVA_HOME` apunta a un JDK 25 y compila bien. Si `gradlew` falla por la versión de Java, usar en esa terminal `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`. Si Robolectric no soporta el compileSdk del proyecto, fijar `@Config(sdk = [<el mayor soportado>])` o crear `robolectric.properties`.

## 10. Forma de trabajar
1. Trabajar **una sola fase a la vez**, la que indique el usuario (`docs/fases/NN-*.md`). No adelantar trabajo de otras fases.
2. Antes de escribir código, mostrar un plan corto con los archivos que se van a crear o modificar, y esperar la aprobación.
3. Compilar después de cada parte importante. Al final, `.\gradlew.bat testDebugUnitTest assembleDebug` tiene que pasar sin errores.
4. Escribir tests para toda la lógica de cálculo (dinero, fechas, horas, unidades, totales, resúmenes) y para las consultas propias de los DAO (Robolectric con Room en memoria).
5. Al terminar, entregar:
   - un resumen de los cambios;
   - los pasos para probar a mano, según los criterios de aceptación de la fase;
   - las decisiones tomadas que no estaban en la especificación.
6. Si algo de la especificación es ambiguo o se contradice, preguntar. No inventar.
7. Al terminar una fase, actualizar §15 de este archivo.
8. Hacer commit y push solo cuando el usuario lo pida. Antes del push, revisar que no se suba nada de lo prohibido en §12.

## 11. Definición de «terminado» (para cada fase)
- [ ] `.\gradlew.bat testDebugUnitTest assembleDebug` pasa sin errores.
- [ ] Se cumplen los criterios de aceptación de la fase.
- [ ] No quedan `TODO` importantes ni código sin usar, y no aparecen advertencias nuevas que se puedan evitar.
- [ ] Los textos están en español, los montos pasan por `Dinero` y las fechas por `Fechas`.
- [ ] No hay lógica de negocio dentro de los Composables.
- [ ] §15 de este archivo está actualizado.

## 12. Prohibido
- Cambiar las versiones de AGP, Kotlin o Gradle, o la forma en que se aplican los plugins, salvo que haga falta por compatibilidad. En ese caso, explicar por qué. Si el proyecto usa AGP 9 o posterior (con Kotlin integrado), no agregar el plugin `org.jetbrains.kotlin.android`.
- Usar kapt, `java.util.Date`, `Double` para dinero, imágenes guardadas como BLOB, `GlobalScope`, `runBlocking` en el código de la app, o `allowMainThreadQueries` fuera de los tests.
- Agregar backend, login, Firebase, analítica o anuncios.
- Borrar o reescribir datos del usuario sin que lo pida.
- Subir al repositorio llaves de firma (`*.jks`, `*.keystore`) o `keystore.properties`. El repositorio (https://github.com/amabe11/galu) es **público**: tampoco se suben contraseñas, respaldos ZIP, CSV exportados ni datos reales del restaurante.

## 13. Archivos de referencia
- `docs/ESPECIFICACION.md`: pantallas y bocetos (§3), modelo de datos (§4), reglas y cálculos (§5), datos iniciales (§6), ajustes (§7), respaldo y CSV (§8), Wikipedia (§9), escenario de prueba con los valores esperados (§11).

## 14. Fases
| # | Archivo | Tema |
|---|---|---|
| 0 | `docs/fases/00-entorno.md` | Preparar el entorno (hecha) |
| 1 | `docs/fases/01-base.md` | Dependencias, navegación, base de datos completa y utilidades |
| 2 | `docs/fases/02-platos.md` | Platos con foto y precio, catálogo boliviano |
| 3 | `docs/fases/03-insumos-compras.md` | Insumos, unidades y compras |
| 4 | `docs/fases/04-personal.md` | Empleados, asistencia y pagos de sueldo |
| 5 | `docs/fases/05-pedidos.md` | Pedidos de afuera y clientes |
| 6 | `docs/fases/06-finanzas-hoy.md` | Cierre del día, gastos, resúmenes y pantalla Hoy |
| 7 | `docs/fases/07-respaldo-exportacion.md` | Respaldo, restauración y CSV |
| 8 | `docs/fases/08-fotos-wikipedia.md` | Fotos sugeridas desde Wikipedia (opcional) |
| 9 | `docs/fases/09-pulido-entrega.md` | Pulido, migraciones obligatorias y APK final |

## 15. Estado del proyecto
- Fases terminadas:
  - 0 (entorno: AGP 9.5.3, Gradle 9.6.0, compileSdk 37, proyecto en `galu-app`).
  - 1 (base: dependencias, tema, navegación, base de datos v1 con datos iniciales, dominio, componentes y ajustes).
  - 2 (platos: lista, edición con fotos de galería y cámara, primer uso con el catálogo).
  - 3 (insumos, unidades y compras: Gastos › Insumos, formulario de compra, catálogo con historial de precios y unidades).
  - 4 (personal: asistencia diaria con «¿Quién vino?», empleados, detalle mensual con saldo, pagos de sueldo y Gastos › Sueldos).
  - 5 (pedidos de afuera: lista con filtros y acciones rápidas, formulario con platos o total rápido, clientes con deuda, pedidos en Asistencia y en el detalle del empleado).
  - 6 (finanzas y Hoy: cierre del día, Ingresos, Gastos › Otros, Resumen semanal y mensual con gráfico, detalle del día, pantalla Hoy, Ajustes y datos de prueba en debug).
  - 7 (respaldo automático de Android, ZIP manual, restauración, recordatorio en Hoy y exportación a CSV).
  - 8 (búsqueda de fotos en Wikipedia desde Platos, vista previa y descripción opcional).
- Fase actual: 9. Pulido y protección de datos implementados. Quedan pendientes la firma definitiva y la puesta en servicio en el celular del restaurante.
- ¿Ya se usa la app con datos reales?: no.
- Notas:
  - AGP 9.5.3 trae **Kotlin 2.2.10**. Las bibliotecas que en su versión más nueva exigen Kotlin 2.3 o más quedaron en su última versión compatible: Hilt 2.59.2, kotlinx-serialization-json 1.9.0 y Coil 3.3.0. KSP 2.3.15 funciona. Antes de subir una versión, revisar qué `kotlin-stdlib` pide.
  - Íconos: `material-icons-extended` 1.7.8 en todo el proyecto.
  - Robolectric 4.18.1 corre con el SDK 37 sin configuración extra.
  - El `Clock` llega a los Composables mediante `core/ui/LocalClock` (lo provee `MainActivity`).
  - `Fechas` usa nombres de días y meses propios (sin el punto de «dic.» que agrega Java).
  - `Fechas.semanasDelMes` recorta las semanas a los días del mes.
  - Búsquedas sin distinguir mayúsculas ni tildes: `core/domain/Textos`.
  - `SelectorPeriodo` usa la lógica de `core/domain/Periodo`.
  - Snackbar global: los ViewModel publican en `core/ui/Mensajes` (inyectable) y `AppNavHost` lo muestra. Sirve para «Guardado» después de volver atrás.
  - Resultados comunes: `core/data/ResultadoGuardado` (con `NombreRepetido`) y `core/data/ResultadoBorrado`.
  - Para volver atrás, usar `volverDesde(entrada)` en `AppNavHost`: solo actúa si la pantalla está visible, así un doble toque no saca la pestaña.
  - Fotos: una foto elegida queda «pendiente» hasta guardar. La anterior se borra al guardar, y la pendiente al salir sin guardar (mediante el `CoroutineScope` `@AlcanceApp`). Las fotos de platos nuevos se guardan como `plato_nuevo_*` y se renombran con el id al guardar.
  - Búsquedas de platos y clientes en memoria con `Textos` (sin tildes). `PlatoDao.buscar` se borró en la Fase 5.
  - Tests: `prueba/MainDispatcherRule` y `prueba/Prueba.kt` (base en memoria y reloj fijo). En Windows, cerrar los streams en los tests, porque un archivo abierto no se puede renombrar.
  - El selector de fotos del emulador se traba desde la segunda vez que se abre (problema del emulador, no de la app).
  - Snackbar con botón: `Mensajes.mostrarConAccion` con `AccionMensaje`. La acción corre en `@AlcanceApp`, así «Deshacer» funciona aunque la pantalla ya se haya cerrado. Ejemplo: `feature/insumos/ui/BorrarCompra.kt`. Usar el mismo patrón para los demás registros (pagos, pedidos, cierres…).
  - Componentes de formulario: `BarraGuardar`, `FilaInterruptor` y `MenuBorrar` en `core/ui/components/Formularios.kt`. `CampoConSugerencias` para texto libre con sugerencias (proveedor, categoría). `SelectorBuscable` es para elegir de una lista.
  - `core/data/TotalPorDia` lo devuelve `CompraInsumoDao.totalPorDiaEntre`; sirve para los resúmenes de la Fase 6.
  - Los precios por unidad base se calculan al mostrar, con el factor actual de la unidad: si se edita el factor, cambian también los de compras viejas.
  - `Unidades.parsearCantidad`: con un solo punto, el punto es decimal («0.46»). Es distinto de `Dinero.parsear`.
  - `InsumoDao.buscar` existe y tiene test, pero las pantallas filtran en memoria con `Textos`.
  - Tests: `prueba/DatosInsumos.kt` crea unidades, insumos y compras de prueba; `prueba/DatosPersonal.kt`, empleados, asistencias y pagos.
  - `PagoEmpleadoDao.totalPorDiaEntre` es para los resúmenes de la Fase 6 (todavía sin repositorio que lo use).
  - `CampoFecha` acepta una fecha nula con `onQuitar` (fecha opcional). `SelectorMes` elige un mes con tope (`maximo`). `ALFA_INACTIVO` está en `core/ui/Estilos.kt`.
  - En modo Día o Mes, `SelectorPeriodo` no usa `primerDiaSemana`: Asistencia, Sueldos y el detalle del empleado pasan `DayOfWeek.MONDAY`.
  - Asistencia: las horas se guardan al elegirlas (sin botón «Guardar»). `AsistenciaDao.insertarNuevas` usa IGNORE para no repetir (empleado, fecha); `insertar` sí falla, y lo usa «Deshacer».
  - Pedidos: un solo `PedidoDao` (pedido + ítems en una transacción). `PedidoDao.cobradoEnFecha` y `cobradoPorDiaEntre` son para la Fase 6, solo como control: lo cobrado en pedidos **nunca** se suma a los ingresos.
  - Estados de un pedido (por entregar, vajilla por recoger, por cobrar) y totales: `core/domain/CalculadoraPedido`.
  - Selectores de empleado: `OpcionEmpleado` y `opcionesEmpleado` (primero «Sin indicar», luego los que vinieron ese día y después los demás).
  - `PedidosScreen` sirve también para «Pedidos de X» (desde Personal): lee `empleadoId` y `fecha` del `SavedStateHandle`. `DIAS_FUTUROS_PEDIDOS` = 7.
  - Componentes nuevos: `FilaCasilla` (casilla con texto) en `Formularios.kt` y `core/ui/marcarTelefono`.
  - Tests: `prueba/DatosPedidos.kt` crea platos, clientes y pedidos de prueba.
  - Resúmenes: `core/domain/CalculadoraResumen` (cálculo puro) y `feature/finanzas/data/ResumenRepository.resumen(desde, hasta)`, que combina cierres, compras, pagos, otros gastos y pedidos cobrados. Hoy, Ingresos, Resumen y el detalle del día lo usan.
  - Cierres: uno por día (índice único). `CierresRepository.guardar(id, …)` mueve el cierre si cambia la fecha y `CierreDiarioDao.insertarOActualizar` evita duplicados. En el formulario, cambiar a un día con cierre carga ese cierre.
  - Saltos entre pestañas: `core/ui/Atajos` (singleton) guarda un pedido pendiente (filtro de Pedidos, fecha de Asistencia, semana del Resumen) y el ViewModel de destino lo aplica y lo consume. La pestaña elegida de Personal y Finanzas vive en `PersonalViewModel` y `FinanzasViewModel` (SavedStateHandle).
  - Ajustes (solo debug): `core/data/demo/DatosPrueba` carga 5 semanas con semilla fija (marca a sus empleados con la nota «Dato de prueba» para no repetir) y borra todo con `clearAllTables` + `SeedDatos.insertar`. Se ocultan con `BuildConfig.DEBUG`.
  - `CampoConSugerencias` acepta `error` y `ayuda`. `GraficoBarras` (Canvas) está en `feature/finanzas/ui`.
  - Tests: `prueba/DatosFinanzas.kt` (`cierre`, `gastoOtro`, `escenarioDosDias` con los días 1 y 2 de §11, `resumenRepository(reloj)`) y `relojEn(fecha)` en `Prueba.kt`.
  - Respaldo: `core/data/backup/GestorRespaldo` guarda la base, las fotos de platos y el DataStore. El ZIP lleva la fecha del respaldo en las preferencias. La restauración valida primero la copia temporal, adapta las rutas de fotos al dispositivo y usa un proceso aparte para reemplazar los archivos con Room y DataStore cerrados. Si el reemplazo se interrumpe, se recuperan los archivos originales al abrir la app.
  - CSV: `ExportadorCsv` genera el formato para Excel en español. En pedidos con varios ítems, se escribe el importe total y lo cobrado solo en la primera fila para que se puedan sumar las columnas. Ajustes permite elegir semana o mes para el resumen y un rango de fechas para el detalle.
  - Verificación de la Fase 7: 273 tests y APK debug. En el emulador se guardó un ZIP con una foto, se desinstaló y reinstaló una copia de prueba y se verificó la recuperación de los datos y la foto. Se comprobó el recordatorio y el CSV semanal guardado en Descargas.
  - Fotos de Wikipedia: `FotosInternetRepository` usa Retrofit y el mismo cliente HTTPS de OkHttp que Coil. Prioriza la clave del catálogo, admite miniaturas de `thumb.wikimedia.org` y `upload.wikimedia.org`, y usa el tamaño original si falla la descarga de 960 px.
  - La vista previa se transfiere al borrador del plato. Guardar confirma el cambio y reemplaza el archivo anterior. Salir sin guardar descarta la foto nueva. La búsqueda se hace plato por plato.
  - Verificación de la Fase 8: 281 tests y APK debug. En el emulador se comprobó la búsqueda, el guardado local, el aviso en modo avión y el descarte de una foto sin cambiar la anterior.
  - Fase 9: ícono adaptativo de Galu, ayuda y versión en Ajustes, presentaciones adaptadas a letra grande, tamaño de imagen según el espacio visible y StrictMode en debug.
  - El esquema Room de producción empieza en la versión 1. Las pruebas de instrumentación abren ese esquema y verifican que los datos sobrevivan a un intento con una versión incompatible.
  - Release 1.0.0 con R8 y configuración de firma externa. Los pasos de firma y actualización están en `docs/fases/09-pulido-entrega.md`.
  - Verificación de la Fase 9: 281 tests unitarios y 3 instrumentados. En el emulador se probó la release con datos de prueba, la restauración del ZIP, el guardado de una foto de Wikipedia y la exportación del resumen en CSV. La actualización de prueba de 1.0.0 a 1.0.1 conservó los registros y la foto. Se revisó el editor con letra al 200 % y modo oscuro.
