-- Migración V1: tablas núcleo de inventario, kardex e idempotencia
-- Zoned to America/El_Salvador (cuidado con la configuración del servidor DB)

CREATE TABLE IF NOT EXISTS bodegas (
  id BIGSERIAL PRIMARY KEY,
  codigo VARCHAR(100) UNIQUE NOT NULL,
  nombre VARCHAR(255) NOT NULL,
  activo BOOLEAN DEFAULT TRUE,
  created_at TIMESTAMPTZ DEFAULT now()
);

CREATE TABLE IF NOT EXISTS ubicaciones (
  id BIGSERIAL PRIMARY KEY,
  bodega_id BIGINT NOT NULL REFERENCES bodegas(id) ON DELETE CASCADE,
  codigo VARCHAR(100) NOT NULL,
  descripcion VARCHAR(255),
  activo BOOLEAN DEFAULT TRUE,
  created_at TIMESTAMPTZ DEFAULT now(),
  UNIQUE(bodega_id, codigo)
);

-- Existencia por producto/bodega/ubicación
CREATE TABLE IF NOT EXISTS existencias (
  id BIGSERIAL PRIMARY KEY,
  producto_id BIGINT NOT NULL,
  bodega_id BIGINT NOT NULL REFERENCES bodegas(id) ON DELETE CASCADE,
  ubicacion_id BIGINT NOT NULL REFERENCES ubicaciones(id) ON DELETE CASCADE,
  qty_on_hand NUMERIC(18,4) DEFAULT 0 CHECK (qty_on_hand >= 0),
  qty_reservada NUMERIC(18,4) DEFAULT 0 CHECK (qty_reservada >= 0),
  updated_at TIMESTAMPTZ DEFAULT now(),
  UNIQUE(producto_id, bodega_id, ubicacion_id)
);

-- Cabecera de movimiento
CREATE TABLE IF NOT EXISTS movimiento_cab (
  id BIGSERIAL PRIMARY KEY,
  numero VARCHAR(100) NOT NULL UNIQUE,
  tipo VARCHAR(10) NOT NULL,
  ref_doc VARCHAR(200),
  bodega_id BIGINT NOT NULL REFERENCES bodegas(id),
  ubicacion_id BIGINT NOT NULL REFERENCES ubicaciones(id),
  estado VARCHAR(20) NOT NULL DEFAULT 'BORRADOR', -- BORRADOR, CONFIRMADO, ANULADO
  usuario_id BIGINT,
  client_request_id VARCHAR(255),
  creado_en TIMESTAMPTZ DEFAULT now(),
  confirmado_en TIMESTAMPTZ,
  motivo TEXT
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_movimiento_client_request ON movimiento_cab(client_request_id) WHERE client_request_id IS NOT NULL;

-- Líneas del movimiento
CREATE TABLE IF NOT EXISTS movimiento_linea (
  id BIGSERIAL PRIMARY KEY,
  movimiento_id BIGINT NOT NULL REFERENCES movimiento_cab(id) ON DELETE CASCADE,
  producto_id BIGINT NOT NULL,
  cantidad NUMERIC(18,4) NOT NULL CHECK (cantidad > 0),
  nota TEXT
);

-- Kardex: registro inmutable de confirmación de movimientos
CREATE TABLE IF NOT EXISTS kardex (
  id BIGSERIAL PRIMARY KEY,
  ocurrido_en TIMESTAMPTZ DEFAULT now(),
  movimiento_id BIGINT NOT NULL REFERENCES movimiento_cab(id) ON DELETE CASCADE,
  doc_ref VARCHAR(200),
  usuario_id BIGINT,
  producto_id BIGINT NOT NULL,
  bodega_id BIGINT NOT NULL,
  ubicacion_id BIGINT NOT NULL,
  cambio NUMERIC(18,4) NOT NULL, -- positivo para IN, negativo para OUT
  qty_before NUMERIC(18,4) NOT NULL,
  qty_after NUMERIC(18,4) NOT NULL,
  device_info JSONB,
  created_at TIMESTAMPTZ DEFAULT now()
);

-- Tabla para idempotencia de solicitudes
CREATE TABLE IF NOT EXISTS idempotency_requests (
  id BIGSERIAL PRIMARY KEY,
  client_request_id VARCHAR(255) NOT NULL,
  recurso VARCHAR(255) NOT NULL,
  respuesta JSONB,
  creado_en TIMESTAMPTZ DEFAULT now(),
  UNIQUE (client_request_id, recurso)
);

-- Auditoría simple para cambios en catálogos (opcional)
CREATE TABLE IF NOT EXISTS audit_logs (
  id BIGSERIAL PRIMARY KEY,
  entity_type VARCHAR(100),
  entity_id VARCHAR(100),
  action VARCHAR(50),
  changed_by BIGINT,
  payload JSONB,
  created_at TIMESTAMPTZ DEFAULT now()
);
