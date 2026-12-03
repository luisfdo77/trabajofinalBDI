-- SCPC - Datos de prueba (ficticios)
-- Correr después de 01_create.sql. Se puede volver a correr.
SET search_path TO scpc;

BEGIN;

-- Limpia las tablas y reinicia los id
TRUNCATE detalle_defecto, inspeccion, scrap, detalle_produccion, registro_produccion,
         detalle_orden, orden_produccion, molde_producto, molde, lista_materiales,
         producto, empleado, linea_produccion, tipo_defecto, cliente
         RESTART IDENTITY CASCADE;

-- Clientes
INSERT INTO cliente (nombre, activo) VALUES
    ('Ford', TRUE),  -- id 1
    ('General Motors', TRUE),  -- id 2
    ('Stellantis', TRUE);  -- id 3

-- Líneas
INSERT INTO linea_produccion (codigo, nombre, area, capacidad_hora, estatus) VALUES
    ('INY-01', 'Inyección 1 (prensa 1500 t)', 'INYECCION', 60, 'ACTIVA'),  -- id 1
    ('INY-02', 'Inyección 2 (prensa 800 t)', 'INYECCION', 120, 'ACTIVA'),  -- id 2
    ('LAM-01', 'Laminado de insertos', 'LAMINADO', 80, 'ACTIVA'),  -- id 3
    ('ENS-01', 'Ensamble paneles de puerta (JIT)', 'ENSAMBLE', 55, 'ACTIVA'),  -- id 4
    ('ENS-02', 'Ensamble paneles y consolas', 'ENSAMBLE', 50, 'ACTIVA'),  -- id 5
    ('EMP-01', 'Empaque y embarque', 'EMPAQUE', 200, 'ACTIVA'),  -- id 6
    ('INY-03', 'Inyección 3 (prensa 500 t)', 'INYECCION', 90, 'MANTENIMIENTO');  -- id 7

-- Empleados (10310 y 10325 cubren el tercer turno; 10458 dado de baja)
INSERT INTO empleado (num_empleado, nombre, puesto, id_linea, activo) VALUES
    ('10231', 'Ana Lucía Ruiz Valenzuela', 'SUPERVISOR', 1, TRUE),
    ('10245', 'Jorge Armando Soto Ibarra', 'SUPERVISOR', 2, TRUE),
    ('10262', 'María Fernanda Leyva Duarte', 'SUPERVISOR', 3, TRUE),
    ('10278', 'Ricardo Navarro Encinas', 'SUPERVISOR', 4, TRUE),
    ('10283', 'Claudia Patricia Romo Félix', 'SUPERVISOR', 5, TRUE),
    ('10310', 'Héctor Manuel Gil Acuña', 'SUPERVISOR', NULL, TRUE),
    ('10325', 'Daniela Moreno Quijada', 'SUPERVISOR', NULL, TRUE),
    ('10402', 'Juan Carlos Ochoa Méndez', 'INSPECTOR', NULL, TRUE),
    ('10417', 'Paola Guadalupe Rivera Lugo', 'INSPECTOR', NULL, TRUE),
    ('10433', 'Sergio Iván Espinoza Torres', 'INSPECTOR', NULL, TRUE),
    ('10458', 'Karla Yesenia Cota Ramírez', 'INSPECTOR', NULL, FALSE),
    ('10501', 'Luis Alberto Durazo Peña', 'INGENIERO', NULL, TRUE),
    ('10519', 'Verónica Salazar Ortega', 'INGENIERO', NULL, TRUE),
    ('10620', 'Francisco Javier Bojórquez', 'OPERADOR', 1, TRUE),
    ('10634', 'Rosa Elena Castro Yépiz', 'OPERADOR', 3, TRUE),
    ('10651', 'Omar Alejandro Lizárraga', 'OPERADOR', 4, TRUE),
    ('10667', 'Brenda Judith Murrieta', 'OPERADOR', 5, TRUE);

