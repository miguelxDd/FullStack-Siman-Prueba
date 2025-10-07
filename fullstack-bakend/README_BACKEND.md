# Backend ERP - Sistema de Inventario y Contabilidad

## 🏗️ Arquitectura Implementada

### Stack Tecnológico
- **Spring Boot 3.x** con Java 17
- **PostgreSQL 16** (schemas: `inventario`, `contabilidad`)
- **Hibernate 6.x** con JPA
- **Spring Security** con JWT
- **Flyway** para migraciones
- **Lombok** para reducir boilerplate
- **Bean Validation** (Jakarta Validation)
- **MapStruct** (planeado para mappers)

---

## 📦 Capas de la Aplicación

### 1. **Domain Layer** (`domain/`)
Entidades JPA con lógica de negocio:

#### Inventario
- `Producto.java` - Productos con soft-delete
- `Bodega.java` - Almacenes/bodegas
- `ProductoBodega.java` - Asignación producto-bodega (stock, punto de reorden)
- `Movimiento.java` - Movimientos (ENTRADA, SALIDA, INICIAL, AJUSTE, TRANSFER)
- `Kardex.java` - Registro histórico con saldos y valoración

#### Contabilidad
- `CatalogoCuentas.java` - Plan de cuentas jerárquico
- `Asiento.java` - Asientos contables
- `AsientoDetalle.java` - Líneas de asientos (debe/haber exclusivo)
- `ParamConfig.java` - Configuración de integración inventario→contabilidad

**Características:**
- ✅ Soft-delete con `@SQLRestriction` (Hibernate 6.3+)
- ✅ Auditoría con `@CreatedBy`, `@LastModifiedBy`
- ✅ `BigDecimal(18,6)` para precisión monetaria
- ✅ `Instant` (TIMESTAMPTZ) para fechas UTC
- ✅ Enums type-safe
- ✅ Métodos de negocio (validaciones, cálculos)

### 2. **Application Layer** (`application/dto/`)
DTOs con Bean Validation:
- `ProductoDTO`, `BodegaDTO`, `AsignacionProductoBodegaDTO`
- `MovimientoDTO`, `KardexDTO`
- `AsientoDTO`, `AsientoDetalleDTO`
- `StockConsultaDTO`

**Validaciones:**
- `@NotBlank`, `@NotNull`, `@Pattern`, `@DecimalMin`, `@Digits`

### 3. **Repository Layer** (`repositorio/`)
Repositorios Spring Data JPA:
- Extienden `JpaRepository` y `JpaSpecificationExecutor`
- Queries custom con `@Query`
- **Pessimistic locking** para concurrencia:
  ```java
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<ProductoBodega> findByProductoIdAndBodegaIdForUpdate(...)
  ```

### 4. **Service Layer** (`servicio/`)

#### `MovimientoService` ⭐
**Lógica compleja de inventario:**

##### Existencias Iniciales
```java
registrarExistenciaInicial(productoId, bodegaId, cantidad, costoUnitario, ...)
```
- Establece costo promedio inicial
- Crea kardex con saldo inicial

##### Entradas (Compras, Ajustes Positivos)
```java
registrarEntrada(productoId, bodegaId, cantidad, costoUnitario, ...)
```
- **Costo Promedio Ponderado:**
  ```
  Nuevo Costo Promedio = (SaldoValor + cantidad * costoNuevo) / (SaldoCantidad + cantidad)
  ```
- Actualiza stock
- Genera kardex con nuevo saldo
- Dispara contabilización automática

##### Salidas (Ventas, Consumos, Ajustes Negativos)
```java
registrarSalida(productoId, bodegaId, cantidad, ...)
```
- Usa **costo promedio actual** del último kardex
- Valida stock suficiente (lanza `StockInsuficienteException` si no hay)
- Actualiza stock
- Genera kardex con nuevo saldo
- Dispara contabilización

##### Transferencias entre Bodegas
```java
registrarTransferencia(productoId, bodegaOrigen, bodegaDestino, cantidad, ...)
```
- **Transacción atómica:** SALIDA de origen + ENTRADA a destino
- Mantiene mismo costo promedio
- No genera asientos contables (configurado en `param_config`)

##### Anulación de Movimientos
```java
anularMovimiento(movimientoId, motivo, usuario)
```
- Revierte el stock
- Marca movimiento como ANULADO
- Genera **asiento contable inverso** (DEBE ↔ HABER)

**Características:**
- ✅ **Idempotency Key** obligatoria (evita duplicados)
- ✅ **Pessimistic Locking** para concurrencia
- ✅ **Transaccional** (`@Transactional`)
- ✅ Validaciones de negocio
- ✅ Excepciones custom

#### `ContabilizacionService` ⭐
**Integración Inventario → Contabilidad:**

```java
generarAsientoParaMovimiento(Movimiento mov, BigDecimal costoReal, String usuario)
```

