package mx.unison.scpc.ui;

import mx.unison.scpc.datos.Opcion;
import mx.unison.scpc.datos.Tabla;
import mx.unison.scpc.datos.Tabla.Campo;
import mx.unison.scpc.servicio.CatalogoServicio;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;

public class PanelCatalogo extends JPanel {
    private final Tabla tabla;
    private final CatalogoServicio servicio = new CatalogoServicio();
    private final JTable jtable = Ui.tabla();
    private final JLabel lblTotal = new JLabel();

    public PanelCatalogo(Tabla tabla) {
        super(new BorderLayout(6, 6));
        this.tabla = tabla;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton bNuevo = new JButton("Nuevo"), bEditar = new JButton("Editar"),
                bEliminar = new JButton("Eliminar"), bRefrescar = new JButton("Actualizar lista");
        bNuevo.addActionListener(e -> abrirFormulario(null));
        bEditar.addActionListener(e -> editarSeleccionado());
        bEliminar.addActionListener(e -> eliminarSeleccionado());
        bRefrescar.addActionListener(e -> cargar());

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        barra.add(bNuevo); barra.add(bEditar); barra.add(bEliminar); barra.add(bRefrescar); barra.add(lblTotal);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ui.titulo(tabla.titulo()), BorderLayout.NORTH);
        norte.add(barra, BorderLayout.CENTER);
        add(norte, BorderLayout.NORTH);
        add(new JScrollPane(jtable), BorderLayout.CENTER);

        jtable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) editarSeleccionado(); }
        });
        cargar();
    }

    public void cargar() {
        try {
            CatalogoServicio.Resultado r = servicio.listar(tabla);
            jtable.setModel(Ui.modelo(r));
            lblTotal.setText("   " + r.filas().size() + " registros");
        } catch (Exception e) {
            Ui.error(this, e);
        }
    }

    private Map<String, Object> claveSeleccionada() {
        int vista = jtable.getSelectedRow();
        if (vista < 0) { JOptionPane.showMessageDialog(this, "Seleccione un registro de la lista."); return null; }
        int fila = jtable.convertRowIndexToModel(vista);
        Map<String, Object> clave = new LinkedHashMap<>();
        int[] pos = tabla.posicionesClave();
        List<Campo> claves = tabla.claves();
        for (int i = 0; i < claves.size(); i++) clave.put(claves.get(i).columna(), jtable.getModel().getValueAt(fila, pos[i]));
        return clave;
    }

    private void editarSeleccionado() {
        Map<String, Object> clave = claveSeleccionada();
        if (clave != null) abrirFormulario(clave);
    }

    private void eliminarSeleccionado() {
        Map<String, Object> clave = claveSeleccionada();
        if (clave == null) return;
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar el registro " + clave.values() + "?", "Confirmar",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try {
            servicio.eliminar(tabla, clave);
            cargar();
            Ui.ok(this, "Registro eliminado.");
        } catch (Exception e) {
            Ui.error(this, e, tabla.tieneBajaLogica());
        }
    }

    private void abrirFormulario(Map<String, Object> clave) {
        boolean nuevo = clave == null;
        Map<String, Object> actuales = new HashMap<>();
        try {
            if (!nuevo) actuales = servicio.obtener(tabla, clave);
        } catch (Exception e) { Ui.error(this, e); return; }

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = Ui.gbc();
        Map<Campo, JComponent> controles = new LinkedHashMap<>();
        int y = 0;
        for (Campo c : tabla.campos()) {
            if (c.auto() && nuevo) continue;
            JComponent ctl;
            Object v = actuales.get(c.columna());
            try {
                ctl = switch (c.tipo()) {
                    case BOOLEANO -> { JCheckBox ch = new JCheckBox(); ch.setSelected(nuevo || Boolean.TRUE.equals(v)); yield ch; }
                    case LISTA -> { JComboBox<String> cb = new JComboBox<>(c.lista().toArray(new String[0])); if (v != null) cb.setSelectedItem(v); yield cb; }
                    case FK -> {
                        List<Opcion> ops = new ArrayList<>();
                        if (!c.requerido()) ops.add(new Opcion(null, "(ninguno)"));
                        ops.addAll(CatalogoServicio.opciones(c.consultaFk()));
                        JComboBox<Opcion> cb = Ui.combo(ops);
                        for (Opcion o : ops) if (Objects.equals(o.valor(), v)) cb.setSelectedItem(o);
                        yield cb;
                    }
                    default -> new JTextField(v == null ? "" : v.toString(), 28);
                };
            } catch (Exception e) { Ui.error(this, e); return; }

            if ((c.pk() && !nuevo) || c.auto()) ctl.setEnabled(false);
            controles.put(c, ctl);
            Ui.fila(form, g, y++, c.etiqueta() + (c.requerido() ? " *" : "") + ":", ctl);
        }

        while (true) {
            int r = JOptionPane.showConfirmDialog(this, form, (nuevo ? "Nuevo — " : "Editar — ") + tabla.titulo(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return;
            try {
                Map<String, Object> valores = leer(controles);
                if (nuevo) servicio.insertar(tabla, valores); else servicio.actualizar(tabla, clave, valores);
                cargar();
                Ui.ok(this, nuevo ? "Registro creado." : "Registro actualizado.");
                return;
            } catch (Exception e) {
                Ui.error(this, e, tabla.tieneBajaLogica());
            }
        }
    }

    private static Map<String, Object> leer(Map<Campo, JComponent> controles) {
        Map<String, Object> valores = new HashMap<>();
        for (var e : controles.entrySet()) {
            Campo c = e.getKey();
            Object v;
            if (e.getValue() instanceof JCheckBox ch) v = ch.isSelected();
            else if (e.getValue() instanceof JComboBox<?> cb) v = cb.getSelectedItem() instanceof Opcion o ? o.valor() : cb.getSelectedItem();
            else {
                String s = ((JTextField) e.getValue()).getText().trim();
                if (s.isEmpty()) v = null;
                else try {
                    v = switch (c.tipo()) {
                        case ENTERO -> Integer.parseInt(s);
                        case DECIMAL -> new BigDecimal(s);
                        default -> s;
                    };
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("«" + c.etiqueta() + "» debe ser numérico.");
                }
            }
            if (v == null && c.requerido() && !c.auto()) throw new IllegalArgumentException("«" + c.etiqueta() + "» es obligatorio.");
            valores.put(c.columna(), v);
        }
        return valores;
    }
}
