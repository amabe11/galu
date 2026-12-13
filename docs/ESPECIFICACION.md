# Especificación funcional: Galu (contabilidad del restaurante)

> Este documento es la referencia para implementar la app. Las reglas de trabajo del agente están en `CLAUDE.md`, y las tareas de cada etapa en `docs/fases/`. Si algo de aquí es ambiguo, hay que preguntar antes de inventar.
>
> «Galu» y el paquete `com.galu.restaurante` son nombres provisionales.

## Índice
1. Resumen y alcance
2. Glosario
3. Navegación y pantallas
4. Modelo de datos
5. Reglas de negocio y cálculos
6. Datos iniciales
7. Ajustes
8. Respaldo y exportación
9. Fotos desde Wikipedia
10. Requisitos originales y fases
11. Escenario de prueba completo
12. Fuera de alcance (versión 1)

---

## 1. Resumen y alcance

Es una app Android para llevar las cuentas de un restaurante de comida boliviana.

- **Quién la usa:** el dueño o la persona encargada, en **un solo celular Android**.
- **Funciona sin internet:** todos los datos se guardan en el teléfono con Room. Solo la búsqueda opcional de fotos (Fase 8) necesita internet.
- **No tiene cuentas ni inicio de sesión.** La moneda es el boliviano (Bs).
- **Qué registra:**
  1. Los platos que se sirven, con foto, categoría y precio.
  2. Las compras de insumos: fecha, cantidad, unidad boliviana y precio.
  3. El cierre del día, es decir, todo lo vendido en el día.
  4. Los gastos: insumos, pagos a empleados y otros gastos.
  5. Los pedidos que se llevan fuera del local: quién pidió, qué platos y cuántos, cuánto se cobró, quién llevó el pedido, quién recogió la vajilla y quién cobró.
  6. La asistencia de los empleados: quién vino cada día y a qué hora llegó y se fue.
  7. Los resúmenes por día, semana y mes: ingresos, gastos y ganancia neta.
- **Todo lo que se registra se puede editar.**

## 2. Glosario

| Término | Significado |
|---|---|
| Cierre del día | Monto total vendido en un día. Se anota al final de la jornada y **ya incluye** lo cobrado en los pedidos de afuera. Hay como máximo un cierre por fecha. |
| Ingresos del día | Lo mismo que el cierre del día. |
| Pedido de afuera (pedido externo) | Comida que un empleado lleva fuera del local. Después alguien vuelve a recoger la vajilla y a cobrar. |
| Vajilla | Los platos físicos que salen con el pedido y que hay que ir a recoger. |
| Cobrado en pedidos (de un empleado) | Lo que un empleado cobró en un día por pedidos de afuera. Es lo que el dueño llama «lo que ganó el empleado ese día». Es un ingreso del restaurante y ya está incluido en el cierre. |
| Insumo | Ingrediente o material que se compra: papa, carne, aceite, servilletas… |
| Compra de insumo | Una compra concreta, con su fecha, insumo, cantidad, unidad y precio total. |
| Unidad base | kg (peso), L (volumen) o u (cantidad). Sirve para comparar los precios de distintas compras. |
| Pago a empleado | Dinero que se le entrega a un empleado: sueldo del mes, adelanto, bono u otro. Cuenta como gasto en la fecha en que se paga. |
| Periodo (de un pago) | El mes al que corresponde un pago. Por ejemplo, el sueldo de noviembre pagado el 2 de diciembre. |
| Otros gastos | Gas, luz, agua, alquiler, transporte, reparaciones, etc. |
| Gastos | Compras de insumos + pagos a empleados + otros gastos. |
| Ganancia neta | Ingresos − gastos. |
| Desactivar | Ocultar algo que ya no se usa (un plato, un insumo, un empleado…) sin borrar su historial. |

---

## 3. Navegación y pantallas

### 3.1 Barra inferior

| Pestaña | Contenido | Fase en que se completa |
|---|---|---|
| Hoy | Panel del día con accesos rápidos. El botón ⚙ abre Ajustes | 6 |
| Pedidos | Pedidos de afuera. El menú ⋮ abre Clientes | 5 |
| Finanzas | Pestañas de arriba: **Resumen · Ingresos · Gastos**. Dentro de Gastos hay un selector: **Insumos · Sueldos · Otros** | Insumos en la 3, Sueldos en la 4, el resto en la 6 |
| Personal | Pestañas de arriba: **Asistencia · Empleados** | 4 |
| Platos | El menú, con fotos y precios | 2 |

Todas las pestañas y sub-pestañas existen desde la Fase 1. Lo que todavía no está hecho muestra `EstadoVacio` con el texto «Disponible en la Fase N».

### 3.2 Pantallas

Las rutas son type-safe (`@Serializable`). Un `id` nulo significa «crear uno nuevo». Las fechas viajan en las rutas como `Long` (epochDay).

| Pantalla | Ruta (parámetros) | Se abre desde | Fase |
|---|---|---|---|
| HoyScreen | Hoy | pestaña | 6 |
| AjustesScreen | Ajustes | ⚙ en Hoy | 6 (el respaldo y el CSV en la 7) |
| PlatosScreen | Platos | pestaña | 2 |
| PlatoEditScreen | PlatoEdit(id?) | Platos | 2 |
| OnboardingPlatosScreen | OnboardingPlatos | Platos (primer uso o menú ⋮) | 2 |
| BuscarFotoScreen | BuscarFoto(nombre) | PlatoEdit | 8 |
| ComprasScreen (Gastos › Insumos) | contenido de la pestaña | Finanzas | 3 |
| CompraEditScreen | CompraEdit(id?, copiarDeId?) | Compras, Hoy | 3 |
| InsumosScreen | Insumos | menú ⋮ de Compras, Ajustes | 3 |
| InsumoEditScreen | InsumoEdit(id?) | Insumos | 3 |
| InsumoDetalleScreen | InsumoDetalle(id) | Insumos | 3 |
| UnidadesScreen | Unidades | menú ⋮ de Compras, Ajustes | 3 |
| UnidadEditScreen | UnidadEdit(id?) | Unidades | 3 |
| AsistenciaScreen (Personal › Asistencia) | contenido de la pestaña (la fecha vive en el ViewModel) | Personal, Hoy | 4 |
| EmpleadosScreen (Personal › Empleados) | contenido de la pestaña | Personal | 4 |
| EmpleadoEditScreen | EmpleadoEdit(id?) | Empleados | 4 |
| EmpleadoDetalleScreen | EmpleadoDetalle(id) | Empleados | 4 |
| PagosScreen (Gastos › Sueldos) | contenido de la pestaña | Finanzas | 4 |
| PagoEditScreen | PagoEdit(id?, empleadoId?) | Sueldos, EmpleadoDetalle | 4 |
| PedidosScreen | Pedidos | pestaña | 5 |
| PedidoEditScreen | PedidoEdit(id?, fecha?, empleadoId?) | Pedidos, Hoy, Personal | 5 |
| ClientesScreen | Clientes | menú ⋮ de Pedidos | 5 |
| ClienteDetalleScreen | ClienteDetalle(id) | Clientes | 5 |
| ClienteEditScreen | ClienteEdit(id?) | Clientes | 5 |
| Resumen (Finanzas › Resumen) | contenido de la pestaña | Finanzas | 6 |
| Ingresos (Finanzas › Ingresos) | contenido de la pestaña | Finanzas | 6 |
| CierreDiaScreen | CierreDia(fecha) | Ingresos, Hoy | 6 |
| GastosOtrosScreen (Gastos › Otros) | contenido de la pestaña | Finanzas | 6 |
| GastoOtroEditScreen | GastoOtroEdit(id?) | Otros, Hoy | 6 |
| DiaDetalleScreen | DiaDetalle(fecha) | Resumen, Hoy | 6 |

