-- ============================================================================
-- V4__param_config_integracion_contable.sql
-- Parametrización de integración Inventario-Contabilidad
-- Mapeo automático de eventos de inventario a asientos contables
-- PostgreSQL 16 - Por CONTADOR/A TÉCNICO/A
-- ============================================================================

-- ============================================================================
-- TABLA: contabilidad.param_config
-- Configuración de asientos contables por evento de inventario
-- ============================================================================

CREATE TABLE contabilidad.param_config (
    id BIGSERIAL PRIMARY KEY,
    evento VARCHAR(50) NOT NULL UNIQUE,
    cuenta_debe VARCHAR(20) NOT NULL REFERENCES contabilidad.catalogo_cuentas(codigo) ON DELETE RESTRICT,
    cuenta_haber VARCHAR(20) NOT NULL REFERENCES contabilidad.catalogo_cuentas(codigo) ON DELETE RESTRICT,
    glosa_template VARCHAR(500) NOT NULL,
    aplica_asiento BOOLEAN NOT NULL DEFAULT TRUE,
    orden_ejecucion INT NOT NULL DEFAULT 1,
    estado VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
    observacion TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    CONSTRAINT chk_param_config_evento CHECK (
        evento IN (
            'INICIAL',
            'ENTRADA_COMPRA',
            'ENTRADA_AJUSTE_POS',
            'SALIDA_VENTA',
            'SALIDA_CONSUMO',
            'SALIDA_AJUSTE_NEG',
            'TRANSFER_OUT',
            'TRANSFER_IN'
        )
    ),
    CONSTRAINT chk_param_config_debe_haber_distintos CHECK (
        aplica_asiento = FALSE OR cuenta_debe != cuenta_haber
    ),
    CONSTRAINT chk_param_config_estado CHECK (estado IN ('ACTIVO', 'INACTIVO'))
);

-- Índices para búsqueda rápida por evento
CREATE INDEX idx_param_config_evento ON contabilidad.param_config(evento) WHERE estado = 'ACTIVO';
CREATE INDEX idx_param_config_cuenta_debe ON contabilidad.param_config(cuenta_debe);
CREATE INDEX idx_param_config_cuenta_haber ON contabilidad.param_config(cuenta_haber);
CREATE INDEX idx_param_config_aplica_asiento ON contabilidad.param_config(aplica_asiento) WHERE aplica_asiento = TRUE;

COMMENT ON TABLE contabilidad.param_config IS 'Parametrización de asientos contables automáticos por evento de inventario';
COMMENT ON COLUMN contabilidad.param_config.evento IS 'Tipo de evento de inventario: INICIAL, ENTRADA_COMPRA, ENTRADA_AJUSTE_POS, SALIDA_VENTA, SALIDA_CONSUMO, SALIDA_AJUSTE_NEG, TRANSFER_OUT, TRANSFER_IN';
COMMENT ON COLUMN contabilidad.param_config.cuenta_debe IS 'Código de cuenta contable para el DEBE';
COMMENT ON COLUMN contabilidad.param_config.cuenta_haber IS 'Código de cuenta contable para el HABER';
COMMENT ON COLUMN contabilidad.param_config.glosa_template IS 'Plantilla de glosa con variables: {producto}, {cantidad}, {bodega}, {referencia}';
COMMENT ON COLUMN contabilidad.param_config.aplica_asiento IS 'Si FALSE, el evento NO genera asiento contable (ej: transferencias internas)';
COMMENT ON COLUMN contabilidad.param_config.orden_ejecucion IS 'Orden de procesamiento cuando un evento genera múltiples asientos';

-- ============================================================================
-- SEED: Configuración contable por defecto
-- ============================================================================

INSERT INTO contabilidad.param_config (
    evento, 
    cuenta_debe, 
    cuenta_haber, 
    glosa_template, 
    aplica_asiento, 
    orden_ejecucion, 
    observacion
) VALUES
-- Inventario inicial
(
    'INICIAL',
    '1105', -- Inventarios (ACTIVO)
    '2101', -- Proveedores (PASIVO) - se asume compra pendiente de pago o ajuste patrimonial
    'Inventario inicial: {producto} - Cantidad: {cantidad} {unidad} en {bodega}',
    TRUE,
    1,
    'Asiento de apertura de inventario inicial. Se carga inventario y se acredita proveedores (o usar cuenta 3XXX Patrimonio según política contable)'
),

