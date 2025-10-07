-- V2: semillas para bodegas, ubicaciones y productos

INSERT INTO bodegas (codigo, nombre, activo) VALUES
  ('B001', 'Bodega Central', true)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO bodegas (codigo, nombre, activo) VALUES
  ('B002', 'Bodega Secundaria', true)
ON CONFLICT (codigo) DO NOTHING;

-- Ubicaciones vinculadas a B001
INSERT INTO ubicaciones (bodega_id, codigo, descripcion, activo)
SELECT b.id, 'A-01', 'Pasillo A - Estante 1', true FROM bodegas b WHERE b.codigo = 'B001' AND NOT EXISTS (SELECT 1 FROM ubicaciones u WHERE u.bodega_id = b.id AND u.codigo = 'A-01');

INSERT INTO ubicaciones (bodega_id, codigo, descripcion, activo)
SELECT b.id, 'B-12', 'Pasillo B - Estante 12', true FROM bodegas b WHERE b.codigo = 'B001' AND NOT EXISTS (SELECT 1 FROM ubicaciones u WHERE u.bodega_id = b.id AND u.codigo = 'B-12');

-- Semilla de productos ejemplo (tabla productos ya existe por entidad Producto)
INSERT INTO productos (nombre, precio, stock)
VALUES
  ('Producto A', 10.50, 100),
  ('Producto B', 5.25, 200),
  ('Producto C', 7.80, 50)
ON CONFLICT DO NOTHING;
