# Sistema de Control de Producción y Calidad (SCPC)

Proyecto final de Base de Datos I — Universidad de Sonora.

- **Alumno:** Luis Fernando López Robles
- **Profesor:** Dr. René Francisco Navarro Hernández

## Entregables

| ID | Entregable | Archivo |
|---|---|---|
| E01 | Documento de diseño | [`docs/E01_Documento_diseno.pdf`](docs/E01_Documento_diseno.pdf) |
| E02 | ERD | [`docs/erd/ERD_SCPC.pdf`](docs/erd/ERD_SCPC.pdf) · [`docs/erd/ERD_SCPC.drawio`](docs/erd/ERD_SCPC.drawio) |
| E03 | Esquema relacional | Integrado en E01 |
| E04 | Diccionario de datos | Integrado en E01 |
| E05 | Script de creación | [`sql/01_create.sql`](sql/01_create.sql) |
| E06 | Script de inserción | [`sql/02_insert.sql`](sql/02_insert.sql) |
| E07 | Script de pruebas | [`sql/03_test.sql`](sql/03_test.sql) |
| E08 | Código fuente Java + Swing | [`scpc-app/`](scpc-app/) |
| E09 | Documentación técnica | Este `README.md` |
| E10 | Evidencias de pruebas funcionales | [`evidencias/E10_pruebas_funcionales.md`](evidencias/E10_pruebas_funcionales.md) |
| E11 | Evidencias de los tres informes | [`evidencias/E11_informes.md`](evidencias/E11_informes.md) |

## Requisitos

- PostgreSQL 16 o superior
- Java 17 o superior
- Maven (IntelliJ IDEA)

## Instalación y ejecución

1. Crear la base de datos:

   ```sql
   CREATE DATABASE scpc WITH ENCODING 'UTF8' TEMPLATE template0;
   ```

2. Conectado a `scpc`, ejecutar en orden `sql/01_create.sql`, `sql/02_insert.sql` y `sql/03_test.sql`.

3. Configurar la conexión en `scpc-app/src/main/resources/db.properties`:

   ```properties
   db.url=jdbc:postgresql://localhost:5432/scpc?currentSchema=scpc
   db.usuario=TU_USUARIO
   db.contrasena=TU_CONTRASEÑA
   ```

4. Abrir la carpeta `scpc-app` en IntelliJ IDEA y ejecutar `mx.unison.scpc.Main`.
