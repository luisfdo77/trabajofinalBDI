package mx.unison.scpc;

import mx.unison.scpc.datos.Conexion;
import mx.unison.scpc.ui.VentanaPrincipal;

import javax.swing.*;
import java.sql.Connection;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel((LookAndFeel) Class.forName("com.formdev.flatlaf.FlatLightLaf").getDeclaredConstructor().newInstance());
        } catch (Exception e) {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        }

        SwingUtilities.invokeLater(() -> {
            try (Connection cn = Conexion.abrir()) {
                new VentanaPrincipal().setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "No se pudo conectar a PostgreSQL:\n" + e.getMessage()
                                + "\n\nRevise que PostgreSQL esté encendido, que exista la base de datos «scpc»\n"
                                + "y que el usuario y la contraseña de src/main/resources/db.properties sean correctos.",
                        "SCPC · Error de conexión", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
