# Fase 6: Finanzas y pantalla Hoy

**Objetivo:** completar las finanzas:
- el cierre del día (lo vendido);
- los otros gastos;
- los resúmenes de Semana y Mes, con ingresos y gastos lado a lado y la ganancia neta;
- el detalle de un día;
- la pantalla **Hoy**;
- los Ajustes básicos.

**Requisito previo:** Fase 5 terminada.

**Referencias:** ESPECIFICACION §3.3 (bocetos de Hoy y del Resumen), §4.2 (`cierres_diarios`, `gastos_otros`), §5.5 (ingresos), §5.10 (gastos), §5.11 (resúmenes), §7 (ajustes) y §11 (escenario de prueba).

## Tareas

### 1. Datos
- `CierreDiarioDao`: `obtenerPorFecha`, `observarEntre`, `insertarOActualizar` (la fecha es única) y `borrar`.
- `GastoOtroDao`: `observarEntre`, `totalPorDiaEntre`, `descripciones()` (distintas, para sugerirlas), insertar, actualizar y borrar.
- Agregados por día dentro de un rango. Ya existen de fases anteriores; si falta alguno, se crea:
  - compras de insumos (`CompraInsumoDao.totalPorDiaEntre`);
  - pagos (`PagoEmpleadoDao.totalPorDiaEntre`);
  - otros gastos;
  - cobrado en pedidos (`PedidoDao.cobradoPorDiaEntre`).
- `CalculadoraResumen` (pura). Recibe el rango, los cierres, los agregados por día y «hoy», y devuelve `ResumenPeriodo`:
  - una lista de `ResumenDia`, cada uno con: fecha, ingresos (`Long?`), cobradoPedidos, gastosInsumos, gastosSueldos, gastosOtros, gastosTotal, neto, tieneCierre y esFuturo;
  - los totales del periodo y el desglose de gastos con sus porcentajes.
- `ResumenRepository`: junta los `Flow` con `combine` y expone `resumen(desde, hasta)`.
- `CierresRepository` y `GastosOtrosRepository`.

### 2. Finanzas › Ingresos
- `SelectorPeriodo` en modo Semana.
- Una fila por día: «Lun 7 · Bs 1.500,00 · pedidos: Bs 62,00».
- Los días pasados sin cierre muestran «Falta cierre» y el botón «Registrar».
- Al tocar una fila se abre `CierreDia(fecha)`.

### 3. `CierreDiaScreen`
- Fecha, que no puede ser futura.
- Monto total con `CampoDinero` (≥ 0), con la ayuda «Todo lo vendido en el día, incluido lo de los pedidos de afuera».
- Nota, con el consejo «Si no se abrió, registra Bs 0 y escríbelo en la nota».
- Como referencia, «Pedidos cobrados este día: Bs X (n)».
- Un aviso que no impide guardar si el monto es menor que lo cobrado en pedidos.
- Si ya hay un cierre para esa fecha, se abre en modo edición. En el menú ⋮, «Borrar» (confirmación y Deshacer).

### 4. Finanzas › Gastos › Otros
- **`GastosOtrosScreen`:** `SelectorPeriodo` en modo Semana; lista agrupada por día con los totales; botón flotante «+ Gasto».
- **`GastoOtroEditScreen`:** fecha, categoría (con los textos de §4.3), descripción (con sugerencias de las anteriores), monto y nota.

### 5. Finanzas › Resumen
- Selector «Semana | Mes» y `SelectorPeriodo` para moverse entre periodos.
- Tarjetas de Ingresos, Gastos y Ganancia neta. El neto negativo va en rojo.
- Gráfico de barras dibujado con Canvas, con leyenda:
  - en Semana, 2 barras por día (ingresos y gastos);
  - en Mes, 2 barras por semana.
- Tabla con las columnas Día · Ingresos · Gastos · Neto y una fila TOTAL. Los días sin cierre llevan ⚠ «falta cierre». Al tocar una fila se abre `DiaDetalle(fecha)`.
- Desglose de los gastos (Insumos · Sueldos · Otros, con porcentaje) y la línea «De los ingresos, pedidos de afuera cobrados: Bs X».
- En Semana, la nota: «Los sueldos cuentan el día en que se pagan; la ganancia real se ve en el resumen del mes».

