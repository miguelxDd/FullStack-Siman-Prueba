-- ============================================================================
-- V3__soft_deletes_auditoria.sql
-- Mejora de soft-delete y auditoría completa con columnas de usuario
-- PostgreSQL 16 - TIMESTAMPTZ, índices parciales, vistas ajustadas
-- ============================================================================

-- ============================================================================
-- EXTENSIÓN: Asegurar que TIMESTAMPTZ esté disponible (ya incluido en PG)
-- ============================================================================
-- TIMESTAMPTZ es un tipo nativo de PostgreSQL, no requiere extensión

-- ============================================================================
-- PASO 1: ELIMINAR VISTAS EXISTENTES (para permitir ALTER COLUMN)
-- ============================================================================

DROP VIEW IF EXISTS inventario.vw_stock_por_bodega CASCADE;

-- ============================================================================
-- ALTERACIONES: INVENTARIO - Soft Delete y Auditoría
-- ============================================================================

-- Tabla: inventario.producto
-- Agregar columnas de auditoría (deleted_at ya existe desde V1)
ALTER TABLE inventario.producto 
    ADD COLUMN IF NOT EXISTS deleted_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(100);

-- Convertir timestamps a TIMESTAMPTZ si existen como TIMESTAMP
DO $$
BEGIN
    -- Convertir created_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'producto' 
        AND column_name = 'created_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.producto 
            ALTER COLUMN created_at TYPE TIMESTAMPTZ USING created_at AT TIME ZONE 'UTC';
    END IF;
    
    -- Convertir updated_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'producto' 
        AND column_name = 'updated_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.producto 
            ALTER COLUMN updated_at TYPE TIMESTAMPTZ USING updated_at AT TIME ZONE 'UTC';
    END IF;
    
    -- Convertir deleted_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'producto' 
        AND column_name = 'deleted_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.producto 
            ALTER COLUMN deleted_at TYPE TIMESTAMPTZ USING deleted_at AT TIME ZONE 'UTC';
    END IF;
END $$;

-- Índice parcial por deleted_at (excluye registros activos para optimización)
CREATE INDEX IF NOT EXISTS idx_producto_deleted_at 
    ON inventario.producto(deleted_at) 
    WHERE deleted_at IS NOT NULL;

-- Índice compuesto para búsquedas de auditoría
CREATE INDEX IF NOT EXISTS idx_producto_auditoria 
    ON inventario.producto(deleted_at, deleted_by) 
    WHERE deleted_at IS NOT NULL;

COMMENT ON COLUMN inventario.producto.deleted_by IS 'Usuario que realizó el soft-delete';
COMMENT ON COLUMN inventario.producto.created_by IS 'Usuario que creó el registro';
COMMENT ON COLUMN inventario.producto.updated_by IS 'Usuario que realizó la última actualización';

-- Tabla: inventario.bodega
-- Agregar columnas de auditoría (deleted_at ya existe desde V1)
ALTER TABLE inventario.bodega 
    ADD COLUMN IF NOT EXISTS deleted_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(100);

-- Convertir timestamps a TIMESTAMPTZ
DO $$
BEGIN
    -- Convertir created_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'bodega' 
        AND column_name = 'created_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.bodega 
            ALTER COLUMN created_at TYPE TIMESTAMPTZ USING created_at AT TIME ZONE 'UTC';
    END IF;
    
    -- Convertir updated_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'bodega' 
        AND column_name = 'updated_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.bodega 
            ALTER COLUMN updated_at TYPE TIMESTAMPTZ USING updated_at AT TIME ZONE 'UTC';
    END IF;
    
    -- Convertir deleted_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'bodega' 
        AND column_name = 'deleted_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.bodega 
            ALTER COLUMN deleted_at TYPE TIMESTAMPTZ USING deleted_at AT TIME ZONE 'UTC';
    END IF;
END $$;

-- Índice parcial por deleted_at
CREATE INDEX IF NOT EXISTS idx_bodega_deleted_at 
    ON inventario.bodega(deleted_at) 
    WHERE deleted_at IS NOT NULL;

-- Índice compuesto para auditoría
CREATE INDEX IF NOT EXISTS idx_bodega_auditoria 
    ON inventario.bodega(deleted_at, deleted_by) 
    WHERE deleted_at IS NOT NULL;

