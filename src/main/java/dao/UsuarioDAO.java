package dao;

import model.Usuario;
import util.ConexionBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Clase UsuarioDAO: Gestiona el acceso a datos para la entidad Usuario.
 * Optimizada para usar únicamente PreparedStatement y cierres automáticos eficientes.
 */
public class UsuarioDAO {

    /**
     * Registra un nuevo usuario en el sistema.
     * @param u Objeto Usuario con credenciales y rol.
     * @return true si se insertó correctamente.
     */
    public boolean insertarUsuario(Usuario u) {
        String sql = "INSERT INTO usuarios(usuario, password, rol) VALUES (?,?,?)";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, u.getUsuario());
            ps.setString(2, u.getPassword());
            ps.setString(3, u.getRol());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Obtiene todos los usuarios registrados (Admin, Recepcionistas, etc.).
     * OPTIMIZADO: Se cambió Statement por PreparedStatement para seguir la directiva del profesor.
     * @return Lista de usuarios.
     */
    public List<Usuario> listarUsuarios() {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT * FROM usuarios";

        // Usamos PreparedStatement en lugar de Statement común por rendimiento y consistencia
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Usuario u = new Usuario();
                u.setIdUs(rs.getInt("id_usuario"));
                u.setUsuario(rs.getString("usuario"));
                u.setPassword(rs.getString("password"));
                u.setRol(rs.getString("rol"));
                lista.add(u);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Elimina un usuario por su ID.
     * @param id Identificador único del usuario.
     * @return true si el registro fue borrado.
     */
    public boolean eliminarUsuario(int id) {
        String sql = "DELETE FROM usuarios WHERE id_usuario=?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Valida las credenciales de acceso en el login.
     * @param usuario Nombre de usuario.
     * @param password Contraseña.
     * @return El rol del usuario si es correcto (ADMIN/RECEPCIONISTA), null si falla.
     */
    public String login(String usuario, String password) {
        String sql = "SELECT rol FROM usuarios WHERE usuario=? AND password=?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, usuario);
            ps.setString(2, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("rol");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Actualiza la información de un usuario existente.
     * @param u Objeto Usuario con los nuevos datos.
     * @return true si la actualización tuvo éxito.
     */
    public boolean modificarUsuario(Usuario u) {
        String sql = "UPDATE usuarios SET usuario=?, password=?, rol=? WHERE id_usuario=?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, u.getUsuario());
            ps.setString(2, u.getPassword());
            ps.setString(3, u.getRol());
            ps.setInt(4, u.getIdUs());

            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Verifica si un nombre de usuario ya está ocupado en la base de datos.
     * Útil para validaciones antes de insertar un nuevo usuario.
     * @param usuario Nombre a comprobar.
     * @return true si el usuario ya existe.
     */
    public boolean existeUsuario(String usuario) {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE usuario=?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}