-- Defectos (D-011 dado de baja)
INSERT INTO tipo_defecto (codigo, descripcion, categoria, severidad, activo) VALUES
    ('D-001', 'Rebaba', 'APARIENCIA', 'MENOR', TRUE),  -- id 1
    ('D-002', 'Rechupe', 'APARIENCIA', 'MAYOR', TRUE),  -- id 2
    ('D-003', 'Tiro corto', 'FUNCIONAL', 'MAYOR', TRUE),  -- id 3
    ('D-004', 'Raya o rayón', 'APARIENCIA', 'MENOR', TRUE),  -- id 4
    ('D-005', 'Arruga en laminado', 'APARIENCIA', 'MAYOR', TRUE),  -- id 5
    ('D-006', 'Despegue de laminado', 'FUNCIONAL', 'MAYOR', TRUE),  -- id 6
    ('D-007', 'Falta de componente', 'FUNCIONAL', 'CRITICO', TRUE),  -- id 7
    ('D-008', 'Clip mal ensamblado', 'FUNCIONAL', 'MAYOR', TRUE),  -- id 8
    ('D-009', 'Dimensión fuera de tolerancia', 'DIMENSIONAL', 'MAYOR', TRUE),  -- id 9
    ('D-010', 'Mancha o contaminación', 'MATERIAL', 'MENOR', TRUE),  -- id 10
    ('D-011', 'Material quemado', 'MATERIAL', 'MAYOR', FALSE);  -- id 11

-- Productos: id 1-13 números L, 14-20 end items
INSERT INTO producto (numero_parte, tipo, descripcion, id_cliente, peso_lb, piezas_por_contenedor) VALUES
    ('L120953312000', 'NUMERO_L', 'Sustrato panel puerta delantera LH', NULL, 6.95, 24),  -- id 1
    ('L120953313000', 'NUMERO_L', 'Sustrato panel puerta delantera RH', NULL, 6.95, 24),  -- id 2
    ('L120953412000', 'NUMERO_L', 'Sustrato panel puerta trasera LH', NULL, 5.82, 24),  -- id 3
    ('L120953413000', 'NUMERO_L', 'Sustrato panel puerta trasera RH', NULL, 5.82, 24),  -- id 4
    ('L120954100000', 'NUMERO_L', 'Inserto descansabrazos laminado tela negra LH', NULL, 0.88, 60),  -- id 5
    ('L120954101000', 'NUMERO_L', 'Inserto descansabrazos laminado tela negra RH', NULL, 0.88, 60),  -- id 6
    ('L120954200000', 'NUMERO_L', 'Inserto descansabrazos laminado piel café LH', NULL, 0.92, 60),  -- id 7
    ('L120954201000', 'NUMERO_L', 'Inserto descansabrazos laminado piel café RH', NULL, 0.92, 60),  -- id 8
    ('L120955200000', 'NUMERO_L', 'Bolsa de mapa', NULL, 0.61, 80),  -- id 9
    ('L120955300000', 'NUMERO_L', 'Bisel de manija interior', NULL, 0.15, 200),  -- id 10
    ('L120956400000', 'NUMERO_L', 'Sustrato consola central', NULL, 4.3, 20),  -- id 11
    ('L120956500000', 'NUMERO_L', 'Tapa de portavasos de consola', NULL, 0.42, 100),  -- id 12
    ('L120957600000', 'NUMERO_L', 'Clip de fijación', NULL, 0.01, 2000),  -- id 13
    ('PZ1B-A23942-AB', 'END_ITEM', 'Panel puerta delantera LH, tela negra', 1, 8.9, 12),  -- id 14
    ('PZ1B-A23943-AB', 'END_ITEM', 'Panel puerta delantera RH, tela negra', 1, 8.9, 12),  -- id 15
    ('PZ1B-A23942-BC', 'END_ITEM', 'Panel puerta delantera LH, piel café', 1, 9.05, 12),  -- id 16
    ('PZ1B-A23943-BC', 'END_ITEM', 'Panel puerta delantera RH, piel café', 1, 9.05, 12),  -- id 17
    ('84731125', 'END_ITEM', 'Panel puerta trasera LH', 2, 6.7, 14),  -- id 18
    ('84731126', 'END_ITEM', 'Panel puerta trasera RH', 2, 6.7, 14),  -- id 19
    ('84790310', 'END_ITEM', 'Consola central completa', 2, 5.15, 10);  -- id 20

