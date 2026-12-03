package mx.unison.scpc.ui;

import mx.unison.scpc.datos.Opcion;
import mx.unison.scpc.servicio.CatalogoServicio;
import mx.unison.scpc.servicio.ProcesosServicio;
import mx.unison.scpc.servicio.ProcesosServicio.Renglon;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PanelOrdenes extends JPanel {
    private final ProcesosServicio procesos = new ProcesosServicio();
    private final JTextField txtFolio = new JTextField(14);
    private final JComboBox<Opcion> cbLinea = Ui.combo(List.of());
    private final JTextField txtFecha = new JTextField(LocalDate.now().toString(), 10);
    private final JComboBox<Opcion> cbProducto = Ui.combo(List.of());
    private final JTextField txtCantidad = new JTextField(6);
    private final DefaultTableModel renglones = new DefaultTableModel(new Object[]{"ID", "Número de parte", "Cantidad planeada"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tablaOrdenes = Ui.tabla();

    public PanelOrdenes() {
        super(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = Ui.gbc();
        Ui.fila(form, g, 0, "Folio *:", txtFolio);
        Ui.fila(form, g, 1, "Línea (activas) *:", cbLinea);
        Ui.fila(form, g, 2, "Fecha programada (aaaa-mm-dd) *:", txtFecha);

        JPanel agregar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton bAgregar = new JButton("Agregar renglón"), bQuitar = new JButton("Quitar renglón");
        agregar.add(new JLabel("Número de parte:")); agregar.add(cbProducto);
        agregar.add(new JLabel("Cantidad:")); agregar.add(txtCantidad); agregar.add(bAgregar); agregar.add(bQuitar);
        JTable tRenglones = Ui.tabla();
        tRenglones.setModel(renglones);
        JScrollPane spR = new JScrollPane(tRenglones);
        spR.setPreferredSize(new Dimension(500, 130));

        JButton bGuardar = new JButton("Guardar orden (una sola transacción)");
        bGuardar.setFont(bGuardar.getFont().deriveFont(Font.BOLD));

        JPanel izq = new JPanel(new BorderLayout(4, 4));
        JPanel arriba = new JPanel(new BorderLayout());
        arriba.add(Ui.titulo("Proceso 1 · Programación de órdenes de producción"), BorderLayout.NORTH);
        arriba.add(Ui.ayuda("Capture el encabezado y uno o varios números de parte (en ensamble JIT una orden incluye varios end items). "
                + "Al guardar, la orden y todos sus renglones se insertan en una sola transacción: si algo falla, no se guarda nada."), BorderLayout.CENTER);
        arriba.add(form, BorderLayout.SOUTH);
        izq.add(arriba, BorderLayout.NORTH);
        JPanel centro = new JPanel(new BorderLayout(4, 4));
        centro.add(agregar, BorderLayout.NORTH);
        centro.add(spR, BorderLayout.CENTER);
        JPanel pg = new JPanel(new FlowLayout(FlowLayout.RIGHT)); pg.add(bGuardar);
        centro.add(pg, BorderLayout.SOUTH);
        izq.add(centro, BorderLayout.CENTER);

        JPanel der = new JPanel(new BorderLayout(4, 4));
        JButton bCerrar = new JButton("Cerrar orden"), bCancelar = new JButton("Cancelar orden"), bRefrescar = new JButton("Actualizar");
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        acciones.add(bCerrar); acciones.add(bCancelar); acciones.add(bRefrescar);
        JPanel dn = new JPanel(new BorderLayout());
        dn.add(Ui.titulo("Órdenes de producción"), BorderLayout.NORTH);
        dn.add(acciones, BorderLayout.CENTER);
        der.add(dn, BorderLayout.NORTH);
        der.add(new JScrollPane(tablaOrdenes), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, izq, der);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);

        bAgregar.addActionListener(e -> agregarRenglon());
        bQuitar.addActionListener(e -> { int r = tRenglones.getSelectedRow(); if (r >= 0) renglones.removeRow(tRenglones.convertRowIndexToModel(r)); });
        bGuardar.addActionListener(e -> guardar());
        bCerrar.addActionListener(e -> cambiarEstatus("CERRADA"));
        bCancelar.addActionListener(e -> cambiarEstatus("CANCELADA"));
        bRefrescar.addActionListener(e -> cargar());
        cargar();
    }

    public void cargar() {
        try {
            Ui.recargar(cbLinea, CatalogoServicio.opciones(
                    "SELECT id_linea, codigo || ' - ' || nombre FROM linea_produccion WHERE estatus = 'ACTIVA' ORDER BY codigo"));
            Ui.recargar(cbProducto, CatalogoServicio.opciones(
                    "SELECT id_producto, numero_parte || ' - ' || descripcion FROM producto WHERE activo ORDER BY tipo DESC, numero_parte"));
            tablaOrdenes.setModel(Ui.modelo(CatalogoServicio.consultar("""
                    SELECT o.id_orden AS "ID", o.folio AS "Folio", l.codigo AS "Línea", o.fecha_programada AS "Programada",
                           o.estatus AS "Estatus", o.fecha_cierre AS "Cierre",
                           (SELECT count(*) FROM detalle_orden d WHERE d.id_orden = o.id_orden) AS "Renglones",
                           (SELECT sum(cantidad_planeada) FROM detalle_orden d WHERE d.id_orden = o.id_orden) AS "Piezas planeadas"
                    FROM orden_produccion o JOIN linea_produccion l USING (id_linea)
                    ORDER BY o.fecha_programada DESC, o.folio DESC""")));
        } catch (Exception e) { Ui.error(this, e); }
    }

    private void agregarRenglon() {
        try {
            Opcion p = (Opcion) cbProducto.getSelectedItem();
            if (p == null) return;
            int cant = Ui.entero(txtCantidad, "Cantidad");
            if (cant <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
            for (int i = 0; i < renglones.getRowCount(); i++)
                if (renglones.getValueAt(i, 0).equals(p.valor())) throw new IllegalArgumentException("Ese número de parte ya está en la orden.");
            renglones.addRow(new Object[]{p.valor(), p.texto(), cant});
            txtCantidad.setText("");
        } catch (IllegalArgumentException ex) { Ui.error(this, ex); }
    }

    private void guardar() {
        try {
            List<Renglon> lista = new ArrayList<>();
            for (int i = 0; i < renglones.getRowCount(); i++)
                lista.add(new Renglon((Integer) renglones.getValueAt(i, 0), (Integer) renglones.getValueAt(i, 2)));
            Object linea = Ui.valor(cbLinea);
            if (linea == null) throw new IllegalArgumentException("Seleccione una línea.");
            int id = procesos.programarOrden(txtFolio.getText(), (Integer) linea, Ui.fecha(txtFecha), lista);
            Ui.ok(this, "Orden " + txtFolio.getText().trim() + " guardada (id " + id + ") con " + lista.size() + " renglones.");
            txtFolio.setText("");
            renglones.setRowCount(0);
            cargar();
        } catch (Exception ex) { Ui.error(this, ex); }
    }

    private void cambiarEstatus(String nuevo) {
        int v = tablaOrdenes.getSelectedRow();
        if (v < 0) { JOptionPane.showMessageDialog(this, "Seleccione una orden de la lista."); return; }
        int fila = tablaOrdenes.convertRowIndexToModel(v);
        int id = ((Number) tablaOrdenes.getModel().getValueAt(fila, 0)).intValue();
        String folio = String.valueOf(tablaOrdenes.getModel().getValueAt(fila, 1));
        if (JOptionPane.showConfirmDialog(this, "¿Cambiar la orden " + folio + " a " + nuevo + "?", "Confirmar",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            procesos.cambiarEstatusOrden(id, nuevo);
            cargar();
            Ui.ok(this, "Orden " + folio + " ahora está " + nuevo + ".");
        } catch (Exception ex) { Ui.error(this, ex); }
    }
}
