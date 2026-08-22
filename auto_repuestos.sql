CREATE DATABASE IF NOT EXISTS auto_repuestos
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE auto_repuestos;

CREATE TABLE IF NOT EXISTS usuarios (
  id_usuario BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(80) NOT NULL,
  apellido VARCHAR(80) NOT NULL,
  correo VARCHAR(150) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  telefono VARCHAR(30),
  foto_url VARCHAR(500),
  intentos_fallidos INT NOT NULL DEFAULT 0,
  bloqueado_hasta DATETIME NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS roles (
  id_rol BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(40) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS usuario_roles (
  id_usuario BIGINT NOT NULL,
  id_rol BIGINT NOT NULL,
  PRIMARY KEY (id_usuario, id_rol),
  FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario),
  FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
);

CREATE TABLE IF NOT EXISTS vehiculos (
  id_vehiculo BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_usuario BIGINT NOT NULL,
  marca VARCHAR(80) NOT NULL,
  modelo VARCHAR(80) NOT NULL,
  anio INT NOT NULL,
  cilindrada VARCHAR(30) NOT NULL,
  combustible VARCHAR(40) NOT NULL,
  color VARCHAR(40),
  placa VARCHAR(30),
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario),
  CHECK (anio BETWEEN 1900 AND 2100)
);

CREATE TABLE IF NOT EXISTS categorias (
  id_categoria BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(80) NOT NULL UNIQUE,
  descripcion VARCHAR(255),
  activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS repuestos (
  id_repuesto BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_vendedor BIGINT NOT NULL,
  id_categoria BIGINT NOT NULL,
  nombre VARCHAR(150) NOT NULL,
  descripcion TEXT NOT NULL,
  precio DECIMAL(12,2) NOT NULL,
  condicion ENUM('Nuevo', 'Usado') NOT NULL,
  stock INT NOT NULL DEFAULT 1,
  activa BOOLEAN NOT NULL DEFAULT TRUE,
  pausada BOOLEAN NOT NULL DEFAULT FALSE,
  fecha_publicacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_vendedor) REFERENCES usuarios(id_usuario),
  FOREIGN KEY (id_categoria) REFERENCES categorias(id_categoria),
  CHECK (precio > 0),
  CHECK (stock >= 0)
);

CREATE TABLE IF NOT EXISTS repuesto_imagenes (
  id_imagen BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_repuesto BIGINT NOT NULL,
  url_imagen VARCHAR(500) NOT NULL,
  orden INT NOT NULL DEFAULT 1,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS repuesto_compatibilidades (
  id_compatibilidad BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_repuesto BIGINT NOT NULL,
  marca VARCHAR(80) NOT NULL,
  modelo VARCHAR(80) NOT NULL,
  anio_desde INT NOT NULL,
  anio_hasta INT NOT NULL,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto) ON DELETE CASCADE,
  UNIQUE (id_repuesto, marca, modelo, anio_desde, anio_hasta),
  CHECK (anio_desde <= anio_hasta)
);

CREATE TABLE IF NOT EXISTS carritos (
  id_carrito BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_usuario BIGINT NOT NULL,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  actualizado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
);

CREATE TABLE IF NOT EXISTS carrito_items (
  id_item BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_carrito BIGINT NOT NULL,
  id_repuesto BIGINT NOT NULL,
  cantidad INT NOT NULL,
  FOREIGN KEY (id_carrito) REFERENCES carritos(id_carrito) ON DELETE CASCADE,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto),
  UNIQUE (id_carrito, id_repuesto),
  CHECK (cantidad >= 1)
);

CREATE TABLE IF NOT EXISTS pedidos (
  id_pedido BIGINT AUTO_INCREMENT PRIMARY KEY,
  numero_pedido VARCHAR(40) NOT NULL UNIQUE,
  id_comprador BIGINT NOT NULL,
  id_vendedor BIGINT NOT NULL,
  direccion_entrega TEXT NOT NULL,
  metodo_pago ENUM('Tarjeta', 'Transferencia') NOT NULL,
  estado ENUM('PENDIENTE', 'PREPARANDO', 'ENVIADO', 'ENTREGADO', 'CANCELADO') NOT NULL DEFAULT 'PENDIENTE',
  total DECIMAL(12,2) NOT NULL DEFAULT 0,
  numero_guia VARCHAR(100),
  motivo_cancelacion VARCHAR(500),
  fecha_pedido DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_comprador) REFERENCES usuarios(id_usuario),
  FOREIGN KEY (id_vendedor) REFERENCES usuarios(id_usuario)
);

CREATE TABLE IF NOT EXISTS pedido_items (
  id_item BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_pedido BIGINT NOT NULL,
  id_repuesto BIGINT NOT NULL,
  cantidad INT NOT NULL,
  precio_unitario DECIMAL(12,2) NOT NULL,
  subtotal DECIMAL(12,2) NOT NULL,
  FOREIGN KEY (id_pedido) REFERENCES pedidos(id_pedido) ON DELETE CASCADE,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto),
  CHECK (cantidad >= 1)
);

CREATE TABLE IF NOT EXISTS pedido_historial (
  id_historial BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_pedido BIGINT NOT NULL,
  estado VARCHAR(40) NOT NULL,
  descripcion VARCHAR(500) NOT NULL,
  fecha_cambio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_pedido) REFERENCES pedidos(id_pedido) ON DELETE CASCADE
);