-- Lista de materiales
INSERT INTO lista_materiales (id_ensamble, id_componente, cantidad) VALUES
    (14, 1, 1),
    (14, 5, 1),
    (14, 9, 1),
    (14, 10, 1),
    (14, 13, 6),
    (15, 2, 1),
    (15, 6, 1),
    (15, 9, 1),
    (15, 10, 1),
    (15, 13, 6),
    (16, 1, 1),
    (16, 7, 1),
    (16, 9, 1),
    (16, 10, 1),
    (16, 13, 6),
    (17, 2, 1),
    (17, 8, 1),
    (17, 9, 1),
    (17, 10, 1),
    (17, 13, 6),
    (18, 3, 1),
    (18, 9, 1),
    (18, 13, 4),
    (19, 4, 1),
    (19, 9, 1),
    (19, 13, 4),
    (20, 11, 1),
    (20, 12, 1),
    (20, 13, 8);

-- Moldes
INSERT INTO molde (codigo, descripcion, num_cavidades, estatus) VALUES
    ('M-101', 'Sustrato puerta delantera LH/RH', 2, 'ACTIVO'),  -- id 1
    ('M-102', 'Sustrato puerta trasera LH/RH', 2, 'ACTIVO'),  -- id 2
    ('M-205', 'Familia bolsa de mapa / bisel', 4, 'ACTIVO'),  -- id 3
    ('M-310', 'Familia consola / tapa portavasos', 2, 'ACTIVO'),  -- id 4
    ('M-412', 'Clip de fijación', 16, 'ACTIVO'),  -- id 5
    ('M-101B', 'Respaldo sustrato puerta delantera LH/RH', 2, 'MANTENIMIENTO');  -- id 6

-- Números de parte por molde (LH/RH y moldes familia)
INSERT INTO molde_producto (id_molde, id_producto, cavidades) VALUES
    (1, 1, 1),
    (1, 2, 1),
    (2, 3, 1),
    (2, 4, 1),
    (3, 9, 2),
    (3, 10, 2),
    (4, 11, 1),
    (4, 12, 1),
    (5, 13, 16),
    (6, 1, 1),
    (6, 2, 1);

-- Órdenes: 5 cerradas, 3 en proceso, 2 planeadas y 1 cancelada
INSERT INTO orden_produccion (folio, id_linea, fecha_programada, fecha_cierre, estatus) VALUES
    ('OP-2026-0101', 1, '2026-11-16', '2026-11-19', 'CERRADA'),  -- id 1
    ('OP-2026-0102', 2, '2026-11-16', '2026-11-19', 'CERRADA'),  -- id 2
    ('OP-2026-0103', 3, '2026-11-17', '2026-11-19', 'CERRADA'),  -- id 3
    ('OP-2026-0104', 4, '2026-11-18', '2026-11-21', 'CERRADA'),  -- id 4
    ('OP-2026-0105', 5, '2026-11-18', '2026-11-20', 'CERRADA'),  -- id 5
    ('OP-2026-0106', 1, '2026-11-30', NULL, 'EN_PROCESO'),  -- id 6
    ('OP-2026-0107', 4, '2026-12-01', NULL, 'EN_PROCESO'),  -- id 7
    ('OP-2026-0108', 5, '2026-12-01', NULL, 'EN_PROCESO'),  -- id 8
    ('OP-2026-0109', 2, '2026-12-07', NULL, 'PLANEADA'),  -- id 9
    ('OP-2026-0110', 4, '2026-12-08', NULL, 'PLANEADA'),  -- id 10
    ('OP-2026-0111', 3, '2026-11-24', NULL, 'CANCELADA');  -- id 11

-- Detalle de órdenes
INSERT INTO detalle_orden (id_orden, id_producto, cantidad_planeada) VALUES
    (1, 1, 1500),
    (1, 2, 1500),
    (2, 9, 2400),
    (2, 10, 2400),
    (2, 13, 4800),
    (3, 5, 600),
    (3, 6, 600),
    (3, 7, 300),
    (3, 8, 300),
    (4, 14, 450),
    (4, 15, 450),
    (4, 16, 200),
    (4, 17, 200),
    (5, 18, 380),
    (5, 19, 380),
    (6, 3, 1600),
    (6, 4, 1600),
    (7, 14, 300),
    (7, 15, 300),
    (7, 16, 250),
    (7, 17, 250),
    (8, 20, 500),
    (9, 11, 800),
    (9, 12, 800),
    (10, 14, 350),
    (10, 15, 350),
    (11, 5, 400),
    (11, 6, 400);

