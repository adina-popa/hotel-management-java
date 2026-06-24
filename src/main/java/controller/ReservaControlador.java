package controller;

import dao.ReservaDAO;
import model.Reserva;
import util.Logger; // Importamos el Logger para el registro de auditoría
import java.util.List;
import java.util.Date;

/**
 * Controlador de Reservas: Gestiona la lógica de negocio de las estancias.
 * Es el componente más complejo ya que maneja fechas, clientes y habitaciones simultáneamente.
 */
public class ReservaControlador {

    private ReservaDAO reservaDAO;

    public ReservaControlador(ReservaDAO reservaDAO) {
        this.reservaDAO = reservaDAO;
    }

    /**
     * Crea una nueva reserva y registra la acción en el log.
     */
    public boolean insertar(Date entrada, Date salida, String estado, double precio, int numPers, int idCli, int idHab) {
        // Creamos el objeto modelo con los datos recibidos de la vista
        Reserva r = new Reserva(entrada, salida, estado, precio, numPers, idCli, idHab);

        // El DAO se encarga de evaluar las reglas internamente
        boolean exito = reservaDAO.insertar(r);

        if (exito) {
            // Registramos quién reservó (ID Cliente) y qué habitación ocupará
            Logger.log("[ACCIÓN] Nueva Reserva: Cliente ID " + idCli + " en Habitación ID " + idHab);
        }

        return exito;
    }

    /**
     * Obtiene el listado de todas las reservas registradas.
     */
    public List<Reserva> listar() {
        return reservaDAO.listar();
    }

    /**
     * Actualiza una reserva existente (cambio de fechas, estado de pago, etc.).
     */
    public boolean actualizar(int id, Date entrada, Date salida, String estado, double precio, int numPers, int idCli, int idHab) {
        // Construimos el objeto con el ID original para que el DAO sepa qué registro modificar
        Reserva r = new Reserva(id, entrada, salida, estado, precio, numPers, idCli, idHab);

        // El DAO ejecutará la actualización validando que no colisione con su propio ID
        boolean exito = reservaDAO.actualizar(r);

        if (exito) {
            Logger.log("[ACCIÓN] Reserva Modificada: ID " + id + " (Nuevo estado: " + estado + ")");
        }

        return exito;
    }

    /**
     * Elimina una reserva del sistema por su identificador único.
     */
    public boolean eliminar(int id) {
        boolean exito = reservaDAO.eliminar(id);

        if (exito) {
            Logger.log("[ACCIÓN] Reserva Cancelada/Eliminada: ID " + id);
        }

        return exito;
    }
}