COMMENT ON COLUMN inventario.bodega.deleted_by IS 'Usuario que realizó el soft-delete';
COMMENT ON COLUMN inventario.bodega.created_by IS 'Usuario que creó el registro';
COMMENT ON COLUMN inventario.bodega.updated_by IS 'Usuario que realizó la última actualización';

-- Tabla: inventario.producto_bodega
-- Agregar columnas de auditoría (deleted_at ya existe desde V1)
ALTER TABLE inventario.producto_bodega 
    ADD COLUMN IF NOT EXISTS deleted_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(100);

-- Convertir timestamps a TIMESTAMPTZ
DO $$
BEGIN
    -- Convertir created_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'producto_bodega' 
        AND column_name = 'created_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.producto_bodega 
            ALTER COLUMN created_at TYPE TIMESTAMPTZ USING created_at AT TIME ZONE 'UTC';
    END IF;
    
    -- Convertir updated_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'producto_bodega' 
        AND column_name = 'updated_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.producto_bodega 
            ALTER COLUMN updated_at TYPE TIMESTAMPTZ USING updated_at AT TIME ZONE 'UTC';
    END IF;
    
    -- Convertir deleted_at
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'producto_bodega' 
        AND column_name = 'deleted_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.producto_bodega 
            ALTER COLUMN deleted_at TYPE TIMESTAMPTZ USING deleted_at AT TIME ZONE 'UTC';
    END IF;
END $$;

-- Índice parcial por deleted_at
CREATE INDEX IF NOT EXISTS idx_producto_bodega_deleted_at 
    ON inventario.producto_bodega(deleted_at) 
    WHERE deleted_at IS NOT NULL;

-- Índice compuesto para auditoría
CREATE INDEX IF NOT EXISTS idx_producto_bodega_auditoria 
    ON inventario.producto_bodega(deleted_at, deleted_by) 
    WHERE deleted_at IS NOT NULL;

COMMENT ON COLUMN inventario.producto_bodega.deleted_by IS 'Usuario que realizó el soft-delete';
COMMENT ON COLUMN inventario.producto_bodega.created_by IS 'Usuario que creó el registro';
COMMENT ON COLUMN inventario.producto_bodega.updated_by IS 'Usuario que realizó la última actualización';

-- ============================================================================
-- ALTERACIONES: INVENTARIO - Auditoría en otras tablas principales
-- ============================================================================

-- Tabla: inventario.movimiento
ALTER TABLE inventario.movimiento 
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS anulado_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS anulado_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS anulado_motivo TEXT;

-- Convertir timestamps a TIMESTAMPTZ
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'inventario' 
        AND table_name = 'movimiento' 
        AND column_name = 'fecha' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE inventario.movimiento 
            ALTER COLUMN fecha TYPE TIMESTAMPTZ USING fecha AT TIME ZONE 'UTC',
            ALTER COLUMN created_at TYPE TIMESTAMPTZ USING created_at AT TIME ZONE 'UTC',
            ALTER COLUMN updated_at TYPE TIMESTAMPTZ USING updated_at AT TIME ZONE 'UTC';
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_movimiento_anulado 
    ON inventario.movimiento(anulado_at, anulado_by) 
    WHERE anulado_at IS NOT NULL;

COMMENT ON COLUMN inventario.movimiento.created_by IS 'Usuario que creó el movimiento';
COMMENT ON COLUMN inventario.movimiento.updated_by IS 'Usuario que actualizó el movimiento';
COMMENT ON COLUMN inventario.movimiento.anulado_at IS 'Fecha/hora de anulación';
COMMENT ON COLUMN inventario.movimiento.anulado_by IS 'Usuario que anuló el movimiento';
COMMENT ON COLUMN inventario.movimiento.anulado_motivo IS 'Motivo de la anulación';

-- ============================================================================
-- ALTERACIONES: CONTABILIDAD - Auditoría
-- ============================================================================