**Flujo:**
1. Consulta `contabilidad.param_config` por tipo de movimiento (evento)
2. Valida que `aplica_asiento = TRUE`
3. Valida cuentas activas y que aceptan movimiento
4. Calcula monto: `cantidad × costo_unitario`
5. Interpola glosa con placeholders: `{producto}`, `{bodega}`, `{cantidad}`
6. Genera referencia: `"MOV:{id}|PROD:{codigo}|BOD:{codigo}"`
7. Crea `Asiento` con 2 `AsientoDetalle` (debe/haber)
8. Valida balance: `total_debe = total_haber`
9. **Contabiliza inmediatamente** (estado → CONTABILIZADO)

**Anulación:**
```java
generarAsientoInverso(Movimiento mov, ...)
```
- Crea asiento con DEBE ↔ HABER invertido
- Glosa incluye motivo de anulación

**Activación:**
```properties
inventory.accounting.autoPost=true
```

### 5. **Controller Layer** (`controlador/`)

#### `ProductoControlador`
```
POST   /api/productos              @PreAuthorize('ADMIN', 'OPERADOR')
PUT    /api/productos/{id}         @PreAuthorize('ADMIN', 'OPERADOR')
DELETE /api/productos/{id}         @PreAuthorize('ADMIN')
POST   /api/productos/{id}/restore @PreAuthorize('ADMIN')
GET    /api/productos              Paginado con Pageable
GET    /api/productos/{id}
```

#### `MovimientoControlador`
```
POST   /api/existencias-iniciales          @PreAuthorize('ADMIN')
POST   /api/movimientos/entradas           @PreAuthorize('ADMIN', 'OPERADOR')
POST   /api/movimientos/salidas            @PreAuthorize('ADMIN', 'OPERADOR')
POST   /api/movimientos/transferencias     @PreAuthorize('ADMIN', 'OPERADOR')
DELETE /api/movimientos/{id}/anular        @PreAuthorize('ADMIN')
```

### 6. **Exception Handling** (`excepciones/`)

#### `GlobalExceptionHandler` (RFC 7807 ProblemDetails)
```json
{
  "type": "https://erp.siman.com/problems/stock-insuficiente",
  "title": "Stock Insuficiente",
  "status": 409,
  "detail": "Stock insuficiente. Disponible: 5, Requerido: 10",
  "details": {
    "productoId": 1,
    "bodegaId": 2,
    "stockDisponible": 5,
    "cantidadRequerida": 10
  }
}
```

**Excepciones manejadas:**
- `MethodArgumentNotValidException` → 400 con `violations[]`
- `StockInsuficienteException` → 409
- `MovimientoDuplicadoException` → 409 (idempotency key duplicada)
- `IllegalArgumentException` → 400
- `IllegalStateException` → 409
- `Exception` → 500

---

## 🔐 Seguridad y Auditoría

### JWT Authentication
Ya implementado en el proyecto base:
- `JwtAutenticacionFiltro` intercepta requests
- Extrae token del header `Authorization: Bearer <token>`
- Valida y carga `Authentication` en `SecurityContext`

### JPA Auditing
```java
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {
    @Bean
    public AuditorAware<String> auditorProvider() {
        // Extrae username del SecurityContext (JWT)
        return () -> Optional.of(auth.getName());
    }
}
```

**Campos auditados automáticamente:**
- `@CreatedDate` → `created_at`
- `@CreatedBy` → `created_by` (username del JWT)
- `@LastModifiedDate` → `updated_at`
- `@LastModifiedBy` → `updated_by` (username del JWT)

---

## 🗄️ Base de Datos

### Schemas
- `inventario` - Productos, bodegas, movimientos, kardex
- `contabilidad` - Cuentas, asientos, param_config

### Migraciones Flyway
```
src/main/resources/db/migration/
├── V1__schema_inventario_contabilidad.sql
├── V2__seed_datos_minimos.sql
├── V3__soft_deletes_auditoria.sql
└── V4__param_config_integracion_contable.sql
```

### Integridad Referencial
- **Soft-delete en cascada** (triggers en BD)
- **Constraints:**
  - `chk_asiento_balance`: `total_debe = total_haber`
  - `chk_detalle_debe_xor_haber`: Debe XOR Haber (exclusivo)
  - `chk_param_config_cuentas`: Debe ≠ Haber si `aplica_asiento = TRUE`

---

## 🚀 Flujo de Negocio

### Ejemplo: Entrada por Compra

**Request:**
```json
POST /api/movimientos/entradas
{
  "tipo": "ENTRADA",
  "productoId": 1,
  "bodegaId": 2,
  "cantidad": 100,
  "costoUnitario": 50.00,
  "fecha": "2025-10-05",
  "descripcion": "Compra proveedor ABC",
  "referenciaExterna": "PO-12345",
  "idempotencyKey": "uuid-generated-by-client"
}
```

**Procesamiento:**
1. Valida `idempotencyKey` única
2. Bloquea `producto_bodega` con `PESSIMISTIC_WRITE`
3. Lee último kardex para calcular promedio:
   - Saldo anterior: 50 unid × $40 = $2,000
   - Nueva entrada: 100 unid × $50 = $5,000
   - **Nuevo promedio: $7,000 / 150 = $46.67**
