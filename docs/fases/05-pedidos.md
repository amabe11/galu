# Fase 5: Pedidos de afuera y clientes

**Objetivo:** registrar los pedidos que se llevan fuera del local: quién pidió, qué platos y cuántos, cuánto se cobró, quién lo llevó, quién recogió la vajilla y quién cobró. Todo se puede editar. Además hay que mostrar en Personal cuánto cobró cada empleado en el día, que es «lo que ganó».

**Requisito previo:** Fase 4 terminada.

**Referencias:** ESPECIFICACION §3.3 (boceto del Pedido), §4.2 (`clientes`, `pedidos_externos`, `pedido_items`), §4.4, §5.6 (pedidos), §5.7 (precios históricos), §5.8 (lo que ganó un empleado) y §5.12.

## Tareas

### 1. Datos
- `ClienteDao`:
  - `observar(incluirInactivos)`, `buscar` y `existeNombre`;
  - `contarPedidos(clienteId)`;
  - `deudaDe(clienteId)`: suma del total de los pedidos de ese cliente que todavía no se cobraron.
- `PedidoDao`:
  - `observarPorFecha(fecha)`, con el cliente y los ítems (`@Relation`);
  - `observarPendientes()`: pedidos de cualquier fecha que estén por entregar, con vajilla por recoger o por cobrar;
  - `observarPorId(id)`, con los ítems;
  - `insertarConItems` y `actualizarConItems`, en una `@Transaction` (para actualizar se borran los ítems anteriores y se insertan los nuevos);
  - `borrar` (los ítems se borran en cascada);
  - `cobradoPorEmpleadoEnFecha(fecha)`, que devuelve (empleadoId, suma, cantidad);
  - `llevadosPorEmpleadoEnFecha(fecha)`;
  - `cobradoDeEmpleadoEntre(empleadoId, desde, hasta)`, agrupado por día;
  - `cobradoEnFecha(fecha)` y `cobradoPorDiaEntre(desde, hasta)`, ambos según `fechaCobro` (se usan en la Fase 6);
  - `pedidosDeCliente(clienteId)`.
- Repositorios:
  - `ClientesRepository`;
  - `PedidosRepository`: calcula el total a partir de los ítems con `CalculadoraPedido`, que es pura; valida; tiene las acciones `marcarEntregado`, `marcarRecogido(cobro opcional)` y `registrarCobro`; y al borrar permite deshacer, recuperando el pedido con sus ítems y los mismos ids.

### 2. `PedidosScreen` (pestaña Pedidos)
- `SelectorPeriodo` en modo Día; permite hasta 7 días hacia adelante.
- Chips de filtro:
  - «Del día»;
  - «Por entregar», «Vajilla por recoger» y «Por cobrar». Estos tres muestran los pendientes de **todas** las fechas, ordenados por fecha.
- Cada tarjeta de pedido muestra:
  - el cliente, la hora y «3 platos · Bs 62,00»;
  - etiquetas de estado de colores;
  - quién llevó y quién recogió;
  - botones rápidos según el estado: «Entregado», «Recogido», «Cobrado».
- Botón flotante «+ Pedido». En el menú ⋮, «Clientes».
- Puede recibir un filtro por empleado y fecha cuando se abre desde Personal.

### 3. `PedidoEditScreen` (crear o editar)
- **Datos del pedido:**
  - fecha (puede ser futura hasta 7 días, para los encargos) y hora;
  - cliente (`SelectorBuscable`, con la opción de crearlo al escribir);
  - dirección o referencia, que se rellena con la del cliente;
  - «Lleva vajilla», marcado por defecto.
- **Platos:**
  - «+ Agregar plato» abre un buscador de platos activos, con miniatura y precio, y agrega el plato con cantidad 1;
  - cada fila tiene −/+ para la cantidad, el precio unitario editable, el subtotal y un ícono 🗑;
  - si el plato está «Sin precio», se pide el precio y se ofrece «Guardar también como precio del plato»;
  - el total se calcula solo;
  - si no hay platos, aparece el campo obligatorio «Total del pedido» (pedido rápido).
- **Entrega, Recojo y Cobro:** todo editable.
  - Los selectores de empleado muestran primero a los que tienen asistencia ese día.
  - Monto cobrado: igual al total por defecto. Si es distinto, se muestra «Diferencia: Bs X».
  - Método de pago, quién cobró y fecha de cobro.
  - Si hay monto cobrado, la fecha de cobro y el método son obligatorios.
