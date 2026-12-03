package pe.unheval.goldenbakery.datos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import pe.unheval.goldenbakery.modelo.Pago;
import pe.unheval.goldenbakery.modelo.Pedido;

/** Todas las operaciones con la tabla de pedidos (registrar, listar, modificar, eliminar, pagos). */
public class PedidoDAO {

    // ================= CONSULTAR =================

    /**
     * Lista los pedidos.
     * @param texto  busca por código, cliente o celular (vacío = todos)
     * @param estado filtra por estado ("Todos" = sin filtro)
     */
    public List<Pedido> listar(String texto, String estado) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM v_pedidos WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (texto != null && !texto.trim().isEmpty()) {
            sql.append(" AND (codigo LIKE ? OR cliente LIKE ? OR telefono LIKE ?)");
            String t = "%" + texto.trim() + "%";
            params.add(t);
            params.add(t);
            params.add(t);
        }
        if (estado != null && !"Todos".equals(estado)) {
            sql.append(" AND estado = ?");
            params.add(estado);
        }
        sql.append(" ORDER BY fecha_registro DESC");

        List<Pedido> lista = new ArrayList<>();
        try (Connection cn = Conexion.obtener();
             PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(leer(rs));
                }
            }
        }
        return lista;
    }

    public Pedido buscarPorId(int id) throws SQLException {
        try (Connection cn = Conexion.obtener();
             PreparedStatement ps = cn.prepareStatement("SELECT * FROM v_pedidos WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? leer(rs) : null;
            }
        }
    }

    private Pedido leer(ResultSet rs) throws SQLException {
        Pedido p = new Pedido();
        p.setId(rs.getInt("id"));
        p.setCodigo(rs.getString("codigo"));
        p.setCliente(rs.getString("cliente"));
        p.setTelefono(rs.getString("telefono"));
        p.setProductoId(rs.getInt("producto_id"));
        p.setProducto(rs.getString("producto"));
        p.setCantidad(rs.getInt("cantidad"));
        p.setPrecioUnitario(rs.getBigDecimal("precio_unitario"));
        p.setTotal(rs.getBigDecimal("total"));
        p.setMontoPagado(rs.getBigDecimal("monto_pagado"));
        p.setCelebracion(rs.getString("celebracion"));
        p.setTema(rs.getString("tema"));
        p.setMensaje(rs.getString("mensaje"));
        p.setFechaRegistro(rs.getTimestamp("fecha_registro").toLocalDateTime());
        p.setFechaEntrega(rs.getDate("fecha_entrega").toLocalDate());
        Time h = rs.getTime("hora_entrega");
        p.setHoraEntrega(h == null ? null : h.toLocalTime());
        p.setEstado(rs.getString("estado"));
        p.setOrigen(rs.getString("origen"));
        return p;
    }

    /** Totales para las tarjetas de resumen: {pedidos hoy, entregas pendientes, cobrado, por cobrar}. */
    public Object[] resumen() throws SQLException {
        String sql = "SELECT "
                + " (SELECT COUNT(*) FROM pedidos WHERE DATE(fecha_registro) = CURDATE()),"
                + " (SELECT COUNT(*) FROM pedidos WHERE estado NOT IN ('Entregado','Cancelado')),"
                + " (SELECT COALESCE(SUM(monto_pagado),0) FROM pedidos WHERE estado <> 'Cancelado'),"
                + " (SELECT COALESCE(SUM(saldo),0) FROM pedidos WHERE estado <> 'Cancelado')";
        try (Connection cn = Conexion.obtener();
             Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return new Object[]{rs.getInt(1), rs.getInt(2), rs.getBigDecimal(3), rs.getBigDecimal(4)};
        }
    }

    public List<Pago> listarPagos(int pedidoId) throws SQLException {
        List<Pago> lista = new ArrayList<>();
        String sql = "SELECT monto, metodo, fecha_pago FROM pagos WHERE pedido_id = ? ORDER BY fecha_pago";
        try (Connection cn = Conexion.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Pago(rs.getBigDecimal(1), rs.getString(2), rs.getTimestamp(3).toLocalDateTime()));
                }
            }
        }
        return lista;
    }

    // ================= REGISTRAR =================

    /**
     * Registra un pedido nuevo. Genera el código (GB-AAMMDD-NNN) y guarda la fecha y hora actual.
     * Si hay adelanto, también lo guarda en el historial de pagos.
     * @return el código de registro generado
     */
    public String registrar(Pedido p, BigDecimal adelanto, String metodoPago) throws SQLException {
        try (Connection cn = Conexion.obtener()) {
            cn.setAutoCommit(false);
            try {
                LocalDateTime ahora = LocalDateTime.now().withNano(0);
                int clienteId = obtenerCliente(cn, p.getCliente(), p.getTelefono());
                String codigo = generarCodigo(cn, ahora);

                String sql = "INSERT INTO pedidos (codigo, cliente_id, producto_id, cantidad, precio_unitario, total,"
                        + " monto_pagado, celebracion, tema, mensaje, fecha_registro, fecha_entrega, hora_entrega,"
                        + " estado, origen) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?, 'Tienda')";
                int pedidoId;
                try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, codigo);
                    ps.setInt(2, clienteId);
                    ps.setInt(3, p.getProductoId());
                    ps.setInt(4, p.getCantidad());
                    ps.setBigDecimal(5, p.getPrecioUnitario());
                    ps.setBigDecimal(6, p.getTotal());
                    ps.setBigDecimal(7, adelanto);
                    ps.setString(8, p.getCelebracion());
                    ps.setString(9, vacioANull(p.getTema()));
                    ps.setString(10, vacioANull(p.getMensaje()));
                    ps.setTimestamp(11, Timestamp.valueOf(ahora));
                    ps.setDate(12, Date.valueOf(p.getFechaEntrega()));
                    ps.setTime(13, p.getHoraEntrega() == null ? null : Time.valueOf(p.getHoraEntrega()));
                    ps.setString(14, p.getEstado());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        pedidoId = rs.getInt(1);
                    }
                }
                if (adelanto.signum() > 0) {
                    insertarPago(cn, pedidoId, adelanto, metodoPago);
                }
                cn.commit();
                p.setId(pedidoId);
                p.setCodigo(codigo);
                p.setFechaRegistro(ahora);
                p.setMontoPagado(adelanto);
                return codigo;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /**
     * Guarda un pedido que llegó por el buzón de la web (ya trae su código GB-AAMMDD-W01).
     * @return false si ese código ya estaba en la base de datos (no lo duplica)
     */
    public boolean importarWeb(String codigo, String cliente, String telefono, int productoId, int cantidad,
            BigDecimal precio, BigDecimal total, String celebracion, String tema, String mensaje,
            java.time.LocalDate fechaEntrega, LocalDateTime fechaRegistro) throws SQLException {
        try (Connection cn = Conexion.obtener()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM pedidos WHERE codigo = ?")) {
                    ps.setString(1, codigo);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            cn.rollback();
                            return false;
                        }
                    }
                }
                int clienteId = obtenerCliente(cn, cliente, telefono);
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO pedidos (codigo, cliente_id, producto_id, cantidad, precio_unitario, total,"
                        + " celebracion, tema, mensaje, fecha_registro, fecha_entrega, origen)"
                        + " VALUES (?,?,?,?,?,?,?,?,?,?,?, 'Web')")) {
                    ps.setString(1, codigo);
                    ps.setInt(2, clienteId);
                    ps.setInt(3, productoId);
                    ps.setInt(4, cantidad);
                    ps.setBigDecimal(5, precio);
                    ps.setBigDecimal(6, total);
                    ps.setString(7, celebracion);
                    ps.setString(8, vacioANull(tema));
                    ps.setString(9, vacioANull(mensaje));
                    ps.setTimestamp(10, Timestamp.valueOf(fechaRegistro));
                    ps.setDate(11, Date.valueOf(fechaEntrega));
                    ps.executeUpdate();
                }
                cn.commit();
                return true;
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** Código correlativo por día. Ej.: el tercer pedido del 02/12/2026 es GB-261202-003. */
    private String generarCodigo(Connection cn, LocalDateTime fecha) throws SQLException {
        String prefijo = "GB-" + fecha.format(DateTimeFormatter.ofPattern("yyMMdd")) + "-";
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT COALESCE(MAX(CAST(SUBSTRING(codigo, 11) AS UNSIGNED)), 0) FROM pedidos WHERE codigo LIKE ? FOR UPDATE")) {
            ps.setString(1, prefijo + "%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return prefijo + String.format("%03d", rs.getInt(1) + 1);
            }
        }
    }

    /** Busca el cliente por su celular; si no existe lo crea. */
    private int obtenerCliente(Connection cn, String nombre, String telefono) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT id FROM clientes WHERE telefono = ?")) {
            ps.setString(1, telefono);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    try (PreparedStatement up = cn.prepareStatement("UPDATE clientes SET nombre = ? WHERE id = ?")) {
                        up.setString(1, nombre);
                        up.setInt(2, id);
                        up.executeUpdate();
                    }
                    return id;
                }
            }
        }
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO clientes (nombre, telefono) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setString(2, telefono);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // ================= MODIFICAR =================

    /** Modifica los datos del pedido (no cambia el código, la fecha de registro ni los pagos). */
    public void modificar(Pedido p) throws SQLException {
        try (Connection cn = Conexion.obtener()) {
            cn.setAutoCommit(false);
            try {
                int clienteId = obtenerCliente(cn, p.getCliente(), p.getTelefono());
                String sql = "UPDATE pedidos SET cliente_id=?, producto_id=?, cantidad=?, precio_unitario=?, total=?,"
                        + " celebracion=?, tema=?, mensaje=?, fecha_entrega=?, hora_entrega=?, estado=? WHERE id=?";
                try (PreparedStatement ps = cn.prepareStatement(sql)) {
                    ps.setInt(1, clienteId);
                    ps.setInt(2, p.getProductoId());
                    ps.setInt(3, p.getCantidad());
                    ps.setBigDecimal(4, p.getPrecioUnitario());
                    ps.setBigDecimal(5, p.getTotal());
                    ps.setString(6, p.getCelebracion());
                    ps.setString(7, vacioANull(p.getTema()));
                    ps.setString(8, vacioANull(p.getMensaje()));
                    ps.setDate(9, Date.valueOf(p.getFechaEntrega()));
                    ps.setTime(10, p.getHoraEntrega() == null ? null : Time.valueOf(p.getHoraEntrega()));
                    ps.setString(11, p.getEstado());
                    ps.setInt(12, p.getId());
                    ps.executeUpdate();
                }
                cn.commit();
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    public void cambiarEstado(int pedidoId, String estado) throws SQLException {
        try (Connection cn = Conexion.obtener();
             PreparedStatement ps = cn.prepareStatement("UPDATE pedidos SET estado = ? WHERE id = ?")) {
            ps.setString(1, estado);
            ps.setInt(2, pedidoId);
            ps.executeUpdate();
        }
    }

    /** Registra un pago (adelanto o cancelación) y actualiza cuánto lleva pagado el pedido. */
    public void registrarPago(int pedidoId, BigDecimal monto, String metodo) throws SQLException {
        try (Connection cn = Conexion.obtener()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE pedidos SET monto_pagado = monto_pagado + ? WHERE id = ? AND monto_pagado + ? <= total")) {
                    ps.setBigDecimal(1, monto);
                    ps.setInt(2, pedidoId);
                    ps.setBigDecimal(3, monto);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("El pago supera lo que falta cancelar.");
                    }
                }
                insertarPago(cn, pedidoId, monto, metodo);
                cn.commit();
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    private void insertarPago(Connection cn, int pedidoId, BigDecimal monto, String metodo) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO pagos (pedido_id, monto, metodo, fecha_pago) VALUES (?,?,?,?)")) {
            ps.setInt(1, pedidoId);
            ps.setBigDecimal(2, monto);
            ps.setString(3, metodo);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().withNano(0)));
            ps.executeUpdate();
        }
    }

    // ================= ELIMINAR =================

    public void eliminar(int pedidoId) throws SQLException {
        try (Connection cn = Conexion.obtener();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM pedidos WHERE id = ?")) {
            ps.setInt(1, pedidoId);
            ps.executeUpdate();
        }
    }

    private static String vacioANull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }
}
