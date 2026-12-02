package pe.unheval.goldenbakery.datos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioDAO {

    /**
     * Verifica usuario y clave. La clave se compara cifrada con SHA-256.
     * @return el nombre del usuario, o null si los datos son incorrectos.
     */
    public String iniciarSesion(String usuario, String clave) throws SQLException {
        String sql = "SELECT nombre FROM usuarios WHERE usuario = ? AND clave = SHA2(?, 256)";
        try (Connection cn = Conexion.obtener();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario);
            ps.setString(2, clave);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}