-- Tabla: contabilidad.catalogo_cuentas
ALTER TABLE contabilidad.catalogo_cuentas 
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(100);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'contabilidad' 
        AND table_name = 'catalogo_cuentas' 
        AND column_name = 'created_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE contabilidad.catalogo_cuentas 
            ALTER COLUMN created_at TYPE TIMESTAMPTZ USING created_at AT TIME ZONE 'UTC',
            ALTER COLUMN updated_at TYPE TIMESTAMPTZ USING updated_at AT TIME ZONE 'UTC';
    END IF;
END $$;

COMMENT ON COLUMN contabilidad.catalogo_cuentas.created_by IS 'Usuario que creó la cuenta';
COMMENT ON COLUMN contabilidad.catalogo_cuentas.updated_by IS 'Usuario que actualizó la cuenta';

-- Tabla: contabilidad.asiento
ALTER TABLE contabilidad.asiento 
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS updated_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS anulado_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS anulado_by VARCHAR(100),
    ADD COLUMN IF NOT EXISTS anulado_motivo TEXT;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'contabilidad' 
        AND table_name = 'asiento' 
        AND column_name = 'fecha' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE contabilidad.asiento 
            ALTER COLUMN fecha TYPE TIMESTAMPTZ USING fecha AT TIME ZONE 'UTC',
            ALTER COLUMN created_at TYPE TIMESTAMPTZ USING created_at AT TIME ZONE 'UTC',
            ALTER COLUMN updated_at TYPE TIMESTAMPTZ USING updated_at AT TIME ZONE 'UTC';
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_asiento_anulado 
    ON contabilidad.asiento(anulado_at, anulado_by) 
    WHERE anulado_at IS NOT NULL;

COMMENT ON COLUMN contabilidad.asiento.created_by IS 'Usuario que creó el asiento';
COMMENT ON COLUMN contabilidad.asiento.updated_by IS 'Usuario que actualizó el asiento';
COMMENT ON COLUMN contabilidad.asiento.anulado_at IS 'Fecha/hora de anulación';
COMMENT ON COLUMN contabilidad.asiento.anulado_by IS 'Usuario que anuló el asiento';
COMMENT ON COLUMN contabilidad.asiento.anulado_motivo IS 'Motivo de la anulación';

-- Tabla: contabilidad.asiento_detalle
ALTER TABLE contabilidad.asiento_detalle 
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(100);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_schema = 'contabilidad' 
        AND table_name = 'asiento_detalle' 
        AND column_name = 'created_at' 
        AND data_type = 'timestamp without time zone'
    ) THEN
        ALTER TABLE contabilidad.asiento_detalle 
            ALTER COLUMN created_at TYPE TIMESTAMPTZ USING created_at AT TIME ZONE 'UTC';
    END IF;
END $$;

COMMENT ON COLUMN contabilidad.asiento_detalle.created_by IS 'Usuario que creó la línea de detalle';

-- ============================================================================
-- VISTAS AJUSTADAS: Excluir soft-deleted explícitamente
-- ============================================================================

-- Vista mejorada: inventario.vw_stock_por_bodega
-- Recrear con filtros explícitos y campos de auditoría
CREATE OR REPLACE VIEW inventario.vw_stock_por_bodega AS
SELECT 
    p.id AS producto_id,
    p.codigo AS producto_codigo,
    p.nombre AS producto_nombre,
    p.descripcion AS producto_descripcion,
    p.unidad_medida,
    p.sku,
    p.estado AS producto_estado,
    b.id AS bodega_id,
    b.codigo AS bodega_codigo,
    b.nombre AS bodega_nombre,
    b.ubicacion AS bodega_ubicacion,
    b.estado AS bodega_estado,
    pb.stock_actual,
    pb.punto_reorden,
    CASE 
        WHEN pb.stock_actual <= 0 THEN 'SIN_STOCK'
        WHEN pb.stock_actual <= pb.punto_reorden THEN 'CRITICO'
        WHEN pb.stock_actual <= (pb.punto_reorden * 1.5) THEN 'BAJO'
        ELSE 'NORMAL'
    END AS nivel_stock,
    pb.updated_at AS ultima_actualizacion,
    pb.updated_by AS actualizado_por,
    pb.created_at AS fecha_creacion,
    pb.created_by AS creado_por
FROM inventario.producto_bodega pb
INNER JOIN inventario.producto p ON pb.producto_id = p.id
INNER JOIN inventario.bodega b ON pb.bodega_id = b.id
WHERE pb.deleted_at IS NULL 
    AND p.deleted_at IS NULL 
    AND b.deleted_at IS NULL
    AND p.estado = 'ACTIVO'
    AND b.estado = 'ACTIVO';