-- Reportes de producción
INSERT INTO registro_produccion (id_orden, id_supervisor, turno, fecha, tiempo_muerto_min, comentarios) VALUES
    (1, '10231', 1, '2026-11-16', 45, 'Cambio de rollo de material'),  -- id 1
    (1, '10231', 2, '2026-11-16', 30, 'Cambio de rollo de material'),  -- id 2
    (1, '10325', 3, '2026-11-16', 15, NULL),  -- id 3
    (1, '10231', 1, '2026-11-17', 0, NULL),  -- id 4
    (1, '10231', 2, '2026-11-17', 30, 'Paro por mantenimiento correctivo'),  -- id 5
    (1, '10310', 3, '2026-11-17', 0, NULL),  -- id 6
    (1, '10231', 1, '2026-11-18', 0, NULL),  -- id 7
    (1, '10231', 2, '2026-11-18', 30, 'Paro por mantenimiento correctivo'),  -- id 8
    (1, '10325', 3, '2026-11-18', 15, NULL),  -- id 9
    (2, '10245', 1, '2026-11-16', 10, NULL),  -- id 10
    (2, '10245', 2, '2026-11-16', 30, 'Ajuste de secuencia JIT'),  -- id 11
    (2, '10310', 3, '2026-11-16', 45, 'Paro por mantenimiento correctivo'),  -- id 12
    (2, '10245', 1, '2026-11-17', 30, 'Falta de material en línea'),  -- id 13
    (2, '10245', 2, '2026-11-17', 45, 'Paro por mantenimiento correctivo'),  -- id 14
    (2, '10325', 3, '2026-11-17', 45, 'Ajuste de parámetros de proceso'),  -- id 15
    (2, '10245', 1, '2026-11-18', 30, 'Paro por mantenimiento correctivo'),  -- id 16
    (2, '10245', 2, '2026-11-18', 15, NULL),  -- id 17
    (2, '10310', 3, '2026-11-18', 60, 'Falta de material en línea'),  -- id 18
    (3, '10262', 1, '2026-11-17', 0, NULL),  -- id 19
    (3, '10262', 2, '2026-11-17', 20, NULL),  -- id 20
    (3, '10325', 3, '2026-11-17', 60, 'Falta de material en línea'),  -- id 21
    (3, '10262', 1, '2026-11-18', 15, NULL),  -- id 22
    (3, '10262', 2, '2026-11-18', 45, 'Ajuste de secuencia JIT'),  -- id 23
    (3, '10310', 3, '2026-11-18', 20, NULL),  -- id 24
    (4, '10278', 1, '2026-11-18', 0, NULL),  -- id 25
    (4, '10278', 2, '2026-11-18', 45, 'Cambio de molde'),  -- id 26
    (4, '10278', 1, '2026-11-19', 0, NULL),  -- id 27
    (4, '10278', 2, '2026-11-19', 20, NULL),  -- id 28
    (4, '10278', 1, '2026-11-20', 30, 'Cambio de molde'),  -- id 29
    (4, '10278', 2, '2026-11-20', 0, NULL),  -- id 30
    (5, '10283', 1, '2026-11-18', 0, NULL),  -- id 31
    (5, '10283', 2, '2026-11-18', 5, NULL),  -- id 32
    (5, '10283', 1, '2026-11-19', 0, NULL),  -- id 33
    (5, '10283', 2, '2026-11-19', 0, NULL),  -- id 34
    (6, '10231', 1, '2026-11-30', 0, NULL),  -- id 35
    (6, '10231', 2, '2026-11-30', 60, 'Falta de material en línea'),  -- id 36
    (6, '10310', 3, '2026-11-30', 10, NULL),  -- id 37
    (6, '10231', 1, '2026-12-01', 15, NULL),  -- id 38
    (6, '10231', 2, '2026-12-01', 15, NULL),  -- id 39
    (6, '10325', 3, '2026-12-01', 20, NULL),  -- id 40
    (7, '10278', 1, '2026-12-01', 45, 'Cambio de rollo de material'),  -- id 41
    (7, '10278', 2, '2026-12-01', 10, NULL),  -- id 42
    (7, '10278', 1, '2026-12-02', 60, 'Ajuste de secuencia JIT'),  -- id 43
    (7, '10278', 2, '2026-12-02', 5, NULL),  -- id 44
    (8, '10283', 1, '2026-12-01', 30, 'Ajuste de parámetros de proceso'),  -- id 45
    (8, '10283', 2, '2026-12-01', 60, 'Falta de material en línea');  -- id 46

