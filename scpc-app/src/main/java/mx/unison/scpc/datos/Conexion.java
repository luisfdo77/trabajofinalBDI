package mx.unison.scpc.datos;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class Conexion {
    private static final Properties CONFIG = new Properties();

    static {
        try (InputStream in = Conexion.class.getResourceAsStream("/db.properties")) {
            if (in == null) throw new IllegalStateException("No se encontró db.properties");
            CONFIG.load(in);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }

        for (String k : new String[]{"db.url", "db.usuario", "db.contrasena"}) {
            String v = System.getProperty(k);
            if (v != null) CONFIG.setProperty(k, v);
        }
    }

    private Conexion() { }

    public static Connection abrir() throws SQLException {
        return DriverManager.getConnection(
                CONFIG.getProperty("db.url"),
                CONFIG.getProperty("db.usuario"),
                CONFIG.getProperty("db.contrasena"));
    }

    public static String url() { return CONFIG.getProperty("db.url"); }
}
