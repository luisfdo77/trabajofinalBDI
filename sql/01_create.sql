-- SCPC - Control de Producción y Calidad
-- Crea el esquema y las tablas en PostgreSQL.
-- Antes, en la base postgres: CREATE DATABASE scpc WITH ENCODING 'UTF8' TEMPLATE template0;
-- Luego conectarse a scpc y correr este script.

DROP SCHEMA IF EXISTS scpc CASCADE;
CREATE SCHEMA scpc;
SET search_path TO scpc;

-- Clientes (OEM)
CREATE TABLE cliente (
    id_cliente             INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    nombre                 VARCHAR(100) NOT NULL,
    activo                 BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_nombre UNIQUE (nombre)
);
COMMENT ON TABLE cliente IS 'Armadoras (OEM) a las que pertenecen los end items (p. ej. Ford, GM).';
COMMENT ON COLUMN cliente.id_cliente IS 'Identificador único del cliente.';
COMMENT ON COLUMN cliente.nombre IS 'Nombre del OEM.';
COMMENT ON COLUMN cliente.activo IS 'Baja lógica: FALSE si el cliente ya no está vigente.';

-- Números de parte: números L y end items
CREATE TABLE producto (
    id_producto            INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    numero_parte           VARCHAR(30) NOT NULL,
    tipo                   VARCHAR(10) NOT NULL,
    descripcion            VARCHAR(150) NOT NULL,
    id_cliente             INTEGER NULL,
    peso_lb                NUMERIC(8,3) NULL,
    piezas_por_contenedor  SMALLINT NULL,
    activo                 BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_producto PRIMARY KEY (id_producto),
    CONSTRAINT uq_producto_numero_parte UNIQUE (numero_parte),
    CONSTRAINT fk_producto_id_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_producto_tipo CHECK (tipo IN ('NUMERO_L','END_ITEM')),
    CONSTRAINT ck_producto_peso_lb CHECK (peso_lb > 0),
    CONSTRAINT ck_producto_piezas_por_contenedor CHECK (piezas_por_contenedor > 0),
    CONSTRAINT ck_producto_end_item_cliente CHECK (tipo <> 'END_ITEM' OR id_cliente IS NOT NULL)
);
COMMENT ON TABLE producto IS 'Números de parte de la planta: números L (internos de IAC, componentes y subensambles) y end items (número del cliente para el producto terminado).';
COMMENT ON COLUMN producto.id_producto IS 'Identificador único del producto.';
COMMENT ON COLUMN producto.numero_parte IS 'Número L (p. ej. L120953312000) o número de end item del cliente.';
COMMENT ON COLUMN producto.tipo IS 'Tipo de número de parte.';
COMMENT ON COLUMN producto.descripcion IS 'Descripción de la pieza (panel de puerta, consola, sustrato, etc.).';
COMMENT ON COLUMN producto.id_cliente IS 'Cliente dueño del end item; opcional para números L.';
COMMENT ON COLUMN producto.peso_lb IS 'Peso unitario en libras.';
COMMENT ON COLUMN producto.piezas_por_contenedor IS 'Cantidad estándar de empaque.';
COMMENT ON COLUMN producto.activo IS 'Baja lógica: FALSE si el número de parte ya no se produce.';

-- Componentes de cada end item
CREATE TABLE lista_materiales (
    id_ensamble            INTEGER NOT NULL,
    id_componente          INTEGER NOT NULL,
    cantidad               SMALLINT NOT NULL DEFAULT 1,
    CONSTRAINT pk_lista_materiales PRIMARY KEY (id_ensamble, id_componente),
    CONSTRAINT fk_lista_materiales_id_ensamble FOREIGN KEY (id_ensamble) REFERENCES producto (id_producto) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_lista_materiales_id_componente FOREIGN KEY (id_componente) REFERENCES producto (id_producto) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_lista_materiales_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_lista_materiales_distintos CHECK (id_ensamble <> id_componente)
);
COMMENT ON TABLE lista_materiales IS 'Estructura del producto (relación recursiva «se compone de»): componentes L que forman cada end item o subensamble.';
COMMENT ON COLUMN lista_materiales.id_ensamble IS 'Producto ensamblado (end item o subensamble).';
COMMENT ON COLUMN lista_materiales.id_componente IS 'Componente (número L) que lo forma.';
COMMENT ON COLUMN lista_materiales.cantidad IS 'Piezas del componente por ensamble.';

