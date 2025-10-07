# 🔗 Guía de Integración Backend ↔ Frontend

## 📋 Tabla de Contenidos
1. [Resumen del Sistema](#resumen-del-sistema)
2. [Configuración de Entornos](#configuración-de-entornos)
3. [Flujo de Autenticación](#flujo-de-autenticación)
4. [Contrato de API - Productos](#contrato-de-api-productos)
5. [Manejo de Errores RFC 7807](#manejo-de-errores-rfc-7807)
6. [Testing de Integración](#testing-de-integración)
7. [Despliegue](#despliegue)

---

## 🎯 Resumen del Sistema

### Backend (Spring Boot 3)
- **Puerto:** 8080
- **Base URL:** `http://localhost:8080/api`
- **Base de datos:** PostgreSQL 16 (localhost:5432/fullStackSiman)
- **Autenticación:** JWT con Refresh Token
- **Formato de errores:** RFC 7807 ProblemDetails

### Frontend (React 18)
- **Puerto:** 3000
- **Base URL:** `http://localhost:3000`
- **Cliente HTTP:** Axios con interceptores
- **UI Library:** PrimeReact 10.9.5

---

## ⚙️ Configuración de Entornos

### 1. Backend: `application.properties`

```properties
# Base de datos
spring.datasource.url=jdbc:postgresql://localhost:5432/fullStackSiman
spring.datasource.username=postgres
spring.datasource.password=ah18059

# Flyway
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-on-migrate=true

# JPA
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.hibernate.ddl-auto=validate

# Security
jwt.secret=tu_clave_secreta_super_segura_de_al_menos_256_bits
jwt.expiration=3600000
jwt.refresh.expiration=86400000

# CORS
cors.allowed.origins=http://localhost:3000,http://localhost:8080

# Contabilidad automática
inventory.accounting.autoPost=true

# Server
server.port=8080
```

### 2. Frontend: `.env`

```bash
REACT_APP_API_URL=http://localhost:8080/api
```

### 3. Iniciar PostgreSQL (Docker)

```bash
docker run -d \
  --name postgres-erp \
  -e POSTGRES_DB=fullStackSiman \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=ah18059 \
  -p 5432:5432 \
  postgres:16-alpine
```

O usar el `docker-compose.yml` del proyecto:

```bash
cd C:\Users\migue\Documents\ERP
docker-compose up -d
```

---

## 🔐 Flujo de Autenticación

### 1. Login

**Frontend:**
```javascript
// POST /api/auth/login
const response = await axios.post('/auth/login', {
    username: 'admin@example.com',
    password: 'Admin123!'
});

// Response:
{
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "550e8400-e29b-41d4-a716-446655440000",
    "expiresIn": 3600000
}

// Guardar tokens
localStorage.setItem('token', response.data.token);
localStorage.setItem('refreshToken', response.data.refreshToken);
localStorage.setItem('user', JSON.stringify(jwtDecode(response.data.token)));
```

**Backend:**
```java
@PostMapping("/login")
public ResponseEntity<TokenResponse> login(@RequestBody @Valid LoginRequest request) {
    // 1. Validar credenciales
    // 2. Generar JWT token
    // 3. Crear RefreshToken en BD
    // 4. Retornar TokenResponse
}
```

### 2. Request Autenticado

**Frontend (automático con interceptor):**
```javascript
// Configurado en api.js:
api.interceptors.request.use(config => {
    const token = localStorage.getItem('token');
    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

// Uso:
await productosService.list(); // Token agregado automáticamente
```

### 3. Refresh Token ante 401

**Frontend (automático con interceptor):**
```javascript
api.interceptors.response.use(
    response => response,
    async error => {
        if (error.response?.status === 401 && !originalRequest._retry) {
            // 1. Obtener refreshToken de localStorage
            const refreshToken = localStorage.getItem('refreshToken');
            
            // 2. Llamar endpoint de refresh
            const response = await axios.post('/auth/refresh', { refreshToken });
            
            // 3. Guardar nuevo token
            localStorage.setItem('token', response.data.token);
            
            // 4. Reintentar request original
            originalRequest.headers.Authorization = `Bearer ${response.data.token}`;
            return api(originalRequest);
        }
        return Promise.reject(error);
    }
);
```

**Backend:**
```java
@PostMapping("/refresh")
public ResponseEntity<TokenResponse> refresh(@RequestBody RefreshTokenRequest request) {
    // 1. Validar refreshToken en BD
    // 2. Verificar no expirado
    // 3. Generar nuevo JWT token
    // 4. Actualizar refreshToken (opcional)
    // 5. Retornar nuevo TokenResponse
}
```

### 4. Logout

**Frontend:**
```javascript
const refreshToken = localStorage.getItem('refreshToken');

await axios.post(`/auth/logout?refreshToken=${refreshToken}`);

// Limpiar localStorage
localStorage.removeItem('token');
localStorage.removeItem('refreshToken');
localStorage.removeItem('user');

// Redirect a login
navigate('/login');
```

**Backend:**
```java
@PostMapping("/logout")
public ResponseEntity<Void> logout(@RequestParam String refreshToken) {
    // 1. Buscar RefreshToken en BD
    // 2. Marcar como revocado o eliminar
    // 3. Retornar 204 No Content
}
```

---

## 📡 Contrato de API - Productos

### 1. Listar Productos (Paginado)

**Request:**
```http
GET /api/productos?page=0&size=10&sort=nombre&order=asc&globalFilter=laptop&includeDeleted=false
Authorization: Bearer <token>
```

**Query Params:**
| Parámetro | Tipo | Requerido | Descripción |
|-----------|------|-----------|-------------|
| page | integer | No (default: 0) | Número de página (0-indexed) |
| size | integer | No (default: 10) | Tamaño de página |
| sort | string | No (default: id) | Campo de ordenamiento |
| order | string | No (default: asc) | asc o desc |
| globalFilter | string | No | Búsqueda global en todos los campos |
| filters | JSON[] | No | Array de filtros específicos |
| includeDeleted | boolean | No (default: false) | Incluir productos eliminados (ADMIN) |

**Response 200 OK:**
```json
{
    "content": [
        {
            "id": 1,
            "codigo": "PROD-001",
            "nombre": "Laptop Dell Latitude 5420",
            "unidadMedida": "UNIDAD",
            "sku": "DELL-LAT-5420",
            "estado": "ACTIVO",
            "createdAt": "2024-01-15T10:30:00Z",
            "updatedAt": "2024-01-15T10:30:00Z",
            "createdBy": "admin@example.com",
            "updatedBy": "admin@example.com",
            "deletedAt": null,
            "deletedBy": null
        }
    ],
    "pageable": {
        "sort": {
            "sorted": true,
            "unsorted": false,
            "empty": false
        },
        "pageNumber": 0,
        "pageSize": 10,
        "offset": 0,
        "paged": true,
        "unpaged": false
    },
    "totalElements": 150,
    "totalPages": 15,
    "last": false,
    "size": 10,
    "number": 0,
    "sort": {
        "sorted": true,
        "unsorted": false,
        "empty": false
    },
    "numberOfElements": 10,
    "first": true,
    "empty": false
}
```

**Frontend:**
```javascript
const response = await productosService.list({
    first: 0,
    rows: 10,
    sortField: 'nombre',
    sortOrder: 1,
    globalFilter: 'laptop'
}, false);

setProductos(response.content);
setTotalRecords(response.totalElements);
```

### 2. Obtener Producto por ID

**Request:**
```http
GET /api/productos/1
Authorization: Bearer <token>
```

**Response 200 OK:**
```json
{
    "id": 1,
    "codigo": "PROD-001",
    "nombre": "Laptop Dell Latitude 5420",
    "unidadMedida": "UNIDAD",
    "sku": "DELL-LAT-5420",
    "estado": "ACTIVO",
    "createdAt": "2024-01-15T10:30:00Z",
    "updatedAt": "2024-01-15T10:30:00Z",
    "createdBy": "admin@example.com",
    "updatedBy": "admin@example.com"
}
```

**Response 404 Not Found:**
```json
{
    "type": "https://api.example.com/errors/not-found",
    "title": "Producto no encontrado",
    "status": 404,
    "detail": "No se encontró el producto con ID: 999",
    "instance": "/api/productos/999",
    "timestamp": "2024-01-15T10:30:00Z"
}
```

### 3. Crear Producto

**Request:**
```http
POST /api/productos
Authorization: Bearer <token>
Content-Type: application/json

{
    "codigo": "PROD-002",
    "nombre": "Mouse Logitech MX Master 3",
    "unidadMedida": "UNIDAD",
    "sku": "LOGI-MX-M3"
}
```

**Response 201 Created:**
```json
{
    "id": 2,
    "codigo": "PROD-002",
    "nombre": "Mouse Logitech MX Master 3",
    "unidadMedida": "UNIDAD",
    "sku": "LOGI-MX-M3",
    "estado": "ACTIVO",
    "createdAt": "2024-01-15T10:35:00Z",
    "updatedAt": "2024-01-15T10:35:00Z",
    "createdBy": "admin@example.com",
    "updatedBy": "admin@example.com"
}
```

**Response 400 Bad Request (validación):**
```json
{
    "type": "https://api.example.com/errors/validation",
    "title": "Errores de validación",
    "status": 400,
    "detail": "Los datos enviados contienen errores",
    "instance": "/api/productos",
    "timestamp": "2024-01-15T10:35:00Z",
    "violations": {
        "codigo": "Solo letras mayúsculas, números y guiones",
        "nombre": "El nombre es obligatorio"
    }
}
```

**Response 409 Conflict (código duplicado):**
```json
{
    "type": "https://api.example.com/errors/conflict",
    "title": "Código de producto duplicado",
    "status": 409,
    "detail": "Ya existe un producto con el código: PROD-002",
    "instance": "/api/productos",
    "timestamp": "2024-01-15T10:35:00Z"
}
```

### 4. Actualizar Producto

**Request:**
```http
PUT /api/productos/2
Authorization: Bearer <token>
Content-Type: application/json

{
    "codigo": "PROD-002",
    "nombre": "Mouse Logitech MX Master 3S",
    "unidadMedida": "UNIDAD",
    "sku": "LOGI-MX-M3S"
}
```

**Response 200 OK:**
```json
{
    "id": 2,
    "codigo": "PROD-002",
    "nombre": "Mouse Logitech MX Master 3S",
    "unidadMedida": "UNIDAD",
    "sku": "LOGI-MX-M3S",
    "estado": "ACTIVO",
    "createdAt": "2024-01-15T10:35:00Z",
    "updatedAt": "2024-01-15T10:40:00Z",
    "createdBy": "admin@example.com",
    "updatedBy": "admin@example.com"
}
```

### 5. Soft Delete Producto

**Request:**
```http
DELETE /api/productos/2
Authorization: Bearer <token>
```

**Response 204 No Content**

**Backend (SQL ejecutado):**
```sql
UPDATE inventario.producto 
SET deleted_at = NOW(), 
    deleted_by = 'admin@example.com'
WHERE id = 2
```

### 6. Restaurar Producto

**Request:**
```http
POST /api/productos/2/restore
Authorization: Bearer <token>
```

**Response 200 OK:**
```json
{
    "id": 2,
    "codigo": "PROD-002",
    "nombre": "Mouse Logitech MX Master 3S",
    "estado": "ACTIVO",
    "deletedAt": null,
    "deletedBy": null
}
```

### 7. Exportar CSV

**Request:**
```http
GET /api/productos/export/csv?page=0&size=1000&sort=codigo&order=asc
Authorization: Bearer <token>
Accept: text/csv
```

**Response 200 OK:**
```
Content-Type: text/csv
Content-Disposition: attachment; filename="productos_2024-01-15.csv"

ID,Código,Nombre,Unidad,SKU,Estado,Creado,Actualizado
1,PROD-001,Laptop Dell Latitude 5420,UNIDAD,DELL-LAT-5420,ACTIVO,2024-01-15 10:30:00,2024-01-15 10:30:00
2,PROD-002,Mouse Logitech MX Master 3S,UNIDAD,LOGI-MX-M3S,ACTIVO,2024-01-15 10:35:00,2024-01-15 10:40:00
```

---

## 🚨 Manejo de Errores RFC 7807

### Formato Estándar

Todos los errores del backend siguen RFC 7807:

```json
{
    "type": "https://api.example.com/errors/{error-type}",
    "title": "Título legible del error",
    "status": 400,
    "detail": "Descripción detallada del error",
    "instance": "/api/productos",
    "timestamp": "2024-01-15T10:30:00Z",
    "violations": {
        "campo1": "mensaje de error 1",
        "campo2": "mensaje de error 2"
    }
}
```

### Mapeo Frontend → Toast

**Implementado en `api.js`:**

```javascript
const handleProblemDetails = (problemDetail) => {
    const { title, detail, status, violations } = problemDetail;
    
    // Toast según status
    const toastType = status >= 500 ? 'error' : status >= 400 ? 'warn' : 'info';
    
    // Si hay violations (Bean Validation)
    if (violations && Object.keys(violations).length > 0) {
        toast[toastType](
            <div>
                <strong>{title}</strong>
                <ul>
                    {Object.entries(violations).map(([field, msg]) => (
                        <li key={field}><strong>{field}:</strong> {msg}</li>
                    ))}
                </ul>
            </div>,
            { autoClose: 6000 }
        );
        return;
    }
    
    // Error simple
    toast[toastType](`${title}: ${detail}`, {
        autoClose: status >= 500 ? false : 5000
    });
};
```

### Ejemplos de Errores

#### 1. Validación (400)
```json
{
    "type": "https://api.example.com/errors/validation",
    "title": "Errores de validación",
    "status": 400,
    "detail": "Los datos enviados contienen errores",
    "violations": {
        "codigo": "Solo letras mayúsculas, números y guiones",
        "nombre": "El nombre no puede estar vacío"
    }
}
```

**Toast mostrado:**
```
⚠️ Errores de validación:
• codigo: Solo letras mayúsculas, números y guiones
• nombre: El nombre no puede estar vacío
```

#### 2. Stock Insuficiente (400)
```json
{
    "type": "https://api.example.com/errors/stock-insuficiente",
    "title": "Stock insuficiente",
    "status": 400,
    "detail": "No hay suficiente stock del producto PROD-001 en bodega BOD-001. Disponible: 5, Requerido: 10"
}
```

**Toast mostrado:**
```
⚠️ Stock insuficiente
No hay suficiente stock del producto PROD-001 en bodega BOD-001. 
Disponible: 5, Requerido: 10
```

#### 3. Movimiento Duplicado (409)
```json
{
    "type": "https://api.example.com/errors/movimiento-duplicado",
    "title": "Movimiento duplicado",
    "status": 409,
    "detail": "Ya existe un movimiento con la clave de idempotencia: COMPRA-2024-001"
}
```

#### 4. Error de Servidor (500)
```json
{
    "type": "https://api.example.com/errors/internal-server-error",
    "title": "Error interno del servidor",
    "status": 500,
    "detail": "NullPointerException en ProductoService.listar()"
}
```

**Toast mostrado (no cierra automáticamente):**
```
❌ Error interno del servidor
NullPointerException en ProductoService.listar()
```

---

## 🧪 Testing de Integración

### 1. Postman Collection

Importar colección para testing manual:

**productos.postman_collection.json:**
```json
{
    "info": {
        "name": "ERP - Productos API",
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
    },
    "item": [
        {
            "name": "1. Login",
            "request": {
                "method": "POST",
                "header": [],
                "body": {
                    "mode": "raw",
                    "raw": "{\n    \"username\": \"admin@example.com\",\n    \"password\": \"Admin123!\"\n}",
                    "options": {
                        "raw": {
                            "language": "json"
                        }
                    }
                },
                "url": {
                    "raw": "{{base_url}}/auth/login",
                    "host": ["{{base_url}}"],
                    "path": ["auth", "login"]
                }
            }
        },
        {
            "name": "2. Listar Productos",
            "request": {
                "method": "GET",
                "header": [
                    {
                        "key": "Authorization",
                        "value": "Bearer {{token}}",
                        "type": "text"
                    }
                ],
                "url": {
                    "raw": "{{base_url}}/productos?page=0&size=10",
                    "host": ["{{base_url}}"],
                    "path": ["productos"],
                    "query": [
                        {"key": "page", "value": "0"},
                        {"key": "size", "value": "10"}
                    ]
                }
            }
        }
    ],
    "variable": [
        {
            "key": "base_url",
            "value": "http://localhost:8080/api"
        },
        {
            "key": "token",
            "value": ""
        }
    ]
}
```

### 2. Test Frontend (React Testing Library)

```javascript
// ProductosList.test.js
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import ProductosList from './ProductosList';
import productosService from '../../services/productosService';

jest.mock('../../services/productosService');

describe('ProductosList', () => {
    test('debe cargar y mostrar productos', async () => {
        productosService.list.mockResolvedValue({
            content: [
                {
                    id: 1,
                    codigo: 'PROD-001',
                    nombre: 'Laptop Dell',
                    estado: 'ACTIVO'
                }
            ],
            totalElements: 1
        });
        
        render(<ProductosList />);
        
        await waitFor(() => {
            expect(screen.getByText('PROD-001')).toBeInTheDocument();
            expect(screen.getByText('Laptop Dell')).toBeInTheDocument();
        });
    });
    
    test('debe abrir dialog al hacer click en Nuevo', async () => {
        render(<ProductosList />);
        
        const nuevoBtn = screen.getByRole('button', { name: /nuevo/i });
        await userEvent.click(nuevoBtn);
        
        expect(screen.getByText('Nuevo Producto')).toBeInTheDocument();
    });
});
```

### 3. Test Backend (JUnit + TestContainers)

```java
@SpringBootTest
@Testcontainers
class ProductoControladorTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void debeCrearProductoConDatosValidos() throws Exception {
        String requestBody = """
            {
                "codigo": "PROD-001",
                "nombre": "Laptop Dell",
                "unidadMedida": "UNIDAD",
                "sku": "DELL-001"
            }
        """;
        
        mockMvc.perform(post("/api/productos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("PROD-001"))
                .andExpect(jsonPath("$.nombre").value("Laptop Dell"));
    }
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void debeRetornar400ConValidacionInvalida() throws Exception {
        String requestBody = """
            {
                "codigo": "prod-001",
                "nombre": ""
            }
        """;
        
        mockMvc.perform(post("/api/productos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Errores de validación"))
                .andExpect(jsonPath("$.violations.codigo").exists())
                .andExpect(jsonPath("$.violations.nombre").exists());
    }
}
```

---

## 🚀 Despliegue

### Desarrollo Local

**1. Backend:**
```bash
cd C:\Users\migue\Documents\ERP\fullstack-bakend\fullstack-bakend
mvnw spring-boot:run
```

**2. Frontend:**
```bash
cd C:\Users\migue\Documents\ERP\productos-app
npm start
```

**3. Acceder:**
- Frontend: http://localhost:3000
- Backend: http://localhost:8080/api
- Swagger UI: http://localhost:8080/swagger-ui.html

### Producción

**Backend (JAR):**
```bash
mvnw clean package -DskipTests
java -jar target/fullstack-bakend-0.0.1-SNAPSHOT.jar
```

**Frontend (Build):**
```bash
npm run build
# Servir carpeta build/ con Nginx o Apache
```

**Docker Compose:**
```yaml
version: '3.8'

services:
  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: fullStackSiman
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: ah18059
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
  
  backend:
    build: ./fullstack-bakend/fullstack-bakend
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/fullStackSiman
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: ah18059
    depends_on:
      - postgres
  
  frontend:
    build: ./productos-app
    ports:
      - "3000:80"
    depends_on:
      - backend

volumes:
  postgres_data:
```

---

## 📌 Checklist de Integración

### Backend
- [x] Flyway migrations ejecutadas (V1-V4)
- [x] Entities JPA creadas (9 files)
- [x] DTOs con Bean Validation (8 files)
- [x] Repositories con queries (8 files)
- [x] Services con lógica de negocio (3 files)
- [x] Controllers con endpoints REST (MovimientoControlador completo)
- [x] GlobalExceptionHandler con RFC 7807 (pendiente actualizar)
- [x] JpaAuditingConfig con SecurityContext
- [x] CORS configurado para localhost:3000
- [x] JWT Security configurado
- [ ] ProductoControlador actualizado (pendiente)
- [ ] Endpoints de exportación CSV
- [ ] OpenAPI/Swagger documentation

### Frontend
- [x] Axios configurado con interceptores
- [x] Interceptor Authorization Bearer
- [x] Interceptor Refresh Token automático
- [x] Mapeo RFC 7807 → Toast
- [x] Servicios REST genéricos (createRESTService)
- [x] Serializador PrimeReact → Spring
- [x] Módulo Productos completo (DataTable lazy)
- [x] React Hook Form con validaciones
- [x] Toggle "Ver eliminados" (ADMIN only)
- [x] Confirmaciones con ConfirmDialog
- [x] Accesibilidad (ARIA labels)
- [ ] Módulo Bodegas
- [ ] Módulo Movimientos
- [ ] Módulo Kardex
- [ ] Módulo Asientos Contables
- [ ] Dashboard con gráficas

---

**Guía generada:** 2024-01  
**Última actualización:** 2024-01-15
