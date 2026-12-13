# Fase 8 (opcional): Fotos sugeridas desde Wikipedia

**Objetivo:** al crear o editar un plato, poder buscar en internet una foto (y una descripción) del plato boliviano, sin tener que sacarle una foto. Es la parte de la app que «usa APIs». Las fotos propias del restaurante siguen siendo lo principal.

**Requisito previo:** Fase 7 terminada.

**Referencias:** ESPECIFICACION §9 (Wikipedia, con los endpoints verificados) y §6.3 (campo `wiki` del catálogo). CLAUDE.md §7.

## Tareas

### 1. Red
- Agregar el permiso `INTERNET`. No permitir tráfico sin cifrar.
- Agregar Retrofit, OkHttp y el conversor de kotlinx.serialization (versiones estables y compatibles).
- Configurar el cliente:
  - un interceptor que agregue `User-Agent: GaluRestaurante/1.0 (app Android de uso interno)`;
  - timeouts de 15 s.
- `WikipediaApi`:
  - `buscar(q, limit = 8)` → `GET https://es.wikipedia.org/w/rest.php/v1/search/page`;
  - `resumen(key)` → `GET https://es.wikipedia.org/api/rest_v1/page/summary/{key}`, con la clave codificada para URL.
- Los DTO llevan `ignoreUnknownKeys = true` y los campos opcionales son nulos.

### 2. `FotosInternetRepository`
- **`buscar(nombrePlato, wikiKey?)`:**
  - llama a la búsqueda;
  - a las miniaturas que empiezan con `//` les agrega `https:`;
  - descarta los resultados sin miniatura o con «desambiguación» en `description`;
  - si hay `wikiKey`, ese resultado va primero (si no aparece en la búsqueda, se pide con `resumen`).
- **`descargarFoto(key)`:**
  1. Llama a `resumen` y, si `type == "disambiguation"`, devuelve un error.
  2. Toma `thumbnail.source` e intenta primero la versión de 960 px, cambiando `/330px-` por `/960px-`. Si falla, usa la URL original.
  3. Descarga la imagen a `cacheDir` y la pasa por `AlmacenFotos` (como máximo 1024 px, JPEG al 80 %).
  4. Devuelve la ruta y el `extract`.
- Los errores se expresan como un resultado tipado: SinInternet, SinResultados, Desambiguacion o ErrorDesconocido. Nunca se lanzan excepciones hacia la interfaz.

### 3. Interfaz
- En `PlatoEditScreen`, el botón «Buscar foto en internet», habilitado si hay nombre. Abre `BuscarFotoScreen(nombre)`.
- **`BuscarFotoScreen`:**
  - un campo de búsqueda que ya trae el nombre del plato;
  - una grilla de resultados con la miniatura (Coil), el título y la descripción;
  - un estado de carga y los mensajes de error de §9.
- Al elegir un resultado:
  - se descarga, se muestra la vista previa y aparece «Usar esta foto»;
  - si el plato no tiene descripción, la casilla «Usar también la descripción» (con `extract`, hasta 300 caracteres);
  - se vuelve a `PlatoEdit` con la nueva foto, que solo queda guardada cuando el usuario toca «Guardar» (como pasa con la cámara y la galería).
- **Opcional:** después del primer uso (Fase 2), ofrecer «Buscar fotos para los platos elegidos». Va plato por plato, con progreso y la opción de saltar cada uno, y usa el primer resultado válido o el `wiki` del catálogo.

## Tests que tienen que existir
- Parseo de DTO con JSON de ejemplo guardados en `src/test/resources`:
  - una búsqueda con una página de desambiguación y una sin miniatura;
  - un resumen normal;
  - un resumen de tipo `disambiguation`.
- Que la miniatura `//thumb...` quede como `https://thumb...`.
- Que se descarten las páginas de desambiguación y las que no tienen miniatura.
- Que `/330px-` se convierta en `/960px-`.
- `FotosInternetRepository` con un `MockWebServer` (OkHttp): éxito, 404 en la versión de 960 px (se usa la de 330 px) y sin conexión (SinInternet).

## Criterios de aceptación
- «Silpancho», «Salteña» y «Pique macho» traen foto y se guardan en el celular. Se siguen viendo sin internet.
- «Sopa de maní» muestra «Sopa de maní (Bolivia)» como resultado válido y no la página de desambiguación.
- Con el modo avión, aparece «No hay internet. Usa la cámara o la galería.» y la app no se cierra.
- La foto descargada reemplaza a la anterior y el archivo viejo se borra.

## Pruebas a mano
- [ ] Buscar foto para 3 platos del catálogo.
- [ ] Probar con el modo avión.
- [ ] Probar con un nombre inventado («Plato raro 123»): tiene que mostrar «No se encontraron fotos».
- [ ] Después de buscar, salir sin guardar: la foto anterior sigue igual.

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 8 (fotos sugeridas desde Wikipedia) siguiendo docs/fases/08-fotos-wikipedia.md.
A partir de esta fase se permite el permiso INTERNET.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