-- Moldes de inyección
CREATE TABLE molde (
    id_molde               INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    codigo                 VARCHAR(15) NOT NULL,
    descripcion            VARCHAR(100) NOT NULL,
    num_cavidades          SMALLINT NOT NULL,
    estatus                VARCHAR(15) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT pk_molde PRIMARY KEY (id_molde),
    CONSTRAINT uq_molde_codigo UNIQUE (codigo),
    CONSTRAINT ck_molde_num_cavidades CHECK (num_cavidades > 0),
    CONSTRAINT ck_molde_estatus CHECK (estatus IN ('ACTIVO','MANTENIMIENTO','BAJA'))
);
COMMENT ON TABLE molde IS 'Moldes de inyección; un molde puede producir LH + RH o varios números de parte por disparo (molde familia).';
COMMENT ON COLUMN molde.id_molde IS 'Identificador único del molde.';
COMMENT ON COLUMN molde.codigo IS 'Código del molde.';
COMMENT ON COLUMN molde.descripcion IS 'Descripción del molde.';
COMMENT ON COLUMN molde.num_cavidades IS 'Total de cavidades del molde (piezas por disparo).';
COMMENT ON COLUMN molde.estatus IS 'Estado del molde.';

-- Números de parte que saca cada molde
CREATE TABLE molde_producto (
    id_molde               INTEGER NOT NULL,
    id_producto            INTEGER NOT NULL,
    cavidades              SMALLINT NOT NULL,
    CONSTRAINT pk_molde_producto PRIMARY KEY (id_molde, id_producto),
    CONSTRAINT fk_molde_producto_id_molde FOREIGN KEY (id_molde) REFERENCES molde (id_molde) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_molde_producto_id_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_molde_producto_cavidades CHECK (cavidades > 0)
);
COMMENT ON TABLE molde_producto IS 'Relación M:N «produce»: números de parte que salen de cada molde y cuántas cavidades ocupa cada uno.';
COMMENT ON COLUMN molde_producto.id_molde IS 'Molde.';
COMMENT ON COLUMN molde_producto.id_producto IS 'Número de parte que produce el molde.';
COMMENT ON COLUMN molde_producto.cavidades IS 'Cavidades del molde para ese número de parte (piezas por disparo).';

-- Líneas de producción
CREATE TABLE linea_produccion (
    id_linea               INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    codigo                 VARCHAR(10) NOT NULL,
    nombre                 VARCHAR(60) NOT NULL,
    area                   VARCHAR(12) NOT NULL,
    capacidad_hora         SMALLINT NOT NULL,
    estatus                VARCHAR(15) NOT NULL DEFAULT 'ACTIVA',
    CONSTRAINT pk_linea_produccion PRIMARY KEY (id_linea),
    CONSTRAINT uq_linea_produccion_codigo UNIQUE (codigo),
    CONSTRAINT ck_linea_produccion_area CHECK (area IN ('INYECCION','LAMINADO','ENSAMBLE','EMPAQUE')),
    CONSTRAINT ck_linea_produccion_capacidad_hora CHECK (capacidad_hora > 0),
    CONSTRAINT ck_linea_produccion_estatus CHECK (estatus IN ('ACTIVA','MANTENIMIENTO','INACTIVA'))
);
COMMENT ON TABLE linea_produccion IS 'Líneas o celdas de manufactura de la planta.';
COMMENT ON COLUMN linea_produccion.id_linea IS 'Identificador único de la línea.';
COMMENT ON COLUMN linea_produccion.codigo IS 'Código corto de la línea (p. ej. INY-01).';
COMMENT ON COLUMN linea_produccion.nombre IS 'Nombre descriptivo.';
COMMENT ON COLUMN linea_produccion.area IS 'Proceso que realiza la línea.';
COMMENT ON COLUMN linea_produccion.capacidad_hora IS 'Piezas por hora que puede producir.';
COMMENT ON COLUMN linea_produccion.estatus IS 'Estado operativo (hace las veces de baja lógica).';

