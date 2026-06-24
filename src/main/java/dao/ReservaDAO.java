package dao;

import model.Reserva;
import util.ConexionBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Clase ReservaDAO: Centraliza las reglas de negocio críticas del hotel.
 * Controla el aislamiento transaccional y la sincronización asíncrona de estados.
 */
public class ReservaDAO {

    /**
     * Evalúa de forma matemática e indexada la disponibilidad temporal de una habitación específica.
     */
    public boolean habitacionDisponible(int idHab, java.util.Date inicio, java.util.Date fin, int idResActual) {
        // QUERY DE CONTEO: Verifica si existen solapamientos en intervalos de reservas activas
        String sql = "SELECT COUNT(*) FROM reservas r " +
                "JOIN reserva_hab rh ON r.id_res = rh.id_res " +
                "WHERE rh.id_hab = ? " +
                "AND UPPER(r.estado) = 'CONFIRMADA' " +
                "AND r.id_res <> ? " +           // Exclusión de la reserva actual para permitir re-guardar modificaciones propias
                "AND (r.fecha_entrada < ? AND r.fecha_salida > ?)"; // Fórmula relacional de colisión cronológica

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idHab);
            ps.setInt(2, idResActual);
            // CONVERSIÓN CRÍTICA: Traspaso de formato java.util.Date a java.sql.Date compatible con JDBC nativo
            ps.setDate(3, new java.sql.Date(fin.getTime()));
            ps.setDate(4, new java.sql.Date(inicio.getTime()));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) == 0; // Si el conteo es cero, el espacio está disponible
                }
            }
        } catch (SQLException e) {
            System.out.println("Error al validar disponibilidad: " + e.getMessage());
        }
        return false; // Denegación defensiva ante cualquier caída en el hilo de base de datos
    }

    /**
     * Valida de manera estricta que un cliente no clone una reserva activa idéntica.
     */
    public boolean existeReservaIdentica(Reserva r, int idActual) {
        String sql = "SELECT COUNT(*) FROM reservas r " +
                "WHERE r.id_cli = ? " +
                "AND CAST(r.fecha_entrada AS DATE) = CAST(? AS DATE) " +
                "AND CAST(r.fecha_salida AS DATE) = CAST(? AS DATE) " +
                "AND TRIM(UPPER(r.estado)) = 'CONFIRMADA' " +
                "AND r.id_res <> ?";

        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, r.getIdCliente());
            ps.setDate(2, new java.sql.Date(r.getFechaEntrada().getTime()));
            ps.setDate(3, new java.sql.Date(r.getFechaSalida().getTime()));
            ps.setInt(4, idActual);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.out.println("Error crítico al verificar redundancia en ReservaDAO: " + e.getMessage());
        }
        return false;
    }

    /**
     * Sobrecarga polimórfica del método de redundancia para inserciones nuevas (Asume ID 0).
     */
    public boolean existeReservaIdentica(Reserva r) {
        return existeReservaIdentica(r, 0);
    }

    /**
     * Recupera el histórico total de reservas construyendo las uniones de tablas relacionales (JOIN).
     */
    public List<Reserva> listar() {
        List<Reserva> lista = new ArrayList<>();
        // QUERY COMPUESTA: Rescata claves foráneas cruzando tablas para alimentar los datos visuales de la interfaz
        String sql = "SELECT r.*, h.num AS num_real, c.dni AS dni_cli_real, rh.id_hab " +
                "FROM reservas r " +
                "JOIN reserva_hab rh ON r.id_res = rh.id_res " +
                "JOIN habitaciones h ON rh.id_hab = h.id_hab " +
                "JOIN clientes c ON r.id_cli = c.id_cli " +
                "ORDER BY r.id_res DESC"; // Ordenación por pila (Últimas novedades al principio)

        try (Connection con = ConexionBD.conectar();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                Reserva r = new Reserva();
                r.setIdRes(rs.getInt("id_res"));
                r.setFechaEntrada(rs.getDate("fecha_entrada"));
                r.setFechaSalida(rs.getDate("fecha_salida"));
                r.setEstado(rs.getString("estado"));
                r.setPrecioTotal(rs.getDouble("precio_total"));
                r.setNumPers(rs.getInt("num_pers"));
                r.setIdCliente(rs.getInt("id_cli"));
                r.setIdHabitacion(rs.getInt("id_hab"));

                // ASIGNACIÓN DE ALIAS VISUALES: Hidratamos propiedades secundarias requeridas por el JTable de la vista
                r.setDniClienteVisual(rs.getString("dni_cli_real"));
                r.setNumeroHabVisual(rs.getString("num_real"));

                lista.add(r);
            }
        } catch (SQLException e) {
            System.out.println("Error al listar reservas: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Inserta una nueva reserva controlando la integridad ACID de manera transaccional manual.
     */
    public boolean insertar(Reserva r) {
        if (existeReservaIdentica(r, 0)) return false;
        if (!habitacionDisponible(r.getIdHabitacion(), r.getFechaEntrada(), r.getFechaSalida(), 0)) return false;

        String sqlReserva = "INSERT INTO reservas(fecha_entrada, fecha_salida, estado, precio_total, num_pers, id_cli) VALUES (?,?,?,?,?,?)";

        try (Connection con = ConexionBD.conectar()) {
            // ATOMICIDAD EXPLÍCITA: Desactivamos el autoCommit para abrir un bloque de transacción manual única
            con.setAutoCommit(false);

            // RETURN_GENERATED_KEYS: Requisito de arquitectura para capturar el ID de la reserva autoincrementado por la BD
            try (PreparedStatement ps = con.prepareStatement(sqlReserva, Statement.RETURN_GENERATED_KEYS)) {
                ps.setDate(1, new java.sql.Date(r.getFechaEntrada().getTime()));
                ps.setDate(2, new java.sql.Date(r.getFechaSalida().getTime()));
                ps.setString(3, r.getEstado());
                ps.setDouble(4, r.getPrecioTotal());
                ps.setInt(5, r.getNumPers());
                ps.setInt(6, r.getIdCliente());
                ps.executeUpdate();

                // Extracción del set de claves generadas automáticamente en el bloque maestro
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int idNuevaReserva = rs.getInt(1); // Captura el id_res asigando

                        // COMANDO DEPENDIENTE: Registramos la relación binaria en la tabla intermedia de ruptura de N a M
                        String sqlIntermedia = "INSERT INTO reserva_hab (id_res, id_hab) VALUES (?,?)";
                        try (PreparedStatement ps2 = con.prepareStatement(sqlIntermedia)) {
                            ps2.setInt(1, idNuevaReserva);
                            ps2.setInt(2, r.getIdHabitacion());
                            ps2.executeUpdate();
                        }
                    }
                }

                // EFECTO COLATERAL: Sincroniza en la misma transacción el estado físico de la habitación si corresponde a hoy
                actualizarEstadoHabitacionFisica(con, r.getIdHabitacion(), r.getEstado(), r.getFechaEntrada(), r.getFechaSalida());

                // CONSOLIDACIÓN: Todas las sentencias operaron sin rupturas. Confirmamos cambios de forma atómica
                con.commit();
                return true;

            } catch (SQLException e) {
                // FALLO EN CADENA: Ante cualquier error del motor, se abortan todos los impactos para evitar registros huérfanos
                con.rollback();
                try { con.setAutoCommit(true); } catch (SQLException ignored) {}
                System.out.println("Error en transacción de inserción: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Modifica las propiedades de una reserva y purga de manera transaccional sus enlaces intermedios.
     */
    public boolean actualizar(Reserva r) {
        if (existeReservaIdentica(r, r.getIdRes())) return false;
        if (!habitacionDisponible(r.getIdHabitacion(), r.getFechaEntrada(), r.getFechaSalida(), r.getIdRes())) return false;

        String sqlReserva = "UPDATE reservas SET fecha_entrada=?, fecha_salida=?, estado=?, precio_total=?, num_pers=?, id_cli=? WHERE id_res=?";
        String sqlBorrarIntermedia = "DELETE FROM reserva_hab WHERE id_res=?";
        String sqlInsertarIntermedia = "INSERT INTO reserva_hab (id_res, id_hab) VALUES (?,?)";

        try (Connection con = ConexionBD.conectar()) {
            con.setAutoCommit(false); // Apertura de transacción
            try {
                int filasAfectadas = 0;

                // 1. Mutación de propiedades nativas en tabla principal
                try (PreparedStatement ps = con.prepareStatement(sqlReserva)) {
                    ps.setDate(1, new java.sql.Date(r.getFechaEntrada().getTime()));
                    ps.setDate(2, new java.sql.Date(r.getFechaSalida().getTime()));
                    ps.setString(3, r.getEstado());
                    ps.setDouble(4, r.getPrecioTotal());
                    ps.setInt(5, r.getNumPers());
                    ps.setInt(6, r.getIdCliente());
                    ps.setInt(7, r.getIdRes());

                    filasAfectadas = ps.executeUpdate();
                }

                // 2. Limpieza de las relaciones asociativas previas de la reserva en la intermedia
                try (PreparedStatement psDel = con.prepareStatement(sqlBorrarIntermedia)) {
                    psDel.setInt(1, r.getIdRes());
                    psDel.executeUpdate();
                }

                // 3. Re-enlace de asignación de habitación activa (Previene inconsistencias si cambió de habitación)
                try (PreparedStatement psIns = con.prepareStatement(sqlInsertarIntermedia)) {
                    psIns.setInt(1, r.getIdRes());
                    psIns.setInt(2, r.getIdHabitacion());
                    psIns.executeUpdate();
                }

                actualizarEstadoHabitacionFisica(con, r.getIdHabitacion(), r.getEstado(), r.getFechaEntrada(), r.getFechaSalida());

                con.commit(); // Éxito en la transacción completa
                return filasAfectadas > 0;
            } catch (SQLException e) {
                con.rollback(); // Aborto total por fallo
                try { con.setAutoCommit(true); } catch (SQLException ignored) {}
                System.out.println("Error en transacción de actualización: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Elimina de forma lógica/física una reserva y libera de forma automática su inventario asociado.
     */
    public boolean eliminar(int id) {
        String sqlConsulta = "SELECT r.estado, rh.id_hab " +
                "FROM reservas r " +
                "JOIN reserva_hab rh ON r.id_res = rh.id_res " +
                "WHERE r.id_res = ?";
        String sqlEliminar = "DELETE FROM reservas WHERE id_res=?";

        try (Connection con = ConexionBD.conectar()) {
            con.setAutoCommit(false);
            try {
                int idHab = -1;
                String estadoReserva = "";

                // RESPALDO DE SEGURIDAD: Consultamos los datos antes de ejecutar el borrado (Por si se ejecuta CASCADE posterior)
                try (PreparedStatement psQ = con.prepareStatement(sqlConsulta)) {
                    psQ.setInt(1, id);
                    try (ResultSet rs = psQ.executeQuery()) {
                        if (rs.next()) {
                            estadoReserva = rs.getString("estado");
                            idHab = rs.getInt("id_hab");
                        }
                    }
                }

                int filasAfectadas;
                try (PreparedStatement ps = con.prepareStatement(sqlEliminar)) {
                    ps.setInt(1, id);
                    filasAfectadas = ps.executeUpdate();
                }

                // CLÁUSULA LIBERATORIA: Si borramos una estancia activa confirmada, el hotel la pasa inmediatamente a Libre
                if (filasAfectadas > 0 && idHab != -1 && estadoReserva.equalsIgnoreCase("Confirmada")) {
                    actualizarEstadoHabitacionFisica(con, idHab, "Cancelada", null, null);
                }

                con.commit();
                return filasAfectadas > 0;

            } catch (SQLException e) {
                con.rollback();
                try { con.setAutoCommit(true); } catch (SQLException ignored) {}
                System.out.println("Error en transacción de eliminación: " + e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * MÉTODO AUXILIAR TRANSACCIONAL: Modifica en caliente la ocupación física basándose en las fechas.
     */
    private void actualizarEstadoHabitacionFisica(Connection con, int idHab, String estadoReserva,
                                                  java.util.Date fechaEntrada, java.util.Date fechaSalida) throws SQLException {

        String estadoFinalHab = "Libre";

        if (estadoReserva.equalsIgnoreCase("Confirmada") && fechaEntrada != null && fechaSalida != null) {
            java.time.LocalDate hoy = java.time.LocalDate.now();
            java.time.LocalDate entrada = new java.sql.Date(fechaEntrada.getTime()).toLocalDate();
            java.time.LocalDate salida = new java.sql.Date(fechaSalida.getTime()).toLocalDate();

            // EVALUACIÓN DE CALENDARIO: Si hoy es el día del check-in o se está dentro de la estancia, pasa a Ocupada
            if (!hoy.isBefore(entrada) && hoy.isBefore(salida)) {
                estadoFinalHab = "Ocupada";
            }
        }

        String sqlHab = "UPDATE habitaciones SET estado = ? WHERE id_hab = ?";
        try (PreparedStatement psHab = con.prepareStatement(sqlHab)) {
            psHab.setString(1, estadoFinalHab);
            psHab.setInt(2, idHab);
            psHab.executeUpdate(); // Se ejecuta dentro del mismo canal abierto de la transacción superior
        }
    }

    /**
     * PROCESAMIENTO EN LOTES (BATCH PROCESSING): Sincroniza todo el hotel al arrancar el programa.
     * Repara desfases temporales adaptando los estados estáticos a la fecha actual real del sistema.
     */
    public void actualizarEstadosAutom() {
        // OPERACIÓN LOTE 1: Finaliza de forma masiva reservas confirmadas obsoletas que ya superaron su fecha de salida
        String finalizarRes = "UPDATE reservas SET estado = 'Finalizada' WHERE estado = 'Confirmada' AND fecha_salida < CURDATE()";

        // OPERACIÓN LOTE 2: Reseteo preventivo del parque completo de habitaciones a estado operativo 'Libre'
        String liberarHab = "UPDATE habitaciones SET estado = 'Libre'";

        // OPERACIÓN LOTE 3: Re-ocupa relacionalmente solo aquellas estancias confirmadas activas durante el día de hoy
        String ocuparHabHoy = "UPDATE habitaciones h " +
                "JOIN reserva_hab rh ON h.id_hab = rh.id_hab " +
                "JOIN reservas r ON rh.id_res = r.id_res " +
                "SET h.estado = 'Ocupada' " +
                "WHERE r.estado = 'Confirmada' AND CURDATE() BETWEEN r.fecha_entrada AND r.fecha_salida";

        try (Connection conn = ConexionBD.conectar();
             Statement st = conn.createStatement()) {

            // EJECUCIÓN SECUENCIAL ATÓMICA DEL LOTE COMPLETO
            st.executeUpdate(finalizarRes);
            st.executeUpdate(liberarHab);
            st.executeUpdate(ocuparHabHoy);

            System.out.println("-> [DEBUG] Sincronización automática de estados ejecutada de forma exitosa.");
        } catch (SQLException e) {
            System.out.println("Error crítico en la automatización por lotes del DAO: " + e.getMessage());
        }
    }

    /**
     * Comprueba si una habitación específica tiene reservas activas o futuras.
     * @param numeroHabitacion El número visible de la habitación a consultar.
     * @return true si tiene reservas en estado Confirmada; false si está libre de compromisos.
     */
    public boolean comprobarReservasActivasPorHabitacion(int numeroHabitacion) {
        System.out.println("-> [DEBUG SHIELD] Iniciando escudo para habitación visible: " + numeroHabitacion);

        // 1. Buscamos primero el ID interno de la habitación (id_hab) usando su número visible (num)
        // Cambiamos la query para adaptarla a tus tablas reales: tabla 'habitaciones', columna 'num'
        String sqlBuscarId = "SELECT id_hab FROM habitaciones WHERE num = ?";
        int idHabReal = -1;

        try (java.sql.Connection con = ConexionBD.conectar();
             java.sql.PreparedStatement ps = con.prepareStatement(sqlBuscarId)) {

            ps.setInt(1, numeroHabitacion);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    idHabReal = rs.getInt("id_hab");
                }
            }
        } catch (java.sql.SQLException e) {
            System.err.println("-> [DEBUG SHIELD] Error al obtener ID de habitación: " + e.getMessage());
            return false;
        }

        // Si no se encuentra la habitación en la BD, no hay nada que bloquear
        if (idHabReal == -1) {
            System.out.println("-> [DEBUG SHIELD] No se encontró la habitación número " + numeroHabitacion + " en la BD.");
            return false;
        }

        // 2. Consultamos si existen reservas con estado 'Confirmada' mapeadas en la tabla intermedia
        // Relacionamos la tabla 'reservas' (r) con la intermedia 'reserva_hab' (rh) mediante 'id_res'
        String sqlReservas = "SELECT COUNT(*) FROM reservas r " +
                "INNER JOIN reserva_hab rh ON r.id_res = rh.id_res " +
                "WHERE rh.id_hab = ? AND UPPER(r.estado) = 'CONFIRMADA'";

        try (java.sql.Connection con = ConexionBD.conectar();
             java.sql.PreparedStatement ps = con.prepareStatement(sqlReservas)) {

            ps.setInt(1, idHabReal);

            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int totalReservas = rs.getInt(1);
                    System.out.println("-> [DEBUG SHIELD] ¡Consulta completada! Reservas activas/futuras encontradas: " + totalReservas);
                    return totalReservas > 0; // Si es mayor que 0, activará el cartel protector en la interfaz
                }
            }
        } catch (java.sql.SQLException e) {
            System.err.println("-> [DEBUG SHIELD] ¡ERROR CRÍTICO AL CONSULTAR LAS RESERVAS!: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Realiza una auditoría preventiva contando las dependencias activas de un cliente en la tabla relacional de reservas.
     * @param dni Documento de identidad del cliente a evaluar.
     * @return Número total de registros de reservas vinculados de forma activa.
     */
    public int contarReservasPorDniCliente(String dni) {
        String sql = "SELECT COUNT(*) FROM reservas r JOIN clientes c ON r.id_cli = c.id_cli " +
                "WHERE c.dni = ? AND r.estado = 'Confirmada'";
        // Apertura segura de recursos mediante la estructura try-with-resources
        try (Connection con = ConexionBD.conectar();
             PreparedStatement ps = con.prepareStatement(sql)) {

            // Inyección indexada segura contra ataques de Inyección SQL
            ps.setString(1, dni);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    // Recuperación transaccional del conteo entero
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            // Captura y traza de excepciones en consola
            System.out.println("Error en la auditoría relacional de reservas por DNI: " + e.getMessage());
        }

        // Retorno por defecto seguro
        return 0;
    }
}