package dao;

import model.Cliente;
import util.ConexionBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Clase ClienteDAO: Encargada de la persistencia de datos de los clientes.
 * Se han añadido validaciones de negocio para emails duplicados y cambios nulos.
 */
public class ClienteDAO {

    /**
     * REQUISITO PARA VISTA: Recupera la lista de todos los DNIs de los clientes registrados.
     * Utilizado para rellenar de forma limpia los JComboBox de la vista de Reservas.
     */
    public List<String> listarDnisClientes() {
        List<String> listaDnis = new ArrayList<>();
        String sql = "SELECT dni FROM clientes ORDER BY dni ASC";

        // Uso de try-with-resources para garantizar el cierre automático de la conexión
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                listaDnis.add(rs.getString("dni"));
            }

        } catch (SQLException e) {
            System.out.println("Error al listar DNIs en ClienteDAO: " + e.getMessage());
        }

        return listaDnis;
    }

    /**
     * Verifica si un correo electrónico ya está registrado en la base de datos.
     * Útil para evitar duplicados antes de insertar o actualizar.
     * @param email Correo a comprobar.
     * @param idActual ID del cliente actual (0 si es inserción nueva) para permitir mantener su propio email.
     * @return true si el email ya pertenece a otro cliente.
     */
    public boolean emailExiste(String email, int idActual) {
        // Buscamos el email pero excluimos al cliente que estamos editando actualmente
        String sql = "SELECT COUNT(*) FROM clientes WHERE email = ? AND id_cli != ?";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setInt(2, idActual);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Verifica si ya existe un cliente con el mismo DNI o Email.
     * Versión corregida: Agrupa correctamente los operadores lógicos para evitar falsos positivos.
     * @return true si alguno de los dos campos ya está registrado por OTRA persona.
     */
    public boolean existeDniOEmail(String dni, String email, int idActual) {
        // CORRECCIÓN SQL: Agrupamos con paréntesis el (dni = ? OR email = ?) para que el 'AND id_cli != ?' funcione correctamente
        String sql = "SELECT COUNT(*) FROM clientes WHERE (dni = ? OR email = ?) AND id_cli != ?";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, dni);
            ps.setString(2, email);
            ps.setInt(3, idActual);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Persiste un nuevo registro de Cliente en la base de datos tras superar las reglas de unicidad.
     */
    public boolean insertar(Cliente c) {
        // CONTROL DE INTEGRIDAD PREVIO: Bloqueo de transacciones con DNI o Correo ya registrados
        if (existeDniOEmail(c.getDni(), c.getEmail(), 0)) {
            return false; // Retornamos bandera false para abortar el flujo y notificar a la Vista
        }

        String sql = "INSERT INTO clientes(dni, nombre, apellidos, email, telefono) VALUES (?,?,?,?,?)";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            // Mapeo seguro de parámetros mediante PreparedStatement para mitigar ataques de Inyección SQL (SQLi)
            ps.setString(1, c.getDni());
            ps.setString(2, c.getNombre());
            ps.setString(3, c.getApellidos());
            ps.setString(4, c.getEmail());
            ps.setString(5, c.getTelefono());

            return ps.executeUpdate() > 0; // Retorna true si la inserción afectó a 1 o más filas con éxito
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Recupera todas las tuplas de la tabla clientes y las transforma en una colección de objetos de negocio.
     */
    public List<Cliente> listar() {
        List<Cliente> lista = new ArrayList<>();
        String sql = "SELECT * FROM clientes";

        try (Connection con = ConexionBD.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                // Instanciación y mapeo inverso de relacional a objeto POJO (Hidratación del objeto)
                Cliente c = new Cliente();
                c.setIdPers(rs.getInt("id_cli"));
                c.setDni(rs.getString("dni"));
                c.setNombre(rs.getString("nombre"));
                c.setApellidos(rs.getString("apellidos"));
                c.setEmail(rs.getString("email"));
                c.setTelefono(rs.getString("telefono"));
                lista.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Actualiza las propiedades modificables de un cliente existente por medio de su clave primaria.
     */
    public boolean actualizar(Cliente c) {
        // AUDITORÍA DE NEGOCIO: Validar que el nuevo correo electrónico no colisione con el de otro cliente
        if (emailExiste(c.getEmail(), c.getIdPers())) {
            return false;
        }

        String sql = "UPDATE clientes SET dni=?, nombre=?, apellidos=?, email=?, telefono=? WHERE id_cli=?";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, c.getDni());
            ps.setString(2, c.getNombre());
            ps.setString(3, c.getApellidos());
            ps.setString(4, c.getEmail());
            ps.setString(5, c.getTelefono());
            ps.setInt(6, c.getIdPers());

            // ARQUITECTURA EFICIENTE: executeUpdate() devuelve el conteo de filas afectadas.
            // Si el usuario presiona guardar sin haber modificado ningún campo, MySQL devuelve 0.
            int filasAfectadas = ps.executeUpdate();
            return filasAfectadas > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Ejecuta el borrado físico de una tupla identificada por su DNI.
     */
    public boolean eliminar(String dni) {
        String sql = "DELETE FROM clientes WHERE dni=?";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, dni);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Realiza una búsqueda indexada por DNI para recuperar la clave primaria real (id_cli).
     * @return El ID numérico entero, o -1 si el registro no consta en la base de datos.
     */
    public int obtenerIdPorDni(String dni) {
        String sql = "SELECT id_cli FROM clientes WHERE dni = ?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, dni);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_cli"); // Retorna la PK de la tupla hallada
                }
            }
        } catch (SQLException e) {
            System.out.println("Error al buscar ID por DNI: " + e.getMessage());
        }
        return -1; // Centinela que reporta la ausencia de coincidencias
    }
}