# 📦 Frontend - Sistema ERP con React + PrimeReact

## 🏗️ Arquitectura Frontend

### Stack Tecnológico

- **React 18.3.1** - Framework UI
- **React Router DOM 7.0.0** - Enrutamiento SPA
- **PrimeReact 10.9.5** - Librería de componentes UI empresariales
- **PrimeFlex 4.0.0** - Utilidades CSS tipo Tailwind
- **Axios 1.7.7** - Cliente HTTP con interceptores
- **React Hook Form 7.45.0** - Manejo de formularios
- **React Toastify** - Notificaciones tipo toast
- **JWT Decode 4.0.0** - Decodificación de tokens JWT
- **SweetAlert2 11.14.5** - Diálogos modales

---

## 🔐 Configuración de Axios

### Archivo: `src/services/api.js`

**Características implementadas:**

#### 1. Interceptor de Request - Authorization Bearer
```javascript
api.interceptors.request.use(config => {
    const token = localStorage.getItem('token');
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});
```

#### 2. Interceptor de Response - Refresh Token Automático ante 401
```javascript
// Si recibe 401:
// 1. Obtiene refreshToken de localStorage
// 2. Llama a /api/auth/refresh
// 3. Guarda nuevo token
// 4. Reintenta request original (1 vez)
// 5. Si falla refresh → logout y redirect a /login
```

**Evita múltiples refreshes simultáneos con cola:**
```javascript
let isRefreshing = false;
let failedQueue = [];
```

#### 3. Mapeo RFC 7807 ProblemDetails → Toast
```javascript
// Backend envía:
{
    "type": "https://...",
    "title": "Errores de validación",
    "status": 400,
    "detail": "Los datos enviados contienen errores",
    "violations": {
        "codigo": "Solo letras mayúsculas, números y guiones",
        "nombre": "El nombre es obligatorio"
    }
}

// Frontend muestra:
Toast con lista de violaciones:
• codigo: Solo letras mayúsculas, números y guiones
• nombre: El nombre es obligatorio
```

**Tipos de toast según status HTTP:**
- `status >= 500` → `toast.error` (no cierra automático)
- `status >= 400` → `toast.warn` (5 segundos)
- `status < 400` → `toast.info`

---

## 🌐 Servicios REST Genéricos

### Factory Pattern: `createRESTService(resource)`

Genera servicios con operaciones CRUD completas:

```javascript
const productosService = createRESTService('productos');

// Métodos disponibles:
await productosService.list(lazyParams, includeDeleted);
await productosService.getById(id);
await productosService.create(data);
await productosService.update(id, data);
await productosService.softDelete(id);
await productosService.restore(id);
await productosService.exportCSV(lazyParams, includeDeleted);
```

### Serializador de Filtros PrimeReact → Backend Spring

**Función: `serializeLazyParams(lazyParams, includeDeleted)`**

**Input (PrimeReact DataTable event):**
```javascript
{
    first: 0,              // Índice primer elemento
    rows: 10,              // Elementos por página
    sortField: 'nombre',   // Campo de ordenamiento
    sortOrder: 1,          // 1: asc, -1: desc
    filters: {
        nombre: { value: 'ABC', matchMode: 'contains' },
        estado: { value: 'ACTIVO', matchMode: 'equals' }
    },
    globalFilter: 'busqueda general'
}
```

**Output (Backend Spring format):**
```javascript
{
    page: 0,               // Página (0-indexed)
    size: 10,              // Tamaño de página
    sort: 'nombre',        // Campo de ordenamiento
    order: 'asc',          // asc | desc
    filters: [             // Array de filtros
        { field: 'nombre', matchMode: 'contains', value: 'ABC' },
        { field: 'estado', matchMode: 'equals', value: 'ACTIVO' }
    ],
    globalFilter: 'busqueda general',
    includeDeleted: false  // Ver eliminados (ADMIN)
}
```

**Match Modes soportados:**
- `contains` - ILIKE %valor%
- `equals` - =
- `startsWith` - ILIKE valor%
- `endsWith` - ILIKE %valor
- `lt`, `lte`, `gt`, `gte` - Comparaciones numéricas

---

## 📋 Módulo de Productos

### Archivo: `src/componentes/productos/ProductosList.js`

**Features implementadas:**

#### 1. DataTable Lazy con PrimeReact
```javascript
<DataTable
    lazy
    paginator
    rows={10}
    totalRecords={totalRecords}
    loading={loading}
    onPage={onPage}        // Cambio de página
    onSort={onSort}        // Ordenamiento
    onFilter={onFilter}    // Filtros por columna
    dataKey="id"
/>
```