-- Piezas buenas
INSERT INTO detalle_produccion (id_registro, id_producto, piezas_buenas) VALUES
    (1, 1, 172),
    (1, 2, 187),
    (2, 1, 162),
    (2, 2, 140),
    (3, 1, 150),
    (3, 2, 152),
    (4, 1, 167),
    (4, 2, 154),
    (5, 1, 185),
    (5, 2, 153),
    (6, 1, 171),
    (6, 2, 162),
    (7, 1, 147),
    (7, 2, 183),
    (8, 1, 167),
    (8, 2, 185),
    (9, 1, 145),
    (9, 2, 177),
    (10, 9, 287),
    (10, 10, 284),
    (10, 13, 490),
    (11, 9, 291),
    (11, 10, 243),
    (11, 13, 501),
    (12, 9, 264),
    (12, 10, 245),
    (12, 13, 597),
    (13, 9, 307),
    (13, 10, 273),
    (13, 13, 541),
    (14, 9, 235),
    (14, 10, 285),
    (14, 13, 493),
    (15, 9, 297),
    (15, 10, 275),
    (15, 13, 622),
    (16, 9, 314),
    (16, 10, 299),
    (16, 13, 512),
    (17, 9, 266),
    (17, 10, 297),
    (17, 13, 604),
    (18, 9, 279),
    (18, 10, 287),
    (18, 13, 486),
    (19, 5, 107),
    (19, 6, 90),
    (19, 7, 48),
    (19, 8, 53),
    (20, 5, 117),
    (20, 6, 89),
    (20, 7, 47),
    (20, 8, 48),
    (21, 5, 97),
    (21, 6, 101),
    (21, 7, 53),
    (21, 8, 55),
    (22, 5, 106),
    (22, 6, 105),
    (22, 7, 50),
    (22, 8, 54),
    (23, 5, 117),
    (23, 6, 95),
    (23, 7, 48),
    (23, 8, 56),
    (24, 5, 114),
    (24, 6, 96),
    (24, 7, 49),
    (24, 8, 55),
    (25, 14, 68),
    (25, 15, 67),
    (25, 16, 29),
    (25, 17, 34),
    (26, 14, 80),
    (26, 15, 86),
    (26, 16, 36),
    (26, 17, 33),
    (27, 14, 79),
    (27, 15, 87),
    (27, 16, 34),
    (27, 17, 31),
    (28, 14, 81),
    (28, 15, 73),
    (28, 16, 37),
    (28, 17, 34),
    (29, 14, 86),
    (29, 15, 83),
    (29, 16, 37),
    (29, 17, 36),
    (30, 14, 87),
    (30, 15, 65),
    (30, 16, 31),
    (30, 17, 37),
    (31, 18, 111),
    (31, 19, 86),
    (32, 18, 88),
    (32, 19, 92),
    (33, 18, 104),
    (33, 19, 84),
    (34, 18, 108),
    (34, 19, 85),
    (35, 3, 128),
    (35, 4, 137),
    (36, 3, 116),
    (36, 4, 144),
    (37, 3, 123),
    (37, 4, 139),
    (38, 3, 143),
    (38, 4, 127),
    (39, 3, 123),
    (39, 4, 147),
    (40, 3, 129),
    (40, 4, 134),
    (41, 14, 34),
    (41, 15, 36),
    (41, 16, 30),
    (41, 17, 35),
    (42, 14, 35),
    (42, 15, 41),
    (42, 16, 34),
    (42, 17, 31),
    (43, 14, 34),
    (43, 15, 35),
    (43, 16, 32),
    (43, 17, 33),
    (44, 14, 43),
    (44, 15, 42),
    (44, 16, 33),
    (44, 17, 30),
    (45, 20, 108),
    (46, 20, 112);

