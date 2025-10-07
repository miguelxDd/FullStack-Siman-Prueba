# 🗺️ Mapa de Navegación del Sistema ERP

## 📱 Estructura de la Aplicación

```
┌─────────────────────────────────────────────────────────────┐
│                        NAVBAR                                │
│  Logo | Productos | Bodegas | Stock | Movimientos | Logout  │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                     TOAST CONTAINER                          │
│  (Notificaciones flotantes en top-right)                    │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
           ┌───────────────┴───────────────┐
           │                               │
      ┌────▼────┐                    ┌────▼────┐
      │  LOGIN  │                    │ REGISTRO│
      └────┬────┘                    └────┬────┘
           │                               │
           └───────────┬───────────────────┘
                       │
                       ▼
              ┌────────────────┐
              │ AUTENTICACIÓN  │
              │   (JWT Token)  │
              └────────┬───────┘
                       │
          ┏━━━━━━━━━━━┻━━━━━━━━━━━┓
          ┃   RUTAS PROTEGIDAS     ┃
          ┗━━━━━━━━━━━┳━━━━━━━━━━━┛
                       │
         ┌─────────────┼─────────────┐
         │             │             │
    ┌────▼────┐   ┌───▼────┐   ┌───▼────┐
    │  ADMIN  │   │ OPERADOR│   │MÓDULOS │
    │DASHBOARD│   │DASHBOARD│   │  ERP   │
    └─────────┘   └─────────┘   └───┬────┘
                                     │
                    ┌────────────────┼────────────────┐
                    │                │                │
              ┌─────▼─────┐    ┌────▼────┐    ┌─────▼─────┐
              │ PRODUCTOS │    │ BODEGAS │    │   STOCK   │
              └───────────┘    └─────────┘    └───────────┘
                                     │
                               ┌─────▼─────┐
                               │MOVIMIENTOS│
                               └───────────┘
```

---

## 🔐 Flujo de Autenticación

```
┌──────────────────────────────────────────────────────┐
│ 1. USUARIO NO AUTENTICADO                            │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ 2. ACCESO A CUALQUIER RUTA                           │
│    - /productos                                       │
│    - /bodegas                                         │
│    - /stock                                           │
│    - /movimientos                                     │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ 3. RutaPrivada DETECTA: No hay token                │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ 4. REDIRECT AUTOMÁTICO → /login                     │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ 5. USUARIO INGRESA CREDENCIALES                      │
│    - username: admin@example.com                     │
│    - password: Admin123!                             │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ 6. POST /api/auth/login                              │
│    Response: { token, refreshToken, expiresIn }     │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ 7. GUARDAR EN LOCALSTORAGE                           │
│    - token                                            │
│    - refreshToken                                     │
│    - user (decoded JWT)                              │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ 8. ACCESO CONCEDIDO                                  │
│    - Navbar aparece                                   │
│    - Rutas habilitadas según rol                     │
└──────────────────────────────────────────────────────┘
```

---

## 📦 Flujo del Módulo de Productos