#### 2. Columnas con Ordenamiento y Filtros
```javascript
<Column
    field="codigo"
    header="Código"
    sortable
    filter
    filterPlaceholder="Buscar por código"
/>
```

**Columnas visualizadas:**
- **Código** - con filtro
- **Nombre** - con filtro
- **Unidad de Medida** - con filtro
- **SKU** - con filtro
- **Estado** - Badge coloreado (ACTIVO: verde, INACTIVO: rojo)
- **Creado** - Formato: DD/MM/YYYY HH:mm
- **Actualizado** - Formato: DD/MM/YYYY HH:mm
- **Acciones** - Botones: Editar, Eliminar, Restaurar

#### 3. Global Filter (búsqueda general)
```javascript
<InputText
    type="search"
    value={globalFilter}
    onChange={onGlobalFilterChange}
    placeholder="Buscar..."
/>
```

Busca en **todos los campos** del lado del backend.

#### 4. Toolbar con Acciones
```javascript
<Toolbar
    left={
        <>
            <Button label="Nuevo" icon="pi pi-plus" onClick={openNew} />
            {isAdmin && (
                <InputSwitch
                    checked={includeDeleted}
                    onChange={(e) => setIncludeDeleted(e.value)}
                />
            )}
        </>
    }
    right={
        <Button label="Exportar CSV" onClick={exportCSV} />
    }
/>
```

**Botones:**
- **Nuevo** - Abre dialog de creación (todos los roles)
- **Editar** - Abre dialog de edición (solo productos activos)
- **Eliminar** - Soft delete con confirmación (solo ADMIN)
- **Restaurar** - Reversa soft delete (solo ADMIN, solo visibles con toggle)
- **Exportar CSV** - Descarga CSV con filtros actuales

#### 5. Toggle "Ver eliminados" (ADMIN only)
```javascript
{isAdmin && (
    <InputSwitch
        id="includeDeleted"
        checked={includeDeleted}
        onChange={(e) => setIncludeDeleted(e.value)}
    />
)}
```

- Visible **solo para rol ADMIN**
- Al activar: muestra productos con `deleted_at IS NOT NULL`
- Productos eliminados muestran solo botón **Restaurar**

#### 6. Formulario con React Hook Form + Validaciones

```javascript
const { control, handleSubmit, reset, formState: { errors } } = useForm({
    defaultValues: {
        codigo: '',
        nombre: '',
        unidadMedida: '',
        sku: ''
    }
});

<Controller
    name="codigo"
    control={control}
    rules={{
        required: 'El código es obligatorio',
        pattern: {
            value: /^[A-Z0-9-]+$/,
            message: 'Solo letras mayúsculas, números y guiones'
        },
        maxLength: { value: 20, message: 'Máximo 20 caracteres' }
    }}
    render={({ field }) => (
        <InputText {...field} className={errors.codigo ? 'p-invalid' : ''} />
    )}
/>
```

**Validaciones implementadas:**
- **codigo**: @Pattern(^[A-Z0-9-]+$), @Size(max=20), @NotBlank
- **nombre**: @NotBlank, @Size(max=200)
- **unidadMedida**: @Size(max=20)
- **sku**: @Size(max=50)

#### 7. Notificaciones con Toast
```javascript
<Toast ref={toast} />

toast.current?.show({
    severity: 'success',
    summary: 'Éxito',
    detail: 'Producto creado exitosamente',
    life: 3000
});
```

**Tipos de severidad:**
- `success` - Verde
- `info` - Azul
- `warn` - Amarillo
- `error` - Rojo

#### 8. Confirm Dialog (confirmaciones)
```javascript
<ConfirmDialog />

confirmDialog({
    message: `¿Está seguro de eliminar el producto "${producto.nombre}"?`,
    header: 'Confirmar Eliminación',
    icon: 'pi pi-exclamation-triangle',
    acceptClassName: 'p-button-danger',
    accept: () => deleteProducto(producto)
});
```

#### 9. Accesibilidad (ARIA)
```html
<Button
    aria-label="Crear nuevo producto"
    tooltip="Crear nuevo"
    tooltipOptions={{ position: 'top' }}
/>

<InputText
    aria-describedby="codigo-error"
/>

<small id="codigo-error" className="p-error">
    {errors.codigo.message}
</small>
```

**Implementaciones A11y:**
- `aria-label` en botones
- `aria-describedby` en inputs con errores
- Tooltips en botones de acciones
- Roles semánticos
- Navegación por teclado (PrimeReact nativo)

---

## 🎨 Estilos CSS

### Archivo: `src/componentes/productos/ProductosList.css`