-- Entrada por compra
(
    'ENTRADA_COMPRA',
    '1105', -- Inventarios (ACTIVO)
    '2101', -- Proveedores (PASIVO)
    'Compra de mercadería: {producto} - {cantidad} {unidad} - Ref: {referencia}',
    TRUE,
    1,
    'Registro de compra de inventario a crédito. Aumenta activo (inventario) y pasivo (proveedores)'
),

-- Entrada por ajuste positivo (corrección, sobrante)
(
    'ENTRADA_AJUSTE_POS',
    '1105', -- Inventarios (ACTIVO)
    '7199', -- Ajustes de Inventario (contrapartida, puede ser ingreso o gasto según política)
    'Ajuste positivo inventario: {producto} - {cantidad} {unidad} - {bodega} - Motivo: {referencia}',
    TRUE,
    1,
    'Ajuste por sobrante o corrección de inventario. Aumenta inventario, contrapartida en ajustes (ingreso)'
),

-- Salida por venta
(
    'SALIDA_VENTA',
    '5101', -- Costo de Ventas (GASTO)
    '1105', -- Inventarios (ACTIVO)
    'Costo de venta: {producto} - {cantidad} {unidad} - Ref: {referencia}',
    TRUE,
    1,
    'Registro del costo de mercadería vendida. Aumenta gasto (costo de ventas) y disminuye inventario'
),

-- Salida por consumo interno
(
    'SALIDA_CONSUMO',
    '5101', -- Costo de Ventas o 7XXX Gastos Operacionales según política
    '1105', -- Inventarios (ACTIVO)
    'Consumo interno: {producto} - {cantidad} {unidad} - {bodega} - Motivo: {referencia}',
    TRUE,
    1,
    'Salida por consumo, uso interno o donación. Se carga a gasto y se abona inventario'
),

-- Salida por ajuste negativo (faltante, merma, obsolescencia)
(
    'SALIDA_AJUSTE_NEG',
    '7199', -- Ajustes de Inventario (GASTO)
    '1105', -- Inventarios (ACTIVO)
    'Ajuste negativo inventario: {producto} - {cantidad} {unidad} - {bodega} - Motivo: {referencia}',
    TRUE,
    1,
    'Ajuste por faltante, merma o corrección. Aumenta gasto (ajustes) y disminuye inventario'
),

-- Transferencia salida (movimiento entre bodegas - origen)
(
    'TRANSFER_OUT',
    '1105', -- Inventarios (mismo)
    '1105', -- Inventarios (mismo)
    'Transferencia salida: {producto} de {bodega_origen} a {bodega_destino} - {cantidad} {unidad}',
    FALSE, -- NO genera asiento (movimiento interno sin impacto patrimonial)
    1,
    'Transferencia entre bodegas (salida). No afecta el total de inventario ni patrimonio, por defecto NO genera asiento. Parametrizable para control interno'
),

-- Transferencia entrada (movimiento entre bodegas - destino)
(
    'TRANSFER_IN',
    '1105', -- Inventarios (mismo)
    '1105', -- Inventarios (mismo)
    'Transferencia entrada: {producto} de {bodega_origen} a {bodega_destino} - {cantidad} {unidad}',
    FALSE, -- NO genera asiento (movimiento interno sin impacto patrimonial)
    1,
    'Transferencia entre bodegas (entrada). No afecta el total de inventario ni patrimonio, por defecto NO genera asiento. Parametrizable para control interno'
);

-- ============================================================================
-- VISTA: Configuración contable activa
-- ============================================================================

CREATE OR REPLACE VIEW contabilidad.vw_param_config_activa AS
SELECT 
    pc.id,
    pc.evento,
    pc.cuenta_debe,
    cd.nombre AS nombre_cuenta_debe,
    cd.tipo AS tipo_cuenta_debe,
    pc.cuenta_haber,
    ch.nombre AS nombre_cuenta_haber,
    ch.tipo AS tipo_cuenta_haber,
    pc.glosa_template,
    pc.aplica_asiento,
    pc.orden_ejecucion,
    pc.estado,
    pc.observacion,
    pc.created_at,
    pc.created_by,
    pc.updated_at,
    pc.updated_by
FROM contabilidad.param_config pc
INNER JOIN contabilidad.catalogo_cuentas cd ON pc.cuenta_debe = cd.codigo
INNER JOIN contabilidad.catalogo_cuentas ch ON pc.cuenta_haber = ch.codigo
WHERE pc.estado = 'ACTIVO'
    AND cd.estado = 'ACTIVO'
    AND ch.estado = 'ACTIVO'
    AND cd.acepta_movimiento = TRUE
    AND ch.acepta_movimiento = TRUE