```
                    ┌──────────────┐
                    │ /productos   │
                    └──────┬───────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────┐
│ TOOLBAR                                               │
│  [Nuevo] [Ver eliminados: ☐] ... [Exportar CSV]     │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ HEADER                                                │
│  Productos                    🔍 [Buscar...]         │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ DATATABLE                                             │
│ ┌────────┬─────────┬────────┬────────┬────────┐     │
│ │ Código │ Nombre  │ Unidad │ Estado │Acciones│     │
│ ├────────┼─────────┼────────┼────────┼────────┤     │
│ │PROD-001│Laptop...│UNIDAD  │[ACTIVO]│✏️ 🗑️  │     │
│ │PROD-002│Mouse... │UNIDAD  │[ACTIVO]│✏️ 🗑️  │     │
│ └────────┴─────────┴────────┴────────┴────────┘     │
│                                                       │
│ Paginador: ◀ 1 2 3 ▶  [10 por página ▼]            │
└──────────────────┬───────────────────────────────────┘
                   │
          ┌────────┼────────┐
          │        │        │
     ┌────▼───┐ ┌──▼──┐ ┌──▼──┐
     │ NUEVO  │ │EDITAR│ │BORRAR│
     └────┬───┘ └──┬──┘ └──┬──┘
          │        │        │
          ▼        ▼        ▼
    ┌─────────────────────────┐
    │   DIALOG FORMULARIO     │
    │                         │
    │ Código:    [________]   │
    │ Nombre:    [________]   │
    │ Unidad:    [________]   │
    │ SKU:       [________]   │
    │                         │
    │ [Cancelar]  [Guardar]   │
    └──────────┬──────────────┘
               │
               ▼
    ┌─────────────────────────┐
    │ VALIDACIÓN REACT HOOK   │
    │ FORM                    │
    │ - Pattern ^[A-Z0-9-]+$  │
    │ - Required              │
    │ - MaxLength             │
    └──────────┬──────────────┘
               │
               ▼
    ┌─────────────────────────┐
    │ POST /api/productos     │
    │ o PUT /api/productos/1  │
    └──────────┬──────────────┘
               │
        ┌──────┴──────┐
        │             │
    ┌───▼───┐    ┌───▼───┐
    │ 201 OK│    │400 BAD│
    │       │    │REQUEST│
    └───┬───┘    └───┬───┘
        │            │
        ▼            ▼
    ┌───────┐    ┌──────────┐
    │TOAST  │    │  TOAST   │
    │SUCCESS│    │  ERROR   │
    └───┬───┘    │RFC 7807  │
        │        └──────────┘
        ▼
    RELOAD DATATABLE
```

---

## 📊 Flujo del Módulo de Stock

```
                    ┌──────────────┐
                    │   /stock     │
                    └──────┬───────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────┐
│ TOOLBAR                                               │
│  [Asignar Producto]                                   │
│  Stock Min: [___] Max: [___] ☐ Solo alertas         │
│                                        [Exportar CSV] │
└──────────────────┬───────────────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────────────┐
│ DATATABLE                                             │
│ ┌────────┬─────────┬────────┬─────────┬──────────┐  │
│ │Producto│ Bodega  │ Stock  │Pto.Reord│Costo Prom│  │
│ ├────────┼─────────┼────────┼─────────┼──────────┤  │
│ │PROD-001│BOD-001  │5 [⚠️] │10       │$50.00    │  │
│ │PROD-002│BOD-001  │100     │20       │$30.00    │  │
│ │PROD-001│BOD-002  │50      │10       │$50.00    │  │
│ └────────┴─────────┴────────┴─────────┴──────────┘  │
└──────────────────┬───────────────────────────────────┘
                   │
      ┌────────────┴────────────┐
      │                         │
┌─────▼──────┐          ┌──────▼──────┐
│ Badge ⚠️  │          │  Filtro     │
│ ALERTA     │          │  Rango      │
│            │          │  Stock      │
│stock < pto │          └─────────────┘
│reorden     │
└────────────┘

┌─────────────────────────────────────────────────────┐
│ CLICK "ASIGNAR PRODUCTO"                            │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ DIALOG                                               │
│                                                      │
│ Producto:       [Dropdown con filtro ▼]            │
│                 PROD-001 - Laptop Dell               │
│                 PROD-002 - Mouse Logitech            │
│                                                      │
│ Bodega:         [Dropdown con filtro ▼]            │
│                 BOD-001 - Bodega Central             │
│                 BOD-002 - Bodega Norte               │
│                                                      │
│ Punto Reorden:  [10.00___________________]          │
│                                                      │
│ [Cancelar]  [Asignar]                               │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ POST /api/stock/asignar                             │
│ {                                                    │
│   "productoId": 1,                                  │
│   "bodegaId": 1,                                    │
│   "puntoReorden": 10                                │
│ }                                                    │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ Backend ejecuta:                                     │
│ INSERT INTO producto_bodega                         │
│   (producto_id, bodega_id, punto_reorden,          │
│    stock_actual, stock_minimo)                      │
│ VALUES (1, 1, 10, 0, 0)                            │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
                 TOAST SUCCESS
                 RELOAD DATATABLE
```