```css
.datatable-productos .p-datatable-header {
    background-color: #f8f9fa;
    border: 1px solid #dee2e6;
    padding: 1rem;
}

.datatable-productos .p-badge {
    padding: 0.25rem 0.5rem;
    font-size: 0.875rem;
}

/* Responsivo para móviles */
@media screen and (max-width: 768px) {
    .datatable-productos {
        font-size: 0.85rem;
    }
}
```

---

## 🔒 Sistema de Autenticación y Rutas

### Archivo: `src/App.js`

```javascript
<Router>
    <Navbar />
    <ToastContainer />
    
    <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/registro" element={<Registro />} />
        
        <Route path="/productos" element={
            <RutaPrivada rolesPermitidos={['ADMIN', 'OPERADOR']}>
                <ProductosList />
            </RutaPrivada>
        } />
        
        <Route path="/" element={<Navigate to="/login" replace />} />
    </Routes>
    
    <Footer />
</Router>
```

### Componente: `RutaPrivada`

```javascript
// Verifica:
// 1. Existencia de token en localStorage
// 2. Validez del token (no expirado)
// 3. Rol del usuario incluido en rolesPermitidos

// Si falla → redirect a /login
// Si OK → render children
```

---

## 🌍 Variables de Entorno

### Archivo: `.env`

```bash
REACT_APP_API_URL=http://localhost:8080/api
```

**Acceso en código:**
```javascript
const baseURL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';
```

---

## 🚀 Scripts de Desarrollo

```bash
# Instalar dependencias
npm install

# Desarrollo (Puerto 3000)
npm start

# Build de producción
npm run build

# Tests
npm test
```

---

## 📝 Flujo de Usuario - Módulo Productos

### 1. Carga Inicial
1. Usuario navega a `/productos`
2. `RutaPrivada` verifica autenticación y rol
3. `ProductosList` llama `loadProductos()`
4. `productosService.list()` envía request con paginación:
   ```
   GET /api/productos?page=0&size=10&sort=id&order=asc
   Authorization: Bearer <token>
   ```
5. Backend responde con Spring Page:
   ```json
   {
       "content": [...],
       "totalElements": 150,
       "totalPages": 15,
       "size": 10,
       "number": 0
   }
   ```
6. DataTable renderiza con paginador

### 2. Búsqueda Global
1. Usuario escribe "LAPTOP" en input de búsqueda
2. `onGlobalFilterChange` actualiza `lazyParams.globalFilter`
3. Request:
   ```
   GET /api/productos?page=0&size=10&globalFilter=LAPTOP
   ```
4. Backend busca "LAPTOP" en **todos los campos**

### 3. Filtro por Columna
1. Usuario escribe "ACTIVO" en filtro de columna Estado
2. `onFilter` actualiza `lazyParams.filters`
3. Request:
   ```
   GET /api/productos?filters=[{"field":"estado","matchMode":"equals","value":"ACTIVO"}]
   ```
4. Backend aplica filtro específico

### 4. Crear Producto (ADMIN/OPERADOR)
1. Click botón "Nuevo"
2. Dialog abre con formulario vacío
3. Usuario llena:
   - Código: PROD-001
   - Nombre: Laptop Dell Latitude
   - Unidad: UNIDAD
   - SKU: DELL-LAT-5420
4. Click "Guardar"
5. React Hook Form valida (cliente)
6. Request:
   ```
   POST /api/productos
   {
       "codigo": "PROD-001",
       "nombre": "Laptop Dell Latitude",
       "unidadMedida": "UNIDAD",
       "sku": "DELL-LAT-5420"
   }
   ```
7. Backend valida con Bean Validation (@NotBlank, @Pattern)
8. Si OK → Response 201 Created + toast success
9. Si error → Response 400 con RFC 7807 → toast con violaciones
10. Recarga DataTable

### 5. Soft Delete (ADMIN only)
1. Click botón "Eliminar"
2. ConfirmDialog: "¿Está seguro...?"
3. Usuario confirma
4. Request:
   ```
   DELETE /api/productos/{id}
   ```
5. Backend ejecuta:
   ```sql
   UPDATE inventario.producto 
   SET deleted_at = NOW(), deleted_by = 'user@email.com'
   WHERE id = ?
   ```
6. Response 204 No Content + toast success
7. Producto desaparece de tabla (excepto si toggle "Ver eliminados" activo)

### 6. Restaurar (ADMIN only)
1. ADMIN activa toggle "Ver eliminados"
2. Producto eliminado aparece con badge rojo y botón "Restaurar"
3. Click "Restaurar"
4. Request:
   ```
   POST /api/productos/{id}/restore
   ```