COMMENT ON VIEW inventario.vw_stock_por_bodega IS 'Vista consolidada de stock activo con alertas y auditoría (excluye soft-deleted)';

-- Vista nueva: inventario.vw_productos_activos
-- Productos activos con información de auditoría
CREATE OR REPLACE VIEW inventario.vw_productos_activos AS
SELECT 
    p.id,
    p.codigo,
    p.nombre,
    p.descripcion,
    p.unidad_medida,
    p.sku,
    p.estado,
    p.created_at,
    p.created_by,
    p.updated_at,
    p.updated_by,
    COUNT(DISTINCT pb.bodega_id) AS total_bodegas,
    COALESCE(SUM(pb.stock_actual), 0) AS stock_total_sistema
FROM inventario.producto p
LEFT JOIN inventario.producto_bodega pb 
    ON p.id = pb.producto_id 
    AND pb.deleted_at IS NULL
WHERE p.deleted_at IS NULL
    AND p.estado = 'ACTIVO'
GROUP BY p.id, p.codigo, p.nombre, p.descripcion, p.unidad_medida, 
         p.sku, p.estado, p.created_at, p.created_by, p.updated_at, p.updated_by;

COMMENT ON VIEW inventario.vw_productos_activos IS 'Productos activos con stock total y auditoría';

-- Vista nueva: inventario.vw_bodegas_activas
-- Bodegas activas con conteo de productos
CREATE OR REPLACE VIEW inventario.vw_bodegas_activas AS
SELECT 
    b.id,
    b.codigo,
    b.nombre,
    b.ubicacion,
    b.estado,
    b.created_at,
    b.created_by,
    b.updated_at,
    b.updated_by,
    COUNT(DISTINCT pb.producto_id) AS total_productos,
    COUNT(DISTINCT CASE WHEN pb.stock_actual > 0 THEN pb.producto_id END) AS productos_con_stock,
    COUNT(DISTINCT CASE WHEN pb.stock_actual <= pb.punto_reorden THEN pb.producto_id END) AS productos_criticos
FROM inventario.bodega b
LEFT JOIN inventario.producto_bodega pb 
    ON b.id = pb.bodega_id 
    AND pb.deleted_at IS NULL
WHERE b.deleted_at IS NULL
    AND b.estado = 'ACTIVO'
GROUP BY b.id, b.codigo, b.nombre, b.ubicacion, b.estado, 
         b.created_at, b.created_by, b.updated_at, b.updated_by;

COMMENT ON VIEW inventario.vw_bodegas_activas IS 'Bodegas activas con métricas de inventario';

-- Vista nueva: inventario.vw_movimientos_activos
-- Movimientos no anulados con información completa
CREATE OR REPLACE VIEW inventario.vw_movimientos_activos AS
SELECT 
    m.id,
    m.idempotency_key,
    m.tipo,
    m.fecha,
    m.referencia,
    m.observacion,
    p.codigo AS producto_codigo,
    p.nombre AS producto_nombre,
    b.codigo AS bodega_codigo,
    b.nombre AS bodega_nombre,
    m.cantidad,
    m.costo_unitario,
    (m.cantidad * m.costo_unitario) AS valor_total,
    m.estado,
    m.created_at,
    m.created_by,
    m.updated_at,
    m.updated_by
FROM inventario.movimiento m
INNER JOIN inventario.producto p ON m.producto_id = p.id
INNER JOIN inventario.bodega b ON m.bodega_id = b.id
WHERE m.estado = 'REGISTRADO'
    AND m.anulado_at IS NULL;

COMMENT ON VIEW inventario.vw_movimientos_activos IS 'Movimientos registrados (no anulados) con detalle completo';

-- Vista nueva: contabilidad.vw_asientos_contabilizados
-- Asientos contabilizados (no anulados)
CREATE OR REPLACE VIEW contabilidad.vw_asientos_contabilizados AS
SELECT 
    a.id,
    a.numero,
    a.fecha,
    a.origen,
    a.referencia,
    a.estado,
    a.total_debe,
    a.total_haber,
    ABS(a.total_debe - a.total_haber) AS diferencia,
    a.created_at,
    a.created_by,
    a.updated_at,
    a.updated_by,
    COUNT(ad.id) AS total_lineas