---

## 🔄 Flujo del Módulo de Movimientos

```
                    ┌──────────────┐
                    │ /movimientos │
                    └──────┬───────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────┐
│ TABVIEW                                               │
│ ┌──────────────────────────────────────────────────┐ │
│ │ [Existencia Inicial] [Entradas] [Salidas] [Tran]│ │
│ └──────────────────────────────────────────────────┘ │
└──────────────────┬───────────────────────────────────┘
                   │
          ┌────────┼────────┬────────┐
          │        │        │        │
     ┌────▼───┐ ┌──▼──┐ ┌──▼──┐ ┌──▼──┐
     │TAB 1   │ │TAB 2│ │TAB 3│ │TAB 4│
     │INICIAL │ │ENTR.│ │SALID│ │TRANS│
     └────┬───┘ └─────┘ └─────┘ └─────┘
          │
          ▼
┌─────────────────────────────────────────────────────┐
│ TAB 1: EXISTENCIA INICIAL                           │
│                                                      │
│ Producto:       [Dropdown ▼]                        │
│ Bodega:         [Dropdown ▼]                        │
│ Cantidad:       [100.00___________________]         │
│ Costo Unitario: [$50.00___________________]         │
│ Referencia:     [INV-2024-001_____________]         │
│ IdempotencyKey: [550e8400-e29b-41d4... (UUID)]     │
│                 (Disabled, auto-generado)            │
│                                                      │
│ [Registrar Existencia Inicial]                      │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ VALIDACIÓN REACT HOOK FORM                          │
│ - Producto: required                                 │
│ - Bodega: required                                   │
│ - Cantidad: required, min 0.01                      │
│ - Costo: required, min 0                            │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ POST /api/movimientos/existencias-iniciales         │
│ {                                                    │
│   "productoId": 1,                                  │
│   "bodegaId": 1,                                    │
│   "cantidad": 100,                                  │
│   "costoUnitario": 50.00,                           │
│   "referencia": "INV-2024-001",                     │
│   "idempotencyKey": "550e8400-e29b..."              │
│ }                                                    │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ Backend ejecuta en TRANSACCIÓN:                     │
│                                                      │
│ 1. Validar idempotencyKey (no duplicado)           │
│ 2. Crear Movimiento (tipo=EXISTENCIA_INICIAL)      │
│ 3. Actualizar stock: producto_bodega.stock_actual  │
│ 4. Crear Kardex con costo promedio inicial         │
│ 5. Generar Asiento Contable (auto si config)       │
└──────────────────┬──────────────────────────────────┘
                   │
        ┌──────────┴──────────┐
        │                     │
    ┌───▼───┐            ┌────▼────┐
    │ 200 OK│            │ 400/409 │
    │       │            │  ERROR  │
    └───┬───┘            └────┬────┘
        │                     │
        ▼                     ▼
    ┌───────┐            ┌──────────┐
    │TOAST  │            │  TOAST   │
    │SUCCESS│            │  ERROR   │
    └───┬───┘            │RFC 7807  │
        │                └──────────┘
        ▼
┌─────────────────────────────────────────────────────┐
│ FORM LIMPIADO + NUEVO UUID                          │
│ - Campos vaciados                                    │
│ - idempotencyKey = uuid()                           │
│ - Listo para nuevo registro                         │
└─────────────────────────────────────────────────────┘
```

---

## 🎯 Flujo de Salida (Costo Automático)