5. Backend ejecuta:
   ```sql
   UPDATE inventario.producto 
   SET deleted_at = NULL, deleted_by = NULL
   WHERE id = ?
   ```
6. Response 200 OK + toast success
7. Producto vuelve a estado ACTIVO

### 7. Exportar CSV
1. Click botón "Exportar CSV"
2. Request con filtros actuales:
   ```
   GET /api/productos/export/csv?page=0&size=1000&filters=[...]
   ```
3. Backend genera CSV con datos filtrados
4. Response:
   ```
   Content-Type: text/csv
   Content-Disposition: attachment; filename="productos_2024-01-15.csv"
   ```
5. Browser descarga archivo automáticamente

---

## 🛠️ Manejo de Errores

### Errores de Red
```javascript
// Sin conexión al backend
toast.error('Error de red: No se pudo conectar con el servidor');
```

### Errores de Validación (400)
```javascript
// Backend responde con RFC 7807:
{
    "title": "Errores de validación",
    "violations": {
        "codigo": "Solo letras mayúsculas, números y guiones"
    }
}

// Frontend muestra toast con lista:
Toast WARN (5s):
Errores de validación:
• codigo: Solo letras mayúsculas, números y guiones
```

### Errores de Autenticación (401)
```javascript
// 1. Interceptor detecta 401
// 2. Intenta refresh token
// 3. Si OK → reintenta request
// 4. Si falla refresh → logout automático + redirect /login
```

### Errores de Servidor (500)
```javascript
// Backend responde:
{
    "title": "Error interno del servidor",
    "detail": "NullPointerException en ProductoService.listar()"
}

// Frontend muestra:
Toast ERROR (no cierra automático):
Error interno del servidor
NullPointerException en ProductoService.listar()
```

---

## 🎯 Próximas Tareas Frontend

### Alta Prioridad
1. ✅ Configurar Axios con interceptores
2. ✅ Crear servicio REST genérico
3. ✅ Implementar módulo Productos con DataTable lazy
4. ⏳ Crear módulo **Bodegas** (similar a Productos)
5. ⏳ Crear módulo **Asignación Producto-Bodega** (gestión de stock)
6. ⏳ Crear módulo **Movimientos de Inventario**:
   - Form para Existencia Inicial
   - Form para Entrada (compra/producción)
   - Form para Salida (venta/consumo)
   - Form para Transferencia (bodega origen → destino)
   - Botón "Anular Movimiento" (ADMIN only)

### Media Prioridad
7. ⏳ Crear módulo **Kardex** (consulta histórica):
   - Filtros: Producto, Bodega, Rango de fechas
   - Tabla con: Fecha, Tipo, Entrada, Salida, Saldo Cantidad, Saldo Valor
   - Exportar PDF con datos de kardex
8. ⏳ Crear módulo **Asientos Contables**:
   - Tabla de asientos generados automáticamente
   - Detalle de asiento (debe/haber)
   - Filtros por fecha, estado, origen
9. ⏳ Implementar **Dashboard con Gráficas**:
   - Chart.js o Recharts
   - Stock actual por bodega
   - Movimientos del mes
   - Productos bajo punto de reorden

### Baja Prioridad
10. ⏳ Tests con React Testing Library
11. ⏳ Storybook para documentar componentes
12. ⏳ Mejorar accesibilidad (A11y audit)

---

## 📚 Documentación de Componentes Clave

### PrimeReact DataTable (Lazy Mode)

```javascript
<DataTable
    value={productos}        // Datos actuales
    lazy                     // Modo lazy (no filtra/ordena en frontend)
    paginator                // Habilita paginación
    rows={10}                // Elementos por página
    totalRecords={totalRecords}  // Total desde backend
    loading={loading}        // Spinner mientras carga
    first={lazyParams.first} // Índice primer elemento
    onPage={onPage}          // Handler cambio página
    onSort={onSort}          // Handler ordenamiento
    onFilter={onFilter}      // Handler filtros
/>
```

### React Hook Form

```javascript
const { control, handleSubmit, reset, formState: { errors } } = useForm({
    defaultValues: { ... }
});

// En formulario:
<Controller
    name="codigo"
    control={control}
    rules={{
        required: 'El código es obligatorio',
        pattern: { value: /regex/, message: 'Formato inválido' }
    }}
    render={({ field }) => (
        <InputText
            {...field}
            className={errors.codigo ? 'p-invalid' : ''}
        />
    )}
/>

// En submit:
handleSubmit(saveProducto)
```

---

**Documentación generada:** 2024-01  
**Versión:** 1.0  
**Autor:** Equipo de Desarrollo ERP
