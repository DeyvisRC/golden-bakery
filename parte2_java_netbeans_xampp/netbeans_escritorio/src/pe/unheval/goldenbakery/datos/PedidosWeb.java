package pe.unheval.goldenbakery.datos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Trae a la base de datos de XAMPP los pedidos hechos en la página web.
 *
 * La página está publicada en internet (Netlify) y los clientes piden desde cualquier
 * celular o PC. Como esos aparatos no pueden llegar al XAMPP de la tienda, cada pedido
 * espera en un buzón en internet (/api/pedidos). Esta clase:
 *   1. descarga los pedidos pendientes del buzón (con la clave de la tienda),
 *   2. los guarda en MySQL con origen "Web",
 *   3. los borra del buzón.
 *
 * La clave se guarda en conexion.properties (clave_web=...), nunca en el código.
 */
public class PedidosWeb {

    public static final String BUZON_POR_DEFECTO = "https://golden-bakery-p20u.netlify.app/api/pedidos";

    /** La clave de la tienda falta o no es la correcta. */
    public static class ClaveIncorrectaException extends IOException {
        public ClaveIncorrectaException() {
            super("Clave de pedidos web incorrecta");
        }
    }

    private final PedidoDAO dao = new PedidoDAO();

    private String buzon() {
        return Conexion.ajuste("web_url", BUZON_POR_DEFECTO);
    }

    public static boolean tieneClave() {
        return !Conexion.ajuste("clave_web", "").isEmpty();
    }

    /**
     * Revisa el buzón una vez.
     * @return cuántos pedidos nuevos se guardaron en la base de datos
     */
    public int sincronizar() throws IOException, SQLException {
        String clave = Conexion.ajuste("clave_web", "");
        if (clave.isEmpty()) {
            throw new ClaveIncorrectaException();
        }
        int nuevos = 0;
        for (String linea : descargar(clave)) {
            String[] c = linea.split("\t", -1);
            if (c.length < 12) {
                continue;
            }
            for (int i = 0; i < c.length; i++) {
                c[i] = URLDecoder.decode(c[i], "UTF-8");
            }
            boolean guardado = dao.importarWeb(c[0], c[1], c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4]),
                    new BigDecimal(c[5]), new BigDecimal(c[6]), c[7], c[8], c[9],
                    LocalDate.parse(c[10]),
                    LocalDateTime.parse(c[11], DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            if (guardado) {
                nuevos++;
            }
            // Ya está en MySQL (recién guardado o de antes): se quita del buzón
            borrar(clave, c[0]);
        }
        return nuevos;
    }

    private List<String> descargar(String clave) throws IOException {
        HttpURLConnection con = abrir(buzon(), "GET", clave);
        try {
            revisar(con);
            List<String> lineas = new ArrayList<>();
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = in.readLine()) != null) {
                    if (!linea.trim().isEmpty()) {
                        lineas.add(linea);
                    }
                }
            }
            return lineas;
        } finally {
            con.disconnect();
        }
    }

    private void borrar(String clave, String codigo) throws IOException {
        HttpURLConnection con = abrir(buzon() + "?codigo=" + URLEncoder.encode(codigo, "UTF-8"), "DELETE", clave);
        try {
            revisar(con);
        } finally {
            con.disconnect();
        }
    }

    private static HttpURLConnection abrir(String direccion, String metodo, String clave) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(direccion).openConnection();
        con.setRequestMethod(metodo);
        con.setConnectTimeout(8000);
        con.setReadTimeout(15000);
        con.setUseCaches(false);
        con.setRequestProperty("X-Clave", clave);
        con.setRequestProperty("User-Agent", "GoldenBakery-Escritorio");
        return con;
    }

    private static void revisar(HttpURLConnection con) throws IOException {
        int codigo = con.getResponseCode();
        if (codigo == 403) {
            throw new ClaveIncorrectaException();
        }
        if (codigo != 200) {
            throw new IOException("El buzón de pedidos respondió " + codigo);
        }
    }
}
