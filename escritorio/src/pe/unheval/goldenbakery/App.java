package pe.unheval.goldenbakery;

import java.util.Locale;
import javax.swing.SwingUtilities;
import pe.unheval.goldenbakery.vista.Estilo;
import pe.unheval.goldenbakery.vista.LoginFrame;

/**
 * GOLDEN BAKERY - Sistema de pedidos de minitortas personalizadas.
 * Programación 1 - Ingeniería Industrial - UNHEVAL.
 *
 * Clase principal: arranca la aplicación mostrando el inicio de sesión.
 */
public class App {

    public static void main(String[] args) {
        Locale.setDefault(new Locale("es", "PE"));
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicarGlobal();
            new LoginFrame().setVisible(true);
        });
    }
}
