-- SCPC - Pruebas de restricciones
-- Intenta guardar datos inválidos para comprobar que PostgreSQL los rechaza.
-- No cambia los datos: todo termina rechazado o en ROLLBACK.
SET search_path TO scpc;

-- Ejecuta una sentencia y avisa si fue rechazada
CREATE OR REPLACE PROCEDURE probar(nombre TEXT, sentencia TEXT)
LANGUAGE plpgsql AS $$
BEGIN
    EXECUTE sentencia;
    RAISE NOTICE '[FALLA]     % -> la base de datos ACEPTÓ el dato inválido', nombre;
    ROLLBACK;
EXCEPTION WHEN OTHERS THEN
    RAISE NOTICE '[RECHAZADA] % -> %', nombre, SQLERRM;
END $$;

-- A. Llaves foráneas
CALL probar('A1 Producto con cliente inexistente',
  $q$INSERT INTO producto (numero_parte, tipo, descripcion, id_cliente) VALUES ('X-001', 'END_ITEM', 'Prueba', 99)$q$);
CALL probar('A2 Reporte con supervisor inexistente',
  $q$INSERT INTO registro_produccion (id_orden, id_supervisor, turno, fecha) VALUES (6, '99999', 1, '2026-12-02')$q$);
CALL probar('A3 Scrap con tipo de defecto inexistente',
  $q$INSERT INTO scrap (id_registro, id_producto, id_defecto, subproceso, cantidad) VALUES (1, 1, 99, 'INYECCION', 1)$q$);
CALL probar('A4 Detalle de orden con producto inexistente',
  $q$INSERT INTO detalle_orden (id_orden, id_producto, cantidad_planeada) VALUES (9, 999, 10)$q$);
CALL probar('A5 ON DELETE RESTRICT: borrar cliente Ford (tiene end items)',
  $q$DELETE FROM cliente WHERE nombre = 'Ford'$q$);
CALL probar('A6 ON DELETE RESTRICT: borrar defecto D-001 (tiene scrap e inspecciones)',
  $q$DELETE FROM tipo_defecto WHERE codigo = 'D-001'$q$);
CALL probar('A7 ON DELETE RESTRICT: borrar línea INY-01 (tiene órdenes)',
  $q$DELETE FROM linea_produccion WHERE codigo = 'INY-01'$q$);

-- A8: borrar una orden borra su detalle (CASCADE)
BEGIN;
SELECT 'A8 antes' AS prueba, count(*) AS renglones_detalle_orden_OP0109 FROM detalle_orden WHERE id_orden = 9;
DELETE FROM orden_produccion WHERE folio = 'OP-2026-0109';
SELECT 'A8 después' AS prueba, count(*) AS renglones_detalle_orden_OP0109 FROM detalle_orden WHERE id_orden = 9;
ROLLBACK;

-- A9: borrar una línea deja a sus empleados sin línea (SET NULL)
BEGIN;
INSERT INTO linea_produccion (codigo, nombre, area, capacidad_hora) VALUES ('TMP-01', 'Línea temporal', 'EMPAQUE', 10);
INSERT INTO empleado (num_empleado, nombre, puesto, id_linea)
VALUES ('99001', 'Empleado de prueba', 'OPERADOR', (SELECT id_linea FROM linea_produccion WHERE codigo = 'TMP-01'));
DELETE FROM linea_produccion WHERE codigo = 'TMP-01';
SELECT 'A9 después de borrar la línea' AS prueba, num_empleado, id_linea FROM empleado WHERE num_empleado = '99001';
ROLLBACK;

-- A10: cambiar un número de empleado lo actualiza en sus reportes (ON UPDATE CASCADE)
BEGIN;
UPDATE empleado SET num_empleado = '20231' WHERE num_empleado = '10231';
SELECT 'A10 reportes con el número nuevo' AS prueba, count(*) AS reportes FROM registro_produccion WHERE id_supervisor = '20231';
ROLLBACK;

-- B. CHECK
CALL probar('B1 Tipo de producto inválido',
  $q$INSERT INTO producto (numero_parte, tipo, descripcion) VALUES ('X-002', 'COMPRADO', 'Prueba')$q$);
CALL probar('B2 End item sin cliente',
  $q$INSERT INTO producto (numero_parte, tipo, descripcion) VALUES ('X-003', 'END_ITEM', 'Prueba')$q$);
CALL probar('B3 Peso negativo',
  $q$INSERT INTO producto (numero_parte, tipo, descripcion, peso_lb) VALUES ('X-004', 'NUMERO_L', 'Prueba', -2.5)$q$);
CALL probar('B4 Producto componente de sí mismo',
  $q$INSERT INTO lista_materiales (id_ensamble, id_componente, cantidad) VALUES (14, 14, 1)$q$);
CALL probar('B5 Molde con cero cavidades',
  $q$INSERT INTO molde (codigo, descripcion, num_cavidades) VALUES ('M-999', 'Prueba', 0)$q$);
CALL probar('B6 Área de línea inexistente',
  $q$INSERT INTO linea_produccion (codigo, nombre, area, capacidad_hora) VALUES ('PIN-01', 'Pintura', 'PINTURA', 50)$q$);
CALL probar('B7 Puesto de empleado inválido',
  $q$INSERT INTO empleado (num_empleado, nombre, puesto) VALUES ('99002', 'Prueba', 'GERENTE')$q$);