- Nota.
- «Guardar» abajo. En el menú ⋮, «Borrar» (confirmación y Deshacer).
- Si se abre con `empleadoId`, el campo «Llevó» ya viene con ese empleado.

### 4. Acciones rápidas (diálogos, desde la lista)
Siguen ESPECIFICACION §5.6.
- **Entregado:** quién llevó y la hora (ahora).
- **Recogido:** quién recogió, la fecha (hoy) y la hora (ahora), con la casilla «También se cobró». Si se marca, se pide el monto (el total) y el método (Efectivo), y se pone `cobradoPorId` = quien recogió y `fechaCobro` = la fecha de recojo.
- **Cobrado:** monto, método, quién cobró y fecha.

### 5. Clientes
- **`ClientesScreen`:**
  - lista con búsqueda e interruptor «Mostrar inactivos»;
  - cada cliente muestra «Debe Bs X» en color de aviso si tiene deuda.
- **`ClienteDetalleScreen`:** los datos del cliente, el botón de llamar, el total que debe y la lista de sus pedidos (al tocar uno se edita).
- **`ClienteEditScreen`:** nombre (único), teléfono, dirección, referencia, nota y «Activo». Solo se puede borrar si no tiene pedidos.

### 6. Integración con Personal
- En **Asistencia**, cada tarjeta muestra «Cobró Bs X (n) · Llevó n». Al tocarla se abre `PedidosScreen` filtrada por ese empleado y esa fecha, con «+ Pedido» que ya trae al empleado.
- En **EmpleadoDetalle**, «Cobrado en pedidos del mes: Bs X» y el detalle día por día.
- Lo cobrado en pedidos **no se suma** a ningún total financiero: ya está dentro del cierre del día.

## Tests que tienen que existir
- `CalculadoraPedido`:
  - 2 × 2500 + 1 × 1200 = 6200;
  - un pedido rápido usa el total manual;
  - la diferencia entre lo cobrado y el total.
- Estados: los 4 casos de §5.6, incluido un pedido sin vajilla, que nunca queda en «Vajilla por recoger».
- Precio histórico: cambiar el precio y el nombre del plato después de guardar el pedido no altera los ítems.
- `PedidoDao` (Robolectric):
  - `cobradoPorEmpleadoEnFecha` (María: 6200, 1);
  - `cobradoEnFecha` usa `fechaCobro` y no `fecha`;
  - `observarPendientes` trae pedidos de días anteriores;
  - `deudaDe`.
- Borrar y deshacer: el pedido vuelve con sus ítems.
- Un plato que está en un pedido no se puede borrar (cierra lo que quedó pendiente de la Fase 2).

## Criterios de aceptación
- **Pedido A** (día 1): «Notaría López», 2 Silpancho a Bs 25 y 1 Sopa de maní a Bs 12, total Bs 62. Lo llevó Juan a las 12:45; lo recogió María a las 15:10 y cobró Bs 62 en efectivo.
  - En Personal (día 1), María muestra «Cobró Bs 62,00 (1)» y Juan «Cobró Bs 0,00 (0) · Llevó 1».
- Si después se cambia el precio del Silpancho, el pedido A sigue en Bs 62.
- **Pedido B**, rápido: «Tienda Rosa», Bs 40, sin platos. Lo llevó Pedro y él mismo recogió la vajilla, pero no se cobró.
  - Al día siguiente aparece en «Por cobrar» y en la deuda del cliente.
  - Se cobra ese día por QR (cobró Ana) y queda contado para ese día, no para el día del pedido.
- Un plato que está en un pedido solo se puede desactivar.

## Pruebas a mano
- [ ] Crear el pedido A completo desde «+ Pedido» y después usar los botones Entregado y Recogido (marcando «También se cobró»).
- [ ] Crear el pedido B y cobrarlo al día siguiente.
- [ ] Revisar las tarjetas de Asistencia de los dos días.
- [ ] Probar los filtros «Por cobrar» y «Vajilla por recoger».
- [ ] Revisar la deuda de Tienda Rosa antes y después de cobrar.
- [ ] Borrar un pedido y tocar «Deshacer».

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 5 (pedidos de afuera y clientes) siguiendo docs/fases/05-pedidos.md.
Recuerda: lo cobrado en pedidos NO se suma a los ingresos (ya está dentro del cierre del día).
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
