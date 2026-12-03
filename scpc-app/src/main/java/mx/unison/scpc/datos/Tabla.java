package mx.unison.scpc.datos;

import java.util.Arrays;
import java.util.List;

public record Tabla(String nombre, String titulo, String consultaListado, List<Campo> campos, int... posClave) {
    public int[] posicionesClave() { return posClave.length == 0 ? new int[]{0} : posClave; }

    public enum Tipo { TEXTO, ENTERO, DECIMAL, BOOLEANO, LISTA, FK }

    public record Campo(String columna, String etiqueta, Tipo tipo, boolean pk, boolean auto,
                        boolean requerido, String... valores) {
        public List<String> lista() { return Arrays.asList(valores); }
        public String consultaFk() { return valores.length > 0 ? valores[0] : null; }
    }

    public List<Campo> claves() { return campos.stream().filter(Campo::pk).toList(); }

    public boolean tieneBajaLogica() {
        return campos.stream().anyMatch(c -> c.columna().equals("activo") || c.columna().equals("estatus"));
    }

    private static Campo c(String col, String et, Tipo t, boolean req, String... v) { return new Campo(col, et, t, false, false, req, v); }
    private static Campo id(String col, String et) { return new Campo(col, et, Tipo.ENTERO, true, true, true); }

    public static final Tabla CLIENTE = new Tabla("cliente", "Clientes (OEM)",
            "SELECT id_cliente AS \"ID\", nombre AS \"Nombre\", CASE WHEN activo THEN 'Sí' ELSE 'No' END AS \"Activo\" FROM cliente ORDER BY id_cliente",
            List.of(id("id_cliente", "ID"),
                    c("nombre", "Nombre del OEM", Tipo.TEXTO, true),
                    c("activo", "Activo", Tipo.BOOLEANO, true)));

    public static final Tabla PRODUCTO = new Tabla("producto", "Números de parte",
            "SELECT p.id_producto AS \"ID\", p.numero_parte AS \"Número de parte\", p.tipo AS \"Tipo\", p.descripcion AS \"Descripción\", "
                    + "c.nombre AS \"Cliente\", p.peso_lb AS \"Peso (lb)\", p.piezas_por_contenedor AS \"Pzas/contenedor\", "
                    + "CASE WHEN p.activo THEN 'Sí' ELSE 'No' END AS \"Activo\" FROM producto p LEFT JOIN cliente c USING (id_cliente) ORDER BY p.id_producto",
            List.of(id("id_producto", "ID"),
                    c("numero_parte", "Número de parte", Tipo.TEXTO, true),
                    c("tipo", "Tipo", Tipo.LISTA, true, "NUMERO_L", "END_ITEM"),
                    c("descripcion", "Descripción", Tipo.TEXTO, true),
                    c("id_cliente", "Cliente (solo end items)", Tipo.FK, false, "SELECT id_cliente, nombre FROM cliente WHERE activo ORDER BY nombre"),
                    c("peso_lb", "Peso (lb)", Tipo.DECIMAL, false),
                    c("piezas_por_contenedor", "Piezas por contenedor", Tipo.ENTERO, false),
                    c("activo", "Activo", Tipo.BOOLEANO, true)));

    public static final Tabla LISTA_MATERIALES = new Tabla("lista_materiales", "Lista de materiales (end item → componentes L)",
            "SELECT lm.id_ensamble AS \"ID ensamble\", e.numero_parte AS \"End item\", lm.id_componente AS \"ID componente\", "
                    + "k.numero_parte AS \"Componente\", k.descripcion AS \"Descripción componente\", lm.cantidad AS \"Cantidad\" "
                    + "FROM lista_materiales lm JOIN producto e ON e.id_producto = lm.id_ensamble JOIN producto k ON k.id_producto = lm.id_componente "
                    + "ORDER BY lm.id_ensamble, lm.id_componente",
            List.of(new Campo("id_ensamble", "End item / ensamble", Tipo.FK, true, false, true,
                            "SELECT id_producto, numero_parte || ' - ' || descripcion FROM producto WHERE activo ORDER BY tipo DESC, numero_parte"),
                    new Campo("id_componente", "Componente", Tipo.FK, true, false, true,
                            "SELECT id_producto, numero_parte || ' - ' || descripcion FROM producto WHERE activo AND tipo = 'NUMERO_L' ORDER BY numero_parte"),
                    c("cantidad", "Cantidad", Tipo.ENTERO, true)), 0, 2);

