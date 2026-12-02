package pe.unheval.goldenbakery.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import pe.unheval.goldenbakery.datos.Conexion;
import pe.unheval.goldenbakery.datos.PedidoDAO;
import pe.unheval.goldenbakery.modelo.Formato;
import pe.unheval.goldenbakery.modelo.Pedido;

/** Ventana principal: resumen, búsqueda y lista de todos los pedidos. */
public class PrincipalFrame extends JFrame {

    private static final String[] COLUMNAS = {"Código", "Registrado (día, fecha y hora)", "Cliente", "Celular",
        "Producto", "Cant.", "Total", "Pagado", "Falta pagar", "Entrega", "Estado", "Origen"};

    private final PedidoDAO dao = new PedidoDAO();
    private final List<Pedido> pedidos = new ArrayList<>();

    private final JLabel lblReloj = Estilo.texto("", Estilo.NEGRITA, Estilo.TEXTO);
    private final JLabel lblHoy = new JLabel();
    private final JLabel lblPendientes = new JLabel();
    private final JLabel lblCobrado = new JLabel();
    private final JLabel lblPorCobrar = new JLabel();
    private final JTextField txtBuscar = Estilo.campo(20);
    private final JComboBox<String> cboEstado = new JComboBox<>();
    private final DefaultTableModel modelo = new DefaultTableModel(COLUMNAS, 0) {
        @Override
        public boolean isCellEditable(int fila, int col) {
            return false;
        }
    };
    private final JTable tabla = new JTable(modelo);

