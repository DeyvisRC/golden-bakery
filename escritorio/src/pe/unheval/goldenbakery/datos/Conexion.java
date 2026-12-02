package pe.unheval.goldenbakery.datos;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Conexión a la base de datos MySQL de XAMPP.
 * Por defecto usa localhost:3306, usuario root sin contraseña (lo normal en XAMPP).
 * Si tu MySQL tiene otra clave, crea un archivo "conexion.properties" junto al .jar con:
 *   host=localhost
 *   puerto=3306
 *   base=golden_bakery
 *   usuario=root
 *   clave=
 */
public final class Conexion {

    private static String url;
    private static String usuario;
    private static String clave;

    private Conexion() { }

    static {
        Properties p = new Properties();
        File archivo = new File("conexion.properties");
        if (archivo.exists()) {
            try (InputStream in = new FileInputStream(archivo)) {
                p.load(in);
            } catch (Exception e) {
                System.err.println("No se pudo leer conexion.properties: " + e.getMessage());
            }
        }
        String host = p.getProperty("host", "localhost");
        String puerto = p.getProperty("puerto", "3306");
        String base = p.getProperty("base", "golden_bakery");
        usuario = p.getProperty("usuario", "root");
        clave = p.getProperty("clave", "");
        url = "jdbc:mysql://" + host + ":" + puerto + "/" + base
                + "?useSSL=false&allowPublicKeyRetrieval=true"
                + "&serverTimezone=America/Lima&characterEncoding=UTF-8";
    }

    public static Connection obtener() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    /** Mensaje entendible cuando MySQL no responde. */
    public static String explicar(SQLException e) {
        String estado = e.getSQLState();
        if (estado != null && estado.startsWith("08")) {
            return "No se pudo conectar con MySQL.\n\n"
                    + "1. Abre el Panel de Control de XAMPP.\n"
                    + "2. Pulsa \"Start\" en MySQL.\n"
                    + "3. Vuelve a intentarlo.";
        }
        if (e.getErrorCode() == 1049) {
            return "La base de datos 'golden_bakery' no existe.\n\n"
                    + "Impórtala en phpMyAdmin con el archivo base_de_datos/golden_bakery.sql";
        }
        return "Error de base de datos:\n" + e.getMessage();
    }
}