```
┌─────────────────────────────────────────────────────┐
│ TAB 3: SALIDAS                                       │
│                                                      │
│ ⚠️ NOTA: Costo se calculará automáticamente        │
│                                                      │
│ Tipo:           [VENTA ▼]                           │
│                 - VENTA                              │
│                 - CONSUMO                            │
│                 - AJUSTE                             │
│                                                      │
│ Producto:       [PROD-001 - Laptop ▼]              │
│ Bodega:         [BOD-001 - Central ▼]              │
│ Cantidad:       [30.00___________________]          │
│ Referencia:     [VENTA-001_______________]          │
│ IdempotencyKey: [770e8400... (UUID)]               │
│                                                      │
│ [Registrar Salida]                                  │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ POST /api/movimientos/salidas                       │
│ (NO incluye costoUnitario)                          │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ Backend ejecuta:                                     │
│                                                      │
│ 1. Obtener último Kardex                            │
│    SELECT * FROM kardex                             │
│    WHERE producto_id = 1 AND bodega_id = 1          │
│    ORDER BY fecha DESC LIMIT 1                      │
│                                                      │
│ 2. Extraer costo_promedio_resultante = 516.67      │
│                                                      │
│ 3. Validar stock suficiente                         │
│    IF stock_actual < cantidad_solicitada            │
│       THROW StockInsuficienteException              │
│                                                      │
│ 4. Calcular valor_salida = cantidad × costo_prom   │
│    valor_salida = 30 × 516.67 = 15,500.10          │
│                                                      │
│ 5. Crear Movimiento con costo automático           │
│ 6. Actualizar stock: stock_actual -= 30            │
│ 7. Crear Kardex con saldo actualizado              │
│ 8. Generar Asiento: DEBE Costo, HABER Inventario   │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
                 TOAST SUCCESS
                 FORM LIMPIADO
```

---

## 🔁 Flujo de Transferencia

```
┌─────────────────────────────────────────────────────┐
│ TAB 4: TRANSFERENCIAS                                │
│                                                      │
│ Producto:       [PROD-001 - Laptop ▼]              │
│ Bodega Origen:  [BOD-001 - Central ▼]              │
│ Bodega Destino: [BOD-002 - Norte ▼]                │
│ Cantidad:       [20.00___________________]          │
│ Referencia:     [TRANS-001_______________]          │
│ IdempotencyKey: [880e8400... (UUID)]               │
│                                                      │
│ [Registrar Transferencia]                           │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ Backend ejecuta TRANSACCIÓN ATÓMICA:                │
│                                                      │
│ BEGIN TRANSACTION;                                   │
│                                                      │
│ 1. Salida de Bodega Origen (BOD-001)               │
│    - Movimiento: tipo=TRANSFERENCIA_OUT             │
│    - idempotencyKey: "880e8400...-OUT"              │
│    - Usar costo promedio origen: 516.67             │
│    - Actualizar stock BOD-001: -= 20                │
│    - Kardex BOD-001: salida=20                      │
│                                                      │
│ 2. Entrada en Bodega Destino (BOD-002)             │
│    - Movimiento: tipo=TRANSFERENCIA_IN              │
│    - idempotencyKey: "880e8400...-IN"               │
│    - Mantener costo promedio: 516.67                │
│    - Actualizar stock BOD-002: += 20                │
│    - Kardex BOD-002: entrada=20                     │
│                                                      │
│ 3. Asiento Contable                                 │
│    - DEBE: Inventario BOD-002  10,333.40            │
│    - HABER: Inventario BOD-001 10,333.40            │
│                                                      │
│ COMMIT;                                              │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
                 TOAST SUCCESS
                 FORM LIMPIADO
```

---

## 🛡️ Manejo de Errores RFC 7807

