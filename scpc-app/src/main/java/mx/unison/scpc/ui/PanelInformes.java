package mx.unison.scpc.ui;

import mx.unison.scpc.datos.Opcion;
import mx.unison.scpc.servicio.CatalogoServicio;
import mx.unison.scpc.servicio.CatalogoServicio.Resultado;
import mx.unison.scpc.servicio.InformesServicio;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PanelInformes extends JPanel {
    private static final String[] INFORMES = {
            "1. Avance de órdenes (planeado vs. producido)",
            "2. Scrap por línea, subproceso y defecto",
            "3. Pareto de defectos de inspección"};

    private final InformesServicio informes = new InformesServicio();
    private final JComboBox<String> cbInforme = new JComboBox<>(INFORMES);
    private final JTextField txtDesde = new JTextField(LocalDate.now().withDayOfMonth(1).minusMonths(1).toString(), 10);
    private final JTextField txtHasta = new JTextField(LocalDate.now().plusDays(30).toString(), 10);
    private final JComboBox<String> cbEstatus = new JComboBox<>(new String[]{"TODAS", "PLANEADA", "EN_PROCESO", "CERRADA", "CANCELADA"});
    private final JComboBox<Opcion> cbCliente = Ui.combo(List.of());
    private final JLabel lblTitulo = Ui.titulo(" ");
    private final JLabel lblResumen = new JLabel(" ");
    private final JTable tabla = Ui.tabla();
    private final JLabel lblEstatus = new JLabel("Estatus de orden:"), lblCliente = new JLabel("Cliente:");

    public PanelInformes() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filtros.add(new JLabel("Informe:")); filtros.add(cbInforme);
        filtros.add(new JLabel("Desde:")); filtros.add(txtDesde);
        filtros.add(new JLabel("Hasta:")); filtros.add(txtHasta);
        filtros.add(lblEstatus); filtros.add(cbEstatus);
        filtros.add(lblCliente); filtros.add(cbCliente);
        JButton bGenerar = new JButton("Generar"), bImprimir = new JButton("Imprimir / Guardar PDF"), bCsv = new JButton("Exportar CSV");
        bGenerar.setFont(bGenerar.getFont().deriveFont(Font.BOLD));
        filtros.add(bGenerar); filtros.add(bImprimir); filtros.add(bCsv);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ui.titulo("Informes"), BorderLayout.NORTH);
        norte.add(filtros, BorderLayout.CENTER);
        JPanel cab = new JPanel(new BorderLayout());
        cab.add(lblTitulo, BorderLayout.NORTH);
        cab.add(lblResumen, BorderLayout.SOUTH);
        norte.add(cab, BorderLayout.SOUTH);

        add(norte, BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        cbInforme.addActionListener(e -> ajustarFiltros());
        bGenerar.addActionListener(e -> generar());
        bImprimir.addActionListener(e -> imprimir());
        bCsv.addActionListener(e -> exportarCsv());
        cargar();
        ajustarFiltros();
    }

    public void cargar() {
        try {
            List<Opcion> cl = new ArrayList<>();
            cl.add(new Opcion(null, "(todos)"));
            cl.addAll(CatalogoServicio.opciones("SELECT id_cliente, nombre FROM cliente ORDER BY nombre"));
            Ui.recargar(cbCliente, cl);
        } catch (Exception e) { Ui.error(this, e); }
    }

    private void ajustarFiltros() {
        int i = cbInforme.getSelectedIndex();
        lblEstatus.setVisible(i == 0); cbEstatus.setVisible(i == 0);
        lblCliente.setVisible(i == 2); cbCliente.setVisible(i == 2);
        revalidate();
    }

    private void generar() {
        try {
            LocalDate d = Ui.fecha(txtDesde), h = Ui.fecha(txtHasta);
            if (h.isBefore(d)) throw new IllegalArgumentException("La fecha «Hasta» no puede ser anterior a «Desde».");
            int i = cbInforme.getSelectedIndex();
            Resultado r = switch (i) {
                case 0 -> informes.avanceOrdenes(d, h, (String) cbEstatus.getSelectedItem());
                case 1 -> informes.scrap(d, h);
                default -> informes.paretoDefectos(d, h, (Integer) Ui.valor(cbCliente));
            };
            tabla.setModel(Ui.modelo(r));
            lblTitulo.setText(INFORMES[i] + "  ·  del " + d + " al " + h);
            lblResumen.setText(resumen(i, r));
        } catch (Exception e) { Ui.error(this, e); }
    }

    private static String resumen(int i, Resultado r) {
        if (r.filas().isEmpty()) return "Sin datos para los filtros seleccionados.";
        return switch (i) {
            case 0 -> {
                long plan = r.filas().stream().mapToLong(f -> ((Number) f[6]).longValue()).sum();
                long prod = r.filas().stream().mapToLong(f -> ((Number) f[7]).longValue()).sum();
                yield String.format("Total planeado: %,d · Total producido: %,d · Cumplimiento global: %.1f %%", plan, prod, plan == 0 ? 0 : 100.0 * prod / plan);
            }
            case 1 -> String.format("Total de piezas de scrap: %,d en %d combinaciones línea / subproceso / defecto",
                    r.filas().stream().mapToLong(f -> ((Number) f[3]).longValue()).sum(), r.filas().size());
            default -> {
                long tot = r.filas().stream().mapToLong(f -> ((Number) f[4]).longValue()).sum();
                Object[] top = r.filas().get(0);
                yield String.format("Total de piezas con defecto: %,d · Defecto principal: %s %s (%s %%)", tot, top[0], top[1], ((BigDecimal) top[5]).toPlainString());
            }
        };
    }

    private void imprimir() {
        if (tabla.getRowCount() == 0) { JOptionPane.showMessageDialog(this, "Primero genere el informe."); return; }
        try {
            String titulo = "SCPC - " + lblTitulo.getText().replace("'", "''");
            String pie = "Generado " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "  -  Página {0}";
            tabla.print(JTable.PrintMode.FIT_WIDTH, new MessageFormat(titulo), new MessageFormat(pie));
        } catch (Exception e) { Ui.error(this, e); }
    }

    private void exportarCsv() {
        if (tabla.getRowCount() == 0) { JOptionPane.showMessageDialog(this, "Primero genere el informe."); return; }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("informe_scpc_" + (cbInforme.getSelectedIndex() + 1) + ".csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile(), StandardCharsets.UTF_8)) {
            w.print('\uFEFF');
            List<String> cols = new ArrayList<>();
            for (int c = 0; c < tabla.getColumnCount(); c++) cols.add(csv(tabla.getColumnName(c)));
            w.println(String.join(",", cols));
            for (int r = 0; r < tabla.getRowCount(); r++) {
                List<String> vals = new ArrayList<>();
                for (int c = 0; c < tabla.getColumnCount(); c++) vals.add(csv(tabla.getValueAt(r, c)));
                w.println(String.join(",", vals));
            }
            Ui.ok(this, "Informe exportado a:\n" + fc.getSelectedFile().getAbsolutePath());
        } catch (Exception e) { Ui.error(this, e); }
    }

    private static String csv(Object v) {
        String s = v == null ? "" : v.toString();
        return s.contains(",") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
