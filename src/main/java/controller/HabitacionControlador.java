package controller;

import dao.HabitacionDAO;
import model.Habitacion;
import util.Logger; // Importamos el Logger para trazabilidad
import java.util.List;

/**
 * Controlador de Habitaciones: Gestiona la comunicación entre la vista
 * de habitaciones y su capa de acceso a datos (DAO).
 */
public class HabitacionControlador {

    private HabitacionDAO habitacionDAO;

    public HabitacionControlador(HabitacionDAO habitacionDAO) {
        this.habitacionDAO = habitacionDAO;
    }

    /**
     * Crea una nueva habitación y registra la operación en el log.
     */
    public boolean insertar(int numero, double precio, String estado) {
        Habitacion h = new Habitacion(numero, precio, estado);
        boolean exito = habitacionDAO.insertar(h);

        if (exito) {
            Logger.log("[ACCIÓN] Habitación creada: Nº " + numero + " (" + estado + ")");
        }

        return exito;
    }

    /**
     * Devuelve el listado de todas las habitaciones.
     */
    public List<Habitacion> listar() {
        return habitacionDAO.listar();
    }

    /**
     * Modifica los datos de una habitación existente.
     */
    public boolean actualizar(int id, int numero, double precio, String estado) {
        Habitacion h = new Habitacion(numero, precio, estado);
        h.setIdHab(id);
        boolean exito = habitacionDAO.actualizar(h);

        if (exito) {
            Logger.log("[ACCIÓN] Habitación actualizada: ID " + id + " (Nº " + numero + ")");
        }

        return exito;
    }

    /**
     * Elimina una habitación por su número identificador.
     */
    public boolean eliminar(int num) {
        boolean exito = habitacionDAO.eliminar(num);

        if (exito) {
            Logger.log("[ACCIÓN] Habitación eliminada físicamente: Nº " + num);
        }

        return exito;
    }
}