```
┌─────────────────────────────────────────────────────┐
│ CUALQUIER REQUEST CON ERROR                         │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
┌─────────────────────────────────────────────────────┐
│ Axios Interceptor Response detecta status ≠ 2xx    │
└──────────────────┬──────────────────────────────────┘
                   │
          ┌────────┴────────┐
          │                 │
     ┌────▼────┐       ┌────▼────┐
     │ 401     │       │ 400     │
     │UNAUTH   │       │BAD REQ  │
     └────┬────┘       └────┬────┘
          │                 │
          ▼                 ▼
┌──────────────┐   ┌─────────────────┐
│ Refresh Token│   │ RFC 7807 Format │
│              │   │ {               │
│ 1. Obtener   │   │  "title": "...",│
│    refresh   │   │  "detail":"...",│
│ 2. POST      │   │  "violations":{ │
│    /refresh  │   │    "campo":"msg"│
│ 3. Guardar   │   │  }             │
│    nuevo     │   │ }               │
│    token     │   └────────┬────────┘
│ 4. Reintentar│            │
│    request   │            ▼
│    original  │   ┌─────────────────┐
└──────┬───────┘   │ Toast Notification│
       │           │                 │
       ▼           │ ⚠️ Errores de  │
  ┌────────┐      │ validación:     │
  │SUCCESS │      │ • codigo: Solo  │
  └────────┘      │   mayúsculas    │
       │           │ • nombre: Campo │
       ▼           │   obligatorio   │
  Original         └─────────────────┘
  request OK
```

---

## 📊 Diagrama de Estados del Inventario

```
┌─────────────────────────────────────────────────────┐
│ PRODUCTO-BODEGA                                      │
│ (Registro en tabla producto_bodega)                 │
└──────────────────┬──────────────────────────────────┘
                   │
                   ▼
        ┌──────────────────┐
        │ ESTADO INICIAL    │
        │ stock_actual = 0  │
        └──────┬───────────┘
               │
               ▼ EXISTENCIA INICIAL
        ┌──────────────────┐
        │ stock_actual=100 │
        │ costo_prom=50    │
        └──────┬───────────┘
               │
               ▼ ENTRADA (Compra)
        ┌──────────────────┐
        │ stock_actual=150 │
        │ costo_prom=51.67│
        └──────┬───────────┘
               │
               ▼ SALIDA (Venta)
        ┌──────────────────┐
        │ stock_actual=120 │
        │ costo_prom=51.67│ (sin cambio)
        └──────┬───────────┘
               │
        ┌──────┴──────┐
        │             │
        ▼ TRANS OUT   ▼ ENTRADA (Ajuste)
┌──────────────┐  ┌──────────────┐
│stock_actual  │  │stock_actual  │
│= 100         │  │= 130         │
└──────────────┘  └──────┬───────┘
                         │
                         ▼ ANULAR MOVIMIENTO
                  ┌──────────────┐
                  │ Reversa último│
                  │ movimiento    │
                  │ stock_actual  │
                  │ recalculado   │
                  └──────────────┘
```

---

## 🎨 Componentes PrimeReact por Módulo

```
PRODUCTOS:
├── DataTable (lazy, paginator)
├── Column (sortable, filter)
├── Toolbar (left, right)
├── Button (success, warning, rounded)
├── Dialog (modal, p-fluid)
├── InputText (validation)
├── InputSwitch (Ver eliminados)
├── Badge (severity: success/danger)
├── ConfirmDialog
└── Toast

BODEGAS:
├── (Idéntico a Productos)

STOCK:
├── DataTable (lazy, paginator)
├── Column (sortable, filter)
├── Toolbar (con filtros inline)
├── InputNumber (min, max decimales)
├── Checkbox (Solo alertas)
├── Dropdown (filter, optionLabel custom)
├── Badge (danger con animación pulse)
└── Toast

MOVIMIENTOS:
├── TabView + TabPanel (4 tabs)
├── Card (wrapper)
├── Dropdown (con filter)
├── InputNumber (mode: decimal/currency)
├── InputText (disabled para UUID)
├── Button (submit por tab)
└── Toast
```

---

**Última actualización:** 2024-10-05  
**Versión del sistema:** 2.0
