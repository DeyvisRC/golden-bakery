package pe.unheval.goldenbakery.vista;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import pe.unheval.goldenbakery.datos.Conexion;
import pe.unheval.goldenbakery.datos.PedidoDAO;
import pe.unheval.goldenbakery.modelo.Formato;
import pe.unheval.goldenbakery.modelo.Pago;
import pe.unheval.goldenbakery.modelo.Pedido;

/** Registra un adelanto o la cancelación de un pedido y muestra el historial de pagos. */
public class PagoDialog extends JDialog {

    private final Pedido pedido;
    private final JSpinner spMonto;
    private final JComboBox<String> cboMetodo = new JComboBox<>(Pedido.METODOS_PAGO);
    private boolean huboPago;

    public PagoDialog(JFrame padre, Pedido pedido) {
        super(padre, "Registrar pago - " + pedido.getCodigo(), true);
        this.pedido = pedido;
        double saldo = pedido.getSaldo().doubleValue();
        spMonto = new JSpinner(new SpinnerNumberModel(saldo, 0.01, saldo, 0.5));

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBackground(Estilo.CREMA);
        raiz.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel cab = new JPanel(new GridLayout(2, 1));
        cab.setOpaque(false);
        cab.add(Estilo.texto("Pago del pedido " + pedido.getCodigo(), Estilo.SUBTITULO, Estilo.TEXTO));
        cab.add(Estilo.texto(pedido.getCliente() + " · " + pedido.getCantidad() + " × " + pedido.getProducto(),
                Estilo.NORMAL, Estilo.TEXTO_SUAVE));
        raiz.add(cab, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0, 12));
        centro.setOpaque(false);
        centro.add(crearMontos(), BorderLayout.NORTH);
        centro.add(crearHistorial(), BorderLayout.CENTER);
        centro.add(crearFormulario(), BorderLayout.SOUTH);
        raiz.add(centro, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botones.setOpaque(false);
        JButton cancelar = Estilo.botonSecundario("Cerrar");
        JButton guardar = Estilo.boton("Registrar pago", Estilo.VERDE, Estilo.BLANCO);
        botones.add(cancelar);
        botones.add(guardar);
        raiz.add(botones, BorderLayout.SOUTH);
        cancelar.addActionListener(e -> dispose());
        guardar.addActionListener(e -> guardar());
        getRootPane().setDefaultButton(guardar);

        setContentPane(raiz);
        setSize(520, 520);
        setLocationRelativeTo(padre);
    }

    private JPanel crearMontos() {
        JPanel t = Estilo.tarjeta();
        t.setLayout(new GridLayout(2, 3, 10, 0));
        t.add(Estilo.texto("Total", Estilo.PEQUENA, Estilo.TEXTO_SUAVE));
        t.add(Estilo.texto("Pagado", Estilo.PEQUENA, Estilo.TEXTO_SUAVE));
        t.add(Estilo.texto("Falta cancelar", Estilo.PEQUENA, Estilo.TEXTO_SUAVE));
        Font f = new Font("Georgia", Font.BOLD, 20);
        t.add(Estilo.texto(Formato.soles(pedido.getTotal()), f, Estilo.PRINCIPAL_OSCURO));
        t.add(Estilo.texto(Formato.soles(pedido.getMontoPagado()), f, Estilo.VERDE));
        t.add(Estilo.texto(Formato.soles(pedido.getSaldo()), f, Estilo.ACENTO));
        return t;
    }

    private JScrollPane crearHistorial() {
        DefaultTableModel m = new DefaultTableModel(new String[]{"Fecha y hora del pago", "Método", "Monto"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        try {
            for (Pago p : new PedidoDAO().listarPagos(pedido.getId())) {
                m.addRow(new Object[]{Formato.diaFechaHora(p.getFecha()), p.getMetodo(), Formato.soles(p.getMonto())});
            }
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
        JTable t = new JTable(m);
        t.setRowHeight(28);
        t.setFont(Estilo.NORMAL);
        t.getColumnModel().getColumn(0).setPreferredWidth(260);
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Estilo.BORDE),
                m.getRowCount() == 0 ? "Historial de pagos (aún no hay pagos)" : "Historial de pagos"));
        sp.setPreferredSize(new Dimension(400, 150));
        return sp;
    }

    private JPanel crearFormulario() {
        JPanel p = new JPanel(new GridLayout(2, 2, 10, 4));
        p.setOpaque(false);
        p.add(Estilo.etiqueta("Monto a pagar (S/)"));
        p.add(Estilo.etiqueta("Método"));
        spMonto.setFont(Estilo.NORMAL);
        cboMetodo.setFont(Estilo.NORMAL);
        p.add(spMonto);
        p.add(cboMetodo);
        return p;
    }

    private void guardar() {
        BigDecimal monto = BigDecimal.valueOf((Double) spMonto.getValue()).setScale(2, RoundingMode.HALF_UP);
        try {
            new PedidoDAO().registrarPago(pedido.getId(), monto, (String) cboMetodo.getSelectedItem());
            huboPago = true;
            BigDecimal saldo = pedido.getSaldo().subtract(monto);
            Estilo.aviso(this, "Pago de " + Formato.soles(monto) + " registrado.\n"
                    + (saldo.signum() <= 0 ? "¡El pedido quedó totalmente cancelado!"
                    : "Falta cancelar: " + Formato.soles(saldo)));
            dispose();
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
    }

    public boolean huboPago() {
        return huboPago;
    }
}
