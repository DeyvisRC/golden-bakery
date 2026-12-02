package pe.unheval.goldenbakery.vista;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import pe.unheval.goldenbakery.datos.Conexion;
import pe.unheval.goldenbakery.datos.UsuarioDAO;

/** Ventana de inicio de sesión. */
public class LoginFrame extends JFrame {

    private final JTextField txtUsuario = Estilo.campo(18);
    private final JPasswordField txtClave = new JPasswordField(18);
    private final JLabel lblError = Estilo.texto(" ", Estilo.PEQUENA, Estilo.ACENTO);
    private final JButton btnIngresar = Estilo.botonPrincipal("Ingresar");

    public LoginFrame() {
        super("Golden Bakery - Iniciar sesión");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(Icono.crear());
        setResizable(false);

        JPanel raiz = new JPanel(new GridLayout(1, 2));
        raiz.add(crearMarca());
        raiz.add(crearFormulario());
        setContentPane(raiz);

        setSize(760, 440);
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(btnIngresar);
    }

    private JPanel crearMarca() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Estilo.PRINCIPAL);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(4, 30, 4, 30);
        p.add(new JLabel(new javax.swing.ImageIcon(Icono.crear().getScaledInstance(90, 90, java.awt.Image.SCALE_SMOOTH))), c);
        JLabel nombre = Estilo.texto("Golden Bakery", new java.awt.Font("Georgia", java.awt.Font.BOLD, 32), Estilo.BLANCO);
        p.add(nombre, c);
        p.add(Estilo.texto("Minitortas personalizadas", Estilo.NORMAL, Estilo.CREMA), c);
        p.add(Estilo.texto("Huánuco · Perú", Estilo.PEQUENA, Estilo.CREMA), c);
        return p;
    }

    private JPanel crearFormulario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Estilo.CREMA);
        p.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(4, 0, 4, 0);

        p.add(Estilo.texto("SISTEMA DE PEDIDOS", Estilo.PEQUENA, Estilo.PRINCIPAL_OSCURO), c);
        p.add(Estilo.texto("Bienvenido", Estilo.TITULO, Estilo.TEXTO), c);
        c.insets = new Insets(14, 0, 4, 0);
        p.add(Estilo.etiqueta("Usuario"), c);
        c.insets = new Insets(0, 0, 4, 0);
        p.add(txtUsuario, c);
        c.insets = new Insets(10, 0, 4, 0);
        p.add(Estilo.etiqueta("Contraseña"), c);
        c.insets = new Insets(0, 0, 4, 0);
        txtClave.setFont(Estilo.NORMAL);
        txtClave.setBorder(Estilo.bordeCampo());
        txtClave.setPreferredSize(new Dimension(10, 36));
        p.add(txtClave, c);
        p.add(lblError, c);
        c.insets = new Insets(10, 0, 0, 0);
        btnIngresar.setPreferredSize(new Dimension(10, 42));
        p.add(btnIngresar, c);
        c.insets = new Insets(14, 0, 0, 0);
        p.add(Estilo.texto("Usuario de prueba: admin / admin123", Estilo.PEQUENA, Estilo.TEXTO_SUAVE), c);

        btnIngresar.addActionListener(e -> ingresar());
        JPanel envoltura = new JPanel(new BorderLayout());
        envoltura.add(p);
        return envoltura;
    }

    private void ingresar() {
        String usuario = txtUsuario.getText().trim();
        String clave = new String(txtClave.getPassword());
        if (usuario.isEmpty() || clave.isEmpty()) {
            lblError.setText("Escribe tu usuario y contraseña.");
            return;
        }
        try {
            String nombre = new UsuarioDAO().iniciarSesion(usuario, clave);
            if (nombre == null) {
                lblError.setText("Usuario o contraseña incorrectos.");
                txtClave.setText("");
                txtClave.requestFocus();
                return;
            }
            new PrincipalFrame(nombre).setVisible(true);
            dispose();
        } catch (SQLException ex) {
            Estilo.error(this, Conexion.explicar(ex));
        }
    }
}
