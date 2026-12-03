package pe.unheval.goldenbakery.vista;

import java.awt.Color;
import java.awt.Component;
import java.awt.Toolkit;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import pe.unheval.goldenbakery.datos.Conexion;
import pe.unheval.goldenbakery.datos.PedidoDAO;
import pe.unheval.goldenbakery.datos.PedidosWeb;
import pe.unheval.goldenbakery.datos.ProductoDAO;
import pe.unheval.goldenbakery.modelo.Formato;
import pe.unheval.goldenbakery.modelo.Pedido;
import pe.unheval.goldenbakery.modelo.Producto;

/**
 * FORMULARIO DE PEDIDOS - Golden Bakery.
 * El diseño está en FormularioPedido.form: ábrelo en NetBeans y entra a la pestaña "Design".
 *
 * - Registra pedidos nuevos en la base de datos de XAMPP (golden_bakery).
 * - A la derecha muestra los pedidos guardados; los que llegan desde la página web
 *   aparecen solos (la lista se actualiza cada 5 segundos).
 * - Al hacer clic en un pedido se carga en el formulario para cobrar o modificarlo.
 */
public class FormularioPedido extends javax.swing.JFrame {

    private final PedidoDAO dao = new PedidoDAO();
    private final PedidosWeb buzonWeb = new PedidosWeb();   // pedidos hechos en la página web
    private final List<Pedido> pedidos = new ArrayList<>();
    private final Set<String> codigosVistos = new HashSet<>();
    private final DefaultTableModel modeloPedidos = new DefaultTableModel(
            new String[]{"Código", "Cliente", "Entrega", "Falta pagar", "Origen"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int col) {
            return false;
        }
    };
    private Pedido original;        // null = pedido nuevo; si no, el pedido que se está modificando

    public FormularioPedido() {
        initComponents();
        personalizar();
        limpiar();
        recargarLista(false);
    }