### 6. `DiaDetalleScreen(fecha)`
- Muestra el cierre (o el botón «Registrar cierre») y, de ese día:
  - los pedidos cobrados;
  - las compras;
  - los pagos;
  - los otros gastos;
  - la asistencia.
- Al pie, los totales y la «Ganancia neta (aprox.)».
- Al tocar cualquier elemento se abre su pantalla de edición.

### 7. `HoyScreen` (la pantalla de inicio)
- Las tarjetas del boceto de §3.3, con datos en vivo:
  - ingresos (o «Registrar cierre»), con «de lo cual, pedidos cobrados»;
  - gastos de hoy por tipo y la ganancia neta aproximada;
  - pedidos pendientes (las 3 cantidades);
  - el personal de hoy;
  - lo acumulado en la semana.
- Accesos rápidos: «+ Pedido», «+ Compra», «+ Gasto», «Asistencia» y «Cerrar el día».
- Cada tarjeta lleva a su pantalla, como indica §3.3.
- El título es el nombre del restaurante (de Ajustes).

### 8. `AjustesScreen`
- Nombre del restaurante.
- Primer día de la semana (lunes, domingo, etc.).
- Enlaces a «Unidades de medida» y «Catálogo de insumos».
- La versión de la app.
- Dejar el espacio para la sección «Respaldo y exportación», que se completa en la Fase 7.

### 9. Datos de prueba (solo con `BuildConfig.DEBUG`)
- En Ajustes, el botón «Cargar datos de prueba». Genera, con un `Random` de semilla fija para que siempre salga lo mismo:
  - 5 empleados, 6 clientes y 10 platos (solo si no hay platos);
  - 5 semanas de datos: cierres de Bs 800 a Bs 2.000, compras, asistencias, pedidos (algunos pendientes), sueldos pagados a fin de mes y otros gastos.
- También el botón «Borrar todos los datos», con una confirmación fuerte.
- Ninguno de los dos puede aparecer en la versión release.

## Tests que tienen que existir
- `CalculadoraResumen`, con el escenario de §11 cargado a mano (semana del lunes 2026-12-07, con «hoy» = 2026-12-13):
  - el día 1 da ingresos 150000, pedidos 6200, gastos 66750 y neto 83250;
  - el día 2 da 125000, 4000, 23000 y 102000;
  - la semana da ingresos 275000, gastos 89750 y neto 185250, con 5 días marcados sin cierre;
  - con «hoy» = 2026-12-09, los días del 10 al 13 son futuros y no se marcan como «falta cierre».
- Semana que empieza en domingo: los rangos cambian bien.
- Mes: los pagos de sueldo (250000) entran en Sueldos según su fecha de pago.
- `ResumenRepository` (Robolectric): con los datos del escenario insertados en la base de datos, la primera emisión coincide con los valores de arriba.
- El aviso «cierre menor que lo cobrado en pedidos» se activa cuando corresponde.

## Criterios de aceptación
- Con el escenario de §11, Hoy, el Resumen semanal y el detalle de cada día muestran exactamente los valores esperados.
- Hoy se actualiza enseguida al registrar un cierre, una compra, un pedido o una asistencia.
- Cambiar el inicio de semana a domingo cambia los rangos y los totales.
- Los días sin cierre están marcados y el neto negativo se ve en rojo.
- «Cargar datos de prueba» solo aparece en la versión debug.

## Pruebas a mano
- [ ] Cargar a mano el escenario de §11 (o usar los datos de prueba) y comparar con los valores esperados.
- [ ] Navegar por las semanas y los meses con ◀ ▶.
- [ ] Tocar una fila del resumen y revisar el detalle del día.
- [ ] Registrar un cierre de Bs 0 con la nota «No se abrió».
- [ ] Usar los accesos rápidos de Hoy.

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 6 (finanzas y pantalla Hoy) siguiendo docs/fases/06-finanzas-hoy.md.
Empieza por CalculadoraResumen y sus tests con el escenario de la §11 de la especificación.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
