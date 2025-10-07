-- V5__indices_compuestos_performance.sql
-- Migración para agregar índices compuestos optimizados

-- ============================================================================
-- LIMPIAR ÍNDICES EXISTENTES QUE PUEDAN CAUSAR CONFLICTO
-- ============================================================================

-- Eliminar índices previos si existen (por si hay migraciones parciales)
DROP INDEX IF EXISTS inventario.idx_producto_bodega_producto_bodega;
DROP INDEX IF EXISTS inventario.idx_producto_bodega_alertas;
DROP INDEX IF EXISTS inventario.idx_kardex_producto_bodega_fecha;
DROP INDEX IF EXISTS inventario.idx_kardex_ultimo;
DROP INDEX IF EXISTS inventario.idx_kardex_fecha_range;
DROP INDEX IF EXISTS inventario.idx_movimiento_producto_bodega_fecha;
DROP INDEX IF EXISTS inventario.idx_movimiento_idempotency;
DROP INDEX IF EXISTS inventario.idx_movimiento_tipo_estado;
DROP INDEX IF EXISTS inventario.idx_movimiento_created_by;
DROP INDEX IF EXISTS contabilidad.idx_asiento_origen_fecha;
DROP INDEX IF EXISTS contabilidad.idx_asiento_numero;
DROP INDEX IF EXISTS contabilidad.idx_asiento_estado;
DROP INDEX IF EXISTS contabilidad.idx_detalle_asiento;
DROP INDEX IF EXISTS contabilidad.idx_detalle_cuenta;
DROP INDEX IF EXISTS inventario.idx_producto_codigo_perf;
DROP INDEX IF EXISTS inventario.idx_producto_nombre;
DROP INDEX IF EXISTS inventario.idx_bodega_codigo_perf;

-- ============================================================================
-- ÍNDICES COMPUESTOS PARA PRODUCTO_BODEGA
-- ============================================================================

-- Índice principal: búsqueda por producto y bodega (usado en bloqueos pesimistas)
CREATE INDEX idx_producto_bodega_producto_bodega 
ON inventario.producto_bodega (producto_id, bodega_id)
WHERE deleted_at IS NULL;

-- Índice para consultas de alertas de stock bajo
CREATE INDEX idx_producto_bodega_alertas 
ON inventario.producto_bodega (bodega_id, stock_actual, punto_reorden)
WHERE deleted_at IS NULL AND stock_actual < punto_reorden;

-- ============================================================================
-- ÍNDICES COMPUESTOS PARA KARDEX
-- ============================================================================

-- Índice principal: consultas de kardex por producto-bodega ordenado por fecha
CREATE INDEX idx_kardex_producto_bodega_fecha 
ON inventario.kardex (producto_id, bodega_id, fecha DESC);

-- Índice para búsqueda del último kardex (usado en cálculo de costo promedio)
CREATE INDEX idx_kardex_ultimo 
ON inventario.kardex (producto_id, bodega_id, fecha DESC, id DESC);

-- Índice para consultas filtradas por rango de fechas
CREATE INDEX idx_kardex_fecha_range 
ON inventario.kardex (fecha, producto_id, bodega_id);

-- ============================================================================
-- ÍNDICES COMPUESTOS PARA MOVIMIENTO
-- ============================================================================

-- Índice principal: movimientos por producto-bodega ordenado por fecha
-- NOTA: movimiento NO tiene deleted_at en V1, se filtra por estado si es necesario
CREATE INDEX idx_movimiento_producto_bodega_fecha_comp 
ON inventario.movimiento (producto_id, bodega_id, fecha DESC);

-- Ya existe idx_movimiento_idempotency en V1, pero sin filtro
-- Se recrea con filtro para optimizar validaciones
DROP INDEX IF EXISTS inventario.idx_movimiento_idempotency;
CREATE INDEX idx_movimiento_idempotency_opt 
ON inventario.movimiento (idempotency_key)
WHERE idempotency_key IS NOT NULL AND estado = 'REGISTRADO';

-- Índice para consultas por tipo de movimiento y estado
CREATE INDEX idx_movimiento_tipo_estado_fecha 
ON inventario.movimiento (tipo, estado, fecha DESC);

-- Índice para movimientos registrados (excluir anulados)
CREATE INDEX idx_movimiento_registrados 
ON inventario.movimiento (producto_id, bodega_id, fecha DESC)
WHERE estado = 'REGISTRADO';

