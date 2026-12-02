package pe.unheval.goldenbakery.vista;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import pe.unheval.goldenbakery.datos.Conexion;
import pe.unheval.goldenbakery.datos.PedidoDAO;
import pe.unheval.goldenbakery.datos.ProductoDAO;
import pe.unheval.goldenbakery.modelo.Formato;
import pe.unheval.goldenbakery.modelo.Pedido;
import pe.unheval.goldenbakery.modelo.Producto;

/** Formulario para registrar un pedido nuevo o modificar uno existente. */
public class PedidoDialog extends JDialog {

    private final Pedido original;        // null = pedido nuevo
    private Pedido guardado;

    // Datos del cliente
    private final JTextField txtCliente = Estilo.campo(22);
    private final JTextField txtTelefono = Estilo.campo(12);
    // Detalle del pedido
    private final JComboBox<Producto> cboProducto = new JComboBox<>();
    private final JSpinner spCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
    private final JSpinner spPrecio = new JSpinner(new SpinnerNumberModel(25.0, 1.0, 999.0, 0.5));
    private final JComboBox<String> cboCelebracion = new JComboBox<>(Pedido.CELEBRACIONES);
    private final JTextField txtTema = Estilo.campo(22);
    private final JTextArea txtMensaje = new JTextArea(3, 22);
    // Fechas
    private final JLabel lblRegistro = Estilo.texto("", Estilo.NEGRITA, Estilo.PRINCIPAL_OSCURO);
    private final JSpinner spFechaEntrega = new JSpinner(new SpinnerDateModel());
    private final JSpinner spHoraEntrega = new JSpinner(new SpinnerDateModel());
    private final JComboBox<String> cboEstado = new JComboBox<>(Pedido.ESTADOS);
    // Pago
    private final JSpinner spAdelanto = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 999.0, 1.0));
    private final JComboBox<String> cboMetodo = new JComboBox<>(Pedido.METODOS_PAGO);
    private final JLabel lblTotal = Estilo.texto("", new Font("Georgia", Font.BOLD, 22), Estilo.PRINCIPAL_OSCURO);
    private final JLabel lblPagado = Estilo.texto("", new Font("Georgia", Font.BOLD, 22), Estilo.VERDE);
    private final JLabel lblSaldo = Estilo.texto("", new Font("Georgia", Font.BOLD, 22), Estilo.ACENTO);
    private final JLabel lblError = Estilo.texto(" ", Estilo.PEQUENA, Estilo.ACENTO);

    private Timer reloj;

    public PedidoDialog(JFrame padre, Pedido pedido) {
        super(padre, pedido == null ? "Nuevo pedido" : "Modificar pedido " + pedido.getCodigo(), true);
        this.original = pedido;

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBackground(Estilo.CREMA);
        raiz.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel titulo = new JPanel(new GridLayout(2, 1));
        titulo.setOpaque(false);
        titulo.add(Estilo.texto(pedido == null ? "Registrar nuevo pedido" : "Pedido " + pedido.getCodigo(),
                Estilo.TITULO, Estilo.TEXTO));
        titulo.add(lblRegistro);
        raiz.add(titulo, BorderLayout.NORTH);

        JPanel columnas = new JPanel(new GridLayout(1, 2, 16, 0));
        columnas.setOpaque(false);
        columnas.add(crearColumnaIzquierda());
        columnas.add(crearColumnaDerecha());
        raiz.add(columnas, BorderLayout.CENTER);
        raiz.add(crearBotones(), BorderLayout.SOUTH);
        setContentPane(raiz);

        configurarCampos();
        if (pedido == null) {
            // Fecha y hora de registro en vivo hasta que se guarde
            reloj = new Timer(1000, e -> lblRegistro.setText("Se registrará el: " + Formato.reloj(LocalDateTime.now())));
            reloj.setInitialDelay(0);
            reloj.start();
        } else {
            llenar(pedido);
        }
        recalcular();

        pack();
        setMinimumSize(new Dimension(880, getHeight()));
        setLocationRelativeTo(padre);
    }

    // ================= DISEÑO =================
    private JPanel crearColumnaIzquierda() {
        JPanel t = Estilo.tarjeta();
        t.setLayout(new GridBagLayout());
        GridBagConstraints c = base();
        seccion(t, c, "Datos del cliente");
        fila(t, c, "Nombre del cliente *", txtCliente);
        fila(t, c, "Celular (9 dígitos) *", txtTelefono);
        seccion(t, c, "Detalle del pedido");
        fila(t, c, "Producto *", cboProducto);
        JPanel cantPrecio = new JPanel(new GridLayout(1, 2, 10, 0));
        cantPrecio.setOpaque(false);
        cantPrecio.add(conTitulo("Cantidad", spCantidad));
        cantPrecio.add(conTitulo("Precio unitario (S/)", spPrecio));
        c.insets = new Insets(4, 0, 4, 0);
        t.add(cantPrecio, c);
        fila(t, c, "¿Qué celebra?", cboCelebracion);
        fila(t, c, "Personaje o tema", txtTema);
        txtMensaje.setFont(Estilo.NORMAL);
        txtMensaje.setLineWrap(true);
        txtMensaje.setWrapStyleWord(true);
        JScrollPane sp = new JScrollPane(txtMensaje);
        sp.setBorder(Estilo.bordeCampo());
        fila(t, c, "Mensaje en la torta", sp);
        return t;
    }

    private JPanel crearColumnaDerecha() {
        JPanel t = Estilo.tarjeta();
        t.setLayout(new GridBagLayout());
        GridBagConstraints c = base();
        seccion(t, c, "Entrega");
        JPanel fechas = new JPanel(new GridLayout(1, 2, 10, 0));
        fechas.setOpaque(false);
        fechas.add(conTitulo("Día de entrega *", spFechaEntrega));
        fechas.add(conTitulo("Hora de entrega", spHoraEntrega));
        c.insets = new Insets(4, 0, 4, 0);
        t.add(fechas, c);
        fila(t, c, "Estado", cboEstado);

        seccion(t, c, "Pago");
        JPanel pago = new JPanel(new GridLayout(1, 2, 10, 0));
        pago.setOpaque(false);
        pago.add(conTitulo(original == null ? "Adelanto (S/)" : "Pagado (usa \"Registrar pago\")", spAdelanto));
        pago.add(conTitulo("Método de pago", cboMetodo));
        c.insets = new Insets(4, 0, 4, 0);
        t.add(pago, c);

        JPanel montos = new JPanel(new GridLayout(2, 3, 10, 0));
        montos.setOpaque(false);
        montos.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(Estilo.PRINCIPAL, 4, 3),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        montos.add(Estilo.texto("Total", Estilo.PEQUENA, Estilo.TEXTO_SUAVE));
        montos.add(Estilo.texto("Pagado", Estilo.PEQUENA, Estilo.TEXTO_SUAVE));
        montos.add(Estilo.texto("Falta cancelar", Estilo.PEQUENA, Estilo.TEXTO_SUAVE));
        montos.add(lblTotal);
        montos.add(lblPagado);
        montos.add(lblSaldo);
        c.insets = new Insets(14, 0, 4, 0);
        t.add(montos, c);

        c.weighty = 1;
        c.anchor = GridBagConstraints.NORTH;
        t.add(lblError, c);
        return t;
    }

    private JPanel crearBotones() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        p.setOpaque(false);
        JButton cancelar = Estilo.botonSecundario("Cancelar");
        JButton guardar = Estilo.botonPrincipal(original == null ? "Registrar pedido" : "Guardar cambios");
        p.add(cancelar);
        p.add(guardar);
        cancelar.addActionListener(e -> cerrar());
        guardar.addActionListener(e -> guardar());
        getRootPane().setDefaultButton(guardar);
        return p;
    }

    private static GridBagConstraints base() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        return c;
    }

    private static void seccion(JPanel p, GridBagConstraints c, String texto) {
        c.insets = new Insets(p.getComponentCount() == 0 ? 0 : 12, 0, 4, 0);
        p.add(Estilo.texto(texto.toUpperCase(), Estilo.PEQUENA, Estilo.PRINCIPAL_OSCURO), c);
    }

    private static void fila(JPanel p, GridBagConstraints c, String titulo, JComponent campo) {
        c.insets = new Insets(4, 0, 4, 0);
        p.add(conTitulo(titulo, campo), c);
    }

    private static JPanel conTitulo(String titulo, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        JLabel l = Estilo.texto(titulo, Estilo.PEQUENA, Estilo.TEXTO);
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        p.add(l, BorderLayout.NORTH);
        campo.setFont(Estilo.NORMAL);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    // ================= LÓGICA =================
    private void configurarCampos() {
        try {
            for (Producto pr : new ProductoDAO().listarActivos()) {
                cboProducto.addItem(pr);
            }
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
        spFechaEntrega.setEditor(new JSpinner.DateEditor(spFechaEntrega, "EEE dd/MM/yyyy"));
        spHoraEntrega.setEditor(new JSpinner.DateEditor(spHoraEntrega, "hh:mm a"));
        // Por defecto: entrega mañana a las 4:00 p. m.
        spFechaEntrega.setValue(aDate(LocalDate.now().plusDays(1), LocalTime.NOON));
        spHoraEntrega.setValue(aDate(LocalDate.now(), LocalTime.of(16, 0)));

        cboProducto.addActionListener(e -> {
            Producto pr = (Producto) cboProducto.getSelectedItem();
            if (pr != null) {
                spPrecio.setValue(pr.getPrecio().doubleValue());
            }
            recalcular();
        });
        if (cboProducto.getItemCount() > 0) {
            spPrecio.setValue(((Producto) cboProducto.getItemAt(0)).getPrecio().doubleValue());
        }
        spCantidad.addChangeListener(e -> recalcular());
        spPrecio.addChangeListener(e -> recalcular());
        spAdelanto.addChangeListener(e -> recalcular());

        if (original != null) {
            spAdelanto.setEnabled(false);   // los pagos se registran aparte, con su fecha y hora
            cboMetodo.setEnabled(false);
        }
    }

    private void llenar(Pedido p) {
        lblRegistro.setText("Registrado el: " + Formato.diaFechaHora(p.getFechaRegistro()) + "   ·   Origen: " + p.getOrigen());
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
        spAdelanto.setValue(p.getMontoPagado().doubleValue());
    }

    private BigDecimal total() {
        return BigDecimal.valueOf((Double) spPrecio.getValue())
                .multiply(BigDecimal.valueOf((Integer) spCantidad.getValue()))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal pagado() {
        return BigDecimal.valueOf((Double) spAdelanto.getValue()).setScale(2, RoundingMode.HALF_UP);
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
        String nombre = txtCliente.getText().trim();
        boolean malNombre = nombre.length() < 3;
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

        try {
            PedidoDAO dao = new PedidoDAO();
            if (original == null) {
                String codigo = dao.registrar(p, pagado(), (String) cboMetodo.getSelectedItem());
                Estilo.aviso(this, "Pedido registrado con el código " + codigo + "\n\n"
                        + "Registrado el: " + Formato.diaFechaHora(p.getFechaRegistro()) + "\n"
                        + "Total: " + Formato.soles(p.getTotal()) + "\n"
                        + "Pagado: " + Formato.soles(p.getMontoPagado()) + "\n"
                        + "Falta cancelar: " + Formato.soles(p.getSaldo()) + "\n"
                        + "Entrega: " + Formato.diaFecha(p.getFechaEntrega()) + " " + Formato.hora(p.getHoraEntrega()));
            } else {
                dao.modificar(p);
            }
            guardado = p;
            cerrar();
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
    }

    private void cerrar() {
        if (reloj != null) {
            reloj.stop();
        }
        dispose();
    }

    /** El pedido guardado, o null si se canceló. */
    public Pedido getGuardado() {
        return guardado;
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
}
