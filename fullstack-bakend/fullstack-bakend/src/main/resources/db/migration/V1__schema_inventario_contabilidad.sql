-- ============================================================================
-- V1__schema_inventario_contabilidad.sql
-- Migración inicial: Esquemas Inventario y Contabilidad con controles robustos
-- PostgreSQL 16 - Timestamps UTC, NUMERIC precision, soft-delete
-- ============================================================================

-- ============================================================================
-- EXTENSIONES
-- ============================================================================
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================================
-- ESQUEMAS
-- ============================================================================
CREATE SCHEMA IF NOT EXISTS inventario;
CREATE SCHEMA IF NOT EXISTS contabilidad;

-- ============================================================================
-- TABLAS: INVENTARIO
-- ============================================================================

-- Tabla: inventario.producto
-- Control de productos con soft-delete
CREATE TABLE inventario.producto (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    descripcion TEXT,
    unidad_medida VARCHAR(20) NOT NULL DEFAULT 'UNIDAD', -- UNIDAD, CAJA, KG, LITRO, etc.
    sku VARCHAR(100),
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO', -- ACTIVO, INACTIVO
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    updated_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    deleted_at TIMESTAMP,
    CONSTRAINT uq_producto_codigo_activo UNIQUE NULLS NOT DISTINCT (codigo, deleted_at)
);

CREATE INDEX idx_producto_codigo ON inventario.producto(codigo) WHERE deleted_at IS NULL;
CREATE INDEX idx_producto_estado ON inventario.producto(estado) WHERE deleted_at IS NULL;
CREATE INDEX idx_producto_sku ON inventario.producto(sku) WHERE sku IS NOT NULL AND deleted_at IS NULL;

COMMENT ON TABLE inventario.producto IS 'Catálogo de productos con soft-delete';
COMMENT ON COLUMN inventario.producto.codigo IS 'Código único del producto';
COMMENT ON COLUMN inventario.producto.unidad_medida IS 'Unidad de medida: UNIDAD, CAJA, KG, LITRO, etc.';

-- Tabla: inventario.bodega
-- Almacenes físicos o virtuales
CREATE TABLE inventario.bodega (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL,
    nombre VARCHAR(255) NOT NULL,
    ubicacion VARCHAR(500),
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO', -- ACTIVO, INACTIVO
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    updated_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    deleted_at TIMESTAMP,
    CONSTRAINT uq_bodega_codigo_activo UNIQUE NULLS NOT DISTINCT (codigo, deleted_at)
);

CREATE INDEX idx_bodega_codigo ON inventario.bodega(codigo) WHERE deleted_at IS NULL;
CREATE INDEX idx_bodega_estado ON inventario.bodega(estado) WHERE deleted_at IS NULL;

COMMENT ON TABLE inventario.bodega IS 'Almacenes o bodegas físicas/virtuales';

-- Tabla: inventario.producto_bodega
-- Stock por producto-bodega con control de punto de reorden
CREATE TABLE inventario.producto_bodega (
    id BIGSERIAL PRIMARY KEY,
    producto_id BIGINT NOT NULL REFERENCES inventario.producto(id) ON DELETE RESTRICT,
    bodega_id BIGINT NOT NULL REFERENCES inventario.bodega(id) ON DELETE RESTRICT,
    stock_actual NUMERIC(18,6) NOT NULL DEFAULT 0,
    punto_reorden NUMERIC(18,6) DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    updated_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    deleted_at TIMESTAMP,
    CONSTRAINT uq_producto_bodega_activo UNIQUE NULLS NOT DISTINCT (producto_id, bodega_id, deleted_at),
    CONSTRAINT chk_stock_no_negativo CHECK (stock_actual >= 0),
    CONSTRAINT chk_punto_reorden_positivo CHECK (punto_reorden >= 0)
);