-- ============================================================================
-- ÍNDICES PARA ASIENTO (CONTABILIDAD) - Adicionales a los de V1
-- ============================================================================

-- Índice compuesto para consultas de asientos por origen y fecha
-- Ya existe idx_asiento_origen en V1, este es compuesto con fecha
CREATE INDEX idx_asiento_origen_fecha_comp 
ON contabilidad.asiento (origen, fecha DESC);

-- Ya existe idx_asiento_numero en V1, se omite

-- Índice compuesto para asientos por estado y fecha
-- Ya existe idx_asiento_estado en V1, este es compuesto con fecha
CREATE INDEX idx_asiento_estado_fecha_comp 
ON contabilidad.asiento (estado, fecha DESC);

-- ============================================================================
-- ÍNDICES PARA ASIENTO_DETALLE - Adicionales a los de V1
-- ============================================================================

-- Ya existe idx_asiento_detalle_asiento en V1, se omite

-- Índice compuesto para detalle por asiento y línea (mejor para ordenamiento)
CREATE INDEX idx_asiento_detalle_asiento_linea_comp 
ON contabilidad.asiento_detalle (asiento_id, linea);

-- Ya existe idx_asiento_detalle_cuenta en V1, se omite

-- ============================================================================
-- ÍNDICES PARA PRODUCTO (ADICIONALES - Omitir si ya existen en V1)
-- ============================================================================

-- Ya existen índices en V1, se omiten para evitar duplicados
-- idx_producto_codigo ya existe en V1
-- idx_producto_estado ya existe en V1

-- Índice para búsqueda por nombre (búsquedas parciales)
CREATE INDEX idx_producto_nombre_perf 
ON inventario.producto (nombre)
WHERE deleted_at IS NULL;

-- Índice GIN para búsqueda full-text en nombre y descripción (opcional)
-- CREATE INDEX idx_producto_fulltext 
-- ON inventario.producto USING gin(to_tsvector('spanish', nombre || ' ' || COALESCE(descripcion, '')))
-- WHERE deleted_at IS NULL;

-- ============================================================================
-- ÍNDICES PARA BODEGA (ADICIONALES - Omitir si ya existen en V1)
-- ============================================================================

-- Ya existe idx_bodega_codigo en V1, se omite

-- ============================================================================
-- ESTADÍSTICAS Y MANTENIMIENTO
-- ============================================================================

-- Actualizar estadísticas para todas las tablas
ANALYZE inventario.producto_bodega;
ANALYZE inventario.kardex;
ANALYZE inventario.movimiento;
ANALYZE inventario.producto;
ANALYZE inventario.bodega;
ANALYZE contabilidad.asiento;
ANALYZE contabilidad.asiento_detalle;

-- ============================================================================
-- COMENTARIOS PARA DOCUMENTACIÓN
-- ============================================================================

COMMENT ON INDEX inventario.idx_producto_bodega_producto_bodega IS 
'Índice compuesto principal para bloqueos pesimistas (PESSIMISTIC_WRITE) y consultas por producto-bodega';

COMMENT ON INDEX inventario.idx_kardex_producto_bodega_fecha IS 
'Índice compuesto para consultas de kardex ordenadas por fecha descendente (usa ORDER BY fecha DESC)';

COMMENT ON INDEX inventario.idx_kardex_ultimo IS 
'Índice optimizado para obtener el último registro de kardex (usado en cálculo de costo promedio ponderado)';

COMMENT ON INDEX inventario.idx_movimiento_producto_bodega_fecha_comp IS 
'Índice compuesto para consultas de movimientos por producto-bodega ordenados por fecha descendente';

COMMENT ON INDEX inventario.idx_movimiento_idempotency_opt IS 
'Índice optimizado para validación rápida de idempotency keys en O(1) - solo movimientos registrados activos';

COMMENT ON INDEX inventario.idx_movimiento_registrados IS 
'Índice para consultas de movimientos registrados (excluye anulados) por producto-bodega';

COMMENT ON INDEX inventario.idx_producto_bodega_alertas IS 
'Índice para consultas de productos con stock bajo (stock_actual < punto_reorden) - usado en alertas';

COMMENT ON INDEX inventario.idx_movimiento_tipo_estado_fecha IS 
'Índice compuesto para filtrar movimientos por tipo y estado con ordenamiento por fecha';
