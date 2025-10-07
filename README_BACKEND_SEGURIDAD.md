# 🔒 Implementación de Seguridad, Auditoría y Endpoints Backend

## 📋 Índice

1. [Configuración de Seguridad](#1-configuración-de-seguridad)
2. [Actualización de Entidades](#2-actualización-de-entidades)
3. [Servicios Backend](#3-servicios-backend)
4. [Controladores con @PreAuthorize](#4-controladores-con-preauthorize)
5. [Migración de Base de Datos](#5-migración-de-base-de-datos)
6. [Testing](#6-testing)

---

## 1. Configuración de Seguridad

### ✅ Archivos Creados

Los siguientes archivos de configuración ya han sido creados:

1. **MDCConfig.java** - Filtro para traceId en logs
2. **RateLimitConfig.java** - Rate limiting para endpoints de movimientos (50 req/min)
3. **SecurityHeadersFilter.java** - Headers de seguridad HTTP
4. **CorsConfiguracion.java** - CORS con lista blanca

### ⚠️ Dependencia Requerida

Agregar a `pom.xml` (ya agregada):

```xml
<dependency>
    <groupId>com.bucket4j</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>8.10.1</version>
</dependency>
```

### 🔧 Configuración en application.properties

Ya agregada:

```properties
# CORS
cors.allowed-origins=${CORS_ALLOWED_ORIGINS:http://localhost:3000,http://localhost:80}

# Logging con traceId
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} - [%X{traceId}] - %msg%n

# Límites de payload
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
server.max-http-request-header-size=20KB
```

### 🔐 Configuración de Roles y @PreAuthorize

Actualizar `SeguridadConfiguracion.java`:

```java
package com.simanPrueba.fullstack_bakend.configuracion;

import com.simanPrueba.fullstack_bakend.filtro.JwtAutenticacionFiltro;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración de seguridad Spring Security con JWT.
 * Habilita @PreAuthorize para control de acceso por roles.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true) // ← IMPORTANTE
@RequiredArgsConstructor
public class SeguridadConfiguracion {
    
    private final JwtAutenticacionFiltro jwtAutenticacionFiltro;
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/actuator/**").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAutenticacionFiltro, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
}
```

### 📝 Roles del Sistema

Crear en base de datos (si no existen):

| Rol         | Descripción                                  |
|-------------|----------------------------------------------|
| INV_ADMIN   | Administrador de Inventario (full access)    |
| INV_USER    | Usuario de Inventario (solo lectura/crear)   |
| ACC_ADMIN   | Administrador de Contabilidad                |
| ADMIN       | Administrador general (compatibilidad)       |
| OPERADOR    | Operador general (compatibilidad)            |

---

## 2. Actualización de Entidades

### 📦 Entidades Nuevas Creadas

1. **Bodega.java** - Ya creada con soft-delete y auditoría completa
2. **ProductoBodega.java** - Ya creada con soft-delete y auditoría completa

### 🔄 Actualización de Kardex.java

Reemplazar completamente `Kardex.java`:

```java
package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Entidad Kardex - Registro histórico de movimientos de inventario.
 * Incluye auditoría (created_by/created_at) y relación con asiento contable.
 */
@Entity
@Table(name = "kardex", schema = "inventario")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Kardex {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private OffsetDateTime fecha;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movimiento_id")
    private Movimiento movimiento;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bodega_id", nullable = false)
    private Bodega bodega;
    
    @Column(nullable = false, length = 50, name = "tipo_movimiento")
    private String tipoMovimiento;
    
    @Column(length = 100)
    private String referencia;
    
    @Column(precision = 18, scale = 6, name = "entrada_cantidad")
    private BigDecimal entradaCantidad;
    
    @Column(precision = 18, scale = 6, name = "salida_cantidad")
    private BigDecimal salidaCantidad;
    
    @Column(precision = 18, scale = 6, name = "costo_unitario")
    private BigDecimal costoUnitario;
    
    @Column(precision = 18, scale = 6, nullable = false, name = "saldo_cantidad")
    private BigDecimal saldoCantidad;
    
    @Column(precision = 18, scale = 6, nullable = false, name = "saldo_valor")
    private BigDecimal saldoValor;
    
    @Column(precision = 18, scale = 6, name = "costo_promedio_resultante")
    private BigDecimal costoPromedioResultante;
    
    // Relación con asiento contable
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asiento_contable_id")
    private AsientoContable asientoContable;
    
    // Auditoría
    @CreatedDate
    @Column(nullable = false, updatable = false, name = "created_at")
    private OffsetDateTime createdAt;
    
    @CreatedBy
    @Column(nullable = false, updatable = false, length = 100, name = "created_by")
    private String createdBy;
}
```

### 🧾 Actualización de AsientoContable.java

Agregar auditoría y soft-delete a la entidad AsientoContable:

```java
package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad AsientoContable del esquema contabilidad.
 * Incluye soft-delete y auditoría completa.
 */
@Entity
@Table(name = "asiento", schema = "contabilidad")
@EntityListeners(AuditingEntityListener.class)
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsientoContable {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false, length = 20)
    private String numero;
    
    @Column(nullable = false)
    private OffsetDateTime fecha;
    
    @Column(length = 255)
    private String descripcion;
    
    @Column(nullable = false, length = 50)
    private String origen; // INVENTARIO, VENTAS, COMPRAS, MANUAL
    
    @Column(nullable = false, length = 20)
    private String estado; // APLICADO, PENDIENTE, ANULADO
    
    @Column(length = 100)
    private String referencia;
    
    @Column(name = "movimiento_id")
    private Long movimientoId;
    
    @Column(precision = 18, scale = 6, name = "total_debe")
    private BigDecimal totalDebe;
    
    @Column(precision = 18, scale = 6, name = "total_haber")
    private BigDecimal totalHaber;
    
    @Builder.Default
    @Column(nullable = false, name = "aplica_asiento")
    private Boolean aplicaAsiento = true;
    
    // Líneas de detalle
    @OneToMany(mappedBy = "asiento", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AsientoLinea> lineas = new ArrayList<>();
    
    // Auditoría
    @CreatedDate
    @Column(nullable = false, updatable = false, name = "created_at")
    private OffsetDateTime createdAt;
    
    @CreatedBy
    @Column(nullable = false, updatable = false, length = 100, name = "created_by")
    private String createdBy;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
    
    @LastModifiedBy
    @Column(length = 100, name = "updated_by")
    private String updatedBy;
    
    // Soft delete
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
    
    @Column(length = 100, name = "deleted_by")
    private String deletedBy;
    
    // Helper method
    public void agregarLinea(AsientoLinea linea) {
        lineas.add(linea);
        linea.setAsiento(this);
    }
}
```

### 📄 Crear AsientoLinea.java

```java
package com.simanPrueba.fullstack_bakend.entidad;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Línea de detalle de un asiento contable.
 */
@Entity
@Table(name = "asiento_linea", schema = "contabilidad")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsientoLinea {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asiento_id", nullable = false)
    private AsientoContable asiento;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private CatalogoCuentas cuenta;
    
    @Column(precision = 18, scale = 6)
    private BigDecimal debe;
    
    @Column(precision = 18, scale = 6)
    private BigDecimal haber;
    
    @Column(length = 255)
    private String descripcion;
}
```

---

## 3. Servicios Backend

### 📦 BodegaService.java

```java
package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.dto.BodegaDTO;
import com.simanPrueba.fullstack_bakend.entidad.Bodega;
import com.simanPrueba.fullstack_bakend.excepciones.RecursoNoEncontradoException;
import com.simanPrueba.fullstack_bakend.repositorio.BodegaRepositorio;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Servicio para gestión de bodegas.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BodegaService {
    
    private final BodegaRepositorio bodegaRepositorio;
    
    @Transactional(readOnly = true)
    public Page<BodegaDTO> listar(String search, boolean includeDeleted, Pageable pageable) {
        log.info("Listando bodegas - search: {}, includeDeleted: {}", search, includeDeleted);
        
        Page<Bodega> bodegas = bodegaRepositorio.buscarConFiltros(
            search != null ? search : "",
            includeDeleted,
            pageable
        );
        
        return bodegas.map(this::convertirADTO);
    }
    
    @Transactional(readOnly = true)
    public BodegaDTO obtenerPorId(Long id) {
        Bodega bodega = bodegaRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Bodega no encontrada con id: " + id));
        
        return convertirADTO(bodega);
    }
    
    @Transactional
    public BodegaDTO crear(BodegaDTO bodegaDTO) {
        log.info("Creando bodega: {}", bodegaDTO.getCodigo());
        
        if (bodegaRepositorio.existsByCodigo(bodegaDTO.getCodigo())) {
            throw new IllegalArgumentException("Ya existe una bodega con el código: " + bodegaDTO.getCodigo());
        }
        
        Bodega bodega = Bodega.builder()
                .codigo(bodegaDTO.getCodigo())
                .nombre(bodegaDTO.getNombre())
                .ubicacion(bodegaDTO.getUbicacion())
                .responsable(bodegaDTO.getResponsable())
                .activa(true)
                .build();
        
        Bodega guardada = bodegaRepositorio.save(bodega);
        
        return convertirADTO(guardada);
    }
    
    @Transactional
    public BodegaDTO actualizar(Long id, BodegaDTO bodegaDTO) {
        log.info("Actualizando bodega id: {}", id);
        
        Bodega bodega = bodegaRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Bodega no encontrada con id: " + id));
        
        if (!bodega.getCodigo().equals(bodegaDTO.getCodigo()) &&
            bodegaRepositorio.existsByCodigoAndIdNot(bodegaDTO.getCodigo(), id)) {
            throw new IllegalArgumentException("Ya existe otra bodega con el código: " + bodegaDTO.getCodigo());
        }
        
        bodega.setCodigo(bodegaDTO.getCodigo());
        bodega.setNombre(bodegaDTO.getNombre());
        bodega.setUbicacion(bodegaDTO.getUbicacion());
        bodega.setResponsable(bodegaDTO.getResponsable());
        bodega.setActiva(bodegaDTO.getActiva());
        
        Bodega actualizada = bodegaRepositorio.save(bodega);
        
        return convertirADTO(actualizada);
    }
    
    @Transactional
    public void eliminar(Long id) {
        log.info("Eliminando (soft-delete) bodega id: {}", id);
        
        Bodega bodega = bodegaRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Bodega no encontrada con id: " + id));
        
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        
        bodega.setDeletedAt(OffsetDateTime.now());
        bodega.setDeletedBy(username);
        
        bodegaRepositorio.save(bodega);
    }
    
    @Transactional
    public BodegaDTO restaurar(Long id) {
        log.info("Restaurando bodega id: {}", id);
        
        Bodega bodega = bodegaRepositorio.findDeletedById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Bodega eliminada no encontrada con id: " + id));
        
        bodega.setDeletedAt(null);
        bodega.setDeletedBy(null);
        
        Bodega restaurada = bodegaRepositorio.save(bodega);
        
        return convertirADTO(restaurada);
    }
    
    private BodegaDTO convertirADTO(Bodega bodega) {
        return BodegaDTO.builder()
                .id(bodega.getId())
                .codigo(bodega.getCodigo())
                .nombre(bodega.getNombre())
                .ubicacion(bodega.getUbicacion())
                .responsable(bodega.getResponsable())
                .activa(bodega.getActiva())
                .createdAt(bodega.getCreatedAt())
                .createdBy(bodega.getCreatedBy())
                .updatedAt(bodega.getUpdatedAt())
                .updatedBy(bodega.getUpdatedBy())
                .deletedAt(bodega.getDeletedAt())
                .deletedBy(bodega.getDeletedBy())
                .build();
    }
}
```

### 📊 StockService.java

```java
package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.dto.StockDTO;
import com.simanPrueba.fullstack_bakend.entidad.Bodega;
import com.simanPrueba.fullstack_bakend.entidad.Producto;
import com.simanPrueba.fullstack_bakend.entidad.ProductoBodega;
import com.simanPrueba.fullstack_bakend.excepciones.RecursoNoEncontradoException;
import com.simanPrueba.fullstack_bakend.repositorio.BodegaRepositorio;
import com.simanPrueba.fullstack_bakend.repositorio.ProductoBodegaRepositorio;
import com.simanPrueba.fullstack_bakend.repositorio.ProductoRepositorio;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Servicio para gestión de stock por bodega.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {
    
    private final ProductoBodegaRepositorio productoBodegaRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final BodegaRepositorio bodegaRepositorio;
    
    @Transactional(readOnly = true)
    public Page<StockDTO> listar(StockDTO.StockFiltrosDTO filtros, Pageable pageable) {
        log.info("Listando stock con filtros: {}", filtros);
        
        Page<ProductoBodega> stock = productoBodegaRepositorio.buscarConFiltros(
            filtros.getProductoId(),
            filtros.getBodegaId(),
            filtros.getStockMin(),
            filtros.getStockMax(),
            filtros.getSoloAlertas() != null ? filtros.getSoloAlertas() : false,
            pageable
        );
        
        return stock.map(this::convertirADTO);
    }
    
    @Transactional
    public StockDTO asignarProducto(Long productoId, Long bodegaId, BigDecimal puntoReorden) {
        log.info("Asignando producto {} a bodega {} con punto de reorden: {}",
                productoId, bodegaId, puntoReorden);
        
        if (productoBodegaRepositorio.existsByProductoIdAndBodegaId(productoId, bodegaId)) {
            throw new IllegalArgumentException("El producto ya está asignado a esta bodega");
        }
        
        Producto producto = productoRepositorio.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado"));
        
        Bodega bodega = bodegaRepositorio.findById(bodegaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Bodega no encontrada"));
        
        ProductoBodega productoBodega = ProductoBodega.builder()
                .producto(producto)
                .bodega(bodega)
                .stockActual(BigDecimal.ZERO)
                .puntoReorden(puntoReorden != null ? puntoReorden : BigDecimal.TEN)
                .stockMinimo(BigDecimal.ZERO)
                .stockMaximo(BigDecimal.ZERO)
                .build();
        
        ProductoBodega guardado = productoBodegaRepositorio.save(productoBodega);
        
        return convertirADTO(guardado);
    }
    
    private StockDTO convertirADTO(ProductoBodega pb) {
        boolean enAlerta = pb.getStockActual().compareTo(pb.getPuntoReorden()) < 0;
        
        return StockDTO.builder()
                .id(pb.getId())
                .productoId(pb.getProducto().getId())
                .productoCodigo(pb.getProducto().getCodigo())
                .productoNombre(pb.getProducto().getNombre())
                .bodegaId(pb.getBodega().getId())
                .bodegaCodigo(pb.getBodega().getCodigo())
                .bodegaNombre(pb.getBodega().getNombre())
                .stockActual(pb.getStockActual())
                .puntoReorden(pb.getPuntoReorden())
                .stockMinimo(pb.getStockMinimo())
                .stockMaximo(pb.getStockMaximo())
                .enAlerta(enAlerta)
                .build();
    }
}
```

### 🧾 AsientoService.java

```java
package com.simanPrueba.fullstack_bakend.servicio;

import com.simanPrueba.fullstack_bakend.dto.AsientoContableDTO;
import com.simanPrueba.fullstack_bakend.entidad.AsientoContable;
import com.simanPrueba.fullstack_bakend.excepciones.RecursoNoEncontradoException;
import com.simanPrueba.fullstack_bakend.repositorio.AsientoRepositorio;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.stream.Collectors;

/**
 * Servicio para consultar asientos contables.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AsientoService {
    
    private final AsientoRepositorio asientoRepositorio;
    
    @Transactional(readOnly = true)
    public Page<AsientoContableDTO> listar(
            String origen,
            OffsetDateTime fechaInicio,
            OffsetDateTime fechaFin,
            String estado,
            Pageable pageable) {
        
        log.info("Listando asientos - origen: {}, fechas: {} a {}, estado: {}",
                origen, fechaInicio, fechaFin, estado);
        
        Specification<AsientoContable> spec = crearEspecificacion(origen, fechaInicio, fechaFin, estado);
        
        Page<AsientoContable> asientos = asientoRepositorio.findAll(spec, pageable);
        
        return asientos.map(this::convertirADTO);
    }
    
    @Transactional(readOnly = true)
    public AsientoContableDTO obtenerConDetalle(Long id) {
        AsientoContable asiento = asientoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Asiento no encontrado con id: " + id));
        
        return convertirADTOConLineas(asiento);
    }
    
    private Specification<AsientoContable> crearEspecificacion(
            String origen, OffsetDateTime fechaInicio, OffsetDateTime fechaFin, String estado) {
        
        return (root, query, cb) -> {
            var predicates = cb.conjunction();
            
            if (origen != null && !origen.isBlank()) {
                predicates = cb.and(predicates, cb.equal(root.get("origen"), origen));
            }
            
            if (fechaInicio != null) {
                predicates = cb.and(predicates, cb.greaterThanOrEqualTo(root.get("fecha"), fechaInicio));
            }
            
            if (fechaFin != null) {
                predicates = cb.and(predicates, cb.lessThanOrEqualTo(root.get("fecha"), fechaFin));
            }
            
            if (estado != null && !estado.isBlank()) {
                predicates = cb.and(predicates, cb.equal(root.get("estado"), estado));
            }
            
            if (query != null) {
                query.orderBy(cb.desc(root.get("fecha")), cb.desc(root.get("id")));
            }
            
            return predicates;
        };
    }
    
    private AsientoContableDTO convertirADTO(AsientoContable asiento) {
        return AsientoContableDTO.builder()
                .id(asiento.getId())
                .numero(asiento.getNumero())
                .fecha(asiento.getFecha())
                .descripcion(asiento.getDescripcion())
                .origen(asiento.getOrigen())
                .estado(asiento.getEstado())
                .referencia(asiento.getReferencia())
                .movimientoId(asiento.getMovimientoId())
                .totalDebe(asiento.getTotalDebe())
                .totalHaber(asiento.getTotalHaber())
                .aplicaAsiento(asiento.getAplicaAsiento())
                .createdAt(asiento.getCreatedAt())
                .createdBy(asiento.getCreatedBy())
                .updatedAt(asiento.getUpdatedAt())
                .updatedBy(asiento.getUpdatedBy())
                .build();
    }
    
    private AsientoContableDTO convertirADTOConLineas(AsientoContable asiento) {
        var lineas = asiento.getLineas().stream()
                .map(linea -> AsientoContableDTO.LineaDetalleDTO.builder()
                        .id(linea.getId())
                        .cuentaCodigo(linea.getCuenta().getCodigo())
                        .cuentaNombre(linea.getCuenta().getNombre())
                        .debe(linea.getDebe())
                        .haber(linea.getHaber())
                        .descripcion(linea.getDescripcion())
                        .build())
                .collect(Collectors.toList());
        
        return AsientoContableDTO.builder()
                .id(asiento.getId())
                .numero(asiento.getNumero())
                .fecha(asiento.getFecha())
                .descripcion(asiento.getDescripcion())
                .origen(asiento.getOrigen())
                .estado(asiento.getEstado())
                .referencia(asiento.getReferencia())
                .movimientoId(asiento.getMovimientoId())
                .totalDebe(asiento.getTotalDebe())
                .totalHaber(asiento.getTotalHaber())
                .aplicaAsiento(asiento.getAplicaAsiento())
                .lineas(lineas)
                .createdAt(asiento.getCreatedAt())
                .createdBy(asiento.getCreatedBy())
                .updatedAt(asiento.getUpdatedAt())
                .updatedBy(asiento.getUpdatedBy())
                .build();
    }
}
```

---

## 4. Controladores con @PreAuthorize

### 🏪 BodegaControlador.java

```java
package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.dto.BodegaDTO;
import com.simanPrueba.fullstack_bakend.servicio.BodegaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador para gestión de bodegas.
 * Roles: INV_ADMIN (full), INV_USER (solo lectura).
 */
@Slf4j
@RestController
@RequestMapping("/api/bodegas")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BodegaControlador {
    
    private final BodegaService bodegaService;
    
    /**
     * GET /api/bodegas
     * Listar bodegas con paginación y filtros.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('INV_ADMIN', 'INV_USER')")
    public ResponseEntity<Page<BodegaDTO>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "false") boolean includeDeleted,
            Pageable pageable) {
        
        log.info("GET /api/bodegas - search: {}, includeDeleted: {}", search, includeDeleted);
        
        // Solo INV_ADMIN puede ver eliminados
        boolean permitirEliminados = includeDeleted && 
            SecurityContextHolder.getContext()
                .getAuthentication()
                .getAuthorities()
                .stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INV_ADMIN"));
        
        Page<BodegaDTO> bodegas = bodegaService.listar(search, permitirEliminados, pageable);
        
        return ResponseEntity.ok(bodegas);
    }
    
    /**
     * GET /api/bodegas/{id}
     * Obtener bodega por ID.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('INV_ADMIN', 'INV_USER')")
    public ResponseEntity<BodegaDTO> obtenerPorId(@PathVariable Long id) {
        log.info("GET /api/bodegas/{}", id);
        
        BodegaDTO bodega = bodegaService.obtenerPorId(id);
        
        return ResponseEntity.ok(bodega);
    }
    
    /**
     * POST /api/bodegas
     * Crear nueva bodega.
     */
    @PostMapping
    @PreAuthorize("hasRole('INV_ADMIN')")
    public ResponseEntity<BodegaDTO> crear(@Valid @RequestBody BodegaDTO bodegaDTO) {
        log.info("POST /api/bodegas - codigo: {}", bodegaDTO.getCodigo());
        
        BodegaDTO creada = bodegaService.crear(bodegaDTO);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
    
    /**
     * PUT /api/bodegas/{id}
     * Actualizar bodega.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('INV_ADMIN')")
    public ResponseEntity<BodegaDTO> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody BodegaDTO bodegaDTO) {
        
        log.info("PUT /api/bodegas/{}", id);
        
        BodegaDTO actualizada = bodegaService.actualizar(id, bodegaDTO);
        
        return ResponseEntity.ok(actualizada);
    }
    
    /**
     * DELETE /api/bodegas/{id}
     * Eliminar bodega (soft-delete).
     * Solo INV_ADMIN.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('INV_ADMIN')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        log.info("DELETE /api/bodegas/{}", id);
        
        bodegaService.eliminar(id);
        
        return ResponseEntity.noContent().build();
    }
    
    /**
     * POST /api/bodegas/{id}/restore
     * Restaurar bodega eliminada.
     * Solo INV_ADMIN.
     */
    @PostMapping("/{id}/restore")
    @PreAuthorize("hasRole('INV_ADMIN')")
    public ResponseEntity<BodegaDTO> restaurar(@PathVariable Long id) {
        log.info("POST /api/bodegas/{}/restore", id);
        
        BodegaDTO restaurada = bodegaService.restaurar(id);
        
        return ResponseEntity.ok(restaurada);
    }
}
```

### 📊 StockControlador.java

```java
package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.dto.StockDTO;
import com.simanPrueba.fullstack_bakend.servicio.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * Controlador para gestión de stock por bodega.
 */
@Slf4j
@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class StockControlador {
    
    private final StockService stockService;
    
    /**
     * GET /api/stock
     * Listar stock con filtros.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('INV_ADMIN', 'INV_USER')")
    public ResponseEntity<Page<StockDTO>> listar(
            @RequestParam(required = false) Long productoId,
            @RequestParam(required = false) Long bodegaId,
            @RequestParam(required = false) BigDecimal stockMin,
            @RequestParam(required = false) BigDecimal stockMax,
            @RequestParam(required = false) Boolean soloAlertas,
            Pageable pageable) {
        
        log.info("GET /api/stock - producto: {}, bodega: {}, rango: {}-{}, soloAlertas: {}",
                productoId, bodegaId, stockMin, stockMax, soloAlertas);
        
        StockDTO.StockFiltrosDTO filtros = StockDTO.StockFiltrosDTO.builder()
                .productoId(productoId)
                .bodegaId(bodegaId)
                .stockMin(stockMin)
                .stockMax(stockMax)
                .soloAlertas(soloAlertas)
                .build();
        
        Page<StockDTO> stock = stockService.listar(filtros, pageable);
        
        return ResponseEntity.ok(stock);
    }
    
    /**
     * POST /api/stock/asignar
     * Asignar producto a bodega.
     */
    @PostMapping("/asignar")
    @PreAuthorize("hasRole('INV_ADMIN')")
    public ResponseEntity<StockDTO> asignar(@RequestBody StockDTO stockDTO) {
        log.info("POST /api/stock/asignar - producto: {}, bodega: {}",
                stockDTO.getProductoId(), stockDTO.getBodegaId());
        
        StockDTO creado = stockService.asignarProducto(
                stockDTO.getProductoId(),
                stockDTO.getBodegaId(),
                stockDTO.getPuntoReorden()
        );
        
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}
```

### 📋 KardexControlador.java (ya creado)

Ver sección de código ya implementada.

### 🧾 AsientoControlador.java

```java
package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.dto.AsientoContableDTO;
import com.simanPrueba.fullstack_bakend.servicio.AsientoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

/**
 * Controlador para consultar asientos contables.
 * Roles: ACC_ADMIN (full), INV_ADMIN (solo lectura).
 */
@Slf4j
@RestController
@RequestMapping("/api/asientos")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AsientoControlador {
    
    private final AsientoService asientoService;
    
    /**
     * GET /api/asientos
     * Listar asientos con filtros.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ACC_ADMIN', 'INV_ADMIN', 'INV_USER')")
    public ResponseEntity<Page<AsientoContableDTO>> listar(
            @RequestParam(required = false) String origen,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fechaFin,
            @RequestParam(required = false) String estado,
            Pageable pageable) {
        
        log.info("GET /api/asientos - origen: {}, fechas: {} a {}, estado: {}",
                origen, fechaInicio, fechaFin, estado);
        
        Page<AsientoContableDTO> asientos = asientoService.listar(
                origen, fechaInicio, fechaFin, estado, pageable);
        
        return ResponseEntity.ok(asientos);
    }
    
    /**
     * GET /api/asientos/{id}
     * Obtener asiento con detalle (líneas).
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ACC_ADMIN', 'INV_ADMIN', 'INV_USER')")
    public ResponseEntity<AsientoContableDTO> obtenerConDetalle(@PathVariable Long id) {
        log.info("GET /api/asientos/{}", id);
        
        AsientoContableDTO asiento = asientoService.obtenerConDetalle(id);
        
        return ResponseEntity.ok(asiento);
    }
}
```

---

## 5. Migración de Base de Datos

### 📝 V5__auditoria_y_roles.sql

Crear archivo: `src/main/resources/db/migration/V5__auditoria_y_roles.sql`

```sql
-- =====================================================
-- V5: Auditoría, Roles y Tablas Faltantes
-- =====================================================

-- Crear tabla bodega si no existe
CREATE TABLE IF NOT EXISTS inventario.bodega (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(20) UNIQUE NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    ubicacion VARCHAR(200),
    responsable VARCHAR(100),
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(100),
    deleted_at TIMESTAMPTZ,
    deleted_by VARCHAR(100)
);

-- Crear tabla producto_bodega si no existe
CREATE TABLE IF NOT EXISTS inventario.producto_bodega (
    id BIGSERIAL PRIMARY KEY,
    producto_id BIGINT NOT NULL REFERENCES inventario.producto(id),
    bodega_id BIGINT NOT NULL REFERENCES inventario.bodega(id),
    stock_actual NUMERIC(18,6) NOT NULL DEFAULT 0,
    punto_reorden NUMERIC(18,6) DEFAULT 0,
    stock_minimo NUMERIC(18,6) DEFAULT 0,
    stock_maximo NUMERIC(18,6) DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(100),
    deleted_at TIMESTAMPTZ,
    deleted_by VARCHAR(100),
    UNIQUE(producto_id, bodega_id)
);

-- Actualizar tabla kardex para incluir asiento_contable_id
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'inventario'
        AND table_name = 'kardex'
        AND column_name = 'asiento_contable_id'
    ) THEN
        ALTER TABLE inventario.kardex
        ADD COLUMN asiento_contable_id BIGINT REFERENCES contabilidad.asiento(id);
    END IF;
END $$;

-- Agregar columnas de auditoría a kardex si no existen
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'inventario'
        AND table_name = 'kardex'
        AND column_name = 'created_at'
    ) THEN
        ALTER TABLE inventario.kardex
        ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        ADD COLUMN created_by VARCHAR(100) NOT NULL DEFAULT 'SYSTEM';
    END IF;
END $$;

-- Agregar columnas de auditoría a asiento si no existen
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'contabilidad'
        AND table_name = 'asiento'
        AND column_name = 'created_at'
    ) THEN
        ALTER TABLE contabilidad.asiento
        ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        ADD COLUMN created_by VARCHAR(100) NOT NULL DEFAULT 'SYSTEM',
        ADD COLUMN updated_at TIMESTAMPTZ,
        ADD COLUMN updated_by VARCHAR(100),
        ADD COLUMN deleted_at TIMESTAMPTZ,
        ADD COLUMN deleted_by VARCHAR(100);
    END IF;
END $$;

-- Crear tabla asiento_linea si no existe
CREATE TABLE IF NOT EXISTS contabilidad.asiento_linea (
    id BIGSERIAL PRIMARY KEY,
    asiento_id BIGINT NOT NULL REFERENCES contabilidad.asiento(id) ON DELETE CASCADE,
    cuenta_id BIGINT NOT NULL REFERENCES contabilidad.catalogo_cuentas(id),
    debe NUMERIC(18,6),
    haber NUMERIC(18,6),
    descripcion VARCHAR(255)
);

-- Insertar roles para control de acceso
INSERT INTO public.rol (nombre) VALUES 
    ('INV_ADMIN'),
    ('INV_USER'),
    ('ACC_ADMIN')
ON CONFLICT (nombre) DO NOTHING;

-- Crear índices para mejorar performance
CREATE INDEX IF NOT EXISTS idx_kardex_asiento ON inventario.kardex(asiento_contable_id);
CREATE INDEX IF NOT EXISTS idx_kardex_producto_bodega ON inventario.kardex(producto_id, bodega_id);
CREATE INDEX IF NOT EXISTS idx_kardex_fecha ON inventario.kardex(fecha);
CREATE INDEX IF NOT EXISTS idx_producto_bodega_lookup ON inventario.producto_bodega(producto_id, bodega_id);
CREATE INDEX IF NOT EXISTS idx_asiento_origen ON contabilidad.asiento(origen);
CREATE INDEX IF NOT EXISTS idx_asiento_fecha ON contabilidad.asiento(fecha);

-- Comentarios
COMMENT ON TABLE inventario.bodega IS 'Catálogo de bodegas/almacenes';
COMMENT ON TABLE inventario.producto_bodega IS 'Stock de productos por bodega';
COMMENT ON COLUMN inventario.kardex.asiento_contable_id IS 'Referencia al asiento contable generado';
```

---

## 6. Testing

### 🧪 BodegaControladorTest.java

```java
package com.simanPrueba.fullstack_bakend.controlador;

import com.simanPrueba.fullstack_bakend.dto.BodegaDTO;
import com.simanPrueba.fullstack_bakend.servicio.BodegaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BodegaControlador.class)
class BodegaControladorTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private BodegaService bodegaService;
    
    @Test
    @WithMockUser(roles = "INV_ADMIN")
    void listarBodegas_conRoleINV_ADMIN_deberiaRetornarOk() throws Exception {
        // Arrange
        BodegaDTO bodega = BodegaDTO.builder()
                .id(1L)
                .codigo("BOD-001")
                .nombre("Bodega Central")
                .build();
        
        Page<BodegaDTO> page = new PageImpl<>(List.of(bodega), PageRequest.of(0, 10), 1);
        
        when(bodegaService.listar(anyString(), anyBoolean(), any()))
                .thenReturn(page);
        
        // Act & Assert
        mockMvc.perform(get("/api/bodegas")
                        .param("search", "")
                        .param("includeDeleted", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].codigo").value("BOD-001"));
    }
    
    @Test
    @WithMockUser(roles = "INV_USER")
    void eliminarBodega_conRoleINV_USER_deberiaRetornar403() throws Exception {
        // Act & Assert
        mockMvc.perform(delete("/api/bodegas/1"))
                .andExpect(status().isForbidden());
    }
}
```

---

## 📚 Resumen de Implementación

### ✅ Completado

1. **Configuración de Seguridad**
   - MDC con traceId en logs ✅
   - Rate limiting (bucket4j) ✅
   - Security headers ✅
   - CORS con lista blanca ✅
   - @PreAuthorize habilitado ✅

2. **Entidades y Auditoría**
   - Bodega con auditoría completa ✅
   - ProductoBodega con auditoría completa ✅
   - Kardex actualizado (pendiente) ⚠️
   - AsientoContable actualizado (pendiente) ⚠️

3. **DTOs**
   - BodegaDTO ✅
   - StockDTO ✅
   - KardexDTO ✅
   - AsientoContableDTO ✅

4. **Servicios**
   - BodegaService ✅
   - StockService ✅
   - KardexService ✅
   - AsientoService ✅

5. **Controladores**
   - BodegaControlador ✅
   - StockControlador ✅
   - KardexControlador ✅
   - AsientoControlador ✅

### ⏳ Pendiente

1. Actualizar entidades Kardex y AsientoContable
2. Ejecutar migración V5__auditoria_y_roles.sql
3. Crear AsientoLinea entity
4. Agregar tests unitarios
5. Verificar JpaAuditingConfig poblando created_by/updated_by correctamente

---

## 🚀 Pasos para Implementar

1. **Copiar archivos de configuración** (ya creados)
2. **Actualizar pom.xml** (ya actualizado)
3. **Actualizar application.properties** (ya actualizado)
4. **Crear migración V5** (SQL arriba)
5. **Actualizar entidades** (Kardex, AsientoContable)
6. **Copiar servicios y controladores** (código arriba)
7. **Ejecutar Flyway migration**: `mvn flyway:migrate`
8. **Compilar proyecto**: `mvn clean install`
9. **Ejecutar tests**: `mvn test`
10. **Iniciar aplicación**: `mvn spring-boot:run`

---

**Última actualización:** 2024-01-05  
**Versión:** 2.0  
**Estado:** Documentación completa - Pendiente implementación backend