### 3.3 Bocetos

Los números de los bocetos son los del escenario de prueba (§11). El lunes 7 de diciembre de 2026 es el «Día 1».

**Hoy**
```
┌──────────────────────────────────────────┐
│ Mi restaurante                       ⚙   │
│ Lunes 7 de diciembre                     │
├──────────────────────────────────────────┤
│ INGRESOS DE HOY                          │
│ Bs 1.500,00                     [Editar] │
│ de lo cual, pedidos cobrados: Bs 62,00 (1)│
│  (sin cierre: «Aún no registraste el     │
│   cierre de hoy»   [Registrar cierre])   │
├──────────────────────────────────────────┤
│ GASTOS DE HOY                Bs 667,50   │
│ Insumos 645,00 · Sueldos 0,00 · Otros 22,50│
│ GANANCIA NETA (aprox.)       Bs 832,50   │
├──────────────────────────────────────────┤
│ PEDIDOS PENDIENTES                       │
│ Por entregar 0 · Vajilla 0 · Por cobrar 1│
├──────────────────────────────────────────┤
│ PERSONAL DE HOY                          │
│ Juan Pérez      08:00 – 16:00            │
│ María Rojas     07:30 – 15:00            │
│ Pedro Mamani    09:00 – 14:00            │
├──────────────────────────────────────────┤
│ ESTA SEMANA (lun 7 – dom 13 dic)         │
│ Ingresos 1.500,00 · Gastos 667,50        │
│ Neto 832,50                              │
├──────────────────────────────────────────┤
│ [+ Pedido]  [+ Compra]  [+ Gasto]        │
│ [Asistencia]  [Cerrar el día]            │
└──────────────────────────────────────────┘
```
Cada tarjeta lleva a su pantalla:
- ingresos → CierreDia(hoy);
- gastos → DiaDetalle(hoy);
- pendientes → Pedidos con el filtro que corresponda;
- personal → Asistencia;
- semana → Resumen.

En la Fase 7 se agrega una tarjeta que recuerda hacer el respaldo.

**Finanzas › Resumen (semana)**
```
┌──────────────────────────────────────────┐
│ [Resumen] [Ingresos] [Gastos]            │
│ ( Semana | Mes )                         │
│ ◀    lun 7 – dom 13 dic 2026    ▶        │
├──────────────────────────────────────────┤
│ Ingresos              Bs 2.750,00        │
│ Gastos                Bs   897,50        │
│ Ganancia neta         Bs 1.852,50        │
├──────────────────────────────────────────┤
│  ▇ ingresos   ▒ gastos                   │
│  ▇▒   ▇▒   ·    ·    ·    ·    ·         │
│  Lu   Ma   Mi   Ju   Vi   Sá   Do        │
├──────────────────────────────────────────┤
│ Día      Ingresos     Gastos      Neto   │
│ Lun 7    1.500,00     667,50    832,50   │
│ Mar 8    1.250,00     230,00  1.020,00   │
│ Mié 9    ⚠ falta cierre  0,00     0,00   │
│ …                                        │
│ TOTAL    2.750,00     897,50  1.852,50   │
├──────────────────────────────────────────┤
│ Gastos por tipo                          │
│ Insumos 875,00 (97 %) · Sueldos 0,00     │
│ Otros 22,50 (3 %)                        │
│ De los ingresos, pedidos de afuera       │
│ cobrados: Bs 102,00                      │
│ ⓘ Los sueldos cuentan el día en que se   │
│ pagan; la ganancia real se ve en «Mes».  │
└──────────────────────────────────────────┘
```
Al tocar una fila se abre DiaDetalle(fecha). En la vista «Mes», el gráfico tiene una barra por semana y la tabla una fila por día.

**Pedido (crear o editar)**
```
┌──────────────────────────────────────────┐
│ ←  Nuevo pedido                          │
│ Fecha [07/12/2026]     Hora [12:30]      │
│ Cliente [Notaría López            ▾]     │
│ Dirección [Calle Sucre 123, 2º piso]     │
│ [✓] Lleva vajilla                        │
├──────────────────────────────────────────┤
│ PLATOS                                   │
│ Silpancho     [−] 2 [+] × 25,00 = 50,00 🗑│
│ Sopa de maní  [−] 1 [+] × 12,00 = 12,00 🗑│
│ [+ Agregar plato]                        │
│ TOTAL                        Bs 62,00    │
│ (si no hay platos: campo «Total del      │
│  pedido», obligatorio)                   │
├──────────────────────────────────────────┤
│ ENTREGA  Llevó [Juan ▾]     Hora [12:45] │
│ RECOJO   Recogió [María ▾]               │
│          Fecha [07/12]      Hora [15:10] │
│ COBRO    Monto [62,00]                   │
│          (Efectivo | QR | Transferencia) │
│          Cobró [María ▾]   Fecha [07/12] │
│ Nota [ ................................ ]│
├──────────────────────────────────────────┤
│               [ Guardar ]                │
└──────────────────────────────────────────┘
```

**Personal › Asistencia**
```
┌──────────────────────────────────────────┐
│ [Asistencia] [Empleados]                 │
│ ◀    Lunes 7 de diciembre    ▶     📅    │
├──────────────────────────────────────────┤
│ Juan Pérez · Mesero                      │
│ Llegó [08:00][Ahora]  Salió [16:00][Ahora]│
│ 8 h · Cobró Bs 0,00 (0) · Llevó 1      › │
├──────────────────────────────────────────┤
│ María Rojas · Cocinera                   │
│ Llegó [07:30]         Salió [15:00]      │
│ 7 h 30 min · Cobró Bs 62,00 (1)        › │
├──────────────────────────────────────────┤
│ [ + ¿Quién vino? ]                       │
│  Abre una hoja inferior con los          │
│  empleados activos que todavía no tienen │
│  asistencia ese día, con casillas, y el  │
│  botón [Nuevo empleado]                  │
└──────────────────────────────────────────┘
```
«Cobró» y «Llevó» aparecen recién desde la Fase 5.

