package pe.unheval.goldenbakery.vista;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.Border;

/** Colores y tipografía de Golden Bakery (los mismos de la guía de estilos de Figma). */
public final class Estilo {

    public static final Color PRINCIPAL = new Color(0xC8952C);
    public static final Color PRINCIPAL_OSCURO = new Color(0x8C6316);
    public static final Color ACENTO = new Color(0xE9617F);
    public static final Color CREMA = new Color(0xFFF8EE);
    public static final Color BLANCO = Color.WHITE;
    public static final Color TEXTO = new Color(0x3A2A1F);
    public static final Color TEXTO_SUAVE = new Color(0x6F5A4A);
    public static final Color BORDE = new Color(0xEFE3CF);
    public static final Color VERDE = new Color(0x2E8B57);

    public static final Font TITULO = new Font("Georgia", Font.BOLD, 26);
    public static final Font SUBTITULO = new Font("Georgia", Font.BOLD, 18);
    public static final Font NORMAL = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font NEGRITA = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font PEQUENA = new Font("Segoe UI", Font.PLAIN, 12);

    private Estilo() { }

    /** Aplica fuentes y colores generales a toda la aplicación. */
    public static void aplicarGlobal() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignorado) {
            // si Nimbus no está disponible se usa el aspecto por defecto
        }
        UIManager.put("control", CREMA);
        UIManager.put("nimbusBase", PRINCIPAL_OSCURO);
        UIManager.put("nimbusFocus", PRINCIPAL);
        UIManager.put("nimbusSelectionBackground", PRINCIPAL);
        UIManager.put("textForeground", TEXTO);
        UIManager.put("defaultFont", NORMAL);
        UIManager.put("OptionPane.messageFont", NORMAL);
        UIManager.put("OptionPane.buttonFont", NEGRITA);
    }

    public static JButton boton(String texto, Color fondo, Color letra) {
        JButton b = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = getBackground();
                if (!isEnabled()) {
                    c = new Color(c.getRed(), c.getGreen(), c.getBlue(), 110);
                } else if (getModel().isPressed()) {
                    c = c.darker();
                } else if (getModel().isRollover()) {
                    c = mezclar(c, Color.BLACK, 0.12f);
                }
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                if (BLANCO.equals(getBackground())) {
                    g2.setColor(PRINCIPAL);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setBackground(fondo);
        b.setForeground(letra);
        b.setFont(NEGRITA);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));
        return b;
    }

    public static JButton botonPrincipal(String texto) {
        return boton(texto, PRINCIPAL, BLANCO);
    }

    public static JButton botonSecundario(String texto) {
        return boton(texto, BLANCO, TEXTO);
    }

    public static JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(NEGRITA);
        l.setForeground(TEXTO);
        return l;
    }

    public static JLabel texto(String texto, Font fuente, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente);
        l.setForeground(color);
        return l;
    }

    public static JTextField campo(int columnas) {
        JTextField t = new JTextField(columnas);
        t.setFont(NORMAL);
        t.setBorder(bordeCampo());
        t.setPreferredSize(new Dimension(t.getPreferredSize().width, 36));
        return t;
    }

    public static Border bordeCampo() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE, 1, true),
                BorderFactory.createEmptyBorder(4, 10, 4, 10));
    }

    /** Panel blanco con borde redondeado, como las tarjetas de la web. */
    public static JPanel tarjeta() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2.setColor(BORDE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBackground(BLANCO);
        p.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        return p;
    }

    public static void error(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Golden Bakery", JOptionPane.ERROR_MESSAGE);
    }

    public static void aviso(Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Golden Bakery", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void marcarError(JComponent c, boolean error) {
        c.setBorder(error
                ? BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ACENTO, 2, true),
                        BorderFactory.createEmptyBorder(3, 9, 3, 9))
                : bordeCampo());
    }

    static Color mezclar(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
