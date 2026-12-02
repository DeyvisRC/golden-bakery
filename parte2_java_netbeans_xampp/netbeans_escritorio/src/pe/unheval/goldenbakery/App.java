package pe.unheval.goldenbakery;

import java.util.Locale;
import javax.swing.SwingUtilities;
import pe.unheval.goldenbakery.vista.Estilo;
import pe.unheval.goldenbakery.vista.FormularioPedido;

/**
 * GOLDEN BAKERY - Sistema de pedidos de minitortas personalizadas.
 * Programación 1 - Ingeniería Industrial - UNHEVAL.
 *
 * Clase principal: abre el formulario de pedidos (diseñado en NetBeans).
 */
public class App {

    public static void main(String[] args) {
        Locale.setDefault(new Locale("es", "PE"));
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicarGlobal();
            new FormularioPedido().setVisible(true);
        });
    }
}
