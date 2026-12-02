package pe.unheval.goldenbakery.vista;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Dibuja el ícono de la app (una minitorta) sin necesidad de archivos de imagen. */
public final class Icono {

    private Icono() { }

    public static BufferedImage crear() {
        int s = 128;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // fondo
        g.setColor(Estilo.CREMA);
        g.fillOval(0, 0, s, s);
        // plato
        g.setColor(Estilo.PRINCIPAL_OSCURO);
        g.fillRoundRect(18, 96, 92, 10, 10, 10);
        // torta
        g.setColor(Estilo.ACENTO);
        g.fillRoundRect(28, 56, 72, 42, 14, 14);
        // crema
        g.setColor(Estilo.BLANCO);
        for (int x = 30; x <= 86; x += 14) {
            g.fillOval(x, 50, 16, 16);
        }
        // vela
        g.setColor(Estilo.PRINCIPAL);
        g.fillRoundRect(60, 26, 8, 26, 4, 4);
        g.setColor(new java.awt.Color(0xFFB703));
        g.fillOval(58, 14, 12, 16);
        // detalle
        g.setColor(Estilo.BLANCO);
        g.setStroke(new BasicStroke(3));
        g.drawLine(36, 80, 92, 80);
        g.dispose();
        return img;
    }
}
