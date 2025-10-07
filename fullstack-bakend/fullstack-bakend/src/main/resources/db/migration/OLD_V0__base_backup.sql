-- Migración V0: Backup base con usuarios, roles y tablas existentes
-- Creado desde simanFullstack.sql

-- Función para registrar bitácora
CREATE OR REPLACE FUNCTION public.registrar_bitacora() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    id_afectado INT;
BEGIN
    IF (TG_OP = 'DELETE') THEN
        id_afectado := OLD.id;
    ELSE
        id_afectado := NEW.id;
    END IF;
    INSERT INTO bitacora (usuario, accion, entidad, id_entidad)
    VALUES (current_user, TG_OP, TG_TABLE_NAME, id_afectado);
    IF (TG_OP = 'DELETE') THEN
        RETURN OLD;
    ELSE
        RETURN NEW;
    END IF;
END;
$$;

-- Tabla de usuarios
CREATE TABLE IF NOT EXISTS usuarios (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    correo VARCHAR(255) NOT NULL,
    contraseña VARCHAR(255) NOT NULL,
    activo BOOLEAN DEFAULT TRUE
);

-- Tabla de roles
CREATE TABLE IF NOT EXISTS roles (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL
);

-- Tabla intermedia usuarios_roles
CREATE TABLE IF NOT EXISTS usuarios_roles (
    usuario_id INTEGER NOT NULL,
    rol_id INTEGER NOT NULL,
    PRIMARY KEY (usuario_id, rol_id)
);

-- Tabla de productos
CREATE TABLE IF NOT EXISTS productos (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    precio NUMERIC(10,2) NOT NULL,
    stock INTEGER NOT NULL
);

-- Tabla de clientes
CREATE TABLE IF NOT EXISTS clientes (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    correo VARCHAR(255) NOT NULL UNIQUE
);

-- Tabla de ventas
CREATE TABLE IF NOT EXISTS ventas (
    id SERIAL PRIMARY KEY,
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    cliente_id INTEGER NOT NULL,
    total NUMERIC(12,2) NOT NULL
);

-- Tabla de detalle de ventas
CREATE TABLE IF NOT EXISTS detalle_ventas (
    id SERIAL PRIMARY KEY,
    venta_id INTEGER NOT NULL,
    producto_id INTEGER NOT NULL,
    cantidad INTEGER NOT NULL,
    subtotal NUMERIC(12,2) NOT NULL
);

-- Tabla de bitácora
CREATE TABLE IF NOT EXISTS bitacora (
    id SERIAL PRIMARY KEY,
    usuario VARCHAR(255) NOT NULL,
    accion VARCHAR(50) NOT NULL,
    entidad VARCHAR(50) NOT NULL,
    id_entidad INTEGER NOT NULL,
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Tabla de refresh tokens
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id SERIAL PRIMARY KEY,
    token VARCHAR(500) NOT NULL,
    usuario_id INTEGER NOT NULL,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    fecha_expiracion TIMESTAMP NOT NULL,
    usado BOOLEAN DEFAULT FALSE
);

-- Agregar foreign keys
ALTER TABLE usuarios_roles
    ADD CONSTRAINT fk_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE;

ALTER TABLE usuarios_roles
    ADD CONSTRAINT fk_rol FOREIGN KEY (rol_id) REFERENCES roles(id) ON DELETE CASCADE;

ALTER TABLE ventas
    ADD CONSTRAINT fk_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id);

ALTER TABLE detalle_ventas
    ADD CONSTRAINT fk_venta FOREIGN KEY (venta_id) REFERENCES ventas(id) ON DELETE CASCADE;

ALTER TABLE detalle_ventas
    ADD CONSTRAINT fk_producto FOREIGN KEY (producto_id) REFERENCES productos(id);

ALTER TABLE refresh_tokens
    ADD CONSTRAINT fk_usuario_token FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE;

-- Insertar roles básicos
INSERT INTO roles (nombre) VALUES ('ADMIN'), ('OPERADOR')
ON CONFLICT DO NOTHING;

-- Insertar usuarios con contraseñas encriptadas con BCrypt
-- Password para ambos: 123456
-- Hash BCrypt: $2a$10$N9qo8uLOickgx2ZMRZoMye1JJlNXxBJqb3qXvQMxPJq7KHXLQjkoa

-- Usuario Administrador
INSERT INTO usuarios (nombre, correo, contraseña, activo)
VALUES ('Administrador', 'admin@admin.com', '$2a$10$N9qo8uLOickgx2ZMRZoMye1JJlNXxBJqb3qXvQMxPJq7KHXLQjkoa', TRUE)
ON CONFLICT (correo) DO NOTHING;

-- Usuario Operador
INSERT INTO usuarios (nombre, correo, contraseña, activo)
VALUES ('Operador', 'operador@operador.com', '$2a$10$N9qo8uLOickgx2ZMRZoMye1JJlNXxBJqb3qXvQMxPJq7KHXLQjkoa', TRUE)
ON CONFLICT (correo) DO NOTHING;

-- Asignar rol ADMIN al usuario admin
INSERT INTO usuarios_roles (usuario_id, rol_id)
SELECT u.id, r.id FROM usuarios u, roles r
WHERE u.correo = 'admin@admin.com' AND r.nombre = 'ADMIN'
ON CONFLICT DO NOTHING;

-- Asignar rol OPERADOR al usuario operador
INSERT INTO usuarios_roles (usuario_id, rol_id)
SELECT u.id, r.id FROM usuarios u, roles r
WHERE u.correo = 'operador@operador.com' AND r.nombre = 'OPERADOR'
ON CONFLICT DO NOTHING;

-- Crear triggers para bitácora
CREATE TRIGGER trigger_bitacora_usuarios
    AFTER INSERT OR UPDATE OR DELETE ON usuarios
    FOR EACH ROW EXECUTE FUNCTION registrar_bitacora();

CREATE TRIGGER trigger_bitacora_productos
    AFTER INSERT OR UPDATE OR DELETE ON productos
    FOR EACH ROW EXECUTE FUNCTION registrar_bitacora();

CREATE TRIGGER trigger_bitacora_clientes
    AFTER INSERT OR UPDATE OR DELETE ON clientes
    FOR EACH ROW EXECUTE FUNCTION registrar_bitacora();

CREATE TRIGGER trigger_bitacora_ventas
    AFTER INSERT OR UPDATE OR DELETE ON ventas
    FOR EACH ROW EXECUTE FUNCTION registrar_bitacora();