-- Scrap
INSERT INTO scrap (id_registro, id_producto, id_defecto, subproceso, cantidad, comentarios) VALUES
    (1, 2, 10, 'INYECCION', 3, NULL),  -- id 1
    (3, 2, 10, 'INYECCION', 3, NULL),  -- id 2
    (4, 1, 10, 'INYECCION', 2, NULL),  -- id 3
    (4, 2, 3, 'INYECCION', 2, NULL),  -- id 4
    (5, 2, 10, 'INYECCION', 3, NULL),  -- id 5
    (5, 1, 10, 'INYECCION', 2, NULL),  -- id 6
    (6, 2, 10, 'INYECCION', 2, NULL),  -- id 7
    (6, 2, 10, 'INYECCION', 3, NULL),  -- id 8
    (7, 2, 3, 'INYECCION', 4, NULL),  -- id 9
    (7, 2, 9, 'INYECCION', 2, NULL),  -- id 10
    (8, 2, 9, 'INYECCION', 4, NULL),  -- id 11
    (9, 1, 9, 'INYECCION', 4, NULL),  -- id 12
    (9, 1, 1, 'INYECCION', 2, NULL),  -- id 13
    (10, 13, 10, 'INYECCION', 9, NULL),  -- id 14
    (11, 13, 10, 'INYECCION', 6, NULL),  -- id 15
    (12, 9, 1, 'INYECCION', 3, NULL),  -- id 16
    (12, 9, 1, 'INYECCION', 6, NULL),  -- id 17
    (13, 9, 10, 'INYECCION', 4, NULL),  -- id 18
    (15, 13, 2, 'INYECCION', 7, NULL),  -- id 19
    (16, 10, 10, 'INYECCION', 4, NULL),  -- id 20
    (17, 9, 3, 'INYECCION', 6, NULL),  -- id 21
    (18, 9, 9, 'INYECCION', 2, NULL),  -- id 22
    (25, 14, 8, 'ENSAMBLE', 1, NULL),  -- id 23
    (26, 2, 6, 'ENSAMBLE', 1, NULL),  -- id 24
    (27, 14, 7, 'ENSAMBLE', 1, NULL),  -- id 25
    (28, 16, 4, 'ENSAMBLE', 1, NULL),  -- id 26
    (30, 14, 6, 'ENSAMBLE', 1, NULL),  -- id 27
    (31, 19, 4, 'ENSAMBLE', 1, NULL),  -- id 28
    (32, 9, 4, 'ENSAMBLE', 2, NULL),  -- id 29
    (33, 3, 8, 'ENSAMBLE', 2, NULL),  -- id 30
    (34, 18, 8, 'ENSAMBLE', 1, NULL),  -- id 31
    (37, 4, 9, 'INYECCION', 4, NULL),  -- id 32
    (38, 3, 2, 'INYECCION', 4, NULL),  -- id 33
    (38, 3, 9, 'INYECCION', 3, NULL),  -- id 34
    (39, 3, 10, 'INYECCION', 5, NULL),  -- id 35
    (40, 4, 3, 'INYECCION', 2, NULL),  -- id 36
    (41, 9, 4, 'ENSAMBLE', 1, NULL),  -- id 37
    (42, 14, 8, 'ENSAMBLE', 1, NULL),  -- id 38
    (43, 10, 4, 'ENSAMBLE', 1, NULL),  -- id 39
    (44, 16, 4, 'ENSAMBLE', 1, NULL),  -- id 40
    (45, 11, 6, 'ENSAMBLE', 6, NULL),  -- id 41
    (45, 20, 7, 'ENSAMBLE', 6, NULL),  -- id 42
    (46, 13, 4, 'ENSAMBLE', 5, NULL);  -- id 43

