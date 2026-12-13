# Fase 2: Platos (el menú)

**Objetivo:** manejar los platos que se sirven, con foto, categoría y precio, todo editable. El primer uso ofrece el catálogo de platos bolivianos.

**Requisito previo:** Fase 1 terminada.

**Referencias:** ESPECIFICACION §3.2 (pantallas), §4.2 (`platos`), §4.4 (borrar o desactivar), §6.3 (catálogo) y §7 (`onboarding_platos_hecho`). CLAUDE.md §7 (fotos y permisos).

## Tareas

### 1. Datos
- `PlatoDao`:
  - `observar(incluirInactivos)`, ordenado por categoría y nombre;
  - `observarPorId`, `buscar(texto)` y `categorias()` (distintas);
  - `existeNombre(nombre, excluirId)`, sin distinguir mayúsculas;
  - `contarUsosEnPedidos(platoId)`, que cuenta las filas en `pedido_items`.
- `PlatosRepository`:
  - `guardar`: inserta o actualiza, pone `actualizadoEn` y valida que el nombre no se repita;
  - `cambiarFoto(uri)`, `quitarFoto`, `desactivar` y `activar`;
  - `borrar`: si el plato tiene usos, devuelve `ResultadoBorrado.TieneHistorial`;
  - `crearDesdeCatalogo(lista con precios)`.

### 2. Fotos (`core/data/files/AlmacenFotos`)
- `guardarDesdeUri(uri, platoId): String`:
  - lee la imagen con `inSampleSize`;
  - corrige la orientación con EXIF (`androidx.exifinterface`);
  - la reduce para que el lado mayor quede en 1024 px o menos;
  - la guarda en JPEG al 80 % en `filesDir/fotos/plato_<id>_<timestamp>.jpg`;
  - devuelve la ruta. Todo esto corre en `Dispatchers.IO`.
- `borrar(ruta)`.
- `calcularTamano(ancho, alto, maximo)`: función pura que se puede testear.
- **Cámara:**
  - `crearUriTemporal()` crea el archivo en `cacheDir/camara/` mediante el `FileProvider` (declarado en el manifest, con `res/xml/file_paths.xml` y `<cache-path name="camara" path="camara/"/>`);
  - cuando `TakePicture` termina bien, se llama a `guardarDesdeUri` y se borra el archivo temporal.
- **No** declarar el permiso CAMERA.

### 3. `PlatosScreen` (pestaña Platos)
- Grilla de 2 columnas (`LazyVerticalGrid`) con tarjetas que muestran:
  - la foto, o un ícono de plato si no tiene;
  - el nombre;
  - el precio, o «Sin precio» con el color de aviso si vale 0.
- Chips de categoría para filtrar y búsqueda en la barra de arriba.
- Interruptor «Mostrar inactivos»: los inactivos se ven en gris.
- Si hay platos sin precio, un aviso «N platos sin precio» que, al tocarlo, filtra esos platos.
- Botón flotante «+» → `PlatoEdit()`. Al tocar una tarjeta → `PlatoEdit(id)`.
- Menú ⋮ → «Agregar desde catálogo boliviano», que abre el primer uso y muestra solo los platos que todavía no existen.

### 4. `PlatoEditScreen`
- Arriba, la foto grande con los botones «Galería» (`PickVisualMedia`), «Cámara» (`TakePicture`) y «Quitar».
- Campos:
  - nombre (obligatorio, único);
  - categoría (`SelectorBuscable` con las categorías existentes más las sugeridas: Almuerzos, Sopas, Platos, Desayunos y masitas, Antojitos, Bebidas, Postres);
  - precio (`CampoDinero`, obligatorio y mayor que 0);
  - descripción (opcional, de varias líneas);
  - interruptor «Activo».
- «Guardar» abajo. En el menú ⋮, «Borrar», con confirmación. Si el plato tiene historial, se muestra el mensaje «Este plato está en pedidos; solo se puede desactivar» con el botón «Desactivar».
- Si el nombre está repetido: «Ya existe un plato con ese nombre».
- Al cambiar o quitar la foto, se borra el archivo anterior, pero solo después de guardar. Si el usuario sale sin guardar, se borra la foto nueva que no se usó.

### 5. Primer uso (`OnboardingPlatosScreen`)
- Se muestra en la pestaña Platos cuando no hay ningún plato y `onboarding_platos_hecho` es `false`.
- **Paso 1:** el catálogo agrupado por categoría, con casillas y la opción «Elegir todos» en cada categoría.
- **Paso 2:** la lista de los platos elegidos, cada uno con un `CampoDinero` para el precio. Se puede dejar vacío y entonces el precio queda en 0 («Sin precio»).
- «Guardar» crea los platos y marca `onboarding_platos_hecho = true`. «Omitir» solo marca el ajuste como hecho.

## Tests que tienen que existir
- `PlatoDao` (Robolectric):
  - `buscar`, `categorias` y `existeNombre`, sin distinguir mayúsculas;
  - `contarUsosEnPedidos`: insertar en el test un `pedido_items` que use el plato.
- `PlatosRepository`:
  - borrar un plato que tiene usos devuelve `TieneHistorial` y el plato sigue existiendo;
  - borrar un plato sin usos lo elimina;
  - un nombre repetido da error.
- `AlmacenFotos.calcularTamano`: 3000×2000 da 1024×683; 800×600 queda igual; 1000×3000 da 341×1024.
- ViewModel de edición: no se puede guardar con nombre vacío ni con precio 0 (salvo los platos del primer uso).

## Criterios de aceptación
- Se crea un plato con foto de la galería y otro con foto de la cámara.
- Se cambia el precio. Después de cerrar la app por completo y volver a abrirla, las fotos y los precios siguen ahí.
- Al cambiar una foto, el archivo anterior desaparece de `filesDir/fotos/` (verificarlo con el Device Explorer o con un test).
- En el primer uso, al elegir 5 platos y poner precio a 3, se crean los 5 y 2 de ellos muestran «Sin precio».
- Un plato con pedidos no se puede borrar, solo desactivar (cubierto por el test; en la Fase 5 se prueba en la app).

## Pruebas a mano
- [ ] Primer uso: elegir platos, poner precios y guardar.
- [ ] Agregar un plato nuevo con una foto sacada con la cámara.
- [ ] Cambiar la foto por una de la galería y luego quitarla.
- [ ] Buscar «silp» y filtrar por la categoría «Sopas».
- [ ] Desactivar un plato y verlo en gris con «Mostrar inactivos».
- [ ] Girar la pantalla mientras se edita: no se pierde lo escrito.

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 2 (platos) siguiendo docs/fases/02-platos.md.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