FROM contabilidad.asiento a
LEFT JOIN contabilidad.asiento_detalle ad ON a.id = ad.asiento_id
WHERE a.estado = 'CONTABILIZADO'
    AND a.anulado_at IS NULL
GROUP BY a.id, a.numero, a.fecha, a.origen, a.referencia, a.estado,
         a.total_debe, a.total_haber, a.created_at, a.created_by,
         a.updated_at, a.updated_by;

COMMENT ON VIEW contabilidad.vw_asientos_contabilizados IS 'Asientos contabilizados (no anulados) con balance';

-- ============================================================================
-- TRIGGERS ADICIONALES: Auditoría automática
-- ============================================================================

-- Trigger: Registrar usuario en created_by/updated_by automáticamente
-- Usa configuración de sesión: SET LOCAL app.current_user = 'username';
CREATE OR REPLACE FUNCTION set_audit_columns()
RETURNS TRIGGER AS $$
DECLARE
    v_current_user VARCHAR(100);
BEGIN
    -- Intentar obtener usuario desde configuración de sesión
    BEGIN
        v_current_user := current_setting('app.current_user', TRUE);
    EXCEPTION WHEN OTHERS THEN
        v_current_user := NULL;
    END;
    
    -- Si no hay usuario en sesión, usar usuario de BD
    IF v_current_user IS NULL THEN
        v_current_user := CURRENT_USER;
    END IF;
    
    IF TG_OP = 'INSERT' THEN
        NEW.created_by := v_current_user;
        NEW.updated_by := v_current_user;
    ELSIF TG_OP = 'UPDATE' THEN
        NEW.updated_by := v_current_user;
        NEW.created_by := OLD.created_by; -- Preservar created_by
    END IF;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Aplicar trigger a tablas con auditoría
CREATE TRIGGER trg_producto_audit 
    BEFORE INSERT OR UPDATE ON inventario.producto 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

CREATE TRIGGER trg_bodega_audit 
    BEFORE INSERT OR UPDATE ON inventario.bodega 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

CREATE TRIGGER trg_producto_bodega_audit 
    BEFORE INSERT OR UPDATE ON inventario.producto_bodega 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

CREATE TRIGGER trg_movimiento_audit 
    BEFORE INSERT OR UPDATE ON inventario.movimiento 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

CREATE TRIGGER trg_catalogo_audit 
    BEFORE INSERT OR UPDATE ON contabilidad.catalogo_cuentas 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

CREATE TRIGGER trg_asiento_audit 
    BEFORE INSERT OR UPDATE ON contabilidad.asiento 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

CREATE TRIGGER trg_asiento_detalle_audit 
    BEFORE INSERT ON contabilidad.asiento_detalle 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

-- Trigger: Registrar usuario en soft-delete
CREATE OR REPLACE FUNCTION set_deleted_by()
RETURNS TRIGGER AS $$
DECLARE
    v_current_user VARCHAR(100);
BEGIN
    IF NEW.deleted_at IS NOT NULL AND OLD.deleted_at IS NULL THEN
        -- Se está haciendo soft-delete
        BEGIN
            v_current_user := current_setting('app.current_user', TRUE);
        EXCEPTION WHEN OTHERS THEN
            v_current_user := CURRENT_USER;
        END;
        
        NEW.deleted_by := v_current_user;
    END IF;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_producto_deleted_by 
    BEFORE UPDATE ON inventario.producto 
    FOR EACH ROW EXECUTE FUNCTION set_deleted_by();

CREATE TRIGGER trg_bodega_deleted_by 
    BEFORE UPDATE ON inventario.bodega 
    FOR EACH ROW EXECUTE FUNCTION set_deleted_by();

CREATE TRIGGER trg_producto_bodega_deleted_by 
    BEFORE UPDATE ON inventario.producto_bodega 
    FOR EACH ROW EXECUTE FUNCTION set_deleted_by();

-- ============================================================================
-- FUNCIONES AUXILIARES: Soft Delete
-- ============================================================================

