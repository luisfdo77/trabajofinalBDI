package mx.unison.scpc.servicio;

import mx.unison.scpc.datos.Conexion;
import mx.unison.scpc.datos.Opcion;
import mx.unison.scpc.datos.Tabla;
import mx.unison.scpc.datos.Tabla.Campo;

import java.sql.*;
import java.util.*;

public class CatalogoServicio {
    public record Resultado(List<String> columnas, List<Object[]> filas) { }

    public Resultado listar(Tabla t) throws SQLException {
        return consultar(t.consultaListado());
    }

    public static Resultado consultar(String sql, Object... params) throws SQLException {
        try (Connection cn = Conexion.abrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                List<String> cols = new ArrayList<>();
                for (int i = 1; i <= md.getColumnCount(); i++) cols.add(md.getColumnLabel(i));
                List<Object[]> filas = new ArrayList<>();
                while (rs.next()) {
                    Object[] f = new Object[cols.size()];
                    for (int i = 0; i < f.length; i++) f[i] = rs.getObject(i + 1);
                    filas.add(f);
                }
                return new Resultado(cols, filas);
            }
        }
    }

    public static List<Opcion> opciones(String sql, Object... params) throws SQLException {
        List<Opcion> lista = new ArrayList<>();
        for (Object[] f : consultar(sql, params).filas()) lista.add(new Opcion(f[0], String.valueOf(f[1])));
        return lista;
    }

    public Map<String, Object> obtener(Tabla t, Map<String, Object> clave) throws SQLException {
        String sql = "SELECT * FROM " + t.nombre() + " WHERE " + where(t);
        try (Connection cn = Conexion.abrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            int i = 1;
            for (Campo c : t.claves()) ps.setObject(i++, clave.get(c.columna()));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("El registro ya no existe.");
                Map<String, Object> fila = new LinkedHashMap<>();
                for (Campo c : t.campos()) fila.put(c.columna(), rs.getObject(c.columna()));
                return fila;
            }
        }
    }

    public void insertar(Tabla t, Map<String, Object> valores) throws SQLException {
        List<Campo> cols = t.campos().stream().filter(c -> !c.auto()).toList();
        String sql = "INSERT INTO " + t.nombre() + " (" + String.join(", ", cols.stream().map(Campo::columna).toList())
                + ") VALUES (" + String.join(", ", Collections.nCopies(cols.size(), "?")) + ")";
        ejecutar(sql, cols.stream().map(c -> valores.get(c.columna())).toArray());
    }

    public void actualizar(Tabla t, Map<String, Object> clave, Map<String, Object> valores) throws SQLException {
        List<Campo> cols = t.campos().stream().filter(c -> !c.pk()).toList();
        String sql = "UPDATE " + t.nombre() + " SET " + String.join(", ", cols.stream().map(c -> c.columna() + " = ?").toList())
                + " WHERE " + where(t);
        List<Object> p = new ArrayList<>();
        cols.forEach(c -> p.add(valores.get(c.columna())));
        t.claves().forEach(c -> p.add(clave.get(c.columna())));
        ejecutar(sql, p.toArray());
    }

    public void eliminar(Tabla t, Map<String, Object> clave) throws SQLException {
        ejecutar("DELETE FROM " + t.nombre() + " WHERE " + where(t), t.claves().stream().map(c -> clave.get(c.columna())).toArray());
    }

    private static String where(Tabla t) {
        return String.join(" AND ", t.claves().stream().map(c -> c.columna() + " = ?").toList());
    }

    private static void ejecutar(String sql, Object[] params) throws SQLException {
        try (Connection cn = Conexion.abrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }

    public static String mensajeAmigable(SQLException e, boolean tieneBajaLogica) {
        String estado = e.getSQLState() == null ? "" : e.getSQLState();
        String detalle = e.getMessage() == null ? "" : e.getMessage().split("\n")[0];
        return switch (estado) {
            case "23503", "23001" -> detalle.contains("update or delete")
                    ? "No se puede eliminar porque tiene registros relacionados (historial)."
                      + (tieneBajaLogica ? "\nUse la baja lógica: edítelo y desmarque «Activo» o cambie el estatus." : "")
                    : "El valor seleccionado no existe en la tabla relacionada.";
            case "23505" -> "Ya existe un registro con ese valor (debe ser único).\n" + detalle;
            case "23514" -> "El valor no cumple una regla de la base de datos (CHECK).\n" + detalle;
            case "23502" -> "Falta capturar un dato obligatorio.\n" + detalle;
            default -> detalle;
        };
    }
}