ORDER BY pc.orden_ejecucion, pc.evento;

COMMENT ON VIEW contabilidad.vw_param_config_activa IS 'Configuración contable activa con detalle de cuentas válidas para asientos automáticos';

-- ============================================================================
-- FUNCIÓN: Obtener configuración contable por evento
-- ============================================================================

CREATE OR REPLACE FUNCTION contabilidad.get_config_by_evento(
    p_evento VARCHAR(50)
)
RETURNS TABLE (
    cuenta_debe VARCHAR(20),
    cuenta_haber VARCHAR(20),
    glosa_template VARCHAR(500),
    aplica_asiento BOOLEAN
) AS $$
BEGIN
    RETURN QUERY
    SELECT 
        pc.cuenta_debe,
        pc.cuenta_haber,
        pc.glosa_template,
        pc.aplica_asiento
    FROM contabilidad.param_config pc
    WHERE pc.evento = p_evento
        AND pc.estado = 'ACTIVO';
    
    IF NOT FOUND THEN
        RAISE EXCEPTION 'No existe configuración contable activa para el evento: %', p_evento;
    END IF;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION contabilidad.get_config_by_evento IS 'Obtiene configuración contable activa para un evento de inventario';

-- ============================================================================
-- FUNCIÓN: Generar asiento automático desde movimiento de inventario
-- ============================================================================

CREATE OR REPLACE FUNCTION contabilidad.generar_asiento_automatico(
    p_movimiento_id UUID,
    p_usuario VARCHAR(100) DEFAULT CURRENT_USER
)
RETURNS BIGINT AS $$
DECLARE
    v_movimiento RECORD;
    v_config RECORD;
    v_asiento_id BIGINT;
    v_numero_asiento VARCHAR(50);
    v_glosa VARCHAR(500);
    v_valor_total NUMERIC(18,6);
    v_evento VARCHAR(50);
BEGIN
    -- Obtener datos del movimiento
    SELECT 
        m.id,
        m.tipo,
        m.fecha,
        m.referencia,
        m.producto_id,
        m.bodega_id,
        m.cantidad,
        m.costo_unitario,
        p.nombre AS producto_nombre,
        p.unidad_medida,
        b.nombre AS bodega_nombre
    INTO v_movimiento
    FROM inventario.movimiento m
    INNER JOIN inventario.producto p ON m.producto_id = p.id
    INNER JOIN inventario.bodega b ON m.bodega_id = b.id
    WHERE m.id = p_movimiento_id
        AND m.estado = 'REGISTRADO';
    
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Movimiento % no encontrado o no está en estado REGISTRADO', p_movimiento_id;
    END IF;
    
    -- Mapear tipo de movimiento a evento contable
    v_evento := CASE v_movimiento.tipo
        WHEN 'INICIAL' THEN 'INICIAL'
        WHEN 'ENTRADA' THEN 'ENTRADA_COMPRA'
        WHEN 'SALIDA' THEN 'SALIDA_VENTA'
        WHEN 'AJUSTE_POS' THEN 'ENTRADA_AJUSTE_POS'
        WHEN 'AJUSTE_NEG' THEN 'SALIDA_AJUSTE_NEG'
        WHEN 'TRANSFER' THEN 'TRANSFER_OUT' -- Ajustar según lógica de negocio
        ELSE NULL
    END;
    
    IF v_evento IS NULL THEN
        RAISE EXCEPTION 'Tipo de movimiento % no tiene mapeo contable', v_movimiento.tipo;
    END IF;
    
    -- Obtener configuración contable
    SELECT * INTO v_config
    FROM contabilidad.get_config_by_evento(v_evento);
    
    -- Si no aplica asiento, retornar NULL
    IF NOT v_config.aplica_asiento THEN
        RETURN NULL;
    END IF;
    
    -- Calcular valor total
    v_valor_total := v_movimiento.cantidad * v_movimiento.costo_unitario;
    
    -- Generar glosa con reemplazo de variables
    v_glosa := v_config.glosa_template;
    v_glosa := REPLACE(v_glosa, '{producto}', v_movimiento.producto_nombre);
    v_glosa := REPLACE(v_glosa, '{cantidad}', v_movimiento.cantidad::TEXT);
    v_glosa := REPLACE(v_glosa, '{unidad}', v_movimiento.unidad_medida);
    v_glosa := REPLACE(v_glosa, '{bodega}', v_movimiento.bodega_nombre);
    v_glosa := REPLACE(v_glosa, '{referencia}', COALESCE(v_movimiento.referencia, 'N/A'));
    
    -- Generar número de asiento
    v_numero_asiento := contabilidad.generar_numero_asiento('ASI');
    
    -- Crear asiento
    INSERT INTO contabilidad.asiento (
        numero,
        fecha,
        origen,
        referencia,
        estado,
        total_debe,
        total_haber,
        created_by
    ) VALUES (
        v_numero_asiento,
        v_movimiento.fecha,
        'INVENTARIO',
        'MOV-' || p_movimiento_id::TEXT,
        'BORRADOR', -- Inicialmente en borrador, luego contabilizar
        v_valor_total,
        v_valor_total,
        p_usuario
    ) RETURNING id INTO v_asiento_id;
    
    -- Crear detalle DEBE
    INSERT INTO contabilidad.asiento_detalle (
        asiento_id,
        linea,
        cuenta_codigo,
        debe,
        haber,
        glosa,
        created_by
    ) VALUES (
        v_asiento_id,
        1,
        v_config.cuenta_debe,
        v_valor_total,
        0,
        v_glosa,
        p_usuario
    );
    
    -- Crear detalle HABER
    INSERT INTO contabilidad.asiento_detalle (
        asiento_id,
        linea,
        cuenta_codigo,
        debe,
        haber,
        glosa,
        created_by
    ) VALUES (
        v_asiento_id,
        2,
        v_config.cuenta_haber,
        0,
        v_valor_total,
        v_glosa,
        p_usuario
    );
    
    RETURN v_asiento_id;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION contabilidad.generar_asiento_automatico IS 'Genera asiento contable automático desde un movimiento de inventario según parametrización';

