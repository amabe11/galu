# Fase 3: Insumos, unidades y compras

**Objetivo:** registrar las compras de insumos (por ejemplo, «el sábado se compraron 4 quintales de papa a Bs 600») con fecha, cantidad, unidad boliviana y precio, todo editable. También hay que manejar el catálogo de insumos y las unidades de medida, y mostrar el historial de precios.

**Requisito previo:** Fase 2 terminada.

**Referencias:** ESPECIFICACION §4.2 (`unidades_medida`, `insumos`, `compras_insumo`), §4.4, §5.4 (unidades y precios), §5.12 (validaciones) y §6.1–6.2 (datos iniciales).

## Tareas

### 1. Datos
- `UnidadMedidaDao`: `observarActivas`, `observarTodas`, `contarUsos(unidadId)` y `existeNombreOAbreviatura`.
- `InsumoDao`:
  - `observar(incluirInactivos)`, junto con la **última compra** de cada insumo (subconsulta o consulta aparte);
  - `buscar(texto)`, `existeNombre` y `contarCompras(insumoId)`.
- `CompraInsumoDao`:
  - `observarEntre(desde, hasta)`: devuelve `CompraDetalle`, con JOIN a insumo y unidad, ordenado por fecha descendente;
  - `totalPorDiaEntre(desde, hasta)`;
  - `totalEntre(desde, hasta)`;
  - `ultimaCompraDe(insumoId)` y `historialDe(insumoId)`;
  - `proveedores()` (valores distintos que no sean nulos).
- Repositorios: `UnidadesRepository`, `InsumosRepository` y `ComprasRepository`. Este último guarda, borra (con la posibilidad de deshacer, volviendo a insertar el mismo id) y calcula los precios con `core/domain/Unidades`.

### 2. Finanzas › Gastos › Insumos (`ComprasScreen`)
- `SelectorPeriodo` en modo Semana, con el total de la semana.
- Lista agrupada por día. Cada encabezado muestra la fecha larga y el total del día, por ejemplo «Sábado 12 de diciembre · Bs 1.250,00».
- Cada fila muestra:
  - «Papa · 4 qq · Bs 600,00»;
  - debajo, «Bs 150,00/qq · Bs 3,26/kg» y el proveedor si lo hay.
- Al tocar una fila se edita. Al mantenerla presionada, o desde su menú ⋮, aparecen «Repetir compra» (abre `CompraEdit(copiarDeId)` con la fecha de hoy) y «Borrar».
- Botón flotante «+ Compra».
- Menú ⋮ de la pantalla: «Catálogo de insumos» y «Unidades de medida».

### 3. `CompraEditScreen`
Campos:
- **Fecha:** hoy por defecto, no puede ser futura.
- **Insumo:** `SelectorBuscable` de los insumos activos, con la opción «Crear «X»», que crea el insumo en el momento con la categoría «Otros».
- **Cantidad:** decimal, mayor que 0; se acepta coma.
- **Unidad:** lista desplegable de las unidades activas. Al elegir el insumo se rellena con la unidad de su última compra o, si no tiene, con su unidad preferida.
- **Precio total:** `CampoDinero`, mayor que 0.
- Debajo del precio, un cálculo en vivo: «= Bs 150,00/qq · Bs 3,26/kg». Si la unidad es de tipo OTRO, solo «= Bs X/cajón».
- **Ayuda:** «Última compra: 4 qq a Bs 560,00 el 05/12» con el botón «Usar los mismos datos».
- **Proveedor:** opcional, `SelectorBuscable` con los proveedores usados antes.
- **Nota:** opcional.

«Guardar» abajo. En el menú ⋮, «Borrar» (con confirmación y Deshacer).

### 4. Catálogo de insumos
- **`InsumosScreen`:**
  - lista con el nombre, la categoría y la última compra («Bs 150,00/qq · Bs 3,26/kg · 05/12»);
  - búsqueda e interruptor «Mostrar inactivos»;
  - botón flotante «+».
- **`InsumoEditScreen`:** nombre (único), categoría (con las sugerencias de §4.2), unidad preferida, nota y «Activo». Borrar solo si no tiene compras; si tiene, se ofrece «Desactivar».
- **`InsumoDetalleScreen`:** historial de compras con fecha, cantidad, unidad, total, precio por unidad base y la variación frente a la compra anterior (▲ +12 % en rojo, ▼ −5 % en verde).

### 5. Unidades de medida
- **`UnidadesScreen`:** lista con el nombre, la abreviatura, el tipo y la equivalencia, por ejemplo «1 qq = 46 kg».
- **`UnidadEditScreen`:**
  - nombre y abreviatura (los dos únicos);
  - tipo;
  - factor, que se muestra solo si el tipo no es OTRO, con la ayuda «¿Cuántos kg tiene 1 quintal? → 46»;
  - «Activo».
- Las unidades predefinidas se pueden editar pero no borrar. Las que se usan en compras tampoco se borran: solo se desactivan.

## Tests que tienen que existir
- `ComprasRepository` / `Unidades`:
  - 4 qq a Bs 600 da 15000 centavos por qq y 326 por kg;
  - al editar a 5 qq da 12000 y 261;
  - con «cajón» solo hay precio por unidad.
- `CompraInsumoDao` (Robolectric):
  - totales por día y por semana con 3 compras en 2 días;
  - `ultimaCompraDe` devuelve la compra más reciente;
  - `historialDe` viene ordenado.
- Borrar y deshacer: la compra vuelve con el mismo id.
- Unidades: no se puede borrar una predefinida ni una que se usa en compras.
- Variación de precio entre dos compras de papa (kg contra kg).

## Criterios de aceptación
- Registrar «Sábado: Papa, 4 qq, Bs 600» muestra «Bs 150,00/qq · Bs 3,26/kg».
- Si se corrige la cantidad a 5, muestra Bs 120,00/qq.
- Borrar la compra y tocar «Deshacer» la recupera.
- El total del día y el de la semana son correctos.
- Se puede crear un insumo nuevo desde el formulario de compra.
- Con la unidad «Cajón» solo se muestra el precio por cajón.
- «Repetir compra» copia todos los datos con la fecha de hoy.

## Pruebas a mano
- [ ] Registrar 3 compras en 2 días distintos y revisar los totales.
- [ ] Crear el insumo «Ají panca» al vuelo.
- [ ] Ver el historial de la papa después de 2 compras a precios distintos.
- [ ] Editar el factor de la libra y comprobar que cambia el precio por kg que se muestra.
- [ ] Intentar borrar la unidad «Quintal»: no tiene que dejar.

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 3 (insumos, unidades y compras) siguiendo docs/fases/03-insumos-compras.md.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