4. Crea `Movimiento` con `costo_unitario = 50` (costo de compra)
5. Actualiza `stock_actual` en `producto_bodega`: 150
6. Crea `Kardex`:
   ```
   cantidad_in: 100
   costo_unitario: 50
   saldo_cantidad: 150
   saldo_valor: 7000
   ```
7. Consulta `param_config` para evento `ENTRADA_COMPRA`:
   - `cuenta_debe_id`: 1105 (Inventarios)
   - `cuenta_haber_id`: 2101 (Proveedores)
   - `glosa_template`: "Compra {producto} bodega {bodega}"
8. Genera `Asiento`:
   ```
   numero: "2025-00023"
   fecha: 2025-10-05
   glosa: "Compra Laptop Dell bodega BOD-01 - Ref: MOV:uuid|PROD:PROD-01|BOD:BOD-01"
   total_debe: 5000
   total_haber: 5000
   detalles:
     - cuenta: 1105, debe: 5000
     - cuenta: 2101, haber: 5000
   estado: CONTABILIZADO
   ```

**Response:**
```json
{
  "id": "uuid-del-movimiento"
}
```

### Ejemplo: Salida por Venta

**Request:**
```json
POST /api/movimientos/salidas
{
  "tipo": "SALIDA",
  "productoId": 1,
  "bodegaId": 2,
  "cantidad": 30,
  "fecha": "2025-10-06",
  "descripcion": "Venta cliente XYZ",
  "idempotencyKey": "uuid-generated-by-client-2"
}
```

**Procesamiento:**
1. Bloquea `producto_bodega`
2. Valida stock: `150 >= 30` ✅
3. Lee último kardex: **costo promedio = $46.67**
4. Crea `Movimiento` con `costo_unitario = 46.67` (promedio)
5. Actualiza stock: `150 - 30 = 120`
6. Crea `Kardex`:
   ```
   cantidad_out: 30
   costo_unitario: 46.67
   saldo_cantidad: 120
   saldo_valor: 7000 - (30 × 46.67) = 5599.90
   ```
7. Genera `Asiento`:
   ```
   cuenta_debe: 5101 (Costo de Ventas)
   cuenta_haber: 1105 (Inventarios)
   monto: 30 × 46.67 = 1400.10
   ```

---

## ✅ Validaciones Implementadas

### Bean Validation
- Códigos: Alfanuméricos mayúsculas + guiones
- Cantidades: `@DecimalMin("0.000001")`, `@Digits(integer=15, fraction=6)`
- Longitudes: `@Size(max=...)`

### Validaciones de Negocio
- Stock suficiente para salidas
- Idempotency key única
- Cuentas activas y que aceptan movimiento
- Balance de asientos: `debe = haber`
- Debe XOR Haber en detalles

### Concurrencia
- **Pessimistic locking** en `producto_bodega`
- Transacciones `@Transactional`

---

## 📊 Endpoints Pendientes (Próxima Fase)

```
GET /api/bodegas
POST /api/bodegas
PUT /api/bodegas/{id}
DELETE /api/bodegas/{id}

POST /api/asignaciones (producto↔bodega)
GET /api/stock (consulta stock con costos)

GET /api/kardex?productoId=&bodegaId=&fechaDesde=&fechaHasta=
GET /api/movimientos (listado paginado)

GET /api/asientos
GET /api/asientos/{id}
```

---

## 🛠️ Configuración

### application.properties
```properties
# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/fullStackSiman
spring.datasource.username=postgres
spring.datasource.password=ah18059

# JPA/Hibernate
spring.jpa.hibernate.ddl-auto=none
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.default_schema=public

# Flyway
spring.flyway.enabled=true
spring.flyway.schemas=public,inventario,contabilidad
spring.flyway.create-schemas=true

# JWT
jwt.secret=<secret-key>
jwt.expiration-minutes=15

# Contabilización Automática
inventory.accounting.autoPost=true
```

---

## 📝 Próximos Pasos

1. **MapStruct Mappers** - Automatizar Entity ↔ DTO
2. **Specifications** - Filtros dinámicos avanzados
3. **Endpoints faltantes** - Bodegas, Stock, Kardex, Asientos
4. **Tests** - Unitarios (JUnit + Mockito) e Integración (TestContainers)
5. **Documentación OpenAPI** - Swagger/Springdoc
6. **Métricas** - Spring Boot Actuator + Prometheus
7. **Cache** - Redis para consultas frecuentes (stock, costo promedio)

---

## 👨‍💻 Arquitecto
**Especialista Backend Spring Boot 3 / Contador Técnico**

Implementación completa de ERP con:
- ✅ 9 Entidades JPA
- ✅ 8 DTOs con validación
- ✅ 8 Repositories con locking
- ✅ 3 Services core (Movimiento, Contabilización, Producto)
- ✅ 2 Controllers REST
- ✅ Global Exception Handler RFC 7807
- ✅ JPA Auditing con JWT
- ✅ Contabilización automática
- ✅ Costo promedio ponderado
- ✅ Idempotency
- ✅ Soft-delete