-- Función: Soft delete de producto (en cascada a producto_bodega)
CREATE OR REPLACE FUNCTION inventario.soft_delete_producto(
    p_producto_id BIGINT,
    p_usuario VARCHAR(100) DEFAULT CURRENT_USER
)
RETURNS BOOLEAN AS $$
DECLARE
    v_now TIMESTAMPTZ := NOW();
BEGIN
    -- Soft-delete producto
    UPDATE inventario.producto
    SET deleted_at = v_now,
        deleted_by = p_usuario
    WHERE id = p_producto_id
        AND deleted_at IS NULL;
    
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Producto % no existe o ya está eliminado', p_producto_id;
    END IF;
    
    -- Soft-delete relaciones producto_bodega
    UPDATE inventario.producto_bodega
    SET deleted_at = v_now,
        deleted_by = p_usuario
    WHERE producto_id = p_producto_id
        AND deleted_at IS NULL;
    
    RETURN TRUE;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION inventario.soft_delete_producto IS 'Soft-delete de producto y sus relaciones producto_bodega';

-- Función: Soft delete de bodega (en cascada a producto_bodega)
CREATE OR REPLACE FUNCTION inventario.soft_delete_bodega(
    p_bodega_id BIGINT,
    p_usuario VARCHAR(100) DEFAULT CURRENT_USER
)
RETURNS BOOLEAN AS $$
DECLARE
    v_now TIMESTAMPTZ := NOW();
BEGIN
    -- Soft-delete bodega
    UPDATE inventario.bodega
    SET deleted_at = v_now,
        deleted_by = p_usuario
    WHERE id = p_bodega_id
        AND deleted_at IS NULL;
    
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Bodega % no existe o ya está eliminada', p_bodega_id;
    END IF;
    
    -- Soft-delete relaciones producto_bodega
    UPDATE inventario.producto_bodega
    SET deleted_at = v_now,
        deleted_by = p_usuario
    WHERE bodega_id = p_bodega_id
        AND deleted_at IS NULL;
    
    RETURN TRUE;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION inventario.soft_delete_bodega IS 'Soft-delete de bodega y sus relaciones producto_bodega';

-- ============================================================================
-- VERIFICACIÓN POST-MIGRACIÓN
-- ============================================================================

DO $$
DECLARE
    v_producto_cols INT;
    v_bodega_cols INT;
    v_pb_cols INT;
BEGIN
    SELECT COUNT(*) INTO v_producto_cols
    FROM information_schema.columns
    WHERE table_schema = 'inventario' 
        AND table_name = 'producto'
        AND column_name IN ('deleted_by', 'created_by', 'updated_by');
    
    SELECT COUNT(*) INTO v_bodega_cols
    FROM information_schema.columns
    WHERE table_schema = 'inventario' 
        AND table_name = 'bodega'
        AND column_name IN ('deleted_by', 'created_by', 'updated_by');
    
    SELECT COUNT(*) INTO v_pb_cols
    FROM information_schema.columns
    WHERE table_schema = 'inventario' 
        AND table_name = 'producto_bodega'
        AND column_name IN ('deleted_by', 'created_by', 'updated_by');
    
    RAISE NOTICE '========================================================';
    RAISE NOTICE 'V3 MIGRACIÓN COMPLETADA: SOFT-DELETE Y AUDITORÍA';
    RAISE NOTICE '========================================================';
    RAISE NOTICE 'Columnas auditoría producto: %/3', v_producto_cols;
    RAISE NOTICE 'Columnas auditoría bodega: %/3', v_bodega_cols;
    RAISE NOTICE 'Columnas auditoría producto_bodega: %/3', v_pb_cols;
    RAISE NOTICE 'Vistas creadas: 5 (stock, productos, bodegas, movimientos, asientos)';
    RAISE NOTICE 'Funciones soft-delete: 2 (producto, bodega)';
    RAISE NOTICE '========================================================';
    
    IF v_producto_cols < 3 OR v_bodega_cols < 3 OR v_pb_cols < 3 THEN
        RAISE WARNING 'ADVERTENCIA: Algunas columnas de auditoría no se agregaron correctamente';
    END IF;
END $$;

-- ============================================================================
-- FIN V3__soft_deletes_auditoria.sql
-- ============================================================================