### 3.4 Patrones comunes
- **SelectorPeriodo:** muestra «◀ etiqueta ▶» y el botón 📅, en modo Día, Semana o Mes. No deja avanzar más allá del periodo actual. La excepción es Pedidos, que permite ir hasta 7 días adelante para los encargos.
- **Formularios:**
  - la fecha por defecto es hoy;
  - el botón «Guardar» está fijo abajo;
  - los errores se muestran con un mensaje claro debajo de cada campo;
  - al guardar, la pantalla vuelve atrás y muestra el Snackbar «Guardado».
- **Borrar:** primero un diálogo de confirmación. Después de borrar aparece el Snackbar «Se borró … · Deshacer», que vuelve a insertar el mismo registro, con el mismo id y sus registros hijos.
- **Listas vacías:** se muestra `EstadoVacio` con un mensaje y un botón para agregar.
- **Montos:** siempre se formatean con `Dinero.formatear`. Los negativos van en el color de error del tema.
- **Elementos inactivos:** no aparecen en los selectores. En sus propias listas se ven en gris cuando está activado el interruptor «Mostrar inactivos».

---

## 4. Modelo de datos (Room)

### 4.1 Tipos y conversores
| Tipo en Kotlin | Se guarda como | Nota |
|---|---|---|
| Dinero | `Long` (centavos) | Las columnas de dinero terminan en `Centavos` |
| `LocalDate` | `Long` (epochDay) | |
| `LocalTime` | `Int` (minuto del día, de 0 a 1439) | Sin segundos |
| `YearMonth` | `String`, por ejemplo `"2026-12"` | |
| Enums | `String` (el nombre del valor) | |
| `creadoEn` / `actualizadoEn` | `Long` (epoch millis) | |

La base de datos es `AppDatabase`, en el archivo `galu.db`, versión 1, con `exportSchema = true`.

### 4.2 Tablas
`?` indica que el campo puede ser nulo. Todas las tablas tienen `id: Long` como clave primaria autogenerada.