    public PrincipalFrame(String usuario) {
        super("Golden Bakery - Sistema de pedidos");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(Icono.crear());
        setMinimumSize(new Dimension(1100, 640));

        JPanel raiz = new JPanel(new BorderLayout(0, 14));
        raiz.setBackground(Estilo.CREMA);
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 20, 18, 20));
        raiz.add(crearEncabezado(usuario), BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0, 14));
        centro.setOpaque(false);
        centro.add(crearResumen(), BorderLayout.NORTH);
        centro.add(crearListado(), BorderLayout.CENTER);
        raiz.add(centro, BorderLayout.CENTER);
        setContentPane(raiz);

        pack();
        setSize(1280, 760);
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);

        // Reloj en vivo: día, fecha y hora
        Timer reloj = new Timer(1000, e -> lblReloj.setText(Formato.reloj(LocalDateTime.now())));
        reloj.setInitialDelay(0);
        reloj.start();

        cargar();
    }

    // ================= ENCABEZADO =================
    private JPanel crearEncabezado(String usuario) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JPanel izq = new JPanel();
        izq.setOpaque(false);
        izq.setLayout(new BoxLayout(izq, BoxLayout.Y_AXIS));
        izq.add(Estilo.texto("Golden Bakery", Estilo.TITULO, Estilo.PRINCIPAL_OSCURO));
        izq.add(Estilo.texto("Sistema de pedidos · Minitortas personalizadas", Estilo.NORMAL, Estilo.TEXTO_SUAVE));
        p.add(izq, BorderLayout.WEST);

        JPanel der = new JPanel();
        der.setOpaque(false);
        der.setLayout(new BoxLayout(der, BoxLayout.Y_AXIS));
        lblReloj.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel lblUsuario = Estilo.texto("Usuario: " + usuario, Estilo.PEQUENA, Estilo.TEXTO_SUAVE);
        lblUsuario.setAlignmentX(Component.RIGHT_ALIGNMENT);
        der.add(lblReloj);
        der.add(lblUsuario);
        p.add(der, BorderLayout.EAST);
        return p;
    }

    // ================= TARJETAS DE RESUMEN =================
    private JPanel crearResumen() {
        JPanel p = new JPanel(new GridLayout(1, 4, 14, 0));
        p.setOpaque(false);
        p.add(tarjetaResumen("Pedidos registrados hoy", lblHoy, Estilo.PRINCIPAL));
        p.add(tarjetaResumen("Pedidos por entregar", lblPendientes, Estilo.PRINCIPAL_OSCURO));
        p.add(tarjetaResumen("Total cobrado", lblCobrado, Estilo.VERDE));
        p.add(tarjetaResumen("Falta cobrar", lblPorCobrar, Estilo.ACENTO));
        return p;
    }

    private JPanel tarjetaResumen(String titulo, JLabel valor, Color color) {
        JPanel t = Estilo.tarjeta();
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        JLabel barra = new JLabel();
        barra.setOpaque(true);
        barra.setBackground(color);
        barra.setMaximumSize(new Dimension(36, 5));
        barra.setPreferredSize(new Dimension(36, 5));
        t.add(barra);
        t.add(javax.swing.Box.createVerticalStrut(8));
        t.add(Estilo.texto(titulo, Estilo.PEQUENA, Estilo.TEXTO_SUAVE));
        valor.setFont(new java.awt.Font("Georgia", java.awt.Font.BOLD, 24));
        valor.setForeground(color.darker());
        t.add(valor);
        return t;
    }

    // ================= LISTADO DE PEDIDOS =================
    private JPanel crearListado() {
        JPanel t = Estilo.tarjeta();
        t.setLayout(new BorderLayout(0, 12));

        // --- Barra de búsqueda y botones ---
        JPanel barra = new JPanel(new BorderLayout(0, 10));
        barra.setOpaque(false);
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtros.setOpaque(false);
        filtros.add(Estilo.etiqueta("Buscar:"));
        txtBuscar.setToolTipText("Código, cliente o celular");
        filtros.add(txtBuscar);
        filtros.add(Estilo.etiqueta("  Estado:"));
        cboEstado.addItem("Todos");
        for (String e : Pedido.ESTADOS) {
            cboEstado.addItem(e);
        }
        cboEstado.setFont(Estilo.NORMAL);
        filtros.add(cboEstado);
        barra.add(filtros, BorderLayout.NORTH);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        JButton btnNuevo = Estilo.botonPrincipal("+ Nuevo pedido");
        JButton btnEditar = Estilo.botonSecundario("Modificar");
        JButton btnPago = Estilo.boton("Registrar pago", Estilo.VERDE, Estilo.BLANCO);
        JButton btnEstado = Estilo.botonSecundario("Cambiar estado");
        JButton btnTicket = Estilo.botonSecundario("Comprobante");
        JButton btnEliminar = Estilo.boton("Eliminar", Estilo.ACENTO, Estilo.BLANCO);
        botones.add(btnNuevo);
        botones.add(btnEditar);
        botones.add(btnPago);
        botones.add(btnEstado);
        botones.add(btnTicket);
        botones.add(btnEliminar);
        barra.add(botones, BorderLayout.SOUTH);
        t.add(barra, BorderLayout.NORTH);

        // --- Tabla ---
        tabla.setRowHeight(34);
        tabla.setFont(Estilo.NORMAL);
        tabla.setShowVerticalLines(false);
        tabla.setGridColor(Estilo.BORDE);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setSelectionBackground(new Color(0xF6E7C8));
        tabla.setSelectionForeground(Estilo.TEXTO);
        tabla.setAutoCreateRowSorter(true);
        JTableHeader cab = tabla.getTableHeader();
        cab.setFont(Estilo.NEGRITA);
        cab.setReorderingAllowed(false);
        int[] anchos = {125, 245, 130, 92, 175, 45, 80, 80, 100, 215, 115, 60};
        int[] minimos = {125, 215, 100, 92, 120, 40, 75, 75, 95, 190, 100, 55};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
            tabla.getColumnModel().getColumn(i).setMinWidth(minimos[i]);
        }
        tabla.setDefaultRenderer(Object.class, new Renderizador());
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        scroll.getViewport().setBackground(Estilo.BLANCO);
        t.add(scroll, BorderLayout.CENTER);
        t.add(Estilo.texto("Doble clic en un pedido para ver su comprobante.", Estilo.PEQUENA, Estilo.TEXTO_SUAVE),
                BorderLayout.SOUTH);

        // --- Eventos ---
        btnNuevo.addActionListener(e -> nuevo());
        btnEditar.addActionListener(e -> modificar());
        btnPago.addActionListener(e -> pagar());
        btnEstado.addActionListener(e -> cambiarEstado());
        btnTicket.addActionListener(e -> comprobante());
        btnEliminar.addActionListener(e -> eliminar());
        cboEstado.addActionListener(e -> cargar());
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { cargar(); }
            @Override public void removeUpdate(DocumentEvent e) { cargar(); }
            @Override public void changedUpdate(DocumentEvent e) { cargar(); }
        });
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabla.getSelectedRow() >= 0) {
                    comprobante();
                }
            }
        });
        return t;
    }

    /** Vuelve a leer los pedidos de la base de datos y llena la tabla. */
    final void cargar() {
        try {
            pedidos.clear();
            pedidos.addAll(dao.listar(txtBuscar.getText(), (String) cboEstado.getSelectedItem()));
            modelo.setRowCount(0);
            for (Pedido p : pedidos) {
                String entrega = Formato.diaFecha(p.getFechaEntrega())
                        + (p.getHoraEntrega() == null ? "" : "  " + Formato.hora(p.getHoraEntrega()));
                modelo.addRow(new Object[]{p.getCodigo(), Formato.diaFechaHora(p.getFechaRegistro()), p.getCliente(),
                    p.getTelefono(), p.getProducto(), p.getCantidad(), Formato.soles(p.getTotal()),
                    Formato.soles(p.getMontoPagado()), Formato.soles(p.getSaldo()), entrega, p.getEstado(),
                    p.getOrigen()});
            }
            Object[] r = dao.resumen();
            lblHoy.setText(String.valueOf(r[0]));
            lblPendientes.setText(String.valueOf(r[1]));
            lblCobrado.setText(Formato.soles((BigDecimal) r[2]));
            lblPorCobrar.setText(Formato.soles((BigDecimal) r[3]));
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
    }

    /** Pedido de la fila seleccionada (o null con aviso). */
    private Pedido seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            Estilo.aviso(this, "Primero selecciona un pedido de la tabla.");
            return null;
        }
        return pedidos.get(tabla.convertRowIndexToModel(fila));
    }

    // ================= ACCIONES =================
    private void nuevo() {
        PedidoDialog d = new PedidoDialog(this, null);
        d.setVisible(true);
        if (d.getGuardado() != null) {
            cargar();
            new ComprobanteDialog(this, d.getGuardado()).setVisible(true);
        }
    }

    private void modificar() {
        Pedido p = seleccionado();
        if (p == null) {
            return;
        }
        PedidoDialog d = new PedidoDialog(this, p);
        d.setVisible(true);
        if (d.getGuardado() != null) {
            cargar();
        }
    }

    private void pagar() {
        Pedido p = seleccionado();
        if (p == null) {
            return;
        }
        if (p.estaCancelado()) {
            Estilo.aviso(this, "El pedido " + p.getCodigo() + " ya está totalmente pagado.");
            return;
        }
        PagoDialog d = new PagoDialog(this, p);
        d.setVisible(true);
        if (d.huboPago()) {
            cargar();
        }
    }

    private void cambiarEstado() {
        Pedido p = seleccionado();
        if (p == null) {
            return;
        }
        Object nuevo = JOptionPane.showInputDialog(this, "Nuevo estado para " + p.getCodigo() + ":",
                "Cambiar estado", JOptionPane.QUESTION_MESSAGE, null, Pedido.ESTADOS, p.getEstado());
        if (nuevo == null || nuevo.equals(p.getEstado())) {
            return;
        }
        if ("Entregado".equals(nuevo) && !p.estaCancelado()) {
            int r = JOptionPane.showConfirmDialog(this, "Este pedido aún debe " + Formato.soles(p.getSaldo())
                    + ".\n¿Marcarlo como entregado de todas formas?", "Saldo pendiente", JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            dao.cambiarEstado(p.getId(), (String) nuevo);
            cargar();
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
    }

    private void comprobante() {
        Pedido p = seleccionado();
        if (p != null) {
            new ComprobanteDialog(this, p).setVisible(true);
        }
    }

    private void eliminar() {
        Pedido p = seleccionado();
        if (p == null) {
            return;
        }
        int r = JOptionPane.showConfirmDialog(this,
                "¿Eliminar el pedido " + p.getCodigo() + " de " + p.getCliente() + "?\n"
                + "También se borrará su historial de pagos. Esta acción no se puede deshacer.",
                "Eliminar pedido", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r == JOptionPane.YES_OPTION) {
            try {
                dao.eliminar(p.getId());
                cargar();
            } catch (SQLException ex) {
                Estilo.error(this, Conexion.explicar(ex));
            }
        }
    }

    /** Colores de la tabla: estados como etiquetas y saldo en rojo/verde. */
    private class Renderizador extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, fila, col);
            l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            l.setFont(Estilo.NORMAL);
            l.setHorizontalAlignment(col == 5 ? SwingConstants.CENTER : (col >= 6 && col <= 8 ? SwingConstants.RIGHT : SwingConstants.LEFT));
            if (!sel) {
                l.setBackground(fila % 2 == 0 ? Estilo.BLANCO : new Color(0xFFFCF6));
            }
            l.setForeground(Estilo.TEXTO);
            Pedido p = pedidos.get(t.convertRowIndexToModel(fila));
            if (col == 0) {
                l.setFont(Estilo.NEGRITA);
                l.setForeground(Estilo.PRINCIPAL_OSCURO);
            } else if (col == 8) {
                l.setFont(Estilo.NEGRITA);
                l.setForeground(p.estaCancelado() ? Estilo.VERDE : Estilo.ACENTO);
                if (p.estaCancelado()) {
                    l.setText("Pagado");
                }
            } else if (col == 9 && !"Entregado".equals(p.getEstado()) && !"Cancelado".equals(p.getEstado())
                    && !p.getFechaEntrega().isAfter(LocalDate.now())) {
                l.setFont(Estilo.NEGRITA);
                l.setForeground(Estilo.ACENTO);   // se entrega hoy o ya pasó la fecha
            } else if (col == 10) {
                l.setFont(Estilo.NEGRITA);
                l.setForeground(colorEstado(p.getEstado()));
            }
            return l;
        }

        private Color colorEstado(String estado) {
            switch (estado) {
                case "Pendiente": return Estilo.PRINCIPAL_OSCURO;
                case "En preparación": return new Color(0x2B6CB0);
                case "Listo": return new Color(0x7B3FA0);
                case "Entregado": return Estilo.VERDE;
                default: return new Color(0x999999);
            }
        }
    }
}
