# Fase 4: Personal (empleados, asistencia y pagos)

**Objetivo:** anotar qué empleados vinieron cada día y a qué hora llegaron y se fueron (el personal cambia de un día a otro), y registrar los pagos de sueldo, que son mensuales. También hay que mostrar un resumen del mes de cada empleado.

**Requisito previo:** Fase 3 terminada.

**Referencias:** ESPECIFICACION §3.3 (boceto de Asistencia), §4.2 (`empleados`, `asistencias`, `pagos_empleado`), §4.4, §5.3 (horas), §5.9 (sueldos y resumen mensual) y §5.12.

## Tareas

### 1. Datos
- `EmpleadoDao`: `observar(incluirInactivos)` y `contarHistorial(empleadoId)` (asistencias + pagos + menciones en pedidos).
- `AsistenciaDao`:
  - `observarPorFecha(fecha)`, con JOIN a empleado, ordenado por hora de entrada;
  - `observarDeEmpleadoEntre(empleadoId, desde, hasta)`;
  - `obtener(empleadoId, fecha)`;
  - insertar, actualizar y borrar.

  Hay un índice único sobre (`empleadoId`, `fecha`).
- `PagoEmpleadoDao`:
  - `observarEntre(desde, hasta)`, para la lista por fecha de pago;
  - `observarDeEmpleadoPorPeriodo(empleadoId, periodo)`;
  - `totalPorDiaEntre(desde, hasta)`, que se usa en la Fase 6;
  - insertar, actualizar y borrar.
- Repositorios: `EmpleadosRepository`, `AsistenciaRepository` y `PagosRepository`.
- `CalculadoraEmpleado` (pura, en `core/domain`): recibe las asistencias y los pagos de un mes más el sueldo de referencia, y devuelve el resumen de §5.9 (días, minutos, pagos del periodo y saldo).

### 2. Personal › Empleados (`EmpleadosScreen`)
- Lista con el nombre, el cargo y el teléfono. El teléfono tiene un botón de llamar que usa `ACTION_DIAL`, sin permisos.
- Interruptor «Mostrar inactivos». Botón flotante «+».
- Al tocar un empleado se abre `EmpleadoDetalle(id)`.

### 3. `EmpleadoEditScreen`
- Campos:
  - nombre (obligatorio);
  - teléfono;
  - cargo (`SelectorBuscable` con las sugerencias de §4.2);
  - sueldo mensual de referencia (`CampoDinero`, opcional);
  - fecha de ingreso;
  - nota;
  - «Activo».
- Solo se puede borrar si el empleado no tiene historial. Si tiene, se ofrece «Desactivar».

### 4. Personal › Asistencia (`AsistenciaScreen`)
- `SelectorPeriodo` en modo Día, sin fechas futuras.
- Una tarjeta por cada asistencia del día:
  - nombre y cargo;
  - «Llegó» con `CampoHora` y el botón «Ahora»;
  - «Salió» con `CampoHora` y el botón «Ahora»;
  - la duración: «7 h 30 min», o «trabajando» si es hoy y todavía no tiene salida;
  - la nota;
  - un menú ⋮ con «Borrar» (confirmación y Deshacer).
- Botón «+ ¿Quién vino?», que abre una hoja inferior con:
  - los empleados activos que aún no tienen asistencia ese día, con casillas para elegir varios;
  - el botón «Nuevo empleado», que pide solo el nombre, crea al empleado y lo agrega.

  Al agregar empleados para el día de hoy, la hora de llegada es la actual (editable). Para otra fecha, queda vacía.
- Hay que dejar preparado el espacio para «Cobró Bs X (n) · Llevó n», que se completa en la Fase 5.

### 5. Pagos de sueldo
- **`PagoEditScreen`:**
  - empleado (activo);
  - fecha (hoy por defecto, no puede ser futura);
  - monto (`CampoDinero`, mayor que 0);
  - tipo: Sueldo, Adelanto, Bono / aguinaldo u Otro;
  - periodo: selector de mes. Por defecto es el mes de la fecha; si el tipo es Sueldo y la fecha cae entre el día 1 y el 10, se sugiere el mes anterior;
  - nota.
- **Finanzas › Gastos › Sueldos (`PagosScreen`):**
  - `SelectorPeriodo` en modo Mes;
  - lista de los pagos del mes, ordenados por fecha de pago, con el empleado, el tipo, el periodo y el monto;
  - el total del mes;
  - botón flotante «+ Pago».

### 6. `EmpleadoDetalleScreen`
- `SelectorPeriodo` en modo Mes.
- Tarjetas con: días trabajados, horas totales, pagos del periodo, sueldo de referencia y saldo (o «Pagado completo»).
- La lista de los días trabajados (fecha, llegada, salida y horas) y la de los pagos del periodo.
- El botón «Registrar pago», que abre `PagoEdit` con el empleado y el periodo ya elegidos y, como monto, el saldo si es mayor que 0.
- Botón para editar al empleado.
- Hay que dejar preparado el espacio para «Cobrado en pedidos del mes», que se completa en la Fase 5.

## Tests que tienen que existir
- `CalculadoraEmpleado`:
  - 3 asistencias completas y 1 sin salida dan 4 días, y las horas solo cuentan las 3 completas;
  - con sueldo de 250000, un adelanto de 50000 y un sueldo de 200000 en el periodo, el saldo es 0 y se considera «pagado completo»;
  - un pago con fecha de este mes pero periodo del mes anterior no cuenta para este mes.
- `AsistenciaDao` (Robolectric):
  - no se puede repetir (empleado, fecha);
  - `observarPorFecha` solo trae ese día.
- Periodo sugerido: un sueldo el 05/12 sugiere noviembre; un adelanto el 05/12 sugiere diciembre.
- `Horas`, de la Fase 1: el cruce de medianoche sigue pasando.

## Criterios de aceptación
- Lunes: Juan de 08:00 a 16:00 y María de 07:30 a 15:00. Martes: Pedro de 09:00 a 14:00 y Juan desde las 08:00, sin salida. Cada día muestra solo a quienes vinieron.
- Un turno de 18:00 a 01:30 se muestra como «7 h 30 min».
- Juan, con sueldo de Bs 2.500, recibe un adelanto de Bs 500 el día 15 y su sueldo de Bs 2.000 el día 30 (los dos con periodo de ese mes). Su detalle muestra saldo Bs 0 y «Pagado completo», y los días trabajados son correctos.
- Se puede agregar un empleado nuevo desde «¿Quién vino?».
- Finanzas › Gastos › Sueldos muestra los pagos y el total del mes.

## Pruebas a mano
- [ ] Marcar la asistencia de hoy con el botón «Ahora» para la llegada y luego para la salida.
- [ ] Ir a un día anterior y cargar la asistencia de otros empleados.
- [ ] Registrar un adelanto y un sueldo, y revisar el detalle del empleado.
- [ ] Intentar borrar a un empleado con historial: solo deja desactivar.
- [ ] Un empleado desactivado no aparece en «¿Quién vino?».

## Cómo pedírselo a Claude Code
Abre `claude` en la carpeta del proyecto (`C:\Users\alejo\Documents\galu-app`) y escribe:
```
Implementa la Fase 4 (empleados, asistencia y pagos de sueldo) siguiendo docs/fases/04-personal.md.
```
No hace falta pedirle que lea las reglas: Claude Code carga `CLAUDE.md` solo, y ahí está la forma de trabajar (§10): primero muestra el plan y espera tu aprobación, compila y prueba, y al final actualiza §15.