INSERT IGNORE INTO roles (nombre) VALUES
('COMPRADOR'),
('VENDEDOR'),
('ADMINISTRADOR');

-- =====================================================================
-- Ampliación del esquema para HU13-HU20 (reseñas, favoritos, mensajes,
-- moderación, dashboard de vendedor, notificaciones y devoluciones).
-- Los siguientes bloques son seguros de ejecutar sobre una base de
-- datos ya existente (usan IF NOT EXISTS / INSERT IGNORE).
-- =====================================================================

-- Nota: si alguna de las siguientes 3 líneas ALTER TABLE falla con
-- "Duplicate column name", significa que ya la agregaste antes: ignora
-- ese error puntual y sigue ejecutando el resto del script.
ALTER TABLE pedidos MODIFY estado ENUM('PENDIENTE', 'PREPARANDO', 'ENVIADO', 'ENTREGADO', 'EN_DEVOLUCION', 'CANCELADO') NOT NULL DEFAULT 'PENDIENTE';
ALTER TABLE pedidos ADD COLUMN fecha_entrega DATETIME NULL;

ALTER TABLE repuestos ADD COLUMN vistas INT NOT NULL DEFAULT 0;
ALTER TABLE repuestos ADD COLUMN veces_carrito INT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS calificaciones (
  id_calificacion BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_pedido BIGINT NOT NULL,
  id_repuesto BIGINT NOT NULL,
  id_comprador BIGINT NOT NULL,
  estrellas INT NOT NULL,
  comentario VARCHAR(500),
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_pedido) REFERENCES pedidos(id_pedido) ON DELETE CASCADE,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto) ON DELETE CASCADE,
  FOREIGN KEY (id_comprador) REFERENCES usuarios(id_usuario),
  UNIQUE (id_pedido, id_repuesto, id_comprador),
  CHECK (estrellas BETWEEN 1 AND 5)
);

-- id_repuesto queda NULL (ON DELETE SET NULL) cuando el vendedor elimina la publicación,
-- para poder mostrar 'No disponible' en la lista de favoritos (HU14) en vez de borrar el registro.
CREATE TABLE IF NOT EXISTS favoritos (
  id_favorito BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_usuario BIGINT NOT NULL,
  id_repuesto BIGINT NULL,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario) ON DELETE CASCADE,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto) ON DELETE SET NULL,
  UNIQUE (id_usuario, id_repuesto)
);

CREATE TABLE IF NOT EXISTS mensajes (
  id_mensaje BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_repuesto BIGINT NOT NULL,
  id_remitente BIGINT NOT NULL,
  id_destinatario BIGINT NOT NULL,
  contenido VARCHAR(1000) NOT NULL,
  leido BOOLEAN NOT NULL DEFAULT FALSE,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto) ON DELETE CASCADE,
  FOREIGN KEY (id_remitente) REFERENCES usuarios(id_usuario),
  FOREIGN KEY (id_destinatario) REFERENCES usuarios(id_usuario)
);

-- id_repuesto queda NULL (ON DELETE SET NULL) si la publicación se elimina, para conservar
-- el historial del reporte incluso cuando la resolución fue 'eliminar publicación' (HU17).
CREATE TABLE IF NOT EXISTS reportes (
  id_reporte BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_repuesto BIGINT NULL,
  id_usuario BIGINT NOT NULL,
  motivo VARCHAR(80) NOT NULL,
  descripcion VARCHAR(500),
  estado ENUM('PENDIENTE', 'DESESTIMADO', 'VENDEDOR_ADVERTIDO', 'PUBLICACION_ELIMINADA') NOT NULL DEFAULT 'PENDIENTE',
  resolucion VARCHAR(500),
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_repuesto) REFERENCES repuestos(id_repuesto) ON DELETE SET NULL,
  FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
);

CREATE TABLE IF NOT EXISTS notificaciones (
  id_notificacion BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_usuario BIGINT NOT NULL,
  tipo VARCHAR(40),
  mensaje VARCHAR(500) NOT NULL,
  enlace VARCHAR(300),
  leida BOOLEAN NOT NULL DEFAULT FALSE,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS devoluciones (
  id_devolucion BIGINT AUTO_INCREMENT PRIMARY KEY,
  id_pedido BIGINT NOT NULL,
  motivo VARCHAR(80) NOT NULL,
  descripcion VARCHAR(1000) NOT NULL,
  foto_url VARCHAR(500),
  estado ENUM('PENDIENTE', 'ACEPTADA', 'RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
  respuesta VARCHAR(500),
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_pedido) REFERENCES pedidos(id_pedido) ON DELETE CASCADE
);

-- Categoría general usada al desactivar otra categoría (HU16)
INSERT IGNORE INTO categorias (nombre, descripcion) VALUES ('General', 'Categoría general para repuestos reclasificados');

-- Usuario administrador de referencia para gestionar categorías y reportes (HU16/HU17).
-- Correo: admin@autopartes.cr / Contraseña: admin1234 (cámbiela después del primer ingreso).
INSERT IGNORE INTO usuarios (nombre, apellido, correo, password, telefono)
VALUES ('Administrador', 'AutoPartes', 'admin@autopartes.cr', 'admin1234', '00000000');

INSERT IGNORE INTO usuario_roles (id_usuario, id_rol)
SELECT u.id_usuario, r.id_rol
FROM usuarios u, roles r
WHERE u.correo = 'admin@autopartes.cr' AND r.nombre = 'ADMINISTRADOR';