-- Empleados
CREATE TABLE empleado (
    num_empleado           VARCHAR(10) NOT NULL,
    nombre                 VARCHAR(120) NOT NULL,
    puesto                 VARCHAR(12) NOT NULL,
    id_linea               INTEGER NULL,
    activo                 BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_empleado PRIMARY KEY (num_empleado),
    CONSTRAINT fk_empleado_id_linea FOREIGN KEY (id_linea) REFERENCES linea_produccion (id_linea) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT ck_empleado_puesto CHECK (puesto IN ('OPERADOR','SUPERVISOR','INSPECTOR','INGENIERO'))
);
COMMENT ON TABLE empleado IS 'Personal de planta que reporta producción y calidad.';
COMMENT ON COLUMN empleado.num_empleado IS 'Número de empleado (identificador único).';
COMMENT ON COLUMN empleado.nombre IS 'Nombre completo del empleado.';
COMMENT ON COLUMN empleado.puesto IS 'Rol en la planta.';
COMMENT ON COLUMN empleado.id_linea IS 'Línea asignada (nulo si no tiene línea fija).';
COMMENT ON COLUMN empleado.activo IS 'Baja lógica: FALSE si el empleado ya no labora.';

-- Catálogo de defectos
CREATE TABLE tipo_defecto (
    id_defecto             INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    codigo                 VARCHAR(10) NOT NULL,
    descripcion            VARCHAR(100) NOT NULL,
    categoria              VARCHAR(12) NOT NULL,
    severidad              VARCHAR(8) NOT NULL,
    activo                 BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_tipo_defecto PRIMARY KEY (id_defecto),
    CONSTRAINT uq_tipo_defecto_codigo UNIQUE (codigo),
    CONSTRAINT ck_tipo_defecto_categoria CHECK (categoria IN ('DIMENSIONAL','APARIENCIA','FUNCIONAL','MATERIAL')),
    CONSTRAINT ck_tipo_defecto_severidad CHECK (severidad IN ('MENOR','MAYOR','CRITICO'))
);
COMMENT ON TABLE tipo_defecto IS 'Catálogo de defectos de calidad y causas de scrap.';
COMMENT ON COLUMN tipo_defecto.id_defecto IS 'Identificador único del defecto.';
COMMENT ON COLUMN tipo_defecto.codigo IS 'Código del defecto (p. ej. D-001).';
COMMENT ON COLUMN tipo_defecto.descripcion IS 'Descripción (rebaba, rechupe, tiro corto, arruga en laminado, falta de componente…).';
COMMENT ON COLUMN tipo_defecto.categoria IS 'Clasificación del defecto.';
COMMENT ON COLUMN tipo_defecto.severidad IS 'Nivel de severidad.';
COMMENT ON COLUMN tipo_defecto.activo IS 'Baja lógica del defecto.';

