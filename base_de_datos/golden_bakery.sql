-- =============================================================
--  GOLDEN BAKERY - Base de datos del sistema de pedidos
--  Curso: Programación 1 - Ingeniería Industrial - UNHEVAL
--  Motor: MySQL / MariaDB (XAMPP)
--  Cómo usar: phpMyAdmin > Importar > elegir este archivo > Continuar
-- =============================================================

DROP DATABASE IF EXISTS golden_bakery;
CREATE DATABASE golden_bakery CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE golden_bakery;

-- -------------------------------------------------------------
-- 1. USUARIOS (personas que pueden entrar a la app de escritorio)
--    La clave se guarda cifrada con SHA-256, nunca en texto plano.
-- -------------------------------------------------------------
CREATE TABLE usuarios (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    usuario   VARCHAR(30)  NOT NULL UNIQUE,
    clave     CHAR(64)     NOT NULL,
    nombre    VARCHAR(80)  NOT NULL
);

-- -------------------------------------------------------------
-- 2. PRODUCTOS (lo que vende la pastelería y su precio)
-- -------------------------------------------------------------
CREATE TABLE productos (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    nombre      VARCHAR(60)  NOT NULL,
    descripcion VARCHAR(200) NOT NULL,
    precio      DECIMAL(8,2) NOT NULL CHECK (precio > 0),
    activo      TINYINT(1)   NOT NULL DEFAULT 1
);

-- -------------------------------------------------------------
-- 3. CLIENTES
-- -------------------------------------------------------------
CREATE TABLE clientes (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    nombre    VARCHAR(80) NOT NULL,
    telefono  VARCHAR(15) NOT NULL UNIQUE
);

-- -------------------------------------------------------------
-- 4. PEDIDOS
--    codigo          -> código de registro, ej.: GB-261202-001
--    fecha_registro  -> día, fecha y hora exacta en que se hizo el pedido
--    total           -> precio total del pedido
--    monto_pagado    -> cuánto pagó el cliente hasta ahora
--    saldo           -> cuánto falta cancelar (se calcula solo)
--    fecha_entrega   -> día en que se entrega el pedido
-- -------------------------------------------------------------
CREATE TABLE pedidos (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    codigo          VARCHAR(20)  NOT NULL UNIQUE,
    cliente_id      INT          NOT NULL,
    producto_id     INT          NOT NULL,
    cantidad        INT          NOT NULL DEFAULT 1 CHECK (cantidad > 0),
    precio_unitario DECIMAL(8,2) NOT NULL,
    total           DECIMAL(8,2) NOT NULL,
    monto_pagado    DECIMAL(8,2) NOT NULL DEFAULT 0,
    saldo           DECIMAL(8,2) AS (total - monto_pagado) STORED,
    celebracion     VARCHAR(40)  NOT NULL,
    tema            VARCHAR(100) NULL,
    mensaje         VARCHAR(200) NULL,
    fecha_registro  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_entrega   DATE         NOT NULL,
    hora_entrega    TIME         NULL,
    estado          ENUM('Pendiente','En preparación','Listo','Entregado','Cancelado')
                                 NOT NULL DEFAULT 'Pendiente',
    origen          ENUM('Tienda','Web') NOT NULL DEFAULT 'Tienda',
    CONSTRAINT fk_pedido_cliente  FOREIGN KEY (cliente_id)  REFERENCES clientes(id),
    CONSTRAINT fk_pedido_producto FOREIGN KEY (producto_id) REFERENCES productos(id),
    CONSTRAINT chk_pago CHECK (monto_pagado >= 0 AND monto_pagado <= total)
);

-- -------------------------------------------------------------
-- 5. PAGOS (historial: cada adelanto o pago queda con su fecha y hora)
-- -------------------------------------------------------------
CREATE TABLE pagos (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    pedido_id   INT          NOT NULL,
    monto       DECIMAL(8,2) NOT NULL CHECK (monto > 0),
    metodo      ENUM('Efectivo','Yape','Plin','Transferencia') NOT NULL DEFAULT 'Efectivo',
    fecha_pago  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pago_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos(id) ON DELETE CASCADE
);

-- -------------------------------------------------------------
-- 6. VISTA para consultar todo junto
-- -------------------------------------------------------------
CREATE VIEW v_pedidos AS
SELECT  p.id, p.codigo,
        c.nombre   AS cliente, c.telefono,
        p.producto_id, pr.nombre AS producto, p.cantidad, p.precio_unitario,
        p.total, p.monto_pagado, p.saldo,
        p.celebracion, p.tema, p.mensaje,
        p.fecha_registro, p.fecha_entrega, p.hora_entrega,
        p.estado, p.origen
FROM pedidos p
JOIN clientes  c  ON c.id  = p.cliente_id
JOIN productos pr ON pr.id = p.producto_id;

-- =============================================================
--  DATOS INICIALES
-- =============================================================
-- Usuario: admin   Clave: admin123
INSERT INTO usuarios (usuario, clave, nombre) VALUES
('admin', SHA2('admin123', 256), 'Administrador');

INSERT INTO productos (nombre, descripcion, precio) VALUES
('Minitorta personalizada', 'Diseño temático con personaje, frase y colores a elección', 25.00),
('Box de cupcakes',         'Cupcakes decorados con crema a juego con tu celebración',  35.00),
('Box grande (combo)',      'Minitorta + cupcakes a juego para toda la fiesta',          50.00);

-- Pedidos de ejemplo para que la app no se vea vacía
INSERT INTO clientes (nombre, telefono) VALUES
('María Torres', '987654321'),
('Luis Ramírez', '912345678');

INSERT INTO pedidos (codigo, cliente_id, producto_id, cantidad, precio_unitario, total, monto_pagado,
                     celebracion, tema, mensaje, fecha_registro, fecha_entrega, hora_entrega, estado, origen)
VALUES
('GB-261201-001', 1, 1, 1, 25.00, 25.00, 10.00, 'Cumpleaños', 'Stitch', 'Feliz cumpleaños, Khamila',
 '2026-12-01 10:15:00', '2026-12-05', '16:00:00', 'Pendiente', 'Tienda'),
('GB-261201-002', 2, 3, 1, 50.00, 50.00, 50.00, 'Graduación', 'Verde y dorado', 'Felicidades, Ing.',
 '2026-12-01 17:40:00', '2026-12-03', '11:00:00', 'Listo', 'Web');

INSERT INTO pagos (pedido_id, monto, metodo, fecha_pago) VALUES
(1, 10.00, 'Yape',     '2026-12-01 10:16:00'),
(2, 25.00, 'Efectivo', '2026-12-01 17:42:00'),
(2, 25.00, 'Plin',     '2026-12-02 09:05:00');
