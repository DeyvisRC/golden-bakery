package pe.unheval.goldenbakery.vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.print.PrinterException;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import pe.unheval.goldenbakery.datos.PedidoDAO;
import pe.unheval.goldenbakery.modelo.Formato;
import pe.unheval.goldenbakery.modelo.Pago;
import pe.unheval.goldenbakery.modelo.Pedido;

/** Comprobante del pedido (se puede imprimir o guardar como PDF). */
public class ComprobanteDialog extends JDialog {

    public ComprobanteDialog(JFrame padre, Pedido p) {
        super(padre, "Comprobante " + p.getCodigo(), true);

        JEditorPane html = new JEditorPane("text/html", generarHtml(p));
        html.setEditable(false);
        html.setCaretPosition(0);

        JPanel raiz = new JPanel(new BorderLayout(0, 10));
        raiz.setBackground(Estilo.CREMA);
        raiz.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JScrollPane sp = new JScrollPane(html);
        sp.setBorder(BorderFactory.createLineBorder(Estilo.BORDE));
        raiz.add(sp, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botones.setOpaque(false);
        JButton imprimir = Estilo.botonPrincipal("Imprimir");
        JButton cerrar = Estilo.botonSecundario("Cerrar");
        botones.add(cerrar);
        botones.add(imprimir);
        raiz.add(botones, BorderLayout.SOUTH);
        imprimir.addActionListener(e -> {
            try {
                html.print();
            } catch (PrinterException ex) {
                Estilo.error(this, "No se pudo imprimir: " + ex.getMessage());
            }
        });
        cerrar.addActionListener(e -> dispose());

        setContentPane(raiz);
        setSize(460, 680);
        setLocationRelativeTo(padre);
    }

    private static String generarHtml(Pedido p) {
        StringBuilder pagos = new StringBuilder();
        try {
            List<Pago> lista = new PedidoDAO().listarPagos(p.getId());
            for (Pago pg : lista) {
                pagos.append(fila(Formato.diaFechaHora(pg.getFecha()) + " · " + pg.getMetodo(), Formato.soles(pg.getMonto())));
            }
            if (lista.isEmpty()) {
                pagos.append("<tr><td colspan='2' style='color:#6F5A4A'>Sin pagos registrados</td></tr>");
            }
        } catch (SQLException ex) {
            pagos.append("<tr><td colspan='2'>No se pudo leer el historial</td></tr>");
        }
        String saldo = p.estaCancelado()
                ? "<span style='color:#2E8B57'>CANCELADO</span>"
                : "<span style='color:#E9617F'>" + Formato.soles(p.getSaldo()) + "</span>";

        return "<html><body style='font-family:Segoe UI,sans-serif;font-size:11px;color:#3A2A1F;margin:14px'>"
                + "<div style='text-align:center'>"
                + "<div style='font-family:Georgia,serif;font-size:20px;color:#8C6316'><b>Golden Bakery</b></div>"
                + "<div style='color:#6F5A4A'>Minitortas personalizadas · Huánuco, Perú<br>WhatsApp +51 933 124 242</div>"
                + "<hr><div style='color:#6F5A4A'>CÓDIGO DE REGISTRO</div>"
                + "<div style='font-family:Georgia,serif;font-size:22px;color:#8C6316'><b>" + p.getCodigo() + "</b></div>"
                + "</div><br>"
                + "<table width='100%' cellpadding='3'>"
                + fila("Registrado el", Formato.diaFechaHora(p.getFechaRegistro()))
                + fila("Cliente", esc(p.getCliente()))
                + fila("Celular", p.getTelefono())
                + fila("Celebración", p.getCelebracion())
                + (p.getTema() == null ? "" : fila("Tema", esc(p.getTema())))
                + (p.getMensaje() == null ? "" : fila("Mensaje", "\"" + esc(p.getMensaje()) + "\""))
                + fila("Entrega", "<b>" + Formato.diaFecha(p.getFechaEntrega()) + " " + Formato.hora(p.getHoraEntrega()) + "</b>")
                + fila("Estado", p.getEstado())
                + "</table><hr>"
                + "<table width='100%' cellpadding='3'>"
                + fila(p.getCantidad() + " × " + esc(p.getProducto()) + " (" + Formato.soles(p.getPrecioUnitario()) + ")",
                        Formato.soles(p.getTotal()))
                + "</table><hr>"
                + "<div style='color:#6F5A4A'>PAGOS REALIZADOS</div>"
                + "<table width='100%' cellpadding='3'>" + pagos + "</table><hr>"
                + "<table width='100%' cellpadding='3' style='font-size:13px'>"
                + fila("<b>TOTAL</b>", "<b>" + Formato.soles(p.getTotal()) + "</b>")
                + fila("<b>PAGADO</b>", "<b style='color:#2E8B57'>" + Formato.soles(p.getMontoPagado()) + "</b>")
                + fila("<b>FALTA CANCELAR</b>", "<b>" + saldo + "</b>")
                + "</table><br>"
                + "<div style='text-align:center;color:#6F5A4A'>¡Gracias por tu pedido! Presenta este código al recoger.</div>"
                + "</body></html>";
    }

    private static String fila(String izq, String der) {
        return "<tr><td>" + izq + "</td><td align='right'>" + der + "</td></tr>";
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