**`platos`** (`PlatoEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| nombre | String | Obligatorio, de 1 a 60 caracteres, sin espacios al principio ni al final. Único, sin distinguir mayúsculas (lo valida el repositorio) |
| categoria | String | Obligatorio. Texto libre con sugerencias (§6.3) |
| precioCentavos | Long | ≥ 0. El valor 0 significa «Sin precio» y solo lo tienen los platos creados en el primer uso sin precio |
| descripcion | String? | |
| fotoRuta | String? | Ruta absoluta dentro de `filesDir/fotos/` |
| activo | Boolean | Por defecto `true` |
| creadoEn, actualizadoEn | Long | |

Índices: `nombre`.

**`unidades_medida`** (`UnidadMedidaEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| nombre | String | Obligatorio, único |
| abreviatura | String | Obligatoria, única |
| tipo | TipoUnidad | PESO, VOLUMEN, CANTIDAD u OTRO |
| factorABase | Double? | Cuántas unidades base (kg, L o u) tiene 1 de esta unidad. Obligatorio y mayor que 0 si el tipo no es OTRO; nulo si el tipo es OTRO |
| predefinida | Boolean | `true` en las de §6.1. Se pueden editar, pero no borrar |
| activo | Boolean | |

**`insumos`** (`InsumoEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| nombre | String | Obligatorio, único |
| categoria | String? | Sugerencias: Verduras y tubérculos, Carnes, Abarrotes, Lácteos y huevos, Condimentos, Bebidas, Otros |
| unidadPreferidaId | Long? | FK → `unidades_medida` (ON DELETE SET NULL) |
| activo | Boolean | |
| nota | String? | |

**`compras_insumo`** (`CompraInsumoEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| insumoId | Long | FK → `insumos` (RESTRICT) |
| fecha | LocalDate | Obligatoria, no puede ser futura |
| cantidad | Double | Mayor que 0 |
| unidadId | Long | FK → `unidades_medida` (RESTRICT) |
| precioTotalCentavos | Long | Mayor que 0 |
| proveedor | String? | Por ejemplo «Mercado Rodríguez» o «Doña Juana» |
| nota | String? | |
| creadoEn, actualizadoEn | Long | |

Índices: `fecha`, `insumoId`, `unidadId`.

**`empleados`** (`EmpleadoEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| nombre | String | Obligatorio |
| telefono | String? | |
| cargo | String? | Sugerencias: Mesero/a, Cocinero/a, Ayudante de cocina, Repartidor/a, Cajero/a, Otro |
| sueldoMensualCentavos | Long? | Sueldo de referencia, opcional |
| fechaIngreso | LocalDate? | |
| activo | Boolean | |
| nota | String? | |

**`asistencias`** (`AsistenciaEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| empleadoId | Long | FK → `empleados` (RESTRICT) |
| fecha | LocalDate | No puede ser futura |
| horaEntrada | LocalTime? | |
| horaSalida | LocalTime? | |
| nota | String? | |

Índices: único sobre (`empleadoId`, `fecha`); `fecha`.

**`pagos_empleado`** (`PagoEmpleadoEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| empleadoId | Long | FK → `empleados` (RESTRICT) |
| fecha | LocalDate | Día en que se pagó. No puede ser futura |
| montoCentavos | Long | Mayor que 0 |
| tipo | TipoPago | SUELDO, ADELANTO, BONO u OTRO |
| periodo | YearMonth | Mes al que corresponde el pago (§5.9) |
| nota | String? | |

Índices: `fecha`; (`empleadoId`, `periodo`).

**`clientes`** (`ClienteEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| nombre | String | Obligatorio, único sin distinguir mayúsculas |
| telefono | String? | |
| direccion | String? | |
| referencia | String? | Por ejemplo «frente a la plaza, 2º piso» |
| activo | Boolean | |
| nota | String? | |

**`pedidos_externos`** (`PedidoExternoEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| fecha | LocalDate | Fecha del pedido. Puede estar hasta 7 días en el futuro (encargos) |
| horaPedido | LocalTime? | |
| clienteId | Long | FK → `clientes` (RESTRICT) |
| direccionEntrega | String? | Si está vacía se usa la del cliente |
| llevaVajilla | Boolean | Por defecto `true` |
| entregadoPorId | Long? | FK → `empleados` (RESTRICT) |
| horaEntrega | LocalTime? | Nula = **por entregar** |
| recogidoPorId | Long? | FK → `empleados` (RESTRICT) |
| fechaRecojo | LocalDate? | Nula = **vajilla por recoger** (si `llevaVajilla`) |
| horaRecojo | LocalTime? | |
| totalCentavos | Long | Mayor que 0. Es la suma de los ítems o un monto escrito a mano (§5.6) |
| montoCobradoCentavos | Long? | Nulo = **por cobrar** |
| cobradoPorId | Long? | FK → `empleados` (RESTRICT). Puede ser nulo aunque el pedido esté cobrado (por ejemplo, si cobró el dueño) |
| fechaCobro | LocalDate? | Obligatoria si hay `montoCobradoCentavos` |
| metodoPago | MetodoPago? | EFECTIVO, QR o TRANSFERENCIA. Obligatorio si el pedido está cobrado |
| nota | String? | |
| creadoEn, actualizadoEn | Long | |

Índices: `fecha`, `fechaCobro`, `clienteId`, `entregadoPorId`, `recogidoPorId`, `cobradoPorId`.

**`pedido_items`** (`PedidoItemEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| pedidoId | Long | FK → `pedidos_externos` (**CASCADE**) |
| platoId | Long | FK → `platos` (RESTRICT) |
| nombrePlato | String | Copia del nombre del plato al hacer el pedido |
| precioUnitarioCentavos | Long | Copia del precio al hacer el pedido. Se puede editar en el pedido. Mayor que 0 |
| cantidad | Int | ≥ 1 |

Índices: `pedidoId`, `platoId`.

**`cierres_diarios`** (`CierreDiarioEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| fecha | LocalDate | **Única**. No puede ser futura |
| montoTotalCentavos | Long | ≥ 0. El 0 significa que no se abrió o no se vendió nada |
| nota | String? | |
| creadoEn, actualizadoEn | Long | |

**`gastos_otros`** (`GastoOtroEntity`)
| Columna | Tipo | Reglas |
|---|---|---|
| fecha | LocalDate | No puede ser futura |
| categoria | CategoriaGasto | GAS, SERVICIOS, ALQUILER, TRANSPORTE, MANTENIMIENTO u OTRO |
| descripcion | String | Obligatoria. Por ejemplo «Garrafa de gas» o «Luz de noviembre» |
| montoCentavos | Long | Mayor que 0 |
| nota | String? | |

Índices: `fecha`.

### 4.3 Enums y textos en pantalla
| Enum | Valor y texto que se muestra |
|---|---|
| TipoUnidad | PESO «Peso» · VOLUMEN «Volumen» · CANTIDAD «Cantidad» · OTRO «Otra (sin conversión)» |
| TipoPago | SUELDO «Sueldo» · ADELANTO «Adelanto» · BONO «Bono / aguinaldo» · OTRO «Otro» |
| MetodoPago | EFECTIVO «Efectivo» · QR «QR» · TRANSFERENCIA «Transferencia» |
| CategoriaGasto | GAS «Gas (garrafa)» · SERVICIOS «Luz, agua, internet» · ALQUILER «Alquiler» · TRANSPORTE «Transporte» · MANTENIMIENTO «Mantenimiento y reparaciones» · OTRO «Otro» |

### 4.4 Borrar o desactivar
| Elemento | Se puede borrar si… | Si no se puede |
|---|---|---|
| Plato | no aparece en `pedido_items` | solo se desactiva |
| Insumo | no tiene compras | solo se desactiva |
| Unidad | no es predefinida y no se usa en ninguna compra | solo se desactiva |
| Empleado | no tiene asistencias ni pagos, y no aparece en ningún pedido | solo se desactiva |
| Cliente | no tiene pedidos | solo se desactiva |
| Compra, pedido (con sus ítems), cierre, pago, asistencia u otro gasto | siempre, con confirmación y opción de Deshacer | — |

El repositorio revisa el historial **antes** de borrar y devuelve un resultado claro, por ejemplo `ResultadoBorrado.TieneHistorial`, para que la pantalla ofrezca «Desactivar».

---

## 5. Reglas de negocio y cálculos

Toda esta lógica vive en `core/domain` (como funciones puras con sus tests) o en los repositorios. Nunca en los Composables. La fecha y la hora actuales se obtienen de un `java.time.Clock` inyectado y nunca con `LocalDate.now()` directo, para poder testear.

### 5.1 Dinero (`Dinero.kt`)
- `formatear(centavos)`: `0 → "Bs 0,00"`, `5 → "Bs 0,05"`, `123450 → "Bs 1.234,50"`, `123456789 → "Bs 1.234.567,89"`, `-30000 → "-Bs 300,00"`.
- `formatearSinSimbolo(centavos)`: `123450 → "1.234,50"`. Se usa en tablas y en el CSV.
- `parsear(texto): Long?`. Primero quita los espacios y el prefijo «Bs» o «Bs.». Después:
  - Si el texto tiene `.` y `,`, el **último** de los dos es el separador decimal y el otro es el de miles.
  - Si solo tiene `,`, la coma es el separador decimal.
  - Si solo tiene `.`:
    - si hay más de un punto, o si después del único punto hay exactamente 3 dígitos, los puntos son separadores de miles;
    - en cualquier otro caso, el punto es el separador decimal.
  - Devuelve `null` si hay más de 2 decimales, letras, si el texto está vacío o si el número es negativo.
  - Ejemplos: `"12"→1200`, `"12,5"→1250`, `"12.50"→1250`, `"1.234,50"→123450`, `"1,234.50"→123450`, `"1.234"→123400`, `"1.234.567"→123456700`, `"Bs 15"→1500`, `"0,05"→5`, `""→null`, `"abc"→null`, `"12,345"→null`, `"-5"→null`.
- Las divisiones con dinero se hacen con `BigDecimal` y `RoundingMode.HALF_UP`, redondeando al centavo.

### 5.2 Fechas (`Fechas.kt`)
- `inicioSemana(fecha, primerDia)` = `fecha.with(TemporalAdjusters.previousOrSame(primerDia))`. `finSemana` es el inicio + 6 días.
- `diasDelMes(YearMonth)` y `semanasDelMes(YearMonth, primerDia)`.
- Formatos, con locale `es-BO` y mayúscula inicial cuando el texto empieza la frase:
  - Largo: «Domingo 13 de diciembre». Si no es del año actual: «Domingo 13 de diciembre de 2026».
  - Corto: «13/12/2026». En filas de tabla: «Dom 13».
  - Semana: «lun 7 – dom 13 dic 2026». Si cruza de mes: «lun 28 dic – dom 3 ene 2027».
  - Mes: «Diciembre 2026».

### 5.3 Horas (`Horas.kt`)
- `minutosTrabajados(entrada, salida)`:
  - devuelve nulo si falta alguna de las dos horas;
  - si `salida ≥ entrada`, devuelve la diferencia;
  - si `salida < entrada`, devuelve la diferencia + 1440, porque se pasó la medianoche.
- `formatearDuracion(minutos)`: `480 → "8 h"`, `450 → "7 h 30 min"`, `45 → "45 min"`.
- Si la asistencia es de hoy y no tiene hora de salida, se muestra «trabajando».

### 5.4 Unidades (`Unidades.kt`)
- `cantidadEnBase = cantidad × factorABase`. Solo existe si `factorABase` no es nulo.
- `precioPorUnidad = precioTotal ÷ cantidad`, en centavos con HALF_UP.
- `precioPorBase = precioTotal ÷ cantidadEnBase`, en centavos con HALF_UP.
- La unidad base depende del tipo: PESO → «kg», VOLUMEN → «L», CANTIDAD → «u».
- Ejemplo: 4 qq de papa a Bs 600,00 son 184 kg, así que se muestra **Bs 150,00/qq** y **Bs 3,26/kg**. Si se corrige a 5 qq: Bs 120,00/qq y Bs 2,61/kg.
- Con una unidad de tipo OTRO (cajón, bolsa…) solo se muestra el precio por esa unidad.
- Variación del precio de un insumo = (precioPorBase actual − precioPorBase anterior) ÷ precioPorBase anterior × 100. Se compara con la compra anterior del mismo insumo. Si alguna de las dos no tiene unidad base, se compara con la misma unidad.

### 5.5 Ingresos del día
- **Ingresos(día) = `cierres_diarios.montoTotalCentavos`** de esa fecha.
- Si un día no tiene cierre, se muestra «Falta cierre» (⚠) y en las sumas cuenta como 0. Los días futuros no muestran aviso.
- **Pedidos cobrados(día)** = suma de `montoCobradoCentavos` de los `pedidos_externos` cuya `fechaCobro` es ese día, junto con la cantidad de pedidos.
- Los pedidos cobrados **no se suman** a los ingresos. Se muestran como «de lo cual, pedidos cobrados: Bs X (n)».
- Si el cierre es menor que los pedidos cobrados ese día, aparece un aviso que no impide guardar: «El cierre es menor que lo cobrado en pedidos ese día. ¿Está bien el monto?».

### 5.6 Pedidos de afuera
- **Total** = suma de (precioUnitario × cantidad) de los ítems. Un «pedido rápido» no tiene ítems: el total se escribe a mano y es obligatorio (mayor que 0).
- El monto cobrado arranca igual al total y se puede cambiar. Si es distinto, se muestra «Diferencia: Bs X» como información.
- Estados. Se calculan y no se guardan, y un pedido puede tener varios a la vez:
  - **Por entregar**: `horaEntrega` es nula.
  - **Vajilla por recoger**: `llevaVajilla` está marcado y `fechaRecojo` es nula.
  - **Por cobrar**: `montoCobradoCentavos` es nulo.
  - **Completo**: no tiene ninguno de los estados anteriores.
- Acciones rápidas:
  - **Entregado**: pide quién llevó el pedido (por defecto, el último que llevó uno ese día) y la hora (por defecto, ahora).
  - **Recogido**: pide quién recogió, la fecha (hoy) y la hora (ahora). Tiene una casilla «También se cobró», que viene marcada si el pedido estaba por cobrar, con el monto (igual al total) y el método (Efectivo). Si la casilla está marcada, `cobradoPorId` es quien recogió y `fechaCobro` es la fecha de recojo.
  - **Cobrado**: pide el monto (igual al total), el método, quién cobró y la fecha (hoy).
- Al elegir un empleado (para llevar, recoger o cobrar), primero aparecen los que tienen asistencia ese día y después los demás activos.
- Si se agrega un plato «Sin precio», se pide el precio del ítem y se ofrece «Guardar también como precio del plato».

### 5.7 Precios históricos
Si cambian el precio o el nombre de un plato, los pedidos ya guardados **no cambian**, porque cada ítem guarda su propia copia de `nombrePlato` y `precioUnitarioCentavos`.

### 5.8 Lo que «ganó» un empleado en el día
- **CobradoEnPedidos(empleado, día)** = suma de `montoCobradoCentavos` de los pedidos con `cobradoPorId` = empleado y `fechaCobro` = día, junto con la cantidad de pedidos.
- También se muestran los **pedidos llevados**: la cantidad de pedidos con `entregadoPorId` = empleado y `fecha` = día.
- No hace falta que el empleado tenga asistencia ese día, porque puede cobrar alguien que no marcó asistencia.
- Para corregir estos montos se editan los pedidos. En Personal, al tocar el monto se abren esos pedidos, y desde ahí «+ Pedido» ya trae elegido al empleado.
- Es un ingreso del restaurante que ya está dentro del cierre, así que **no se suma** en ningún total.

### 5.9 Sueldos y resumen mensual de un empleado
- Los empleados cobran por mes. Cada pago es un registro en `pagos_empleado`.
- **Periodo por defecto:** el mes de la fecha de pago. Si el pago es de tipo SUELDO y se hace entre el día 1 y el 10, se sugiere el mes anterior.
- Resumen de un empleado en un mes (`CalculadoraEmpleado`):
  - días trabajados = cantidad de asistencias del mes;
  - horas = suma de los minutos trabajados de las asistencias completas (con entrada y salida);
  - cobrado en pedidos en el mes = suma de CobradoEnPedidos de los días del mes;
  - pagos del periodo = suma de los pagos con `periodo` = ese mes (se cuenta **por periodo**, no por fecha);
  - saldo = sueldo de referencia − pagos del periodo, solo si el empleado tiene sueldo de referencia. Si el saldo es ≤ 0, se muestra «Pagado completo».
- En Finanzas, en cambio, los pagos cuentan como gasto **en la fecha en que se pagaron**.

### 5.10 Gastos
- **Gastos(día)** = compras de insumos de ese día (`fecha`) + pagos a empleados de ese día (`fecha`) + otros gastos de ese día (`fecha`).
- Se muestran separados en Insumos · Sueldos · Otros.

### 5.11 Ganancia neta y resúmenes
- **Neto = ingresos − gastos.** Puede ser negativo y entonces se muestra en rojo.
- `CalculadoraResumen` arma el resumen de un periodo. Para cada día calcula:
  - los ingresos (o «falta cierre»);
  - los pedidos cobrados;
  - los gastos por tipo y los gastos totales;
  - el neto.

  Además calcula los totales del periodo.
- **Semana:** desde el primer día configurado (lunes por defecto) hasta 6 días después. **Mes:** el mes del calendario.
- Mensajes que tienen que aparecer:
  - En Hoy y en el detalle del día: «Ganancia neta (aprox.)», porque una compra grande sirve para varios días.
  - En el resumen de la semana: «Los sueldos cuentan el día en que se pagan; la ganancia real se ve en el resumen del mes».

### 5.12 Validaciones generales
- Las compras, los cierres, los pagos, las asistencias y los otros gastos no pueden tener fecha futura. Los pedidos pueden tener hasta 7 días hacia adelante.
- Los montos deben ser mayores que 0. Las excepciones son el cierre (puede ser 0) y el precio de un plato creado en el primer uso (puede ser 0).
- La cantidad de un ítem es al menos 1, y la cantidad de una compra es mayor que 0.
- Los nombres son obligatorios y se guardan sin espacios al principio ni al final. Donde dice «único» no se permiten duplicados y se avisa «Ya existe…».
- Un empleado aparece una sola vez por día en la asistencia. Si se intenta agregarlo otra vez, se abre su registro.

---

## 6. Datos iniciales

### 6.1 Unidades de medida
Se insertan al crear la base de datos, con `predefinida = true`. En Bolivia, 1 quintal = 100 libras = 46 kg y 1 arroba = 25 libras = 11,5 kg; por eso aquí 1 libra = 0,46 kg. Todo se puede editar.

| nombre | abreviatura | tipo | factorABase |
|---|---|---|---|
| Kilogramo | kg | PESO | 1.0 |
| Gramo | g | PESO | 0.001 |
| Libra | lb | PESO | 0.46 |
| Arroba | @ | PESO | 11.5 |
| Quintal | qq | PESO | 46.0 |
| Litro | L | VOLUMEN | 1.0 |
| Mililitro | ml | VOLUMEN | 0.001 |
| Unidad | u | CANTIDAD | 1.0 |
| Docena | doc | CANTIDAD | 12.0 |
| Maple (30 huevos) | maple | CANTIDAD | 30.0 |
| Cajón | cajón | OTRO | — |
| Bolsa | bolsa | OTRO | — |
| Paquete | paq | OTRO | — |
| Caja | caja | OTRO | — |
| Malla | malla | OTRO | — |
| Atado | atado | OTRO | — |
| Garrafa | garrafa | OTRO | — |
| Botella | bot | OTRO | — |
| Lata | lata | OTRO | — |
| Bidón | bidón | OTRO | — |

Son 20 unidades en total.

### 6.2 Insumos
También se insertan al crear la base de datos. La unidad preferida se indica por su abreviatura. Una forma de hacerlo en `onCreate` es `INSERT … SELECT id FROM unidades_medida WHERE abreviatura = '…'`.

| Categoría | Insumos (unidad preferida) |
|---|---|
| Verduras y tubérculos | Papa (qq), Chuño (@), Tunta (@), Yuca (@), Cebolla (@), Tomate (cajón), Zanahoria (@), Locoto (lb), Ajo (lb), Arveja (lb), Haba (lb), Choclo (u), Lechuga (u), Perejil (atado), Hierbabuena (atado), Plátano (u), Limón (u) |
| Carnes | Carne de res (kg), Carne molida (kg), Carne de cerdo (kg), Pollo (kg), Charque (lb), Chorizo (u), Mondongo (kg), Pescado (kg) |
| Abarrotes | Arroz (qq), Fideo (@), Harina (qq), Azúcar (qq), Sal (bolsa), Aceite (L), Maní (lb), Mote (lb), Quinua (lb), Pan (u) |
| Lácteos y huevos | Huevo (maple), Queso (kg), Leche (L), Mantequilla (u) |
| Condimentos | Ají colorado molido (lb), Ají amarillo molido (lb), Comino (bolsa), Pimienta (bolsa), Orégano (bolsa), Palillo (bolsa), Caldo en cubos (caja) |
| Bebidas | Gaseosa (bot), Agua embotellada (bot), Durazno deshidratado (lb), Linaza (lb) |
| Otros | Servilletas (paq), Bolsas plásticas (paq), Detergente (bolsa) |

Son 53 insumos en total. El gas (garrafa) **no** es un insumo: va en Otros gastos, con la categoría GAS.

### 6.3 Catálogo de platos bolivianos (`app/src/main/assets/platos_bolivianos.json`)
Este catálogo **no se inserta en la base de datos**. Lo usa el primer uso de la pestaña Platos (Fase 2) para que el dueño elija los platos que sirve. Las categorías sugeridas para los platos son: Almuerzos, Sopas, Platos, Desayunos y masitas, Antojitos, Bebidas y Postres. El campo opcional `wiki` es la clave verificada del artículo en es.wikipedia, y se usa en la Fase 8.

```json
[
  {"nombre": "Almuerzo del día", "categoria": "Almuerzos"},
  {"nombre": "Sopa de maní", "categoria": "Sopas", "wiki": "Sopa_de_maní_(Bolivia)"},
  {"nombre": "Chairo", "categoria": "Sopas"},
  {"nombre": "Sopa de quinua", "categoria": "Sopas"},
  {"nombre": "Sopa de fideo", "categoria": "Sopas"},
  {"nombre": "Lagua de choclo", "categoria": "Sopas"},
  {"nombre": "Locro de gallina", "categoria": "Sopas"},
  {"nombre": "Silpancho", "categoria": "Platos", "wiki": "Silpancho"},
  {"nombre": "Pique a lo macho", "categoria": "Platos", "wiki": "Pique_macho"},
  {"nombre": "Majadito", "categoria": "Platos"},
  {"nombre": "Fricasé", "categoria": "Platos"},
  {"nombre": "Chicharrón de cerdo", "categoria": "Platos"},
  {"nombre": "Picante de pollo", "categoria": "Platos"},
  {"nombre": "Picante mixto", "categoria": "Platos"},
  {"nombre": "Sajta de pollo", "categoria": "Platos"},
  {"nombre": "Ají de fideo", "categoria": "Platos"},
  {"nombre": "Falso conejo", "categoria": "Platos"},
  {"nombre": "Charquekan", "categoria": "Platos"},
  {"nombre": "Lomo montado", "categoria": "Platos"},
  {"nombre": "Milanesa de pollo", "categoria": "Platos"},
  {"nombre": "Milanesa de carne", "categoria": "Platos"},
  {"nombre": "Pollo frito", "categoria": "Platos"},
  {"nombre": "Pacumutu", "categoria": "Platos"},
  {"nombre": "Keperi", "categoria": "Platos"},
  {"nombre": "Plato paceño", "categoria": "Platos"},
  {"nombre": "Fritanga", "categoria": "Platos"},
  {"nombre": "Thimpu de cordero", "categoria": "Platos"},
  {"nombre": "Chanka de pollo", "categoria": "Platos"},
  {"nombre": "Saice", "categoria": "Platos"},
  {"nombre": "Laping", "categoria": "Platos"},
  {"nombre": "Ranga", "categoria": "Platos"},
  {"nombre": "Mondongo", "categoria": "Platos"},
  {"nombre": "Trucha frita", "categoria": "Platos"},
  {"nombre": "Salteña", "categoria": "Desayunos y masitas", "wiki": "Salteña"},
  {"nombre": "Tucumana", "categoria": "Desayunos y masitas"},
  {"nombre": "Api con pastel", "categoria": "Desayunos y masitas"},
  {"nombre": "Cuñapé", "categoria": "Desayunos y masitas"},
  {"nombre": "Sonso de yuca", "categoria": "Desayunos y masitas"},
  {"nombre": "Humintas", "categoria": "Desayunos y masitas"},
  {"nombre": "Buñuelos", "categoria": "Desayunos y masitas"},
  {"nombre": "Anticucho", "categoria": "Antojitos"},
  {"nombre": "Sándwich de chola", "categoria": "Antojitos"},
  {"nombre": "Trancapecho", "categoria": "Antojitos"},
  {"nombre": "Choripán", "categoria": "Antojitos"},
  {"nombre": "Refresco del día", "categoria": "Bebidas"},
  {"nombre": "Mocochinchi", "categoria": "Bebidas"},
  {"nombre": "Refresco de linaza", "categoria": "Bebidas"},
  {"nombre": "Somó", "categoria": "Bebidas"},
  {"nombre": "Gaseosa", "categoria": "Bebidas"},
  {"nombre": "Helado de canela", "categoria": "Postres"},
  {"nombre": "Gelatina", "categoria": "Postres"}
]
```
Son 51 platos, sin nombres repetidos; 4 de ellos tienen `wiki`.

---

## 7. Ajustes (DataStore Preferences)
| Clave | Tipo | Valor por defecto | Para qué sirve |
|---|---|---|---|
| `nombre_restaurante` | String | «Mi restaurante» | Título de Hoy y encabezado del CSV |
| `primer_dia_semana` | String (`DayOfWeek`) | `MONDAY` | Resúmenes semanales |
| `onboarding_platos_hecho` | Boolean | `false` | Decide si se muestra el primer uso de Platos |
| `ultimo_respaldo_millis` | Long | 0 (nunca) | Recordatorio de respaldo (Fase 7) |

---

## 8. Respaldo y exportación (Fase 7)

### 8.1 Copia automática de Android
- `android:allowBackup="true"`, `android:fullBackupContent="@xml/backup_rules"` (Android 11 o anterior) y `android:dataExtractionRules="@xml/data_extraction_rules"` (Android 12 o posterior).
- Se incluyen el dominio `database` (la base de datos) y, del dominio `file`, las carpetas `fotos/` y `datastore/`. Se excluyen las cachés.
- Solo funciona si el celular tiene activada la copia de seguridad de Google. Es un complemento y no reemplaza al respaldo manual.

### 8.2 Respaldo manual (`GestorRespaldo`)
- **Crear un respaldo:**
  1. Ejecutar `PRAGMA wal_checkpoint(FULL)`.
  2. Armar un ZIP con:
     - `galu.db`, y también `-wal` y `-shm` si existen;
     - las carpetas `fotos/` y `datastore/`;
     - un archivo `respaldo.json`, por ejemplo: `{ "app": "galu", "versionEsquema": 1, "versionApp": "1.0.0", "creado": "2026-12-13T21:30:00", "conteos": { "platos": 12, "pedidos": 85 } }`.
  3. Guardar el ZIP con `ActivityResultContracts.CreateDocument("application/zip")`, con el nombre sugerido `galu-respaldo-AAAA-MM-DD.zip`. También se puede **Compartir** (FileProvider + `ACTION_SEND`) para mandarlo por WhatsApp o subirlo a Drive.
  4. Guardar `ultimo_respaldo_millis`.
- **Restaurar un respaldo:**
  1. Elegir el ZIP con `OpenDocument`.
  2. Validar que tenga un `respaldo.json` con `app = "galu"` y un `versionEsquema` menor o igual al actual.
  3. Mostrar el diálogo «Se reemplazarán TODOS los datos actuales por los del respaldo del <fecha>».
  4. Cerrar la base de datos, reemplazar los archivos y reiniciar la app.
- **Recordatorio en Hoy:** si hay datos y `ultimo_respaldo_millis` es 0 o tiene más de 7 días, se muestra «Hace N días que no respaldas tus datos» con el botón [Respaldar ahora].

### 8.3 Exportar a CSV (`ExportadorCsv`)
- El formato está pensado para Excel en español:
  - **UTF-8 con BOM**;
  - separador **`;`**;
  - decimales con coma y sin «Bs»;
  - fechas `dd/MM/yyyy`.
- **Resumen** del periodo elegido (semana o mes), con las columnas `Fecha;Ingresos;Pedidos cobrados;Insumos;Sueldos;Otros gastos;Gastos totales;Neto;Tiene cierre` y una fila final TOTAL.
- **Detalle** por rango de fechas, un archivo por tipo de dato, a elegir:
  - cierres;
  - compras;
  - pagos;
  - otros gastos;
  - pedidos (una fila por ítem; los pedidos rápidos ocupan una fila sin plato);
  - asistencias.
- El archivo se comparte con `ACTION_SEND` o se guarda con `CreateDocument("text/csv")`.

---

## 9. Fotos desde Wikipedia (Fase 8, opcional)
- Se agrega el permiso `INTERNET`. El cliente Retrofit/OkHttp manda el encabezado `User-Agent: GaluRestaurante/1.0 (app Android de uso interno)` y usa un timeout de 15 s.
- **Buscar:** `GET https://es.wikipedia.org/w/rest.php/v1/search/page?q={nombre}&limit=8` devuelve `pages[]`, cada una con `key`, `title`, `description` y `thumbnail.url`.
  - Las URLs de las miniaturas empiezan con `//`, así que hay que agregarles `https:` adelante.
  - Hay que descartar los resultados sin miniatura y los que tienen «desambiguación» en `description`.
  - Si el plato salió del catálogo con un `wiki`, ese artículo se muestra primero.
- **Elegir un resultado:** `GET https://es.wikipedia.org/api/rest_v1/page/summary/{key}`, con la clave codificada para URL.
  - Si `type == "disambiguation"`, se avisa al usuario.
  - Se usa `thumbnail.source` (330 px). Primero se intenta la versión de 960 px, cambiando `/330px-` por `/960px-` en la URL; si falla, se usa la de 330 px.
- **Guardar:** descargar la imagen, reducirla con `AlmacenFotos` (como máximo 1024 px, JPEG al 80 %), guardarla en `filesDir/fotos/` y ponerla en `fotoRuta`, borrando la foto anterior.
- Si el plato no tiene descripción, se ofrece «Usar también la descripción» con el `extract` (como máximo 300 caracteres).
- **Errores:**
  - sin conexión: «No hay internet. Usa la cámara o la galería.»;
  - sin resultados: «No se encontraron fotos para «X».».
  - La app nunca debe cerrarse por un error de red.
- Probado en diciembre de 2026: `Silpancho`, `Salteña`, `Pique_macho` y `Sopa_de_maní_(Bolivia)` devuelven imagen. `Sopa_de_maní` es una página de desambiguación.
- Las imágenes de Wikimedia Commons suelen tener licencia CC BY-SA. Se pueden usar dentro de la app; si se usan en publicidad, hay que citar al autor.

---

## 10. Requisitos originales y fases
| Lo que pidió el dueño | Cómo se cubre | Fase |
|---|---|---|
| Los platos (casi todos bolivianos): agregar platos, cambiar sus fotos y modificar su precio; usar APIs | Pestaña Platos, catálogo boliviano, fotos de la cámara o la galería, fotos de Wikipedia | 2, 8 |
| Los ingredientes: compras con distintas unidades, fecha y precio, que se puedan modificar | Compras de insumos, unidades bolivianas editables, historial de precios | 3 |
| Cuánto se ganó en el día | Cierre del día (en Hoy y en Finanzas › Ingresos) | 6 |
| Cuánto ganó cada empleado en el día (llevar el pedido, recoger y cobrar) | «Cobró en pedidos» por empleado, calculado a partir de los pedidos (en Personal) | 4, 5 |
| Pedidos fuera del local: quién pidió, qué platos y cuántos, cuánto se cobró, quién llevó y quién recogió; que se puedan modificar | Pestaña Pedidos y clientes | 5 |
| Ganancia del día y gastos en insumos | Hoy y el detalle del día | 6 |
| Qué empleados vinieron cada día y a qué hora llegaron y se fueron | Personal › Asistencia | 4 |
| Ganancias del día que se acumulan en la semana, con los gastos al lado (insumos, sueldos) | Finanzas › Resumen (Semana y Mes) | 6 |
| Sueldos (se pagan por mes) como gasto | Pagos a empleados y resumen del mes | 4, 6 |

---

## 11. Escenario de prueba completo (con los valores esperados)
La semana empieza el lunes. El «Día 1» es un lunes.

**Día 1 (lunes)**
1. Compras: Papa, 4 qq, Bs 600,00. Cebolla, 1 @, Bs 45,00.
2. Otros gastos: «Garrafa de gas» (GAS), Bs 22,50.
3. Asistencia: Juan de 08:00 a 16:00, María de 07:30 a 15:00, Pedro de 09:00 a 14:00.
4. Pedido A: cliente «Notaría López», 2 Silpancho a Bs 25,00 y 1 Sopa de maní a Bs 12,00, total Bs 62,00. Juan lo llevó a las 12:45. María lo recogió a las 15:10 y cobró Bs 62,00 en efectivo.
5. Pedido B (rápido, sin platos): cliente «Tienda Rosa», total Bs 40,00. Pedro lo llevó a las 13:00 y recogió la vajilla a las 13:50. **No se cobró.**
6. Cierre del día: Bs 1.500,00.

Lo que se espera ver el día 1:
- Ingresos **Bs 1.500,00**, de lo cual pedidos cobrados **Bs 62,00 (1)**.
- Gastos **Bs 667,50** (insumos 645,00 + otros 22,50) y neto **Bs 832,50**.
- En Personal: María cobró Bs 62,00 (1 pedido); Juan cobró Bs 0,00 (llevó 1); Pedro cobró Bs 0,00 (llevó 1).
- El pedido B aparece en «Por cobrar».
- La papa muestra Bs 150,00/qq y Bs 3,26/kg.
- Horas: Juan 8 h, María 7 h 30 min, Pedro 5 h.

**Día 2 (martes)**
1. Asistencia: Juan llega a las 08:00 y no se anota su salida. «Ana» se crea desde «¿Quién vino?» y trabaja de 10:00 a 18:30 (8 h 30 min).
2. Se cobra el pedido B: Bs 40,00 por QR, cobró Ana, con fecha del día 2.
3. Compras: Pollo, 10 kg, Bs 230,00.
4. Cierre del día: Bs 1.250,00.

Lo que se espera ver el día 2:
- Ingresos **Bs 1.250,00**, con pedidos cobrados **Bs 40,00 (1)** (por Ana).
- Gastos **Bs 230,00** y neto **Bs 1.020,00**.
- «Por cobrar» queda vacío y la deuda de Tienda Rosa es Bs 0.

**Semana (cargando solo esos dos días)**
- Ingresos **Bs 2.750,00**.
- Gastos **Bs 897,50**: insumos 875,00, sueldos 0, otros 22,50.
- Neto **Bs 1.852,50**.
- Pedidos cobrados **Bs 102,00**.
- Los días que ya pasaron y no tienen cierre muestran «falta cierre».

**Fin de mes**
1. Juan tiene un sueldo de referencia de Bs 2.500,00. Recibe un adelanto de Bs 500,00 el día 15 y su sueldo de Bs 2.000,00 el último día del mes, ambos con periodo = ese mes.
2. En el detalle de Juan de ese mes se espera ver:
   - días trabajados: 2 (o más si se cargaron otros días);
   - horas: 8 h, porque solo cuentan los registros completos;
   - pagos: Bs 2.500,00;
   - saldo: Bs 0, es decir, «Pagado completo».
3. El resumen del mes incluye Bs 2.500,00 en Sueldos, según la fecha de cada pago.

**Respaldo:** crear un respaldo, desinstalar la app, volver a instalarla y restaurar. Todo lo anterior, incluidas las fotos, tiene que volver igual.

---

## 12. Fuera de alcance (versión 1)
- Bloqueo con PIN o huella.
- Separar efectivo y QR en el cierre del día.
- Recetas y costo por plato.
- Varios celulares o sincronización en la nube.
- Reportes en PDF.
- Registrar cada plato vendido en el local.
- Inventario o stock de insumos.
