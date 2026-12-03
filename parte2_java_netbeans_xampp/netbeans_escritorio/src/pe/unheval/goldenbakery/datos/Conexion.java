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
    private static final File ARCHIVO = new File("conexion.properties");
    private static final Properties p = new Properties();

    private Conexion() { }

    /** Un ajuste de conexion.properties (por ejemplo, clave_web para el buzón de pedidos de la web). */
    public static String ajuste(String nombre, String porDefecto) {
        return p.getProperty(nombre, porDefecto).trim();
    }

    /** Guarda un ajuste en conexion.properties, junto al programa. */
    public static void guardarAjuste(String nombre, String valor) throws java.io.IOException {
        p.setProperty(nombre, valor);
        try (java.io.OutputStream out = new java.io.FileOutputStream(ARCHIVO)) {
            p.store(out, "Golden Bakery - configuracion de esta computadora");
        }
    }

    static {
        File archivo = ARCHIVO;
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
                    + "Impórtala en phpMyAdmin con el archivo xampp/base_de_datos/golden_bakery.sql";
        }
        return "Error de base de datos:\n" + e.getMessage();
    }

    /**
     * Prueba de conexión: en NetBeans, clic derecho en este archivo > Run File (Shift+F6).
     * Muestra a qué servidor, puerto y base de datos se conecta la aplicación y sus tablas.
     */
    public static void main(String[] args) {
        System.out.println("=== PRUEBA DE CONEXION - GOLDEN BAKERY ===");
        System.out.println("URL JDBC : " + url);
        System.out.println("Usuario  : " + usuario);
        System.out.println("Clave    : " + (clave.isEmpty() ? "(vacia, la de XAMPP por defecto)" : "******"));
        try (Connection cn = obtener();
             java.sql.Statement st = cn.createStatement();
             java.sql.ResultSet rs = st.executeQuery(
                     "SELECT TABLE_NAME, TABLE_TYPE, TABLE_ROWS FROM information_schema.TABLES "
                     + "WHERE TABLE_SCHEMA = DATABASE() ORDER BY TABLE_TYPE, TABLE_NAME")) {
            java.sql.DatabaseMetaData md = cn.getMetaData();
            System.out.println("Servidor : " + md.getDatabaseProductName() + " " + md.getDatabaseProductVersion());
            System.out.println("Base     : " + cn.getCatalog());
            System.out.println("RESULTADO: CONECTADO CORRECTAMENTE");
            System.out.println();
            System.out.println("Tablas de la base de datos:");
            while (rs.next()) {
                String filas = rs.getString(3) == null ? "-" : rs.getString(3);
                System.out.printf("  %-12s %-8s filas: %s%n", rs.getString(1),
                        "VIEW".equals(rs.getString(2)) ? "(vista)" : "(tabla)", filas);
            }
        } catch (SQLException e) {
            System.out.println("RESULTADO: NO SE PUDO CONECTAR");
            System.out.println(explicar(e));
        }
    }
}
