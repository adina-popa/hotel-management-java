package controller;

import dao.UsuarioDAO;
import model.Usuario;
import util.Validaciones;
import util.Logger; // Importamos el Logger para auditoría de seguridad
import javax.swing.JOptionPane;
import java.util.List;

/**
 * Controlador de Usuarios: Gestiona el acceso al sistema (Login) y
 * la administración de las cuentas de los empleados.
 */
public class UsuarioControlador {
    private UsuarioDAO dao;

    /**
     * Constructor principal que recibe el DAO (Inyección de dependencias).
     */
    public UsuarioControlador(UsuarioDAO dao) {
        this.dao = dao;
    }

    /**
     * Constructor por defecto.
     */
    public UsuarioControlador() {
        this.dao = new UsuarioDAO();
    }

    /**
     * Inserta un usuario genérico (usado desde la vista de Gestión de Usuarios).
     */
    public boolean insertarUsuario(Usuario u) {
        boolean exito = dao.insertarUsuario(u);
        if (exito) {
            Logger.log("[SEGURIDAD] Nuevo usuario creado: " + u.getUsuario() + " con rol " + u.getRol());
        }
        return exito;
    }

    /**
     * Comprueba si un nombre de usuario ya está en uso.
     */
    public boolean existeUsuario(String usuario) {
        return dao.existeUsuario(usuario);
    }

    /**
     * Registra específicamente un Recepcionista con validaciones previas.
     */
    public boolean registrarRecepcionista(String user, String pass) {
        if (!Validaciones.noVacio(user) || !Validaciones.noVacio(pass)) {
            JOptionPane.showMessageDialog(null, "Campos obligatorios vacíos.");
            return false;
        }
        if (dao.existeUsuario(user)) {
            JOptionPane.showMessageDialog(null, "El nombre de usuario ya existe.");
            return false;
        }
        Usuario nuevo = new Usuario(user, pass, "RECEPCIONISTA");
        boolean exito = dao.insertarUsuario(nuevo);

        if (exito) {
            Logger.log("[SEGURIDAD] Recepcionista registrado manualmente: " + user);
        }
        return exito;
    }

    /**
     * Valida el acceso al sistema. Registra tanto éxitos como fallos.
     */
    public String login(String user, String pass) {
        String rol = dao.login(user, pass);
        if (rol != null) {
            Logger.log("[ACCESO] Login exitoso: Usuario '" + user + "' con rol " + rol);
        } else {
            Logger.log("[ADVERTENCIA] Intento de login fallido para el usuario: " + user);
        }
        return rol;
    }

    /**
     * Obtiene la lista de todos los usuarios (solo Admin).
     */
    public List<Usuario> listarUsuarios() {
        return dao.listarUsuarios();
    }

    /**
     * Modifica los datos de un usuario existente.
     */
    public boolean modificarUsuario(Usuario u) {
        if (u.getUsuario().length() < 3) {
            JOptionPane.showMessageDialog(null, "El nombre de usuario es demasiado corto.");
            return false;
        }
        boolean exito = dao.modificarUsuario(u);
        if (exito) {
            Logger.log("[SEGURIDAD] Usuario modificado: " + u.getUsuario());
        }
        return exito;
    }

    /**
     * Elimina un usuario del sistema.
     */
    public boolean eliminarUsuario(int id) {
        boolean exito = dao.eliminarUsuario(id);
        if (exito) {
            Logger.log("[SEGURIDAD] Usuario eliminado (ID: " + id + ")");
        }
        return exito;
    }
}