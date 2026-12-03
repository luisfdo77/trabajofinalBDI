package mx.unison.scpc.ui;

import mx.unison.scpc.datos.Opcion;
import mx.unison.scpc.servicio.CatalogoServicio;
import mx.unison.scpc.servicio.ProcesosServicio.ReglaNegocioException;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class Ui {
    private Ui() { }

    public static final Color AZUL = new Color(0x1F4E79);

    public static void error(Component padre, Exception e, boolean tieneBajaLogica) {
        String msg;
        if (e instanceof ReglaNegocioException || e instanceof IllegalArgumentException) {
            msg = e.getMessage();
        } else if (e instanceof SQLException sql) {
            SQLException real = sql.getNextException() != null ? sql.getNextException() : sql;
            msg = CatalogoServicio.mensajeAmigable(real, tieneBajaLogica);
            if ("08001".equals(real.getSQLState()) || "28P01".equals(real.getSQLState()))
                msg = "No se pudo conectar a PostgreSQL. Revise que el servidor esté encendido y los datos de db.properties.\n" + real.getMessage();
        } else {
            msg = e.getMessage() == null ? e.toString() : e.getMessage();
        }
        JOptionPane.showMessageDialog(padre, msg + "\n\nLa operación no se guardó.", "No se pudo completar la operación", JOptionPane.ERROR_MESSAGE);
    }

    public static void error(Component padre, Exception e) { error(padre, e, false); }

    public static void ok(Component padre, String msg) {
        JOptionPane.showMessageDialog(padre, msg, "Operación exitosa", JOptionPane.INFORMATION_MESSAGE);
    }

    public static DefaultTableModel modelo(CatalogoServicio.Resultado r) {
        DefaultTableModel m = new DefaultTableModel(r.columnas().toArray(), 0) {
            @Override public boolean isCellEditable(int f, int c) { return false; }
            @Override public Class<?> getColumnClass(int c) {
                for (int i = 0; i < getRowCount(); i++) if (getValueAt(i, c) != null) return getValueAt(i, c).getClass();
                return Object.class;
            }
        };
        r.filas().forEach(m::addRow);
        return m;
    }

    public static JTable tabla() {
        JTable t = new JTable();
        t.setRowHeight(24);
        t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setFont(t.getTableHeader().getFont().deriveFont(Font.BOLD));
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(tb, v, sel, foc, row, col);
                setHorizontalAlignment(v instanceof Number ? RIGHT : LEFT);
                if (!sel) c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF2F6FA));
                return c;
            }
        };
        t.setDefaultRenderer(Object.class, r);
        t.setDefaultRenderer(Number.class, r);
        t.setDefaultRenderer(Integer.class, r);
        t.setDefaultRenderer(Long.class, r);
        t.setDefaultRenderer(BigDecimal.class, r);
        return t;
    }

    public static JComboBox<Opcion> combo(List<Opcion> opciones) {
        JComboBox<Opcion> cb = new JComboBox<>(opciones.toArray(new Opcion[0]));
        cb.setMaximumRowCount(15);
        return cb;
    }

    public static void recargar(JComboBox<Opcion> cb, List<Opcion> opciones) {
        cb.setModel(new DefaultComboBoxModel<>(opciones.toArray(new Opcion[0])));
    }

    public static Object valor(JComboBox<Opcion> cb) {
        Opcion o = (Opcion) cb.getSelectedItem();
        return o == null ? null : o.valor();
    }

    public static int entero(JTextField f, String nombre) {
        try { return Integer.parseInt(f.getText().trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("«" + nombre + "» debe ser un número entero."); }
    }

    public static LocalDate fecha(JTextField f) {
        try { return LocalDate.parse(f.getText().trim()); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException("La fecha debe tener el formato aaaa-mm-dd (ejemplo: 2026-12-02)."); }
    }

    public static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 16f));
        l.setForeground(AZUL);
        l.setBorder(BorderFactory.createEmptyBorder(4, 2, 8, 2));
        return l;
    }

    public static JLabel ayuda(String texto) {
        JLabel l = new JLabel("<html>" + texto + "</html>");
        l.setForeground(Color.DARK_GRAY);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 8, 2));
        return l;
    }

    public static void fila(JPanel p, GridBagConstraints g, int y, String etiqueta, JComponent control) {
        g.gridy = y; g.gridx = 0; g.weightx = 0; g.fill = GridBagConstraints.NONE; g.anchor = GridBagConstraints.LINE_END;
        p.add(new JLabel(etiqueta), g);
        g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.anchor = GridBagConstraints.LINE_START;
        p.add(control, g);
    }

    public static GridBagConstraints gbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        return g;
    }
}
