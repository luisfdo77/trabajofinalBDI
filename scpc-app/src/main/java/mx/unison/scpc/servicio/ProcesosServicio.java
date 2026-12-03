package mx.unison.scpc.servicio;

import mx.unison.scpc.datos.Conexion;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;

public class ProcesosServicio {
    public record Renglon(int idProducto, int cantidad) { }

    public record RenglonScrap(int idProducto, int idDefecto, String subproceso, int cantidad, String comentarios) { }

    public record RenglonDefecto(int idDefecto, int cantidad) { }

    public static class ReglaNegocioException extends Exception {
        public ReglaNegocioException(String m) { super(m); }
    }

    @FunctionalInterface
    private interface Trabajo<T> { T ejecutar(Connection cn) throws Exception; }

    private <T> T enTransaccion(Trabajo<T> trabajo) throws Exception {
        try (Connection cn = Conexion.abrir()) {
            cn.setAutoCommit(false);
            try {
                T r = trabajo.ejecutar(cn);
                cn.commit();
                return r;
            } catch (Exception e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public int programarOrden(String folio, int idLinea, LocalDate fecha, List<Renglon> renglones) throws Exception {
        if (folio == null || folio.isBlank()) throw new ReglaNegocioException("Capture el folio de la orden.");
        if (renglones.isEmpty()) throw new ReglaNegocioException("Agregue al menos un número de parte a la orden.");
        return enTransaccion(cn -> {
            String estatus = unValor(cn, "SELECT estatus FROM linea_produccion WHERE id_linea = ?", idLinea);
            if (!"ACTIVA".equals(estatus))
                throw new ReglaNegocioException("La línea no está activa (estatus: " + estatus + ").");

            int idOrden;
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO orden_produccion (folio, id_linea, fecha_programada) VALUES (?, ?, ?) RETURNING id_orden")) {
                ps.setString(1, folio.trim());
                ps.setInt(2, idLinea);
                ps.setObject(3, fecha);
                try (ResultSet rs = ps.executeQuery()) { rs.next(); idOrden = rs.getInt(1); }
            }

            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO detalle_orden (id_orden, id_producto, cantidad_planeada) VALUES (?, ?, ?)")) {
                for (Renglon r : renglones) {
                    ps.setInt(1, idOrden); ps.setInt(2, r.idProducto()); ps.setInt(3, r.cantidad());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            return idOrden;
        });
    }

    public void cambiarEstatusOrden(int idOrden, String nuevo) throws Exception {
        enTransaccion(cn -> {
            String actual = unValor(cn, "SELECT estatus FROM orden_produccion WHERE id_orden = ? FOR UPDATE", idOrden);
            if ("CERRADA".equals(nuevo) && !"EN_PROCESO".equals(actual))
                throw new ReglaNegocioException("Solo se pueden cerrar órdenes EN_PROCESO (estatus actual: " + actual + ").");
            if ("CANCELADA".equals(nuevo) && !"PLANEADA".equals(actual))
                throw new ReglaNegocioException("Solo se pueden cancelar órdenes PLANEADAS (estatus actual: " + actual + ").");
            String sql = "CERRADA".equals(nuevo)
                    ? "UPDATE orden_produccion SET estatus = 'CERRADA', fecha_cierre = GREATEST(CURRENT_DATE, fecha_programada) WHERE id_orden = ?"
                    : "UPDATE orden_produccion SET estatus = 'CANCELADA' WHERE id_orden = ?";
            try (PreparedStatement ps = cn.prepareStatement(sql)) { ps.setInt(1, idOrden); ps.executeUpdate(); }
            return null;
        });
    }

    public int capturarProduccion(int idOrden, int turno, LocalDate fecha, String supervisor, int tiempoMuerto,
                                  String comentarios, List<Renglon> buenas, List<RenglonScrap> scrap) throws Exception {
        if (buenas.stream().allMatch(r -> r.cantidad() == 0) && scrap.isEmpty())
            throw new ReglaNegocioException("Capture piezas buenas o scrap.");
        return enTransaccion(cn -> {
            String estatus = unValor(cn, "SELECT estatus FROM orden_produccion WHERE id_orden = ? FOR UPDATE", idOrden);
            if (!"PLANEADA".equals(estatus) && !"EN_PROCESO".equals(estatus))
                throw new ReglaNegocioException("La orden está " + estatus + "; no admite captura.");
            String puesto = unValor(cn, "SELECT puesto FROM empleado WHERE num_empleado = ? AND activo", supervisor);
            if (!"SUPERVISOR".equals(puesto))
                throw new ReglaNegocioException("Solo un supervisor activo puede capturar el reporte.");

            for (RenglonScrap s : scrap) {
                String tipo = unValor(cn, "SELECT tipo FROM producto WHERE id_producto = ?", s.idProducto());
                if ("END_ITEM".equals(tipo) && !"ENSAMBLE".equals(s.subproceso()))
                    throw new ReglaNegocioException("El scrap de un end item se registra por ensamble completo (subproceso ENSAMBLE).");
            }

            int idRegistro;
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO registro_produccion (id_orden, id_supervisor, turno, fecha, tiempo_muerto_min, comentarios) "
                            + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id_registro")) {
                ps.setInt(1, idOrden); ps.setString(2, supervisor); ps.setInt(3, turno);
                ps.setObject(4, fecha); ps.setInt(5, tiempoMuerto);
                ps.setString(6, comentarios == null || comentarios.isBlank() ? null : comentarios);
                try (ResultSet rs = ps.executeQuery()) { rs.next(); idRegistro = rs.getInt(1); }
            }

            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO detalle_produccion (id_registro, id_producto, piezas_buenas) VALUES (?, ?, ?)")) {
                for (Renglon r : buenas) {
                    ps.setInt(1, idRegistro); ps.setInt(2, r.idProducto()); ps.setInt(3, r.cantidad()); ps.addBatch();
                }
                ps.executeBatch();
            }

            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO scrap (id_registro, id_producto, id_defecto, subproceso, cantidad, comentarios) VALUES (?, ?, ?, ?, ?, ?)")) {
                for (RenglonScrap s : scrap) {
                    ps.setInt(1, idRegistro); ps.setInt(2, s.idProducto()); ps.setInt(3, s.idDefecto());
                    ps.setString(4, s.subproceso()); ps.setInt(5, s.cantidad());
                    ps.setString(6, s.comentarios() == null || s.comentarios().isBlank() ? null : s.comentarios());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE orden_produccion SET estatus = 'EN_PROCESO' WHERE id_orden = ? AND estatus = 'PLANEADA'")) {
                ps.setInt(1, idOrden); ps.executeUpdate();
            }
            return idRegistro;
        });
    }

    public int registrarInspeccion(int idRegistro, String inspector, int muestra, String resultado,
                                   String observaciones, List<RenglonDefecto> defectos) throws Exception {
        int total = defectos.stream().mapToInt(RenglonDefecto::cantidad).sum();
        if (total > muestra)
            throw new ReglaNegocioException("La suma de piezas con defecto (" + total + ") excede la muestra (" + muestra + ").");
        if (!"APROBADA".equals(resultado) && defectos.isEmpty())
            throw new ReglaNegocioException("Una inspección " + resultado + " debe indicar al menos un defecto.");
        return enTransaccion(cn -> {
            String puesto = unValor(cn, "SELECT puesto FROM empleado WHERE num_empleado = ? AND activo", inspector);
            if (!"INSPECTOR".equals(puesto))
                throw new ReglaNegocioException("Solo un inspector activo puede registrar inspecciones.");
            int idInspeccion;
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO inspeccion (id_registro, id_inspector, piezas_inspeccionadas, resultado, observaciones) "
                            + "VALUES (?, ?, ?, ?, ?) RETURNING id_inspeccion")) {
                ps.setInt(1, idRegistro); ps.setString(2, inspector); ps.setInt(3, muestra); ps.setString(4, resultado);
                ps.setString(5, observaciones == null || observaciones.isBlank() ? null : observaciones);
                try (ResultSet rs = ps.executeQuery()) { rs.next(); idInspeccion = rs.getInt(1); }
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO detalle_defecto (id_inspeccion, id_defecto, cantidad) VALUES (?, ?, ?)")) {
                for (RenglonDefecto d : defectos) {
                    ps.setInt(1, idInspeccion); ps.setInt(2, d.idDefecto()); ps.setInt(3, d.cantidad()); ps.addBatch();
                }
                ps.executeBatch();
            }
            return idInspeccion;
        });
    }

    private static String unValor(Connection cn, String sql, Object param) throws SQLException, ReglaNegocioException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ReglaNegocioException("No se encontró el registro indicado.");
                return rs.getString(1);
            }
        }
    }
}
