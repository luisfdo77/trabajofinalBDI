package mx.unison.scpc.ui;

import mx.unison.scpc.datos.Opcion;
import mx.unison.scpc.servicio.CatalogoServicio;
import mx.unison.scpc.servicio.ProcesosServicio;
import mx.unison.scpc.servicio.ProcesosServicio.RenglonDefecto;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class PanelInspeccion extends JPanel {
    private final ProcesosServicio procesos = new ProcesosServicio();
    private final JComboBox<Opcion> cbRegistro = Ui.combo(List.of());
    private final JComboBox<Opcion> cbInspector = Ui.combo(List.of());
    private final JTextField txtMuestra = new JTextField("20", 5);
    private final JComboBox<String> cbResultado = new JComboBox<>(new String[]{"APROBADA", "RECHAZADA", "RETENIDA"});
    private final JTextField txtObs = new JTextField(30);
    private final JComboBox<Opcion> cbDefecto = Ui.combo(List.of());
    private final JTextField txtCant = new JTextField(5);
    private final DefaultTableModel defectos = new DefaultTableModel(new Object[]{"ID", "Defecto", "Piezas"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tablaInspecciones = Ui.tabla();

    public PanelInspeccion() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = Ui.gbc();
        Ui.fila(form, g, 0, "Reporte de producción *:", cbRegistro);
        Ui.fila(form, g, 1, "Inspector *:", cbInspector);
        Ui.fila(form, g, 2, "Piezas inspeccionadas (muestra) *:", txtMuestra);
        Ui.fila(form, g, 3, "Resultado *:", cbResultado);
        Ui.fila(form, g, 4, "Observaciones:", txtObs);

        JPanel add = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        JButton bAgregar = new JButton("Agregar defecto"), bQuitar = new JButton("Quitar");
        add.add(new JLabel("Defecto:")); add.add(cbDefecto); add.add(new JLabel("Piezas:")); add.add(txtCant);
        add.add(bAgregar); add.add(bQuitar);
        JTable tDef = Ui.tabla();
        tDef.setModel(defectos);
        JScrollPane sp = new JScrollPane(tDef);
        sp.setPreferredSize(new Dimension(400, 110));

        JButton bGuardar = new JButton("Guardar inspección (una sola transacción)");
        bGuardar.setFont(bGuardar.getFont().deriveFont(Font.BOLD));

        JPanel arriba = new JPanel(new BorderLayout(4, 4));
        JPanel n = new JPanel(new BorderLayout());
        n.add(Ui.titulo("Proceso 3 · Inspección de calidad"), BorderLayout.NORTH);
        n.add(Ui.ayuda("La inspección y sus defectos se guardan juntos. Reglas: la suma de piezas con defecto no puede exceder la muestra, "
                + "y una inspección RECHAZADA o RETENIDA debe indicar al menos un defecto."), BorderLayout.CENTER);
        n.add(form, BorderLayout.SOUTH);
        arriba.add(n, BorderLayout.NORTH);
        JPanel c = new JPanel(new BorderLayout(4, 4));
        c.setBorder(BorderFactory.createTitledBorder("Defectos encontrados"));
        c.add(add, BorderLayout.NORTH); c.add(sp, BorderLayout.CENTER);
        JPanel pg = new JPanel(new FlowLayout(FlowLayout.RIGHT)); pg.add(bGuardar);
        c.add(pg, BorderLayout.SOUTH);
        arriba.add(c, BorderLayout.CENTER);

        JPanel abajo = new JPanel(new BorderLayout());
        abajo.add(Ui.titulo("Últimas inspecciones"), BorderLayout.NORTH);
        abajo.add(new JScrollPane(tablaInspecciones), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, arriba, abajo);
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);

        bAgregar.addActionListener(e -> agregar());
        bQuitar.addActionListener(e -> { int r = tDef.getSelectedRow(); if (r >= 0) defectos.removeRow(tDef.convertRowIndexToModel(r)); });
        bGuardar.addActionListener(e -> guardar());
        cargar();
    }

    public void cargar() {
        try {
            Ui.recargar(cbRegistro, CatalogoServicio.opciones("""
                    SELECT r.id_registro, '#' || r.id_registro || ' · ' || o.folio || ' · ' || l.codigo || ' · ' || r.fecha || ' · turno ' || r.turno
                    FROM registro_produccion r JOIN orden_produccion o USING (id_orden) JOIN linea_produccion l USING (id_linea)
                    ORDER BY r.fecha DESC, r.turno DESC, r.id_registro DESC LIMIT 60"""));
            Ui.recargar(cbInspector, CatalogoServicio.opciones(
                    "SELECT num_empleado, num_empleado || ' - ' || nombre FROM empleado WHERE activo AND puesto = 'INSPECTOR' ORDER BY nombre"));
            Ui.recargar(cbDefecto, CatalogoServicio.opciones(
                    "SELECT id_defecto, codigo || ' ' || descripcion FROM tipo_defecto WHERE activo ORDER BY codigo"));
            tablaInspecciones.setModel(Ui.modelo(CatalogoServicio.consultar("""
                    SELECT i.id_inspeccion AS "ID", to_char(i.fecha_hora, 'YYYY-MM-DD HH24:MI') AS "Fecha y hora", o.folio AS "Orden",
                           r.turno AS "Turno", e.nombre AS "Inspector", i.piezas_inspeccionadas AS "Muestra", i.resultado AS "Resultado",
                           COALESCE((SELECT sum(cantidad) FROM detalle_defecto d WHERE d.id_inspeccion = i.id_inspeccion), 0) AS "Piezas con defecto"
                    FROM inspeccion i JOIN registro_produccion r USING (id_registro) JOIN orden_produccion o USING (id_orden)
                    JOIN empleado e ON e.num_empleado = i.id_inspector
                    ORDER BY i.fecha_hora DESC LIMIT 100""")));
        } catch (Exception e) { Ui.error(this, e); }
    }

    private void agregar() {
        try {
            Opcion d = (Opcion) cbDefecto.getSelectedItem();
            if (d == null) return;
            int n = Ui.entero(txtCant, "Piezas");
            if (n <= 0) throw new IllegalArgumentException("Las piezas con defecto deben ser mayores a cero.");
            for (int i = 0; i < defectos.getRowCount(); i++)
                if (defectos.getValueAt(i, 0).equals(d.valor())) throw new IllegalArgumentException("Ese defecto ya está en la lista.");
            defectos.addRow(new Object[]{d.valor(), d.texto(), n});
            txtCant.setText("");
        } catch (IllegalArgumentException ex) { Ui.error(this, ex); }
    }

    private void guardar() {
        try {
            Object reg = Ui.valor(cbRegistro), insp = Ui.valor(cbInspector);
            if (reg == null || insp == null) throw new IllegalArgumentException("Seleccione el reporte y el inspector.");
            List<RenglonDefecto> lista = new ArrayList<>();
            for (int i = 0; i < defectos.getRowCount(); i++)
                lista.add(new RenglonDefecto((Integer) defectos.getValueAt(i, 0), (Integer) defectos.getValueAt(i, 2)));
            int id = procesos.registrarInspeccion((Integer) reg, (String) insp, Ui.entero(txtMuestra, "Muestra"),
                    (String) cbResultado.getSelectedItem(), txtObs.getText(), lista);
            Ui.ok(this, "Inspección guardada (id " + id + ").");
            defectos.setRowCount(0); txtObs.setText("");
            cargar();
        } catch (Exception ex) { Ui.error(this, ex); }
    }
}
