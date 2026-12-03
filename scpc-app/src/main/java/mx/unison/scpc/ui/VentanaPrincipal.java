package mx.unison.scpc.ui;

import mx.unison.scpc.datos.Conexion;
import mx.unison.scpc.datos.Tabla;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class VentanaPrincipal extends JFrame {
    private final List<PanelCatalogo> catalogos = new ArrayList<>();

    public VentanaPrincipal() {
        super("SCPC · Sistema de Control de Producción y Calidad");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 800);
        setLocationRelativeTo(null);

        JTabbedPane tabsCat = new JTabbedPane(JTabbedPane.LEFT);
        for (Tabla t : Tabla.CATALOGOS) {
            PanelCatalogo p = new PanelCatalogo(t);
            catalogos.add(p);
            tabsCat.addTab(t.titulo().replaceAll(" \\(.*\\)", ""), p);
        }

        PanelOrdenes ordenes = new PanelOrdenes();
        PanelCaptura captura = new PanelCaptura();
        PanelInspeccion inspeccion = new PanelInspeccion();
        PanelInformes informes = new PanelInformes();

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Catálogos", tabsCat);
        tabs.addTab("1 · Órdenes de producción", ordenes);
        tabs.addTab("2 · Captura de producción", captura);
        tabs.addTab("3 · Inspección de calidad", inspeccion);
        tabs.addTab("Informes", informes);
        tabs.setFont(tabs.getFont().deriveFont(Font.BOLD, 13f));

        tabs.addChangeListener(e -> {
            Component c = tabs.getSelectedComponent();
            if (c == ordenes) ordenes.cargar();
            else if (c == captura) captura.cargar();
            else if (c == inspeccion) inspeccion.cargar();
            else if (c == informes) informes.cargar();
            else catalogos.forEach(PanelCatalogo::cargar);
        });

        JLabel barra = new JLabel("  Conectado a: " + Conexion.url() + "   ·   Universidad de Sonora · Base de Datos I");
        barra.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        barra.setForeground(Color.DARK_GRAY);

        JLabel encabezado = new JLabel("  SCPC  ·  Control de Producción y Calidad");
        encabezado.setOpaque(true);
        encabezado.setBackground(Ui.AZUL);
        encabezado.setForeground(Color.WHITE);
        encabezado.setFont(encabezado.getFont().deriveFont(Font.BOLD, 18f));
        encabezado.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));

        add(encabezado, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        add(barra, BorderLayout.SOUTH);
    }
}
