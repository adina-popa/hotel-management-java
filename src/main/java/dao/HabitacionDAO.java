package dao;

import model.Habitacion;
import util.ConexionBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Clase HabitacionDAO: Implementa el patrón Data Access Object (DAO).
 * Abstrae y centraliza la lógica de persistencia de datos sobre la tabla 'habitaciones'.
 */
public class HabitacionDAO {

    /**
     * Recupera de forma dinámica las habitaciones disponibles para un rango de fechas.
     * Si no se especifican fechas, devuelve el catálogo completo de habitaciones.
     * @param fechaEntrada Límite inferior del rango de reserva (formato YYYY-MM-DD).
     * @param fechaSalida Límite superior del rango de reserva (formato YYYY-MM-DD).
     * @return Lista de números de habitación aptos para su asignación.
     */
    public List<String> obtenerHabitacionesDisponiblesDinamico(String fechaEntrada, String fechaSalida) {
        List<String> lista = new ArrayList<>();
        String sql;

        // EVALUACIÓN DE CONTROL: Si los parámetros están vacíos, se asume consulta de catálogo total
        if (fechaEntrada == null || fechaSalida == null || fechaEntrada.trim().isEmpty() || fechaSalida.trim().isEmpty()) {
            sql = "SELECT num FROM habitaciones ORDER BY num ASC";
        } else {
            // ALGORITMO DE EXCLUSIÓN CRONOLÓGICA TRIPLE:
            // Bloquea cualquier habitación que tenga una reserva CONFIRMADA que se cruce en el rango.
            sql = "SELECT num FROM habitaciones WHERE id_hab NOT IN (" +
                    "    SELECT rh.id_hab FROM reservas r" +
                    "    INNER JOIN reserva_hab rh ON r.id_res = rh.id_res" +
                    "    WHERE UPPER(r.estado) = 'CONFIRMADA' AND (" +
                    "        (r.fecha_entrada <= ? AND r.fecha_salida >= ?) OR " + // Caso 1: Solapamiento interior o idéntico
                    "        (r.fecha_entrada >= ? AND r.fecha_entrada < ?) OR " +  // Caso 2: El inicio de la nueva pisa una existente
                    "        (r.fecha_salida > ? AND r.fecha_salida <= ?)" +       // Caso 3: El final de la nueva pisa una existente
                    "    )" +
                    ") ORDER BY num ASC";
        }

        // TRY-WITH-RESOURCES: Estructura de control que autocierra Connection y PreparedStatement
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            // INYECCIÓN PARAMÉTRICA DEFENSIVA CORREGIDA:
            // Seteamos los parámetros en el orden exacto de los marcadores (?) de la consulta SQL
            if (fechaEntrada != null && fechaSalida != null && !fechaEntrada.trim().isEmpty() && !fechaSalida.trim().isEmpty()) {
                ps.setString(1, fechaEntrada);
                ps.setString(2, fechaSalida);
                ps.setString(3, fechaEntrada);
                ps.setString(4, fechaSalida);
                ps.setString(5, fechaEntrada);
                ps.setString(6, fechaSalida);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    // MAPEO DE DATOS: Extracción del campo primitivo int y conversión segura a String para la UI
                    lista.add(String.valueOf(rs.getInt("num")));
                }
            }
            System.out.println("-> [DEBUG] Carga dinámica del Combo. Habitaciones listadas: " + lista.size());

        } catch (SQLException e) {
            System.out.println("Error en el flujo dinámico de HabitacionDAO: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Recupera el histórico absoluto de números de habitaciones registrados.
     */
    public List<String> listarTodasLasHabitaciones() {
        List<String> lista = new ArrayList<>();
        String sql = "SELECT num FROM habitaciones ORDER BY num ASC";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(String.valueOf(rs.getInt("num")));
            }
        } catch (SQLException e) {
            System.out.println("Error al listar el histórico total de habitaciones: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Obtiene la tarifa unitaria (precio por noche) de una habitación por su número comercial.
     */
    public double obtenerPrecioPorNumero(int numeroHabitacion) {
        String sql = "SELECT precio FROM habitaciones WHERE num = ?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, numeroHabitacion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("precio"); // Retorna el valor decimal mapeado en la BD
                }
            }
        } catch (SQLException e) {
            System.out.println("Error al obtener precio en HabitacionDAO: " + e.getMessage());
        }
        return 0.0;
    }

    /**
     * Valida la existencia de colisiones duplicadas sobre la clave lógica única 'num'.
     * * @param idActual ID del registro en edición (permite ignorar el propio registro al actualizar).
     */
    public boolean numeroExiste(int num, int idActual) {
        // DISCRIMINACIÓN DE CLAVE PRIMARIA: Evita falsos positivos al mantener el número en edición
        String sql = "SELECT COUNT(*) FROM habitaciones WHERE num = ? AND id_hab != ?";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, num);
            ps.setInt(2, idActual);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0; // True si existe colisión de números
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Persiste una nueva entidad Habitación aplicando reglas de consistencia de estados.
     */
    public boolean insertar(Habitacion h) {
        // INTERCEPTACIÓN DEFENSIVA: Valida que el número no esté duplicado antes de escribir
        if (numeroExiste(h.getNumero(), 0)) {
            System.out.println("[ERROR] El número de habitación ya existe.");
            return false;
        }

        String sql = "INSERT INTO habitaciones(num, precio, estado) VALUES (?,?,?)";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, h.getNumero());
            ps.setDouble(2, h.getPrecio());

            // REGLA DE NEGOCIO UNIFICADA: Forzamos de forma interna que toda nueva habitación nazca 'Libre'
            ps.setString(3, "Libre");

            return ps.executeUpdate() > 0; // Retorna verdadero si se modificó al menos una fila
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Devuelve una lista estructurada con todos los objetos POJO de habitaciones (Data Hydration).
     */
    public List<Habitacion> listar() {
        List<Habitacion> lista = new ArrayList<>();
        String sql = "SELECT * FROM habitaciones";
        try (Connection con = ConexionBD.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                // HIDRATACIÓN DE OBJETO: Creación del modelo de datos a partir de las columnas relacionales
                Habitacion h = new Habitacion();
                h.setIdHab(rs.getInt("id_hab"));
                h.setNumero(rs.getInt("num"));
                h.setPrecio(rs.getDouble("precio"));
                h.setEstado(rs.getString("estado"));
                lista.add(h);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    /**
     * Actualiza las propiedades relacionales de una habitación localizada por su PK.
     */
    public boolean actualizar(Habitacion h) {
        if (numeroExiste(h.getNumero(), h.getIdHab())) {
            return false;
        }

        String sql = "UPDATE habitaciones SET num=?, precio=?, estado=? WHERE id_hab=?";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, h.getNumero());
            ps.setDouble(2, h.getPrecio());
            ps.setString(3, h.getEstado());
            ps.setInt(4, h.getIdHab());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Ejecuta el borrado físico de una habitación utilizando su número lógico único.
     */
    public boolean eliminar(int num) {
        String sql = "DELETE FROM habitaciones WHERE num=?";
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, num);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Búsqueda por índice comercial para recuperar la clave primaria interna de la habitación.
     * @return ID numérico de la PK, o -1 si el registro no existe.
     */
    public int obtenerIdPorNumero(int numeroHab) {
        String sql = "SELECT id_hab FROM habitaciones WHERE num = ?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, numeroHab);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_hab");
                }
            }
        } catch (SQLException e) {
            System.out.println("Error al buscar ID por número de habitación: " + e.getMessage());
        }
        return -1;
    }
}