package mx.unison.scpc.ui;

import mx.unison.scpc.datos.Opcion;
import mx.unison.scpc.servicio.CatalogoServicio;
import mx.unison.scpc.servicio.ProcesosServicio;
import mx.unison.scpc.servicio.ProcesosServicio.Renglon;
import mx.unison.scpc.servicio.ProcesosServicio.RenglonScrap;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PanelCaptura extends JPanel {
    private final ProcesosServicio procesos = new ProcesosServicio();
    private final JComboBox<Opcion> cbOrden = Ui.combo(List.of());
    private final JTextField txtFecha = new JTextField(LocalDate.now().toString(), 10);
    private final JComboBox<Integer> cbTurno = new JComboBox<>(new Integer[]{1, 2, 3});
    private final JComboBox<Opcion> cbSupervisor = Ui.combo(List.of());
    private final JTextField txtTiempo = new JTextField("0", 5);
    private final JTextField txtComentarios = new JTextField(30);

    private final DefaultTableModel buenas = new DefaultTableModel(new Object[]{"ID", "Número de parte", "Descripción", "Planeado", "Piezas buenas"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c == 4; }
        @Override public Class<?> getColumnClass(int c) { return c == 0 || c >= 3 ? Integer.class : String.class; }
    };
    private final JComboBox<Opcion> cbPiezaScrap = Ui.combo(List.of());
    private final JComboBox<Opcion> cbDefecto = Ui.combo(List.of());
    private final JComboBox<String> cbSubproceso = new JComboBox<>(new String[]{"INYECCION", "LAMINADO", "ENSAMBLE", "EMPAQUE"});
    private final JTextField txtCantScrap = new JTextField(5);
    private final DefaultTableModel scrap = new DefaultTableModel(new Object[]{"ID pieza", "Pieza", "ID defecto", "Defecto", "Subproceso", "Cantidad"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public PanelCaptura() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel enc = new JPanel(new GridBagLayout());
        GridBagConstraints g = Ui.gbc();
        Ui.fila(enc, g, 0, "Orden (planeada o en proceso) *:", cbOrden);
        Ui.fila(enc, g, 1, "Fecha (aaaa-mm-dd) *:", txtFecha);
        Ui.fila(enc, g, 2, "Turno *:", cbTurno);
        Ui.fila(enc, g, 3, "Supervisor *:", cbSupervisor);
        Ui.fila(enc, g, 4, "Tiempo muerto (min):", txtTiempo);
        Ui.fila(enc, g, 5, "Comentarios:", txtComentarios);

        JPanel norte = new JPanel(new BorderLayout());
        norte.add(Ui.titulo("Proceso 2 · Captura de producción por turno"), BorderLayout.NORTH);
        norte.add(Ui.ayuda("Seleccione la orden, capture las piezas buenas de cada número de parte (doble clic en la celda) y agregue el scrap. "
                + "El reporte, las piezas buenas, el scrap y el cambio de la orden a EN_PROCESO se guardan en una sola transacción."), BorderLayout.CENTER);
        norte.add(enc, BorderLayout.SOUTH);

        JTable tBuenas = Ui.tabla();
        tBuenas.setModel(buenas);
        JPanel pBuenas = new JPanel(new BorderLayout());
        pBuenas.setBorder(BorderFactory.createTitledBorder("Piezas buenas por número de parte"));
        pBuenas.add(new JScrollPane(tBuenas));

        JPanel addScrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        JButton bAgregar = new JButton("Agregar"), bQuitar = new JButton("Quitar");
        addScrap.add(new JLabel("Pieza:")); addScrap.add(cbPiezaScrap);
        addScrap.add(new JLabel("Defecto:")); addScrap.add(cbDefecto);
        addScrap.add(new JLabel("Subproceso:")); addScrap.add(cbSubproceso);
        addScrap.add(new JLabel("Cant.:")); addScrap.add(txtCantScrap); addScrap.add(bAgregar); addScrap.add(bQuitar);
        JTable tScrap = Ui.tabla();
        tScrap.setModel(scrap);
        JPanel pScrap = new JPanel(new BorderLayout(4, 4));
        pScrap.setBorder(BorderFactory.createTitledBorder("Scrap (end item = ensamble completo; número L = componente y subproceso)"));
        pScrap.add(addScrap, BorderLayout.NORTH);
        pScrap.add(new JScrollPane(tScrap), BorderLayout.CENTER);

        JSplitPane centro = new JSplitPane(JSplitPane.VERTICAL_SPLIT, pBuenas, pScrap);
        centro.setResizeWeight(0.5);

        JButton bGuardar = new JButton("Guardar reporte del turno (una sola transacción)");
        bGuardar.setFont(bGuardar.getFont().deriveFont(Font.BOLD));
        JButton bRefrescar = new JButton("Actualizar listas");
        JPanel sur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sur.add(bRefrescar); sur.add(bGuardar);

        add(norte, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        add(sur, BorderLayout.SOUTH);

        cbOrden.addActionListener(e -> cargarOrden());
        bAgregar.addActionListener(e -> agregarScrap());
        bQuitar.addActionListener(e -> { int r = tScrap.getSelectedRow(); if (r >= 0) scrap.removeRow(tScrap.convertRowIndexToModel(r)); });
        bGuardar.addActionListener(e -> guardar(tBuenas));
        bRefrescar.addActionListener(e -> cargar());
        cargar();
    }

    public void cargar() {
        try {
            Ui.recargar(cbOrden, CatalogoServicio.opciones("""
                    SELECT o.id_orden, o.folio || ' · ' || l.codigo || ' · ' || o.estatus
                    FROM orden_produccion o JOIN linea_produccion l USING (id_linea)
                    WHERE o.estatus IN ('PLANEADA', 'EN_PROCESO') ORDER BY o.fecha_programada, o.folio"""));
            Ui.recargar(cbSupervisor, CatalogoServicio.opciones(
                    "SELECT num_empleado, num_empleado || ' - ' || nombre FROM empleado WHERE activo AND puesto = 'SUPERVISOR' ORDER BY nombre"));
            Ui.recargar(cbDefecto, CatalogoServicio.opciones(
                    "SELECT id_defecto, codigo || ' ' || descripcion FROM tipo_defecto WHERE activo ORDER BY codigo"));
            cargarOrden();
        } catch (Exception e) { Ui.error(this, e); }
    }

    private void cargarOrden() {
        buenas.setRowCount(0);
        scrap.setRowCount(0);
        Object id = Ui.valor(cbOrden);
        if (id == null) { Ui.recargar(cbPiezaScrap, List.of()); return; }
        try {
            for (Object[] f : CatalogoServicio.consultar("""
                    SELECT p.id_producto, p.numero_parte, p.descripcion, d.cantidad_planeada
                    FROM detalle_orden d JOIN producto p USING (id_producto) WHERE d.id_orden = ? ORDER BY p.numero_parte""", id).filas())
                buenas.addRow(new Object[]{f[0], f[1], f[2], f[3], 0});
            Ui.recargar(cbPiezaScrap, CatalogoServicio.opciones("""
                    SELECT p.id_producto, p.numero_parte || ' - ' || p.descripcion || CASE WHEN p.tipo = 'END_ITEM' THEN ' (end item)' ELSE '' END
                    FROM producto p
                    WHERE p.id_producto IN (SELECT id_producto FROM detalle_orden WHERE id_orden = ?)
                       OR p.id_producto IN (SELECT lm.id_componente FROM lista_materiales lm
                                            JOIN detalle_orden d ON d.id_producto = lm.id_ensamble WHERE d.id_orden = ?)
                    ORDER BY p.tipo DESC, p.numero_parte""", id, id));

            Object area = CatalogoServicio.consultar(
                    "SELECT l.area FROM orden_produccion o JOIN linea_produccion l USING (id_linea) WHERE o.id_orden = ?", id).filas().get(0)[0];
            cbSubproceso.setSelectedItem(area);
        } catch (Exception e) { Ui.error(this, e); }
    }

    private void agregarScrap() {
        try {
            Opcion p = (Opcion) cbPiezaScrap.getSelectedItem(), d = (Opcion) cbDefecto.getSelectedItem();
            if (p == null || d == null) throw new IllegalArgumentException("Seleccione la pieza y el defecto.");
            int cant = Ui.entero(txtCantScrap, "Cantidad de scrap");
            if (cant <= 0) throw new IllegalArgumentException("La cantidad de scrap debe ser mayor a cero.");
            scrap.addRow(new Object[]{p.valor(), p.texto(), d.valor(), d.texto(), cbSubproceso.getSelectedItem(), cant});
            txtCantScrap.setText("");
        } catch (IllegalArgumentException ex) { Ui.error(this, ex); }
    }

    private void guardar(JTable tBuenas) {
        if (tBuenas.isEditing()) tBuenas.getCellEditor().stopCellEditing();
        try {
            Object orden = Ui.valor(cbOrden), sup = Ui.valor(cbSupervisor);
            if (orden == null || sup == null) throw new IllegalArgumentException("Seleccione la orden y el supervisor.");
            List<Renglon> lb = new ArrayList<>();
            for (int i = 0; i < buenas.getRowCount(); i++) {
                Object v = buenas.getValueAt(i, 4);
                int n = v == null ? 0 : ((Number) v).intValue();
                if (n < 0) throw new IllegalArgumentException("Las piezas buenas no pueden ser negativas.");
                lb.add(new Renglon((Integer) buenas.getValueAt(i, 0), n));
            }
            List<RenglonScrap> ls = new ArrayList<>();
            for (int i = 0; i < scrap.getRowCount(); i++)
                ls.add(new RenglonScrap((Integer) scrap.getValueAt(i, 0), (Integer) scrap.getValueAt(i, 2),
                        (String) scrap.getValueAt(i, 4), (Integer) scrap.getValueAt(i, 5), null));
            int id = procesos.capturarProduccion((Integer) orden, (Integer) cbTurno.getSelectedItem(), Ui.fecha(txtFecha),
                    (String) sup, Ui.entero(txtTiempo, "Tiempo muerto"), txtComentarios.getText(), lb, ls);
            Ui.ok(this, "Reporte de producción guardado (id " + id + ").\nPiezas buenas: "
                    + lb.stream().mapToInt(Renglon::cantidad).sum() + " · Scrap: " + ls.stream().mapToInt(RenglonScrap::cantidad).sum());
            txtComentarios.setText(""); txtTiempo.setText("0");
            cargar();
        } catch (Exception ex) { Ui.error(this, ex); }
    }
}