    public static final Tabla MOLDE = new Tabla("molde", "Moldes",
            "SELECT id_molde AS \"ID\", codigo AS \"Código\", descripcion AS \"Descripción\", num_cavidades AS \"Cavidades\", estatus AS \"Estatus\" FROM molde ORDER BY id_molde",
            List.of(id("id_molde", "ID"),
                    c("codigo", "Código", Tipo.TEXTO, true),
                    c("descripcion", "Descripción", Tipo.TEXTO, true),
                    c("num_cavidades", "Número de cavidades", Tipo.ENTERO, true),
                    c("estatus", "Estatus", Tipo.LISTA, true, "ACTIVO", "MANTENIMIENTO", "BAJA")));

    public static final Tabla MOLDE_PRODUCTO = new Tabla("molde_producto", "Números de parte por molde",
            "SELECT mp.id_molde AS \"ID molde\", m.codigo AS \"Molde\", mp.id_producto AS \"ID producto\", p.numero_parte AS \"Número de parte\", "
                    + "p.descripcion AS \"Descripción\", mp.cavidades AS \"Cavidades\" FROM molde_producto mp JOIN molde m USING (id_molde) "
                    + "JOIN producto p USING (id_producto) ORDER BY mp.id_molde, mp.id_producto",
            List.of(new Campo("id_molde", "Molde", Tipo.FK, true, false, true, "SELECT id_molde, codigo || ' - ' || descripcion FROM molde ORDER BY codigo"),
                    new Campo("id_producto", "Número de parte", Tipo.FK, true, false, true,
                            "SELECT id_producto, numero_parte || ' - ' || descripcion FROM producto WHERE activo AND tipo = 'NUMERO_L' ORDER BY numero_parte"),
                    c("cavidades", "Cavidades", Tipo.ENTERO, true)), 0, 2);

    public static final Tabla LINEA = new Tabla("linea_produccion", "Líneas de producción",
            "SELECT id_linea AS \"ID\", codigo AS \"Código\", nombre AS \"Nombre\", area AS \"Área\", capacidad_hora AS \"Capacidad/hora\", estatus AS \"Estatus\" FROM linea_produccion ORDER BY id_linea",
            List.of(id("id_linea", "ID"),
                    c("codigo", "Código", Tipo.TEXTO, true),
                    c("nombre", "Nombre", Tipo.TEXTO, true),
                    c("area", "Área", Tipo.LISTA, true, "INYECCION", "LAMINADO", "ENSAMBLE", "EMPAQUE"),
                    c("capacidad_hora", "Capacidad por hora", Tipo.ENTERO, true),
                    c("estatus", "Estatus", Tipo.LISTA, true, "ACTIVA", "MANTENIMIENTO", "INACTIVA")));

    public static final Tabla EMPLEADO = new Tabla("empleado", "Empleados",
            "SELECT e.num_empleado AS \"Núm. empleado\", e.nombre AS \"Nombre\", e.puesto AS \"Puesto\", l.codigo AS \"Línea\", "
                    + "CASE WHEN e.activo THEN 'Sí' ELSE 'No' END AS \"Activo\" FROM empleado e LEFT JOIN linea_produccion l USING (id_linea) ORDER BY e.num_empleado",
            List.of(new Campo("num_empleado", "Número de empleado", Tipo.TEXTO, true, false, true),
                    c("nombre", "Nombre completo", Tipo.TEXTO, true),
                    c("puesto", "Puesto", Tipo.LISTA, true, "OPERADOR", "SUPERVISOR", "INSPECTOR", "INGENIERO"),
                    c("id_linea", "Línea asignada", Tipo.FK, false, "SELECT id_linea, codigo || ' - ' || nombre FROM linea_produccion ORDER BY codigo"),
                    c("activo", "Activo", Tipo.BOOLEANO, true)));

    public static final Tabla TIPO_DEFECTO = new Tabla("tipo_defecto", "Tipos de defecto",
            "SELECT id_defecto AS \"ID\", codigo AS \"Código\", descripcion AS \"Descripción\", categoria AS \"Categoría\", severidad AS \"Severidad\", "
                    + "CASE WHEN activo THEN 'Sí' ELSE 'No' END AS \"Activo\" FROM tipo_defecto ORDER BY id_defecto",
            List.of(id("id_defecto", "ID"),
                    c("codigo", "Código", Tipo.TEXTO, true),
                    c("descripcion", "Descripción", Tipo.TEXTO, true),
                    c("categoria", "Categoría", Tipo.LISTA, true, "DIMENSIONAL", "APARIENCIA", "FUNCIONAL", "MATERIAL"),
                    c("severidad", "Severidad", Tipo.LISTA, true, "MENOR", "MAYOR", "CRITICO"),
                    c("activo", "Activo", Tipo.BOOLEANO, true)));

    public static final List<Tabla> CATALOGOS = List.of(CLIENTE, PRODUCTO, LISTA_MATERIALES, MOLDE, MOLDE_PRODUCTO, LINEA, EMPLEADO, TIPO_DEFECTO);
}