-- Inspecciones
INSERT INTO inspeccion (id_registro, id_inspector, fecha_hora, piezas_inspeccionadas, resultado, observaciones) VALUES
    (2, '10417', '2026-11-16 18:00:00', 40, 'APROBADA', NULL),  -- id 1
    (4, '10433', '2026-11-17 10:45:00', 20, 'APROBADA', NULL),  -- id 2
    (5, '10402', '2026-11-17 18:00:00', 50, 'RECHAZADA', 'Lote rechazado; se notifica a producción para contención'),  -- id 3
    (6, '10417', '2026-11-18 02:45:00', 40, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 4
    (8, '10402', '2026-11-18 18:30:00', 40, 'RETENIDA', 'Lote retenido en espera de revisión de ingeniería'),  -- id 5
    (9, '10433', '2026-11-19 02:00:00', 50, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 6
    (11, '10417', '2026-11-16 18:15:00', 25, 'APROBADA', NULL),  -- id 7
    (12, '10417', '2026-11-17 02:00:00', 20, 'APROBADA', NULL),  -- id 8
    (13, '10402', '2026-11-17 10:30:00', 40, 'APROBADA', NULL),  -- id 9
    (14, '10402', '2026-11-17 18:15:00', 40, 'APROBADA', NULL),  -- id 10
    (15, '10402', '2026-11-18 02:45:00', 20, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 11
    (16, '10402', '2026-11-18 10:30:00', 20, 'RECHAZADA', 'Lote rechazado; se notifica a producción para contención'),  -- id 12
    (17, '10433', '2026-11-18 18:15:00', 20, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 13
    (19, '10417', '2026-11-17 10:30:00', 25, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 14
    (24, '10417', '2026-11-19 02:45:00', 30, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 15
    (25, '10402', '2026-11-18 10:15:00', 40, 'APROBADA', NULL),  -- id 16
    (26, '10433', '2026-11-18 18:30:00', 25, 'RETENIDA', 'Lote retenido en espera de revisión de ingeniería'),  -- id 17
    (27, '10433', '2026-11-19 10:00:00', 25, 'APROBADA', NULL),  -- id 18
    (28, '10417', '2026-11-19 18:45:00', 50, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 19
    (29, '10402', '2026-11-20 10:00:00', 30, 'APROBADA', NULL),  -- id 20
    (32, '10433', '2026-11-18 18:45:00', 40, 'APROBADA', NULL),  -- id 21
    (35, '10417', '2026-11-30 10:45:00', 20, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 22
    (37, '10417', '2026-12-01 02:45:00', 40, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 23
    (39, '10433', '2026-12-01 18:15:00', 50, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 24
    (41, '10417', '2026-12-01 10:45:00', 40, 'RECHAZADA', 'Lote rechazado; se notifica a producción para contención'),  -- id 25
    (42, '10417', '2026-12-01 18:00:00', 25, 'APROBADA', 'Defecto menor dentro de criterio de aceptación'),  -- id 26
    (44, '10417', '2026-12-02 18:30:00', 20, 'APROBADA', 'Defecto menor dentro de criterio de aceptación');  -- id 27

-- Defectos por inspección
INSERT INTO detalle_defecto (id_inspeccion, id_defecto, cantidad) VALUES
    (3, 9, 5),
    (3, 2, 3),
    (4, 1, 1),
    (5, 9, 4),
    (5, 1, 5),
    (6, 1, 1),
    (11, 10, 1),
    (12, 1, 5),
    (13, 1, 1),
    (14, 4, 1),
    (15, 4, 1),
    (17, 8, 6),
    (19, 4, 1),
    (22, 10, 1),
    (23, 1, 1),
    (24, 10, 1),
    (25, 7, 3),
    (25, 6, 2),
    (26, 4, 1),
    (27, 4, 1);

COMMIT;

-- Conteo por tabla
SELECT 'cliente' AS tabla, count(*) FROM cliente UNION ALL
SELECT 'producto', count(*) FROM producto UNION ALL
SELECT 'lista_materiales', count(*) FROM lista_materiales UNION ALL
SELECT 'molde', count(*) FROM molde UNION ALL
SELECT 'molde_producto', count(*) FROM molde_producto UNION ALL
SELECT 'linea_produccion', count(*) FROM linea_produccion UNION ALL
SELECT 'empleado', count(*) FROM empleado UNION ALL
SELECT 'tipo_defecto', count(*) FROM tipo_defecto UNION ALL
SELECT 'orden_produccion', count(*) FROM orden_produccion UNION ALL
SELECT 'detalle_orden', count(*) FROM detalle_orden UNION ALL
SELECT 'registro_produccion', count(*) FROM registro_produccion UNION ALL
SELECT 'detalle_produccion', count(*) FROM detalle_produccion UNION ALL
SELECT 'scrap', count(*) FROM scrap UNION ALL
SELECT 'inspeccion', count(*) FROM inspeccion UNION ALL
SELECT 'detalle_defecto', count(*) FROM detalle_defecto;