    /** Modelos de los campos, bordes y la tabla: lo que el diseñador visual no maneja. */
    private void personalizar() {
        setIconImage(Icono.crear());
        spCantidad.setModel(new SpinnerNumberModel(1, 1, 20, 1));
        spPrecio.setModel(new SpinnerNumberModel(25.0, 1.0, 999.0, 0.5));
        spAdelanto.setModel(new SpinnerNumberModel(0.0, 0.0, 999.0, 1.0));
        spFechaEntrega.setModel(new SpinnerDateModel());
        spHoraEntrega.setModel(new SpinnerDateModel());
        spFechaEntrega.setEditor(new JSpinner.DateEditor(spFechaEntrega, "EEE dd/MM/yyyy"));
        spHoraEntrega.setEditor(new JSpinner.DateEditor(spHoraEntrega, "hh:mm a"));
        cboCelebracion.setModel(new DefaultComboBoxModel<>(Pedido.CELEBRACIONES));
        cboEstado.setModel(new DefaultComboBoxModel<>(Pedido.ESTADOS));
        cboMetodo.setModel(new DefaultComboBoxModel<>(Pedido.METODOS_PAGO));
        try {
            for (Producto pr : new ProductoDAO().listarActivos()) {
                cboProducto.addItem(pr);
            }
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }

        txtCliente.setBorder(Estilo.bordeCampo());
        txtTelefono.setBorder(Estilo.bordeCampo());
        txtTema.setBorder(Estilo.bordeCampo());
        scrollMensaje.setBorder(Estilo.bordeCampo());
        panelMontos.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(Estilo.PRINCIPAL, 4, 3),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)));
        getRootPane().setDefaultButton(btnGuardar);

        cboProducto.addActionListener(e -> {
            Producto pr = (Producto) cboProducto.getSelectedItem();
            if (pr != null && original == null) {
                spPrecio.setValue(pr.getPrecio().doubleValue());
            }
            recalcular();
        });
        spCantidad.addChangeListener(e -> recalcular());
        spPrecio.addChangeListener(e -> recalcular());
        spAdelanto.addChangeListener(e -> recalcular());

        // Tabla de pedidos recibidos
        tablaPedidos.setRowHeight(30);
        tablaPedidos.setShowVerticalLines(false);
        tablaPedidos.setGridColor(Estilo.BORDE);
        tablaPedidos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaPedidos.setSelectionBackground(new Color(0xF6E7C8));
        tablaPedidos.setSelectionForeground(Estilo.TEXTO);
        tablaPedidos.getTableHeader().setFont(Estilo.NEGRITA);
        tablaPedidos.getTableHeader().setReorderingAllowed(false);
        int[] anchos = {108, 96, 78, 74, 50};
        for (int i = 0; i < anchos.length; i++) {
            tablaPedidos.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tablaPedidos.setDefaultRenderer(Object.class, new Renderizador());
        scrollPedidos.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        scrollPedidos.getViewport().setBackground(Estilo.BLANCO);

        // Reloj de registro y revisión de pedidos nuevos (por ejemplo, los de la web)
        Timer reloj = new Timer(1000, e -> {
            if (original == null) {
                lblRegistro.setText("Se registrará el: " + Formato.reloj(LocalDateTime.now()));
            }
        });
        reloj.setInitialDelay(0);
        reloj.start();
        new Timer(5000, e -> recargarLista(true)).start();
        iniciarPedidosWeb();
        setLocationRelativeTo(null);
    }

    // ================= PEDIDOS DE LA PÁGINA WEB =================
    /**
     * Cada 8 segundos, en segundo plano, trae los pedidos que los clientes hicieron en la página
     * (desde cualquier celular o PC) y los guarda en la base de datos de XAMPP.
     * La línea de abajo de la lista muestra el estado; un clic en ella permite cambiar la clave.
     */
    private void iniciarPedidosWeb() {
        lblAyuda2.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        lblAyuda2.setToolTipText("Clic para escribir la clave de pedidos web");
        lblAyuda2.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                pedirClaveWeb();
            }
        });
        if (!PedidosWeb.tieneClave()) {
            estadoWeb("Pedidos web: falta la clave (haz clic aquí)", Estilo.ACENTO);
            javax.swing.SwingUtilities.invokeLater(this::pedirClaveWeb);
        }
        java.util.Timer revisor = new java.util.Timer("pedidos-web", true);
        revisor.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                revisarBuzonWeb();
            }
        }, 1500, 8000);
    }

    private synchronized void revisarBuzonWeb() {
        if (!PedidosWeb.tieneClave()) {
            return;
        }
        try {
            int nuevos = buzonWeb.sincronizar();
            if (nuevos > 0) {
                javax.swing.SwingUtilities.invokeLater(() -> recargarLista(true));
            }
            estadoWeb("Pedidos web: conectado · revisado " + LocalTime.now().withNano(0), Estilo.VERDE);
        } catch (PedidosWeb.ClaveIncorrectaException ex) {
            estadoWeb("Pedidos web: clave incorrecta (haz clic aquí)", Estilo.ACENTO);
        } catch (java.io.IOException ex) {
            estadoWeb("Pedidos web: sin internet, se reintenta solo", Estilo.ACENTO);
        } catch (SQLException ex) {
            estadoWeb("Pedidos web: esperando a MySQL (XAMPP)", Estilo.ACENTO);
        } catch (RuntimeException ex) {
            estadoWeb("Pedidos web: error al leer un pedido", Estilo.ACENTO);
        }
    }

    private void estadoWeb(String texto, Color color) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            lblAyuda2.setText(texto);
            lblAyuda2.setForeground(color);
        });
    }

    private void pedirClaveWeb() {
        String clave = JOptionPane.showInputDialog(this,
                "Escribe la clave de pedidos web de la tienda.\n"
                + "Con ella este programa recibe los pedidos hechos en la página\n"
                + "desde cualquier celular o computadora.",
                "Pedidos de la página web", JOptionPane.QUESTION_MESSAGE);
        if (clave == null || clave.trim().isEmpty()) {
            return;
        }
        try {
            Conexion.guardarAjuste("clave_web", clave.trim());
            estadoWeb("Pedidos web: comprobando la clave…", Estilo.TEXTO);
            new Thread(this::revisarBuzonWeb, "pedidos-web-clave").start();
        } catch (java.io.IOException ex) {
            Estilo.error(this, "No se pudo guardar la clave: " + ex.getMessage());
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelFondo = new javax.swing.JPanel();
        lblTitulo = new javax.swing.JLabel();
        lblRegistro = new javax.swing.JLabel();
        panelCliente = Estilo.tarjeta();
        lblSecCliente = new javax.swing.JLabel();
        lblCliente = new javax.swing.JLabel();
        txtCliente = new javax.swing.JTextField();
        lblTelefono = new javax.swing.JLabel();
        txtTelefono = new javax.swing.JTextField();
        lblSecDetalle = new javax.swing.JLabel();
        lblProducto = new javax.swing.JLabel();
        cboProducto = new javax.swing.JComboBox<>();
        lblCantidad = new javax.swing.JLabel();
        lblPrecio = new javax.swing.JLabel();
        spCantidad = new javax.swing.JSpinner();
        spPrecio = new javax.swing.JSpinner();
        lblCelebracion = new javax.swing.JLabel();
        cboCelebracion = new javax.swing.JComboBox<>();
        lblTema = new javax.swing.JLabel();
        txtTema = new javax.swing.JTextField();
        lblMensaje = new javax.swing.JLabel();
        scrollMensaje = new javax.swing.JScrollPane();
        txtMensaje = new javax.swing.JTextArea();
        panelEntrega = Estilo.tarjeta();
        lblSecEntrega = new javax.swing.JLabel();
        lblFechaEntrega = new javax.swing.JLabel();
        lblHoraEntrega = new javax.swing.JLabel();
        spFechaEntrega = new javax.swing.JSpinner();
        spHoraEntrega = new javax.swing.JSpinner();
        lblEstado = new javax.swing.JLabel();
        cboEstado = new javax.swing.JComboBox<>();
        lblSecPago = new javax.swing.JLabel();
        lblAdelanto = new javax.swing.JLabel();
        lblMetodo = new javax.swing.JLabel();
        spAdelanto = new javax.swing.JSpinner();
        cboMetodo = new javax.swing.JComboBox<>();
        panelMontos = new javax.swing.JPanel();
        lblTxtTotal = new javax.swing.JLabel();
        lblTxtPagado = new javax.swing.JLabel();
        lblTxtSaldo = new javax.swing.JLabel();
        lblTotal = new javax.swing.JLabel();
        lblPagado = new javax.swing.JLabel();
        lblSaldo = new javax.swing.JLabel();
        lblError = new javax.swing.JLabel();
        panelPedidos = Estilo.tarjeta();
        lblSecPedidos = new javax.swing.JLabel();
        lblAviso = new javax.swing.JLabel();
        scrollPedidos = new javax.swing.JScrollPane();
        tablaPedidos = new javax.swing.JTable(modeloPedidos);
        lblAyuda = new javax.swing.JLabel();
        lblAyuda2 = new javax.swing.JLabel();
        btnEliminar = Estilo.boton("Eliminar", Estilo.ACENTO, Estilo.BLANCO);
        btnLimpiar = Estilo.botonSecundario("Nuevo pedido");
        btnGuardar = Estilo.botonPrincipal("Registrar pedido");

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Golden Bakery - Formulario de pedidos");
        setResizable(false);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        panelFondo.setBackground(new java.awt.Color(255, 248, 238));
        panelFondo.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblTitulo.setText("Registrar nuevo pedido");
        lblTitulo.setFont(new java.awt.Font("Georgia", 1, 26)); // NOI18N
        lblTitulo.setForeground(new java.awt.Color(58, 42, 31));
        panelFondo.add(lblTitulo, new org.netbeans.lib.awtextra.AbsoluteConstraints(22, 14, 856, 36));

        lblRegistro.setText("Se registrará el:");
        lblRegistro.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRegistro.setForeground(new java.awt.Color(140, 99, 22));
        panelFondo.add(lblRegistro, new org.netbeans.lib.awtextra.AbsoluteConstraints(22, 52, 856, 22));

        panelCliente.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblSecCliente.setText("DATOS DEL CLIENTE");
        lblSecCliente.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblSecCliente.setForeground(new java.awt.Color(140, 99, 22));
        panelCliente.add(lblSecCliente, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 16, 380, 18));

        lblCliente.setText("Nombre del cliente *");
        lblCliente.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCliente.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblCliente, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 40, 380, 18));

        txtCliente.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelCliente.add(txtCliente, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 60, 380, 34));

        lblTelefono.setText("Celular (9 dígitos) *");
        lblTelefono.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTelefono.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblTelefono, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 100, 380, 18));

        txtTelefono.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelCliente.add(txtTelefono, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 120, 380, 34));

        lblSecDetalle.setText("DETALLE DEL PEDIDO");
        lblSecDetalle.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblSecDetalle.setForeground(new java.awt.Color(140, 99, 22));
        panelCliente.add(lblSecDetalle, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 166, 380, 18));

        lblProducto.setText("Producto *");
        lblProducto.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblProducto.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblProducto, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 190, 380, 18));

        cboProducto.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelCliente.add(cboProducto, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 210, 380, 34));

        lblCantidad.setText("Cantidad");
        lblCantidad.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCantidad.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblCantidad, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 250, 185, 18));

        lblPrecio.setText("Precio unitario (S/)");
        lblPrecio.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPrecio.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblPrecio, new org.netbeans.lib.awtextra.AbsoluteConstraints(215, 250, 185, 18));

        spCantidad.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelCliente.add(spCantidad, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 270, 185, 34));

        spPrecio.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelCliente.add(spPrecio, new org.netbeans.lib.awtextra.AbsoluteConstraints(215, 270, 185, 34));

        lblCelebracion.setText("¿Qué celebra?");
        lblCelebracion.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCelebracion.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblCelebracion, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 310, 380, 18));

        cboCelebracion.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelCliente.add(cboCelebracion, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 330, 380, 34));

        lblTema.setText("Personaje o tema");
        lblTema.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTema.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblTema, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 370, 380, 18));

        txtTema.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelCliente.add(txtTema, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 390, 380, 34));

        lblMensaje.setText("Mensaje en la torta");
        lblMensaje.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblMensaje.setForeground(new java.awt.Color(58, 42, 31));
        panelCliente.add(lblMensaje, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 430, 380, 18));

        txtMensaje.setColumns(22);
        txtMensaje.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtMensaje.setLineWrap(true);
        txtMensaje.setRows(2);
        txtMensaje.setWrapStyleWord(true);
        scrollMensaje.setViewportView(txtMensaje);

        panelCliente.add(scrollMensaje, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 450, 380, 64));

        panelFondo.add(panelCliente, new org.netbeans.lib.awtextra.AbsoluteConstraints(22, 82, 420, 520));

        panelEntrega.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblSecEntrega.setText("ENTREGA");
        lblSecEntrega.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblSecEntrega.setForeground(new java.awt.Color(140, 99, 22));
        panelEntrega.add(lblSecEntrega, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 16, 380, 18));

        lblFechaEntrega.setText("Día de entrega *");
        lblFechaEntrega.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblFechaEntrega.setForeground(new java.awt.Color(58, 42, 31));
        panelEntrega.add(lblFechaEntrega, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 40, 185, 18));

        lblHoraEntrega.setText("Hora de entrega");
        lblHoraEntrega.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblHoraEntrega.setForeground(new java.awt.Color(58, 42, 31));
        panelEntrega.add(lblHoraEntrega, new org.netbeans.lib.awtextra.AbsoluteConstraints(215, 40, 185, 18));

        spFechaEntrega.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelEntrega.add(spFechaEntrega, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 60, 185, 34));

        spHoraEntrega.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelEntrega.add(spHoraEntrega, new org.netbeans.lib.awtextra.AbsoluteConstraints(215, 60, 185, 34));

        lblEstado.setText("Estado");
        lblEstado.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblEstado.setForeground(new java.awt.Color(58, 42, 31));
        panelEntrega.add(lblEstado, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 100, 380, 18));

        cboEstado.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelEntrega.add(cboEstado, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 120, 380, 34));

        lblSecPago.setText("PAGO");
        lblSecPago.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblSecPago.setForeground(new java.awt.Color(140, 99, 22));
        panelEntrega.add(lblSecPago, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 166, 380, 18));

        lblAdelanto.setText("Adelanto (S/)");
        lblAdelanto.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblAdelanto.setForeground(new java.awt.Color(58, 42, 31));
        panelEntrega.add(lblAdelanto, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 190, 185, 18));

        lblMetodo.setText("Método de pago");
        lblMetodo.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblMetodo.setForeground(new java.awt.Color(58, 42, 31));
        panelEntrega.add(lblMetodo, new org.netbeans.lib.awtextra.AbsoluteConstraints(215, 190, 185, 18));

        spAdelanto.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelEntrega.add(spAdelanto, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 210, 185, 34));

        cboMetodo.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        panelEntrega.add(cboMetodo, new org.netbeans.lib.awtextra.AbsoluteConstraints(215, 210, 185, 34));

        panelMontos.setOpaque(false);
        panelMontos.setLayout(new java.awt.GridLayout(2, 3, 10, 0));

        lblTxtTotal.setText("Total");
        lblTxtTotal.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblTxtTotal.setForeground(new java.awt.Color(111, 90, 74));
        panelMontos.add(lblTxtTotal);

        lblTxtPagado.setText("Pagado");
        lblTxtPagado.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblTxtPagado.setForeground(new java.awt.Color(111, 90, 74));
        panelMontos.add(lblTxtPagado);

        lblTxtSaldo.setText("Falta cancelar");
        lblTxtSaldo.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblTxtSaldo.setForeground(new java.awt.Color(111, 90, 74));
        panelMontos.add(lblTxtSaldo);

        lblTotal.setText("S/ 0.00");
        lblTotal.setFont(new java.awt.Font("Georgia", 1, 22)); // NOI18N
        lblTotal.setForeground(new java.awt.Color(140, 99, 22));
        panelMontos.add(lblTotal);

        lblPagado.setText("S/ 0.00");
        lblPagado.setFont(new java.awt.Font("Georgia", 1, 22)); // NOI18N
        lblPagado.setForeground(new java.awt.Color(46, 139, 87));
        panelMontos.add(lblPagado);

        lblSaldo.setText("S/ 0.00");
        lblSaldo.setFont(new java.awt.Font("Georgia", 1, 22)); // NOI18N
        lblSaldo.setForeground(new java.awt.Color(233, 97, 127));
        panelMontos.add(lblSaldo);

        panelEntrega.add(panelMontos, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 262, 380, 78));

        lblError.setText(" ");
        lblError.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblError.setForeground(new java.awt.Color(233, 97, 127));
        panelEntrega.add(lblError, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 352, 380, 60));

        panelFondo.add(panelEntrega, new org.netbeans.lib.awtextra.AbsoluteConstraints(458, 82, 420, 520));

        panelPedidos.setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        lblSecPedidos.setText("PEDIDOS RECIBIDOS (WEB Y TIENDA)");
        lblSecPedidos.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblSecPedidos.setForeground(new java.awt.Color(140, 99, 22));
        panelPedidos.add(lblSecPedidos, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 16, 404, 18));

        lblAviso.setText(" ");
        lblAviso.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblAviso.setForeground(new java.awt.Color(46, 139, 87));
        panelPedidos.add(lblAviso, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 38, 404, 20));

        tablaPedidos.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        tablaPedidos.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tablaPedidosMouseClicked(evt);
            }
        });
        scrollPedidos.setViewportView(tablaPedidos);

        panelPedidos.add(scrollPedidos, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 62, 404, 520));

        lblAyuda.setText("Haz clic en un pedido para verlo, cobrar o modificarlo.");
        lblAyuda.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblAyuda.setForeground(new java.awt.Color(111, 90, 74));
        panelPedidos.add(lblAyuda, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 590, 404, 20));

        lblAyuda2.setText("Los pedidos hechos en la web aparecen aquí solos.");
        lblAyuda2.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        lblAyuda2.setForeground(new java.awt.Color(111, 90, 74));
        panelPedidos.add(lblAyuda2, new org.netbeans.lib.awtextra.AbsoluteConstraints(20, 610, 404, 20));

        panelFondo.add(panelPedidos, new org.netbeans.lib.awtextra.AbsoluteConstraints(894, 14, 444, 644));

        btnEliminar.setText("Eliminar");
        btnEliminar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEliminarActionPerformed(evt);
            }
        });
        panelFondo.add(btnEliminar, new org.netbeans.lib.awtextra.AbsoluteConstraints(22, 616, 120, 42));

        btnLimpiar.setText("Nuevo pedido");
        btnLimpiar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLimpiarActionPerformed(evt);
            }
        });
        panelFondo.add(btnLimpiar, new org.netbeans.lib.awtextra.AbsoluteConstraints(548, 616, 160, 42));

        btnGuardar.setText("Registrar pedido");
        btnGuardar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGuardarActionPerformed(evt);
            }
        });
        panelFondo.add(btnGuardar, new org.netbeans.lib.awtextra.AbsoluteConstraints(718, 616, 160, 42));

        getContentPane().add(panelFondo, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 1360, 672));

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void tablaPedidosMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tablaPedidosMouseClicked
        int fila = tablaPedidos.getSelectedRow();
        if (fila >= 0) {
            llenar(pedidos.get(fila));
        }
    }//GEN-LAST:event_tablaPedidosMouseClicked

    private void btnEliminarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEliminarActionPerformed
        eliminar();
    }//GEN-LAST:event_btnEliminarActionPerformed

    private void btnLimpiarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLimpiarActionPerformed
        limpiar();
    }//GEN-LAST:event_btnLimpiarActionPerformed

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        guardar();
    }//GEN-LAST:event_btnGuardarActionPerformed

    // ================= LISTA DE PEDIDOS =================
    /** Lee los pedidos de la base de datos. Si aviso = true, avisa cuando llega uno nuevo. */
    private void recargarLista(boolean aviso) {
        List<Pedido> lista;
        try {
            lista = dao.listar("", "Todos");
        } catch (SQLException ex) {
            if (!aviso) {
                Estilo.error(this, Conexion.explicar(ex));
            }
            lblAviso.setForeground(Estilo.ACENTO);
            lblAviso.setText("Sin conexión con MySQL (enciéndelo en XAMPP)");
            return;
        }
        String nuevoWeb = null;
        for (Pedido p : lista) {
            if (codigosVistos.add(p.getCodigo()) && aviso && "Web".equals(p.getOrigen())) {
                nuevoWeb = p.getCodigo() + " de " + p.getCliente();
            }
        }
        if (nuevoWeb != null) {
            Toolkit.getDefaultToolkit().beep();
            lblAviso.setForeground(Estilo.VERDE);
            lblAviso.setText("Nuevo pedido desde la web: " + nuevoWeb);
        } else if (lblAviso.getText().startsWith("Sin conexión")) {
            lblAviso.setText(" ");
        }
        String seleccionado = original == null ? null : original.getCodigo();
        pedidos.clear();
        pedidos.addAll(lista);
        modeloPedidos.setRowCount(0);
        for (Pedido p : pedidos) {
            modeloPedidos.addRow(new Object[]{p.getCodigo(), p.getCliente(),
                p.getFechaEntrega().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                Formato.soles(p.getSaldo()), p.getOrigen()});
        }
        for (int i = 0; i < pedidos.size(); i++) {
            if (pedidos.get(i).getCodigo().equals(seleccionado)) {
                tablaPedidos.setRowSelectionInterval(i, i);
            }
        }
    }

    // ================= FORMULARIO =================
    /** Deja el formulario listo para un pedido nuevo. */
    private void limpiar() {
        original = null;
        lblTitulo.setText("Registrar nuevo pedido");
        btnGuardar.setText("Registrar pedido");
        btnEliminar.setVisible(false);
        lblAdelanto.setText("Adelanto (S/)");
        txtCliente.setText("");
        txtTelefono.setText("");
        txtTema.setText("");
        txtMensaje.setText("");
        Estilo.marcarError(txtCliente, false);
        Estilo.marcarError(txtTelefono, false);
        if (cboProducto.getItemCount() > 0) {
            cboProducto.setSelectedIndex(0);
            spPrecio.setValue(cboProducto.getItemAt(0).getPrecio().doubleValue());
        }
        spCantidad.setValue(1);
        cboCelebracion.setSelectedIndex(0);
        cboEstado.setSelectedIndex(0);
        cboMetodo.setSelectedIndex(0);
        // Por defecto: entrega mañana a las 4:00 p. m.
        spFechaEntrega.setValue(aDate(LocalDate.now().plusDays(1), LocalTime.NOON));
        spHoraEntrega.setValue(aDate(LocalDate.now(), LocalTime.of(16, 0)));
        spAdelanto.setModel(new SpinnerNumberModel(0.0, 0.0, 999.0, 1.0));
        lblError.setText(" ");
        tablaPedidos.clearSelection();
        recalcular();
        txtCliente.requestFocusInWindow();
    }

    /** Carga un pedido de la lista en el formulario para cobrarlo o modificarlo. */
    private void llenar(Pedido p) {
        original = p;
        lblTitulo.setText("Pedido " + p.getCodigo());
        lblRegistro.setText("Registrado el: " + Formato.diaFechaHora(p.getFechaRegistro()) + "   ·   Origen: " + p.getOrigen());
        btnGuardar.setText("Guardar cambios");
        btnEliminar.setVisible(true);
        lblAdelanto.setText("Nuevo pago (S/)");
        txtCliente.setText(p.getCliente());
        txtTelefono.setText(p.getTelefono());
        for (int i = 0; i < cboProducto.getItemCount(); i++) {
            if (cboProducto.getItemAt(i).getId() == p.getProductoId()) {
                cboProducto.setSelectedIndex(i);
            }
        }
        spCantidad.setValue(p.getCantidad());
        spPrecio.setValue(p.getPrecioUnitario().doubleValue());
        cboCelebracion.setSelectedItem(p.getCelebracion());
        txtTema.setText(p.getTema() == null ? "" : p.getTema());
        txtMensaje.setText(p.getMensaje() == null ? "" : p.getMensaje());
        spFechaEntrega.setValue(aDate(p.getFechaEntrega(), LocalTime.NOON));
        if (p.getHoraEntrega() != null) {
            spHoraEntrega.setValue(aDate(LocalDate.now(), p.getHoraEntrega()));
        }
        cboEstado.setSelectedItem(p.getEstado());
        spAdelanto.setModel(new SpinnerNumberModel(0.0, 0.0, 999.0, 1.0));
        lblError.setText(" ");
        recalcular();
    }

    private BigDecimal total() {
        return BigDecimal.valueOf((Double) spPrecio.getValue())
                .multiply(BigDecimal.valueOf((Integer) spCantidad.getValue()))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Lo que se paga ahora (adelanto del pedido nuevo o nuevo pago de uno existente). */
    private BigDecimal pagoAhora() {
        return BigDecimal.valueOf((Double) spAdelanto.getValue()).setScale(2, RoundingMode.HALF_UP);
    }

    /** Total pagado contando lo que ya se había pagado antes. */
    private BigDecimal pagado() {
        BigDecimal antes = original == null ? BigDecimal.ZERO : original.getMontoPagado();
        return antes.add(pagoAhora());
    }

    private void recalcular() {
        BigDecimal total = total();
        BigDecimal pagado = pagado();
        lblTotal.setText(Formato.soles(total));
        lblPagado.setText(Formato.soles(pagado));
        BigDecimal saldo = total.subtract(pagado);
        lblSaldo.setText(saldo.signum() <= 0 ? "Cancelado" : Formato.soles(saldo));
        lblSaldo.setForeground(saldo.signum() <= 0 ? Estilo.VERDE : Estilo.ACENTO);
    }

    private boolean validar() {
        StringBuilder errores = new StringBuilder();
        boolean malNombre = txtCliente.getText().trim().length() < 3;
        boolean malTelefono = !txtTelefono.getText().trim().matches("9\\d{8}");
        Estilo.marcarError(txtCliente, malNombre);
        Estilo.marcarError(txtTelefono, malTelefono);
        if (malNombre) errores.append("nombre del cliente, ");
        if (malTelefono) errores.append("celular (9 dígitos, empieza con 9), ");
        if (cboProducto.getSelectedItem() == null) errores.append("producto, ");
        LocalDate entrega = aLocalDate((Date) spFechaEntrega.getValue());
        LocalDate minimo = original == null ? LocalDate.now() : original.getFechaRegistro().toLocalDate();
        if (entrega.isBefore(minimo)) errores.append("el día de entrega no puede ser anterior al registro, ");
        if (pagado().compareTo(total()) > 0) errores.append("lo pagado no puede ser mayor que el total, ");

        if (errores.length() > 0) {
            lblError.setText("<html>Revisa: " + errores.substring(0, errores.length() - 2) + ".</html>");
            return false;
        }
        lblError.setText(" ");
        return true;
    }

    private void guardar() {
        if (!validar()) {
            return;
        }
        Pedido p = original == null ? new Pedido() : original;
        Producto pr = (Producto) cboProducto.getSelectedItem();
        p.setCliente(txtCliente.getText().trim());
        p.setTelefono(txtTelefono.getText().trim());
        p.setProductoId(pr.getId());
        p.setProducto(pr.getNombre());
        p.setCantidad((Integer) spCantidad.getValue());
        p.setPrecioUnitario(BigDecimal.valueOf((Double) spPrecio.getValue()).setScale(2, RoundingMode.HALF_UP));
        p.setTotal(total());
        p.setCelebracion((String) cboCelebracion.getSelectedItem());
        p.setTema(txtTema.getText());
        p.setMensaje(txtMensaje.getText());
        p.setFechaEntrega(aLocalDate((Date) spFechaEntrega.getValue()));
        p.setHoraEntrega(((Date) spHoraEntrega.getValue()).toInstant().atZone(ZoneId.systemDefault())
                .toLocalTime().withSecond(0).withNano(0));
        p.setEstado((String) cboEstado.getSelectedItem());
        String metodo = (String) cboMetodo.getSelectedItem();

        try {
            String mensaje;
            if (original == null) {
                String codigo = dao.registrar(p, pagoAhora(), metodo);
                codigosVistos.add(codigo);
                mensaje = "Pedido registrado con el código " + codigo + "\n\n"
                        + "Registrado el: " + Formato.diaFechaHora(p.getFechaRegistro()) + "\n";
            } else {
                dao.modificar(p);
                if (pagoAhora().signum() > 0) {
                    dao.registrarPago(p.getId(), pagoAhora(), metodo);
                }
                mensaje = "Pedido " + p.getCodigo() + " actualizado.\n\n";
            }
            BigDecimal saldo = total().subtract(pagado());
            Estilo.aviso(this, mensaje
                    + "Total: " + Formato.soles(total()) + "\n"
                    + "Pagado: " + Formato.soles(pagado()) + "\n"
                    + "Falta cancelar: " + (saldo.signum() <= 0 ? "nada (cancelado)" : Formato.soles(saldo)) + "\n"
                    + "Entrega: " + Formato.diaFecha(p.getFechaEntrega()) + " " + Formato.hora(p.getHoraEntrega()));
            limpiar();
            recargarLista(false);
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
    }

    private void eliminar() {
        if (original == null) {
            return;
        }
        int r = JOptionPane.showConfirmDialog(this,
                "¿Eliminar el pedido " + original.getCodigo() + " de " + original.getCliente() + "?\n"
                + "También se borrará su historial de pagos. Esta acción no se puede deshacer.",
                "Eliminar pedido", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r == JOptionPane.YES_OPTION) {
            try {
                dao.eliminar(original.getId());
                limpiar();
                recargarLista(false);
            } catch (SQLException ex) {
                Estilo.error(this, Conexion.explicar(ex));
            }
        }
    }

    /** Colores de la lista: código en dorado, saldo en rojo o "Pagado" en verde, pedidos web resaltados. */
    private class Renderizador extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int fila, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, fila, col);
            l.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            l.setFont(Estilo.PEQUENA);
            l.setForeground(Estilo.TEXTO);
            if (!sel) {
                l.setBackground(fila % 2 == 0 ? Estilo.BLANCO : new Color(0xFFFCF6));
            }
            Pedido p = pedidos.get(fila);
            if (col == 0) {
                l.setFont(Estilo.PEQUENA.deriveFont(java.awt.Font.BOLD));
                l.setForeground(Estilo.PRINCIPAL_OSCURO);
            } else if (col == 3) {
                l.setFont(Estilo.PEQUENA.deriveFont(java.awt.Font.BOLD));
                l.setForeground(p.estaCancelado() ? Estilo.VERDE : Estilo.ACENTO);
                if (p.estaCancelado()) {
                    l.setText("Pagado");
                }
            } else if (col == 4 && "Web".equals(p.getOrigen())) {
                l.setFont(Estilo.PEQUENA.deriveFont(java.awt.Font.BOLD));
                l.setForeground(new Color(0x2B6CB0));
            }
            return l;
        }
    }

    // ---------- conversión de fechas (JSpinner usa java.util.Date) ----------
    private static Date aDate(LocalDate fecha, LocalTime hora) {
        return Date.from(fecha.atTime(hora).atZone(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate aLocalDate(Date d) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(d);
        return LocalDate.of(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnEliminar;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JComboBox<String> cboCelebracion;
    private javax.swing.JComboBox<String> cboEstado;
    private javax.swing.JComboBox<String> cboMetodo;
    private javax.swing.JComboBox<pe.unheval.goldenbakery.modelo.Producto> cboProducto;
    private javax.swing.JLabel lblAdelanto;
    private javax.swing.JLabel lblAviso;
    private javax.swing.JLabel lblAyuda;
    private javax.swing.JLabel lblAyuda2;
    private javax.swing.JLabel lblCantidad;
    private javax.swing.JLabel lblCelebracion;
    private javax.swing.JLabel lblCliente;
    private javax.swing.JLabel lblError;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JLabel lblFechaEntrega;
    private javax.swing.JLabel lblHoraEntrega;
    private javax.swing.JLabel lblMensaje;
    private javax.swing.JLabel lblMetodo;
    private javax.swing.JLabel lblPagado;
    private javax.swing.JLabel lblPrecio;
    private javax.swing.JLabel lblProducto;
    private javax.swing.JLabel lblRegistro;
    private javax.swing.JLabel lblSaldo;
    private javax.swing.JLabel lblSecCliente;
    private javax.swing.JLabel lblSecDetalle;
    private javax.swing.JLabel lblSecEntrega;
    private javax.swing.JLabel lblSecPago;
    private javax.swing.JLabel lblSecPedidos;
    private javax.swing.JLabel lblTelefono;
    private javax.swing.JLabel lblTema;
    private javax.swing.JLabel lblTitulo;
    private javax.swing.JLabel lblTotal;
    private javax.swing.JLabel lblTxtPagado;
    private javax.swing.JLabel lblTxtSaldo;
    private javax.swing.JLabel lblTxtTotal;
    private javax.swing.JPanel panelCliente;
    private javax.swing.JPanel panelEntrega;
    private javax.swing.JPanel panelFondo;
    private javax.swing.JPanel panelMontos;
    private javax.swing.JPanel panelPedidos;
    private javax.swing.JScrollPane scrollMensaje;
    private javax.swing.JScrollPane scrollPedidos;
    private javax.swing.JSpinner spAdelanto;
    private javax.swing.JSpinner spCantidad;
    private javax.swing.JSpinner spFechaEntrega;
    private javax.swing.JSpinner spHoraEntrega;
    private javax.swing.JSpinner spPrecio;
    private javax.swing.JTable tablaPedidos;
    private javax.swing.JTextField txtCliente;
    private javax.swing.JTextArea txtMensaje;
    private javax.swing.JTextField txtTelefono;
    private javax.swing.JTextField txtTema;
    // End of variables declaration//GEN-END:variables
}
