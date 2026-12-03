package mx.unison.scpc.servicio;

import mx.unison.scpc.servicio.CatalogoServicio.Resultado;

import java.sql.SQLException;
import java.time.LocalDate;

public class InformesServicio {
    public Resultado avanceOrdenes(LocalDate desde, LocalDate hasta, String estatus) throws SQLException {
        String sql = """
            SELECT o.folio AS "Orden", l.codigo AS "Línea", o.estatus AS "Estatus",
                   o.fecha_programada AS "Programada", p.numero_parte AS "Número de parte", p.descripcion AS "Descripción",
                   d.cantidad_planeada AS "Planeado",
                   COALESCE(pr.buenas, 0) AS "Producido",
                   ROUND(100.0 * COALESCE(pr.buenas, 0) / d.cantidad_planeada, 1) AS "% cumplimiento"
            FROM orden_produccion o
            JOIN linea_produccion l USING (id_linea)
            JOIN detalle_orden d USING (id_orden)
            JOIN producto p USING (id_producto)
            LEFT JOIN (SELECT r.id_orden, dp.id_producto, SUM(dp.piezas_buenas) AS buenas
                       FROM registro_produccion r JOIN detalle_produccion dp USING (id_registro)
                       GROUP BY r.id_orden, dp.id_producto) pr
                   ON pr.id_orden = o.id_orden AND pr.id_producto = d.id_producto
            WHERE o.fecha_programada BETWEEN ? AND ?
              AND (? = 'TODAS' OR o.estatus = ?)
            ORDER BY o.fecha_programada, o.folio, p.numero_parte
            """;
        return CatalogoServicio.consultar(sql, desde, hasta, estatus, estatus);
    }

    public Resultado scrap(LocalDate desde, LocalDate hasta) throws SQLException {
        String sql = """
            WITH prod AS (   -- piezas buenas por línea en el periodo
                SELECT o.id_linea, SUM(dp.piezas_buenas) AS buenas
                FROM registro_produccion r JOIN orden_produccion o USING (id_orden)
                JOIN detalle_produccion dp USING (id_registro)
                WHERE r.fecha BETWEEN ? AND ? GROUP BY o.id_linea),
            scr AS (         -- scrap por línea, subproceso y defecto en el periodo
                SELECT o.id_linea, s.subproceso, s.id_defecto, SUM(s.cantidad) AS piezas
                FROM scrap s JOIN registro_produccion r USING (id_registro) JOIN orden_produccion o USING (id_orden)
                WHERE r.fecha BETWEEN ? AND ? GROUP BY o.id_linea, s.subproceso, s.id_defecto),
            tot AS (SELECT id_linea, SUM(piezas) AS scrap_linea FROM scr GROUP BY id_linea)
            SELECT l.codigo AS "Línea", scr.subproceso AS "Subproceso", t.codigo || ' ' || t.descripcion AS "Defecto",
                   scr.piezas AS "Piezas scrap",
                   ROUND(100.0 * scr.piezas / (COALESCE(prod.buenas, 0) + tot.scrap_linea), 2) AS "% scrap de la línea"
            FROM scr
            JOIN linea_produccion l USING (id_linea)
            JOIN tipo_defecto t USING (id_defecto)
            JOIN tot USING (id_linea)
            LEFT JOIN prod USING (id_linea)
            ORDER BY l.codigo, scr.piezas DESC
            """;
        return CatalogoServicio.consultar(sql, desde, hasta, desde, hasta);
    }

    public Resultado paretoDefectos(LocalDate desde, LocalDate hasta, Integer idCliente) throws SQLException {
        String sql = """
            WITH d AS (
                SELECT t.codigo, t.descripcion, t.categoria, t.severidad, SUM(dd.cantidad) AS piezas
                FROM detalle_defecto dd
                JOIN inspeccion i USING (id_inspeccion)
                JOIN tipo_defecto t USING (id_defecto)
                JOIN registro_produccion r ON r.id_registro = i.id_registro
                WHERE i.fecha_hora::date BETWEEN ? AND ?
                  AND (CAST(? AS INTEGER) IS NULL OR EXISTS (
                        SELECT 1 FROM detalle_orden x JOIN producto p USING (id_producto)
                        WHERE x.id_orden = r.id_orden AND p.id_cliente = CAST(? AS INTEGER)))
                GROUP BY t.codigo, t.descripcion, t.categoria, t.severidad)
            SELECT codigo AS "Código", descripcion AS "Defecto", categoria AS "Categoría", severidad AS "Severidad",
                   piezas AS "Piezas",
                   ROUND(100.0 * piezas / SUM(piezas) OVER (), 1) AS "%",
                   ROUND(100.0 * SUM(piezas) OVER (ORDER BY piezas DESC, codigo) / SUM(piezas) OVER (), 1) AS "% acumulado"
            FROM d
            ORDER BY piezas DESC, codigo
            """;
        return CatalogoServicio.consultar(sql, desde, hasta, idCliente, idCliente);
    }
}
