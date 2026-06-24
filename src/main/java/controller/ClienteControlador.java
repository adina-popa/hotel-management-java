package controller;

import dao.ClienteDAO;
import model.Cliente;
import util.Logger; // Importamos el Logger para registrar acciones
import java.util.List;

/**
 * Controlador de Clientes: Actúa como intermediario entre la Vista y el DAO.
 * Gestiona la lógica de negocio y el registro de eventos en el log.
 */
public class ClienteControlador {

    private ClienteDAO clienteDAO;

    public ClienteControlador(ClienteDAO clienteDAO) {
        this.clienteDAO = clienteDAO;
    }

    /**
     * Crea un objeto Cliente y solicita su inserción al DAO.
     */
    public boolean insertarCliente(String dni, String nombre, String apellidos, String telefono, String email) {
        Cliente c = new Cliente(dni, nombre, apellidos, telefono, email);
        boolean exito = clienteDAO.insertar(c);

        if (exito) {
            // Registramos la acción en el archivo log.txt
            Logger.log("[ACCIÓN] Nuevo cliente registrado: " + dni + " - " + nombre);
        }

        return exito;
    }

    /**
     * Recupera la lista de todos los clientes.
     */
    public List<Cliente> listarClientes() {
        // No ponemos log aquí para evitar saturar el archivo cada vez que se refresca la tabla
        return clienteDAO.listar();
    }

    /**
     * Gestiona la actualización de los datos de un cliente existente.
     */
    public boolean actualizarCliente(int id, String dni, String nombre, String apellidos, String telefono, String email) {
        Cliente c = new Cliente(dni, nombre, apellidos, telefono, email);
        c.setIdPers(id);
        boolean exito = clienteDAO.actualizar(c);

        if (exito) {
            Logger.log("[ACCIÓN] Cliente actualizado (ID: " + id + "): " + dni);
        }

        return exito;
    }

    /**
     * Solicita la eliminación de un cliente por su DNI.
     */
    public boolean eliminarCliente(String dni) {
        boolean exito = clienteDAO.eliminar(dni);

        if (exito) {
            Logger.log("[ACCIÓN] Cliente eliminado del sistema: " + dni);
        }

        return exito;
    }
}