CREATE INDEX idx_producto_bodega_producto ON inventario.producto_bodega(producto_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_producto_bodega_bodega ON inventario.producto_bodega(bodega_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_producto_bodega_bajo_minimo ON inventario.producto_bodega(producto_id, bodega_id) 
    WHERE stock_actual <= punto_reorden AND deleted_at IS NULL;

COMMENT ON TABLE inventario.producto_bodega IS 'Stock actual por producto y bodega con punto de reorden';
COMMENT ON COLUMN inventario.producto_bodega.stock_actual IS 'Cantidad actual en inventario (6 decimales)';
COMMENT ON COLUMN inventario.producto_bodega.punto_reorden IS 'Punto mínimo para generar alerta de reorden';

-- Tabla: inventario.movimiento
-- Registro de movimientos de inventario con idempotencia
CREATE TABLE inventario.movimiento (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    tipo VARCHAR(20) NOT NULL, -- ENTRADA, SALIDA, INICIAL, AJUSTE_POS, AJUSTE_NEG, TRANSFER
    fecha TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    referencia VARCHAR(100),
    observacion TEXT,
    producto_id BIGINT NOT NULL REFERENCES inventario.producto(id) ON DELETE RESTRICT,
    bodega_id BIGINT NOT NULL REFERENCES inventario.bodega(id) ON DELETE RESTRICT,
    cantidad NUMERIC(18,6) NOT NULL,
    costo_unitario NUMERIC(18,6) NOT NULL DEFAULT 0,
    usuario_id BIGINT, -- FK a tabla usuarios (pendiente)
    estado VARCHAR(20) NOT NULL DEFAULT 'REGISTRADO', -- REGISTRADO, ANULADO
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    updated_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    CONSTRAINT chk_movimiento_tipo CHECK (tipo IN ('ENTRADA','SALIDA','INICIAL','AJUSTE_POS','AJUSTE_NEG','TRANSFER')),
    CONSTRAINT chk_movimiento_cantidad_positiva CHECK (cantidad > 0),
    CONSTRAINT chk_movimiento_costo_no_negativo CHECK (costo_unitario >= 0),
    CONSTRAINT chk_movimiento_estado CHECK (estado IN ('REGISTRADO','ANULADO'))
);

CREATE INDEX idx_movimiento_fecha ON inventario.movimiento(fecha);
CREATE INDEX idx_movimiento_producto ON inventario.movimiento(producto_id);
CREATE INDEX idx_movimiento_bodega ON inventario.movimiento(bodega_id);
CREATE INDEX idx_movimiento_tipo ON inventario.movimiento(tipo);
CREATE INDEX idx_movimiento_estado ON inventario.movimiento(estado);
CREATE INDEX idx_movimiento_idempotency ON inventario.movimiento(idempotency_key);

COMMENT ON TABLE inventario.movimiento IS 'Movimientos de inventario con control de idempotencia';
COMMENT ON COLUMN inventario.movimiento.idempotency_key IS 'Clave única para prevenir duplicación de movimientos';
COMMENT ON COLUMN inventario.movimiento.tipo IS 'ENTRADA, SALIDA, INICIAL, AJUSTE_POS, AJUSTE_NEG, TRANSFER';
COMMENT ON COLUMN inventario.movimiento.cantidad IS 'Cantidad siempre positiva (el tipo define entrada/salida)';

-- Tabla: inventario.kardex
-- Registro histórico de movimientos con saldos y valoración
CREATE TABLE inventario.kardex (
    id BIGSERIAL PRIMARY KEY,
    movimiento_id UUID NOT NULL REFERENCES inventario.movimiento(id) ON DELETE RESTRICT,
    producto_id BIGINT NOT NULL REFERENCES inventario.producto(id) ON DELETE RESTRICT,
    bodega_id BIGINT NOT NULL REFERENCES inventario.bodega(id) ON DELETE RESTRICT,
    fecha TIMESTAMP NOT NULL,
    cantidad_in NUMERIC(18,6) NOT NULL DEFAULT 0,
    cantidad_out NUMERIC(18,6) NOT NULL DEFAULT 0,
    costo_unitario NUMERIC(18,6) NOT NULL DEFAULT 0,
    saldo_cantidad NUMERIC(18,6) NOT NULL,
    saldo_valor NUMERIC(18,6) NOT NULL DEFAULT 0,
    metodo_valoracion VARCHAR(20) NOT NULL DEFAULT 'PROMEDIO', -- PROMEDIO, FIFO, LIFO
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    CONSTRAINT chk_kardex_in_out_exclusivo CHECK (
        (cantidad_in > 0 AND cantidad_out = 0) OR 
        (cantidad_in = 0 AND cantidad_out > 0)
    ),
    CONSTRAINT chk_kardex_saldo_no_negativo CHECK (saldo_cantidad >= 0),
    CONSTRAINT chk_kardex_metodo CHECK (metodo_valoracion IN ('PROMEDIO','FIFO','LIFO'))
);

CREATE INDEX idx_kardex_movimiento ON inventario.kardex(movimiento_id);
CREATE INDEX idx_kardex_producto_fecha ON inventario.kardex(producto_id, fecha);
CREATE INDEX idx_kardex_bodega_fecha ON inventario.kardex(bodega_id, fecha);
CREATE INDEX idx_kardex_producto_bodega ON inventario.kardex(producto_id, bodega_id);

COMMENT ON TABLE inventario.kardex IS 'Registro histórico de movimientos con saldos y valoración (método promedio)';
COMMENT ON COLUMN inventario.kardex.cantidad_in IS 'Cantidad de entrada (solo una puede tener valor)';
COMMENT ON COLUMN inventario.kardex.cantidad_out IS 'Cantidad de salida (solo una puede tener valor)';
COMMENT ON COLUMN inventario.kardex.saldo_cantidad IS 'Saldo en unidades después del movimiento';
COMMENT ON COLUMN inventario.kardex.saldo_valor IS 'Valor total del inventario (cantidad * costo promedio)';

-- ============================================================================
-- TABLAS: CONTABILIDAD
-- ============================================================================

-- Tabla: contabilidad.catalogo_cuentas
-- Plan de cuentas contable
CREATE TABLE contabilidad.catalogo_cuentas (
    codigo VARCHAR(20) PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    nivel INT NOT NULL DEFAULT 1,
    cuenta_padre VARCHAR(20) REFERENCES contabilidad.catalogo_cuentas(codigo) ON DELETE RESTRICT,
    acepta_movimiento BOOLEAN NOT NULL DEFAULT TRUE,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    updated_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    CONSTRAINT chk_cuenta_tipo CHECK (tipo IN ('ACTIVO','PASIVO','PATRIMONIO','INGRESO','GASTO'))
);

CREATE INDEX idx_catalogo_tipo ON contabilidad.catalogo_cuentas(tipo);
CREATE INDEX idx_catalogo_padre ON contabilidad.catalogo_cuentas(cuenta_padre);
CREATE INDEX idx_catalogo_estado ON contabilidad.catalogo_cuentas(estado);

COMMENT ON TABLE contabilidad.catalogo_cuentas IS 'Plan de cuentas contable con jerarquía';
COMMENT ON COLUMN contabilidad.catalogo_cuentas.acepta_movimiento IS 'FALSE para cuentas de agrupación';

-- Tabla: contabilidad.asiento
-- Asientos contables con control de balance
CREATE TABLE contabilidad.asiento (
    id BIGSERIAL PRIMARY KEY,
    numero VARCHAR(50) NOT NULL UNIQUE,
    fecha TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    origen VARCHAR(50) NOT NULL DEFAULT 'INVENTARIO', -- INVENTARIO, VENTAS, COMPRAS, MANUAL
    referencia VARCHAR(255),
    estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR', -- BORRADOR, CONTABILIZADO, ANULADO
    total_debe NUMERIC(18,6) NOT NULL DEFAULT 0,
    total_haber NUMERIC(18,6) NOT NULL DEFAULT 0,
    usuario_id BIGINT, -- FK a usuarios (pendiente)
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    updated_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    CONSTRAINT chk_asiento_estado CHECK (estado IN ('BORRADOR','CONTABILIZADO','ANULADO')),
    CONSTRAINT chk_asiento_balance CHECK (
        estado != 'CONTABILIZADO' OR 
        ABS(total_debe - total_haber) < 0.01
    )
);

CREATE INDEX idx_asiento_fecha ON contabilidad.asiento(fecha);
CREATE INDEX idx_asiento_numero ON contabilidad.asiento(numero);
CREATE INDEX idx_asiento_origen ON contabilidad.asiento(origen);
CREATE INDEX idx_asiento_estado ON contabilidad.asiento(estado);

COMMENT ON TABLE contabilidad.asiento IS 'Asientos contables con control de balance debe=haber';
COMMENT ON COLUMN contabilidad.asiento.origen IS 'Sistema que generó el asiento: INVENTARIO, VENTAS, COMPRAS, MANUAL';

-- Tabla: contabilidad.asiento_detalle
-- Detalle de asientos (líneas de debe/haber)
CREATE TABLE contabilidad.asiento_detalle (
    id BIGSERIAL PRIMARY KEY,
    asiento_id BIGINT NOT NULL REFERENCES contabilidad.asiento(id) ON DELETE CASCADE,
    linea INT NOT NULL,
    cuenta_codigo VARCHAR(20) NOT NULL REFERENCES contabilidad.catalogo_cuentas(codigo) ON DELETE RESTRICT,
    debe NUMERIC(18,6) NOT NULL DEFAULT 0,
    haber NUMERIC(18,6) NOT NULL DEFAULT 0,
    glosa VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT (NOW() AT TIME ZONE 'UTC'),
    CONSTRAINT uq_asiento_linea UNIQUE (asiento_id, linea),
    CONSTRAINT chk_detalle_debe_haber_exclusivo CHECK (
        (debe > 0 AND haber = 0) OR 
        (debe = 0 AND haber > 0)
    )
);

CREATE INDEX idx_asiento_detalle_asiento ON contabilidad.asiento_detalle(asiento_id);
CREATE INDEX idx_asiento_detalle_cuenta ON contabilidad.asiento_detalle(cuenta_codigo);

COMMENT ON TABLE contabilidad.asiento_detalle IS 'Líneas de detalle de asientos contables';
COMMENT ON COLUMN contabilidad.asiento_detalle.linea IS 'Número de línea dentro del asiento';

-- ============================================================================
-- VISTAS
-- ============================================================================

-- Vista: inventario.vw_stock_por_bodega
-- Vista consolidada de stock actual por producto y bodega
CREATE OR REPLACE VIEW inventario.vw_stock_por_bodega AS
SELECT 
    p.id AS producto_id,
    p.codigo AS producto_codigo,
    p.nombre AS producto_nombre,
    p.unidad_medida,
    b.id AS bodega_id,
    b.codigo AS bodega_codigo,
    b.nombre AS bodega_nombre,
    pb.stock_actual,
    pb.punto_reorden,
    CASE 
        WHEN pb.stock_actual <= pb.punto_reorden THEN 'CRITICO'
        WHEN pb.stock_actual <= (pb.punto_reorden * 1.5) THEN 'BAJO'
        ELSE 'NORMAL'
    END AS nivel_stock,
    pb.updated_at AS ultima_actualizacion
FROM inventario.producto_bodega pb
INNER JOIN inventario.producto p ON pb.producto_id = p.id
INNER JOIN inventario.bodega b ON pb.bodega_id = b.id
WHERE pb.deleted_at IS NULL 
    AND p.deleted_at IS NULL 
    AND b.deleted_at IS NULL
    AND p.estado = 'ACTIVO'
    AND b.estado = 'ACTIVO';

COMMENT ON VIEW inventario.vw_stock_por_bodega IS 'Vista consolidada de stock con alertas de nivel';

-- ============================================================================
-- TRIGGERS
-- ============================================================================

-- Trigger: Actualizar updated_at automáticamente
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = (NOW() AT TIME ZONE 'UTC');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_producto_updated_at 
    BEFORE UPDATE ON inventario.producto 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_bodega_updated_at 
    BEFORE UPDATE ON inventario.bodega 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_producto_bodega_updated_at 
    BEFORE UPDATE ON inventario.producto_bodega 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_movimiento_updated_at 
    BEFORE UPDATE ON inventario.movimiento 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_catalogo_updated_at 
    BEFORE UPDATE ON contabilidad.catalogo_cuentas 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_asiento_updated_at 
    BEFORE UPDATE ON contabilidad.asiento 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- Trigger: Validar movimiento anulado no puede cambiar de estado
CREATE OR REPLACE FUNCTION prevent_unanull_movimiento()
RETURNS TRIGGER AS $$
BEGIN
    IF OLD.estado = 'ANULADO' AND NEW.estado != 'ANULADO' THEN
        RAISE EXCEPTION 'No se puede revertir un movimiento ANULADO';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_unanull_movimiento
    BEFORE UPDATE ON inventario.movimiento
    FOR EACH ROW EXECUTE FUNCTION prevent_unanull_movimiento();

-- Trigger: Validar asiento contabilizado no puede modificarse
CREATE OR REPLACE FUNCTION prevent_modify_posted_asiento()
RETURNS TRIGGER AS $$
BEGIN
    IF OLD.estado = 'CONTABILIZADO' AND 
       (NEW.total_debe != OLD.total_debe OR NEW.total_haber != OLD.total_haber) THEN
        RAISE EXCEPTION 'No se puede modificar un asiento CONTABILIZADO. Debe anularlo primero.';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_modify_posted_asiento
    BEFORE UPDATE ON contabilidad.asiento
    FOR EACH ROW EXECUTE FUNCTION prevent_modify_posted_asiento();

-- Trigger: Actualizar totales del asiento al insertar/actualizar detalles
CREATE OR REPLACE FUNCTION update_asiento_totals()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE contabilidad.asiento
    SET 
        total_debe = (SELECT COALESCE(SUM(debe), 0) FROM contabilidad.asiento_detalle WHERE asiento_id = NEW.asiento_id),
        total_haber = (SELECT COALESCE(SUM(haber), 0) FROM contabilidad.asiento_detalle WHERE asiento_id = NEW.asiento_id)
    WHERE id = NEW.asiento_id;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_update_asiento_totals_insert
    AFTER INSERT ON contabilidad.asiento_detalle
    FOR EACH ROW EXECUTE FUNCTION update_asiento_totals();

CREATE TRIGGER trg_update_asiento_totals_update
    AFTER UPDATE ON contabilidad.asiento_detalle
    FOR EACH ROW EXECUTE FUNCTION update_asiento_totals();

-- ============================================================================
-- FUNCIONES AUXILIARES
-- ============================================================================

-- Función: Generar número de asiento secuencial por período
CREATE OR REPLACE FUNCTION contabilidad.generar_numero_asiento(p_prefijo VARCHAR DEFAULT 'ASI')
RETURNS VARCHAR AS $$
DECLARE
    v_periodo VARCHAR(6);
    v_secuencia INT;
    v_numero VARCHAR(50);
BEGIN
    v_periodo := TO_CHAR(NOW(), 'YYYYMM');
    
    SELECT COALESCE(MAX(CAST(SUBSTRING(numero FROM LENGTH(p_prefijo || '-' || v_periodo || '-') + 1) AS INT)), 0) + 1
    INTO v_secuencia
    FROM contabilidad.asiento
    WHERE numero LIKE p_prefijo || '-' || v_periodo || '-%';
    
    v_numero := p_prefijo || '-' || v_periodo || '-' || LPAD(v_secuencia::TEXT, 6, '0');
    RETURN v_numero;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION contabilidad.generar_numero_asiento IS 'Genera número secuencial de asiento: ASI-YYYYMM-000001';

-- ============================================================================
-- PERMISOS (Opcional: ajustar según roles de tu aplicación)
-- ============================================================================

-- GRANT USAGE ON SCHEMA inventario TO app_user;
-- GRANT USAGE ON SCHEMA contabilidad TO app_user;
-- GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA inventario TO app_user;
-- GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA contabilidad TO app_user;
-- GRANT USAGE ON ALL SEQUENCES IN SCHEMA inventario TO app_user;
-- GRANT USAGE ON ALL SEQUENCES IN SCHEMA contabilidad TO app_user;

-- ============================================================================
-- FIN V1__schema_inventario_contabilidad.sql
-- ============================================================================