-- Órdenes de producción
CREATE TABLE orden_produccion (
    id_orden               INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    folio                  VARCHAR(15) NOT NULL,
    id_linea               INTEGER NOT NULL,
    fecha_programada       DATE NOT NULL,
    fecha_cierre           DATE NULL,
    estatus                VARCHAR(12) NOT NULL DEFAULT 'PLANEADA',
    CONSTRAINT pk_orden_produccion PRIMARY KEY (id_orden),
    CONSTRAINT uq_orden_produccion_folio UNIQUE (folio),
    CONSTRAINT fk_orden_produccion_id_linea FOREIGN KEY (id_linea) REFERENCES linea_produccion (id_linea) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_orden_produccion_estatus CHECK (estatus IN ('PLANEADA','EN_PROCESO','CERRADA','CANCELADA')),
    CONSTRAINT ck_orden_fechas CHECK (fecha_cierre IS NULL OR fecha_cierre >= fecha_programada),
    CONSTRAINT ck_orden_cierre_estatus CHECK ((estatus = 'CERRADA') = (fecha_cierre IS NOT NULL))
);
COMMENT ON TABLE orden_produccion IS 'Órdenes de producción por línea; en ensamble JIT una orden incluye varios end items.';
COMMENT ON COLUMN orden_produccion.id_orden IS 'Identificador único de la orden.';
COMMENT ON COLUMN orden_produccion.folio IS 'Folio de la orden (p. ej. OP-2026-0001).';
COMMENT ON COLUMN orden_produccion.id_linea IS 'Línea donde se ejecuta la orden.';
COMMENT ON COLUMN orden_produccion.fecha_programada IS 'Fecha de arranque programada.';
COMMENT ON COLUMN orden_produccion.fecha_cierre IS 'Fecha de cierre (nula mientras está abierta).';
COMMENT ON COLUMN orden_produccion.estatus IS 'Estado de la orden.';

-- Números de parte de cada orden
CREATE TABLE detalle_orden (
    id_orden               INTEGER NOT NULL,
    id_producto            INTEGER NOT NULL,
    cantidad_planeada      INTEGER NOT NULL,
    CONSTRAINT pk_detalle_orden PRIMARY KEY (id_orden, id_producto),
    CONSTRAINT fk_detalle_orden_id_orden FOREIGN KEY (id_orden) REFERENCES orden_produccion (id_orden) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_detalle_orden_id_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_detalle_orden_cantidad_planeada CHECK (cantidad_planeada > 0)
);
COMMENT ON TABLE detalle_orden IS 'Relación M:N «incluye»: números de parte y cantidades planeadas de cada orden.';
COMMENT ON COLUMN detalle_orden.id_orden IS 'Orden de producción.';
COMMENT ON COLUMN detalle_orden.id_producto IS 'Número de parte planeado.';
COMMENT ON COLUMN detalle_orden.cantidad_planeada IS 'Piezas programadas.';

-- Reporte de producción por turno
CREATE TABLE registro_produccion (
    id_registro            INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    id_orden               INTEGER NOT NULL,
    id_supervisor          VARCHAR(10) NOT NULL,
    turno                  SMALLINT NOT NULL,
    fecha                  DATE NOT NULL DEFAULT CURRENT_DATE,
    tiempo_muerto_min      SMALLINT NOT NULL DEFAULT 0,
    comentarios            VARCHAR(255) NULL,
    CONSTRAINT pk_registro_produccion PRIMARY KEY (id_registro),
    CONSTRAINT fk_registro_produccion_id_orden FOREIGN KEY (id_orden) REFERENCES orden_produccion (id_orden) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_registro_produccion_id_supervisor FOREIGN KEY (id_supervisor) REFERENCES empleado (num_empleado) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_registro_produccion_turno CHECK (turno BETWEEN 1 AND 3),
    CONSTRAINT ck_registro_produccion_tiempo_muerto_min CHECK (tiempo_muerto_min BETWEEN 0 AND 720),
    CONSTRAINT uq_registro_orden_turno_fecha UNIQUE (id_orden, turno, fecha)
);
COMMENT ON TABLE registro_produccion IS 'Reporte de producción de una orden por turno y fecha.';
COMMENT ON COLUMN registro_produccion.id_registro IS 'Identificador único del reporte.';
COMMENT ON COLUMN registro_produccion.id_orden IS 'Orden reportada.';
COMMENT ON COLUMN registro_produccion.id_supervisor IS 'Número de empleado del supervisor que captura el reporte.';
COMMENT ON COLUMN registro_produccion.turno IS 'Turno de producción (1 = primero, 2 = segundo, 3 = tercero).';
COMMENT ON COLUMN registro_produccion.fecha IS 'Fecha de producción.';
COMMENT ON COLUMN registro_produccion.tiempo_muerto_min IS 'Minutos de paro de la línea en el turno.';
COMMENT ON COLUMN registro_produccion.comentarios IS 'Observaciones del turno.';

