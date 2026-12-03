# E10 · Evidencias de pruebas funcionales

Pruebas realizadas en macOS con PostgreSQL 18.6 e IntelliJ IDEA, sobre la base `scpc` con los datos de
`sql/02_insert.sql`.

En las capturas los scripts aparecen con sus nombres anteriores: `scpc_ddl_postgresql.sql`, `scpc_datos_muestra.sql` y
`scpc_pruebas_restricciones.sql`. Después se renombraron a `01_create.sql`, `02_insert.sql` y `03_test.sql`, sin cambiar su contenido.

## Resumen

| # | Prueba | Resultado |
|---|---|---|
| 1 | Conexión de IntelliJ con PostgreSQL | Correcto |
| 2 | Crear la base de datos `scpc` | Correcto |
| 3 | Ejecutar `01_create.sql` | 123 de 123 sentencias, sin errores |
| 4 | Ejecutar `02_insert.sql` | 410 registros insertados y COMMIT |
| 5 | Ver las 15 tablas del esquema `scpc` | Correcto |
| 6 | Ejecutar `03_test.sql` | 57 de 57 sentencias; las operaciones inválidas fueron rechazadas |
| 7 | Insertar una FK inexistente, un valor fuera del CHECK y un duplicado | Rechazados por PostgreSQL (23503, 23514, 23505) |
| 8 | Abrir la aplicación | Conectada a `scpc` |
| 9 | CRUD: crear el cliente «Nissan» | Registro creado |
| 10 | CRUD: eliminar el cliente Ford, que tiene historial | No se permite; sugiere la baja lógica |
| 11 | Proceso 1: programar la orden OP-2026-0112 con dos end items | Orden guardada con sus 2 renglones |
| 12 | Proceso 2: capturar el turno 1 de esa orden con scrap | Reporte guardado (118 buenas, 3 scrap); la orden pasó a EN_PROCESO |
| 13 | Proceso 3: inspección RETENIDA con dos defectos | Inspección guardada |
| 14 | Transacción con error (scrap con cantidad 0) | ROLLBACK: no quedó ningún reporte a medias |

## 1. Base de datos

**Conexión con PostgreSQL 18.6**

![Conexión](img/01_test_connection.png)

**Creación de la base de datos**

![Crear base](img/02_create_database.png)

**`01_create.sql`: 123 de 123 sentencias**

![Script de creación](img/03_ddl_ejecutado.png)

**`02_insert.sql`: datos de prueba**

![Datos de prueba](img/04_datos_muestra.png)

**Las 15 tablas del esquema `scpc`**

![Tablas](img/05_tablas_database.png)

## 2. Restricciones de integridad

**`03_test.sql` se ejecutó completo y sin cambiar los datos**

![Script de pruebas](img/06_pruebas_ejecutadas.png)

**PostgreSQL rechaza una llave foránea inexistente (23503), un valor fuera del CHECK (23514) y un número de parte duplicado (23505)**

![Errores de restricciones](img/07_errores_restricciones.png)

## 3. Aplicación: CRUD

**Ventana principal conectada a `scpc`**

![Ventana principal](img/08_app_principal.png)

**Crear un cliente**

![Nuevo cliente](img/09_crud_nuevo.png)

**Eliminar un cliente con historial: la base de datos lo impide y la aplicación sugiere la baja lógica**

![Eliminar Ford](img/10_crud_eliminar_ford.png)

## 4. Procesos de negocio

### Proceso 1 · Programar una orden

![Orden](img/11_proceso1_form.png)

![Orden guardada](img/12_proceso1_ok.png)

### Proceso 2 · Capturar la producción del turno

Piezas buenas por número de parte y scrap de un end item (ensamble completo) y de un componente L.

![Captura](img/13_proceso2_form.png)

![Reporte guardado](img/14_proceso2_ok.png)

### Proceso 3 · Inspección de calidad

![Inspección](img/15_proceso3_form.png)

![Inspección guardada](img/16_proceso3_ok.png)

## 5. Transacciones

Con `PruebaConsola` se capturó un reporte con un scrap de cantidad 0. El reporte y las piezas buenas se insertaron,
pero el scrap fue rechazado por `ck_scrap_cantidad`, así que la transacción hizo ROLLBACK de todo:

```
=== Proceso 2 con error (debe hacer ROLLBACK) ===
Error: ... violates check constraint "ck_scrap_cantidad"
Reportes antes: 47 / después: 47 (no quedó nada a medias)
```
