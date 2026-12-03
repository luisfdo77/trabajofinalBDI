package mx.unison.scpc;

import mx.unison.scpc.datos.Tabla;
import mx.unison.scpc.servicio.CatalogoServicio;
import mx.unison.scpc.servicio.InformesServicio;
import mx.unison.scpc.servicio.ProcesosServicio;
import mx.unison.scpc.servicio.ProcesosServicio.*;

import java.time.LocalDate;
import java.util.*;

public class PruebaConsola {
    public static void main(String[] args) throws Exception {
        CatalogoServicio cat = new CatalogoServicio();
        ProcesosServicio pro = new ProcesosServicio();
        InformesServicio inf = new InformesServicio();

        System.out.println("=== CRUD: cliente ===");
        cat.insertar(Tabla.CLIENTE, Map.of("nombre", "Nissan", "activo", true));
        Object[] ult = cat.listar(Tabla.CLIENTE).filas().get(cat.listar(Tabla.CLIENTE).filas().size() - 1);
        System.out.println("Creado:      " + Arrays.toString(ult));
        Map<String, Object> clave = Map.of("id_cliente", ult[0]);
        cat.actualizar(Tabla.CLIENTE, clave, Map.of("nombre", "Nissan Mexicana", "activo", true));
        System.out.println("Actualizado: " + cat.obtener(Tabla.CLIENTE, clave));
        cat.eliminar(Tabla.CLIENTE, clave);
        System.out.println("Eliminado. Clientes: " + cat.listar(Tabla.CLIENTE).filas().size());
        try {
            cat.eliminar(Tabla.CLIENTE, Map.of("id_cliente", 1));
        } catch (java.sql.SQLException e) {
            System.out.println("Eliminar Ford -> " + CatalogoServicio.mensajeAmigable(e, true).replace("\n", " "));
        }

        System.out.println("\n=== Proceso 1: programar orden ===");
        String folio = "OP-PRUEBA-" + (System.currentTimeMillis() % 100000);
        int idOrden = pro.programarOrden(folio, 4, LocalDate.now(),
                List.of(new Renglon(14, 100), new Renglon(15, 100)));
        System.out.println("Orden creada id=" + idOrden + " (" + folio + ") con 2 renglones");

        System.out.println("\n=== Proceso 2: capturar producción ===");
        int idReg = pro.capturarProduccion(idOrden, 1, LocalDate.now(), "10278", 15, "Prueba",
                List.of(new Renglon(14, 48), new Renglon(15, 50)),
                List.of(new RenglonScrap(14, 7, "ENSAMBLE", 2, null), new RenglonScrap(5, 6, "ENSAMBLE", 1, "Inserto despegado")));
        System.out.println("Reporte creado id=" + idReg + "; estatus de la orden: "
                + CatalogoServicio.consultar("SELECT estatus FROM orden_produccion WHERE id_orden = ?", idOrden).filas().get(0)[0]);

        System.out.println("\n=== Proceso 2 con error (debe hacer ROLLBACK) ===");
        int antes = contar("registro_produccion");
        try {
            pro.capturarProduccion(idOrden, 2, LocalDate.now(), "10278", 0, null,
                    List.of(new Renglon(14, 40)),
                    List.of(new RenglonScrap(14, 7, "ENSAMBLE", 0, null)));
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage().split("\n")[0]);
        }
        System.out.println("Reportes antes: " + antes + " / después: " + contar("registro_produccion") + " (no quedó nada a medias)");

        System.out.println("\n=== Proceso 3: inspección ===");
        int idInsp = pro.registrarInspeccion(idReg, "10402", 20, "RETENIDA", "Prueba",
                List.of(new RenglonDefecto(7, 1), new RenglonDefecto(8, 2)));
        System.out.println("Inspección creada id=" + idInsp);
        try {
            pro.registrarInspeccion(idReg, "10402", 5, "RECHAZADA", null, List.of(new RenglonDefecto(7, 9)));
        } catch (ReglaNegocioException e) {
            System.out.println("Regla de negocio: " + e.getMessage());
        }

        System.out.println("\n=== Cierre de la orden ===");
        pro.cambiarEstatusOrden(idOrden, "CERRADA");
        System.out.println(CatalogoServicio.consultar("SELECT folio, estatus, fecha_cierre FROM orden_produccion WHERE id_orden = ?", idOrden).filas()
                .stream().map(Arrays::toString).toList());

        LocalDate d1 = LocalDate.of(2026, 11, 1), d2 = LocalDate.of(2026, 12, 31);
        imprimir("Informe 1: avance de órdenes (EN_PROCESO)", inf.avanceOrdenes(d1, d2, "EN_PROCESO"));
        imprimir("Informe 2: scrap", inf.scrap(d1, d2));
        imprimir("Informe 3: Pareto de defectos (todos los clientes)", inf.paretoDefectos(d1, d2, null));
        imprimir("Informe 3: Pareto de defectos (solo Ford)", inf.paretoDefectos(d1, d2, 1));
    }

    private static int contar(String tabla) throws Exception {
        return ((Number) CatalogoServicio.consultar("SELECT count(*) FROM " + tabla).filas().get(0)[0]).intValue();
    }

    private static void imprimir(String titulo, CatalogoServicio.Resultado r) {
        System.out.println("\n=== " + titulo + " ===");
        System.out.println(String.join(" | ", r.columnas()));
        r.filas().stream().limit(12).forEach(f -> System.out.println(Arrays.toString(f)));
        if (r.filas().size() > 12) System.out.println("... (" + r.filas().size() + " renglones)");
    }
}