-- Piezas buenas por número de parte
CREATE TABLE detalle_produccion (
    id_registro            INTEGER NOT NULL,
    id_producto            INTEGER NOT NULL,
    piezas_buenas          INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT pk_detalle_produccion PRIMARY KEY (id_registro, id_producto),
    CONSTRAINT fk_detalle_produccion_id_registro FOREIGN KEY (id_registro) REFERENCES registro_produccion (id_registro) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_detalle_produccion_id_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_detalle_produccion_piezas_buenas CHECK (piezas_buenas >= 0)
);
COMMENT ON TABLE detalle_produccion IS 'Relación M:N «registra»: piezas buenas producidas de cada número de parte en un reporte.';
COMMENT ON COLUMN detalle_produccion.id_registro IS 'Reporte de producción.';
COMMENT ON COLUMN detalle_produccion.id_producto IS 'Número de parte producido.';
COMMENT ON COLUMN detalle_produccion.piezas_buenas IS 'Piezas conformes producidas.';

-- Scrap
CREATE TABLE scrap (
    id_scrap               INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    id_registro            INTEGER NOT NULL,
    id_producto            INTEGER NOT NULL,
    id_defecto             INTEGER NOT NULL,
    subproceso             VARCHAR(12) NOT NULL,
    cantidad               INTEGER NOT NULL,
    comentarios            VARCHAR(255) NULL,
    CONSTRAINT pk_scrap PRIMARY KEY (id_scrap),
    CONSTRAINT fk_scrap_id_registro FOREIGN KEY (id_registro) REFERENCES registro_produccion (id_registro) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_scrap_id_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_scrap_id_defecto FOREIGN KEY (id_defecto) REFERENCES tipo_defecto (id_defecto) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_scrap_subproceso CHECK (subproceso IN ('INYECCION','LAMINADO','ENSAMBLE','EMPAQUE')),
    CONSTRAINT ck_scrap_cantidad CHECK (cantidad > 0)
);
COMMENT ON TABLE scrap IS 'Piezas desechadas: por ensamble completo (end item) o por componente/subproceso (número L).';
COMMENT ON COLUMN scrap.id_scrap IS 'Identificador único del registro de scrap.';
COMMENT ON COLUMN scrap.id_registro IS 'Reporte de producción donde se generó.';
COMMENT ON COLUMN scrap.id_producto IS 'Pieza desechada (end item o número L).';
COMMENT ON COLUMN scrap.id_defecto IS 'Defecto que causó el scrap.';
COMMENT ON COLUMN scrap.subproceso IS 'Subproceso donde se generó.';
COMMENT ON COLUMN scrap.cantidad IS 'Piezas desechadas.';
COMMENT ON COLUMN scrap.comentarios IS 'Detalle adicional.';