-- ============================================================================
-- TRIGGER: Auditoría param_config
-- ============================================================================

CREATE TRIGGER trg_param_config_audit 
    BEFORE INSERT OR UPDATE ON contabilidad.param_config 
    FOR EACH ROW EXECUTE FUNCTION set_audit_columns();

CREATE TRIGGER trg_param_config_updated_at 
    BEFORE UPDATE ON contabilidad.param_config 
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ============================================================================
-- VERIFICACIÓN POST-MIGRACIÓN
-- ============================================================================

DO $$
DECLARE
    v_configs INT;
    v_activas INT;
BEGIN
    SELECT COUNT(*) INTO v_configs FROM contabilidad.param_config;
    SELECT COUNT(*) INTO v_activas FROM contabilidad.vw_param_config_activa;
    
    RAISE NOTICE '========================================================';
    RAISE NOTICE 'V4 MIGRACIÓN COMPLETADA: INTEGRACIÓN INVENTARIO-CONTABILIDAD';
    RAISE NOTICE '========================================================';
    RAISE NOTICE 'Tabla param_config creada: contabilidad.param_config';
    RAISE NOTICE 'Configuraciones sembradas: %', v_configs;
    RAISE NOTICE 'Configuraciones activas: %', v_activas;
    RAISE NOTICE 'Vista creada: vw_param_config_activa';
    RAISE NOTICE 'Función generación automática: generar_asiento_automatico()';
    RAISE NOTICE '========================================================';
    RAISE NOTICE 'Eventos configurados:';
    RAISE NOTICE '  - INICIAL: Debe 1105 / Haber 2101';
    RAISE NOTICE '  - ENTRADA_COMPRA: Debe 1105 / Haber 2101';
    RAISE NOTICE '  - ENTRADA_AJUSTE_POS: Debe 1105 / Haber 7199';
    RAISE NOTICE '  - SALIDA_VENTA: Debe 5101 / Haber 1105';
    RAISE NOTICE '  - SALIDA_CONSUMO: Debe 5101 / Haber 1105';
    RAISE NOTICE '  - SALIDA_AJUSTE_NEG: Debe 7199 / Haber 1105';
    RAISE NOTICE '  - TRANSFER_OUT/IN: NO genera asiento (parametrizable)';
    RAISE NOTICE '========================================================';
    
    IF v_configs < 8 THEN
        RAISE WARNING 'ADVERTENCIA: Se esperaban 8 configuraciones, se encontraron %', v_configs;
    END IF;
END $$;

-- ============================================================================
-- FIN V4__param_config_integracion_contable.sql
-- ============================================================================
