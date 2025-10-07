-- ============================================================================
-- V2__seed_datos_minimos.sql
-- Datos semilla mínimos: productos, bodegas, cuentas contables
-- ============================================================================

-- ============================================================================
-- SEED: CONTABILIDAD - CATALOGO DE CUENTAS
-- ============================================================================

-- Cuentas de nivel 1 (Agrupación)
INSERT INTO contabilidad.catalogo_cuentas (codigo, nombre, tipo, nivel, acepta_movimiento, estado) VALUES
('1', 'ACTIVO', 'ACTIVO', 1, FALSE, 'ACTIVO'),
('2', 'PASIVO', 'PASIVO', 1, FALSE, 'ACTIVO'),
('3', 'PATRIMONIO', 'PATRIMONIO', 1, FALSE, 'ACTIVO'),
('4', 'INGRESOS', 'INGRESO', 1, FALSE, 'ACTIVO'),
('5', 'COSTOS', 'GASTO', 1, FALSE, 'ACTIVO'),
('7', 'GASTOS OPERACIONALES', 'GASTO', 1, FALSE, 'ACTIVO');

-- Cuentas de nivel 2 (Subcategorías)
INSERT INTO contabilidad.catalogo_cuentas (codigo, nombre, tipo, nivel, cuenta_padre, acepta_movimiento, estado) VALUES
('11', 'ACTIVO CORRIENTE', 'ACTIVO', 2, '1', FALSE, 'ACTIVO'),
('21', 'PASIVO CORRIENTE', 'PASIVO', 2, '2', FALSE, 'ACTIVO'),
('51', 'COSTO DE VENTAS', 'GASTO', 2, '5', FALSE, 'ACTIVO'),
('71', 'OTROS GASTOS', 'GASTO', 2, '7', FALSE, 'ACTIVO');

-- Cuentas de nivel 3 (Detalle - aceptan movimiento)
INSERT INTO contabilidad.catalogo_cuentas (codigo, nombre, tipo, nivel, cuenta_padre, acepta_movimiento, estado) VALUES
('1105', 'INVENTARIOS', 'ACTIVO', 3, '11', TRUE, 'ACTIVO'),
('2101', 'PROVEEDORES', 'PASIVO', 3, '21', TRUE, 'ACTIVO'),
('5101', 'COSTO DE VENTAS', 'GASTO', 3, '51', TRUE, 'ACTIVO'),
('7199', 'AJUSTES DE INVENTARIO', 'GASTO', 3, '71', TRUE, 'ACTIVO');

COMMENT ON TABLE contabilidad.catalogo_cuentas IS 'Plan de cuentas sembrado con estructura básica';

-- ============================================================================
-- SEED: INVENTARIO - BODEGAS
-- ============================================================================

INSERT INTO inventario.bodega (codigo, nombre, ubicacion, estado) VALUES
('BOD-01', 'Bodega Principal', 'Planta Baja - Zona A', 'ACTIVO'),
('BOD-02', 'Bodega Secundaria', 'Segundo Piso - Zona B', 'ACTIVO');

-- ============================================================================
-- SEED: INVENTARIO - PRODUCTOS
-- ============================================================================

INSERT INTO inventario.producto (codigo, nombre, descripcion, unidad_medida, sku, estado) VALUES
('PROD-001', 'Laptop Dell Inspiron 15', 'Laptop Dell Inspiron 15 - Intel Core i5, 8GB RAM, 256GB SSD', 'UNIDAD', 'DLL-INS15-I5-8-256', 'ACTIVO'),
('PROD-002', 'Mouse Inalámbrico Logitech', 'Mouse inalámbrico Logitech M170 con receptor USB', 'UNIDAD', 'LOG-M170-BLK', 'ACTIVO'),
('PROD-003', 'Teclado Mecánico RGB', 'Teclado mecánico retroiluminado RGB con switches azules', 'UNIDAD', 'KB-MECH-RGB-BLUE', 'ACTIVO');

-- ============================================================================
-- SEED: INVENTARIO - PRODUCTO_BODEGA (Stock inicial en 0)
-- ============================================================================

-- Stock para Bodega Principal
INSERT INTO inventario.producto_bodega (producto_id, bodega_id, stock_actual, punto_reorden) 
SELECT p.id, b.id, 0, 5
FROM inventario.producto p
CROSS JOIN inventario.bodega b
WHERE p.codigo IN ('PROD-001', 'PROD-002', 'PROD-003')
  AND b.codigo = 'BOD-01';

-- Stock para Bodega Secundaria
INSERT INTO inventario.producto_bodega (producto_id, bodega_id, stock_actual, punto_reorden) 
SELECT p.id, b.id, 0, 3
FROM inventario.producto p
CROSS JOIN inventario.bodega b
WHERE p.codigo IN ('PROD-001', 'PROD-002', 'PROD-003')
  AND b.codigo = 'BOD-02';

-- ============================================================================
-- VERIFICACIÓN: Conteos de registros sembrados
-- ============================================================================

DO $$
DECLARE
    v_cuentas INT;
    v_bodegas INT;
    v_productos INT;
    v_prod_bodega INT;
BEGIN
    SELECT COUNT(*) INTO v_cuentas FROM contabilidad.catalogo_cuentas;
    SELECT COUNT(*) INTO v_bodegas FROM inventario.bodega;
    SELECT COUNT(*) INTO v_productos FROM inventario.producto;
    SELECT COUNT(*) INTO v_prod_bodega FROM inventario.producto_bodega;
    
    RAISE NOTICE '================================================';
    RAISE NOTICE 'SEED COMPLETADO EXITOSAMENTE';
    RAISE NOTICE '================================================';
    RAISE NOTICE 'Cuentas contables: %', v_cuentas;
    RAISE NOTICE 'Bodegas: %', v_bodegas;
    RAISE NOTICE 'Productos: %', v_productos;
    RAISE NOTICE 'Producto-Bodega (stock): %', v_prod_bodega;
    RAISE NOTICE '================================================';
    
    IF v_cuentas < 4 OR v_bodegas < 2 OR v_productos < 3 THEN
        RAISE EXCEPTION 'ERROR: Seed incompleto. Verificar datos.';
    END IF;
END $$;

-- ============================================================================
-- FIN V2__seed_datos_minimos.sql
-- ============================================================================