-- Inspecciones de calidad
CREATE TABLE inspeccion (
    id_inspeccion          INTEGER GENERATED ALWAYS AS IDENTITY NOT NULL,
    id_registro            INTEGER NOT NULL,
    id_inspector           VARCHAR(10) NOT NULL,
    fecha_hora             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    piezas_inspeccionadas  SMALLINT NOT NULL,
    resultado              VARCHAR(10) NOT NULL,
    observaciones          VARCHAR(255) NULL,
    CONSTRAINT pk_inspeccion PRIMARY KEY (id_inspeccion),
    CONSTRAINT fk_inspeccion_id_registro FOREIGN KEY (id_registro) REFERENCES registro_produccion (id_registro) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_inspeccion_id_inspector FOREIGN KEY (id_inspector) REFERENCES empleado (num_empleado) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_inspeccion_piezas_inspeccionadas CHECK (piezas_inspeccionadas > 0),
    CONSTRAINT ck_inspeccion_resultado CHECK (resultado IN ('APROBADA','RECHAZADA','RETENIDA'))
);
COMMENT ON TABLE inspeccion IS 'Inspecciones de calidad sobre la producción de un reporte.';
COMMENT ON COLUMN inspeccion.id_inspeccion IS 'Identificador único de la inspección.';
COMMENT ON COLUMN inspeccion.id_registro IS 'Producción inspeccionada.';
COMMENT ON COLUMN inspeccion.id_inspector IS 'Número de empleado del inspector que realiza la revisión.';
COMMENT ON COLUMN inspeccion.fecha_hora IS 'Momento de la inspección.';
COMMENT ON COLUMN inspeccion.piezas_inspeccionadas IS 'Tamaño de la muestra.';
COMMENT ON COLUMN inspeccion.resultado IS 'Dictamen.';
COMMENT ON COLUMN inspeccion.observaciones IS 'Notas del inspector.';

-- Defectos encontrados en cada inspección
CREATE TABLE detalle_defecto (
    id_inspeccion          INTEGER NOT NULL,
    id_defecto             INTEGER NOT NULL,
    cantidad               SMALLINT NOT NULL,
    CONSTRAINT pk_detalle_defecto PRIMARY KEY (id_inspeccion, id_defecto),
    CONSTRAINT fk_detalle_defecto_id_inspeccion FOREIGN KEY (id_inspeccion) REFERENCES inspeccion (id_inspeccion) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_detalle_defecto_id_defecto FOREIGN KEY (id_defecto) REFERENCES tipo_defecto (id_defecto) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_detalle_defecto_cantidad CHECK (cantidad > 0)
);
COMMENT ON TABLE detalle_defecto IS 'Relación M:N «detecta»: defectos encontrados en cada inspección.';
COMMENT ON COLUMN detalle_defecto.id_inspeccion IS 'Inspección.';
COMMENT ON COLUMN detalle_defecto.id_defecto IS 'Defecto encontrado.';
COMMENT ON COLUMN detalle_defecto.cantidad IS 'Piezas con ese defecto.';

-- Índices para las llaves foráneas
CREATE INDEX ix_producto_id_cliente ON producto (id_cliente);
CREATE INDEX ix_lista_materiales_id_componente ON lista_materiales (id_componente);
CREATE INDEX ix_molde_producto_id_producto ON molde_producto (id_producto);
CREATE INDEX ix_empleado_id_linea ON empleado (id_linea);
CREATE INDEX ix_orden_produccion_id_linea ON orden_produccion (id_linea);
CREATE INDEX ix_detalle_orden_id_producto ON detalle_orden (id_producto);
CREATE INDEX ix_registro_produccion_id_orden ON registro_produccion (id_orden);
CREATE INDEX ix_registro_produccion_id_supervisor ON registro_produccion (id_supervisor);
CREATE INDEX ix_detalle_produccion_id_producto ON detalle_produccion (id_producto);
CREATE INDEX ix_scrap_id_registro ON scrap (id_registro);
CREATE INDEX ix_scrap_id_producto ON scrap (id_producto);
CREATE INDEX ix_scrap_id_defecto ON scrap (id_defecto);
CREATE INDEX ix_inspeccion_id_registro ON inspeccion (id_registro);
CREATE INDEX ix_inspeccion_id_inspector ON inspeccion (id_inspector);
CREATE INDEX ix_detalle_defecto_id_defecto ON detalle_defecto (id_defecto);