CALL probar('B8 Orden CERRADA sin fecha de cierre',
  $q$INSERT INTO orden_produccion (folio, id_linea, fecha_programada, estatus) VALUES ('OP-TEST-1', 1, '2026-12-01', 'CERRADA')$q$);
CALL probar('B9 Fecha de cierre anterior a la programada',
  $q$UPDATE orden_produccion SET fecha_cierre = '2026-11-01' WHERE folio = 'OP-2026-0101'$q$);
CALL probar('B10 Cantidad planeada en cero',
  $q$INSERT INTO detalle_orden (id_orden, id_producto, cantidad_planeada) VALUES (9, 1, 0)$q$);
CALL probar('B11 Turno 4 (solo existen 1, 2 y 3)',
  $q$INSERT INTO registro_produccion (id_orden, id_supervisor, turno, fecha) VALUES (6, '10231', 4, '2026-12-02')$q$);
CALL probar('B12 Tiempo muerto mayor a 720 minutos',
  $q$INSERT INTO registro_produccion (id_orden, id_supervisor, turno, fecha, tiempo_muerto_min) VALUES (6, '10231', 1, '2026-12-02', 900)$q$);
CALL probar('B13 Piezas buenas negativas',
  $q$UPDATE detalle_produccion SET piezas_buenas = -5 WHERE id_registro = 1 AND id_producto = 1$q$);
CALL probar('B14 Scrap con cantidad cero',
  $q$INSERT INTO scrap (id_registro, id_producto, id_defecto, subproceso, cantidad) VALUES (1, 1, 1, 'INYECCION', 0)$q$);
CALL probar('B15 Subproceso de scrap inexistente',
  $q$INSERT INTO scrap (id_registro, id_producto, id_defecto, subproceso, cantidad) VALUES (1, 1, 1, 'PINTURA', 3)$q$);
CALL probar('B16 Resultado de inspección inválido',
  $q$INSERT INTO inspeccion (id_registro, id_inspector, piezas_inspeccionadas, resultado) VALUES (1, '10402', 20, 'PENDIENTE')$q$);
CALL probar('B17 Severidad de defecto inválida',
  $q$INSERT INTO tipo_defecto (codigo, descripcion, categoria, severidad) VALUES ('D-099', 'Prueba', 'MATERIAL', 'ALTA')$q$);

-- C. UNIQUE, NOT NULL e IDENTITY
CALL probar('C1 Número de parte duplicado (UNIQUE)',
  $q$INSERT INTO producto (numero_parte, tipo, descripcion) VALUES ('L120953312000', 'NUMERO_L', 'Duplicado')$q$);
CALL probar('C2 Segundo reporte para la misma orden, turno y fecha (UNIQUE compuesto)',
  $q$INSERT INTO registro_produccion (id_orden, id_supervisor, turno, fecha) VALUES (1, '10231', 1, '2026-11-16')$q$);
CALL probar('C3 Número de empleado duplicado (PRIMARY KEY)',
  $q$INSERT INTO empleado (num_empleado, nombre, puesto) VALUES ('10231', 'Duplicado', 'OPERADOR')$q$);
CALL probar('C4 Cliente duplicado (UNIQUE)',
  $q$INSERT INTO cliente (nombre) VALUES ('Ford')$q$);
CALL probar('C5 Producto sin descripción (NOT NULL)',
  $q$INSERT INTO producto (numero_parte, tipo) VALUES ('X-005', 'NUMERO_L')$q$);
CALL probar('C6 Escribir un id manualmente (GENERATED ALWAYS AS IDENTITY)',
  $q$INSERT INTO cliente (id_cliente, nombre) VALUES (50, 'Nissan')$q$);

-- D. Valores DEFAULT: se inserta sin esas columnas y se ve qué valor queda
BEGIN;
INSERT INTO cliente (nombre) VALUES ('Nissan')
    RETURNING 'D1 cliente' AS prueba, id_cliente, activo;
INSERT INTO orden_produccion (folio, id_linea, fecha_programada) VALUES ('OP-TEST-2', 2, '2026-12-10')
    RETURNING 'D2 orden' AS prueba, id_orden, estatus, fecha_cierre;
INSERT INTO registro_produccion (id_orden, id_supervisor, turno) VALUES (6, '10231', 1)
    RETURNING 'D3 reporte' AS prueba, fecha, tiempo_muerto_min;
INSERT INTO inspeccion (id_registro, id_inspector, piezas_inspeccionadas, resultado) VALUES (1, '10402', 20, 'APROBADA')
    RETURNING 'D4 inspección' AS prueba, fecha_hora;
INSERT INTO molde (codigo, descripcion, num_cavidades) VALUES ('M-998', 'Prueba', 4)
    RETURNING 'D5 molde' AS prueba, estatus;
INSERT INTO linea_produccion (codigo, nombre, area, capacidad_hora) VALUES ('TMP-02', 'Prueba', 'EMPAQUE', 10)
    RETURNING 'D6 línea' AS prueba, estatus;
INSERT INTO lista_materiales (id_ensamble, id_componente) VALUES (20, 9)
    RETURNING 'D7 lista de materiales' AS prueba, cantidad;
ROLLBACK;

DROP PROCEDURE probar(TEXT, TEXT);
