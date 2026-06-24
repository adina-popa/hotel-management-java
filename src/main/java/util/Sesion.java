package util;

/**
 * Clase Sesion: Almacena de forma global el rol del usuario conectado.
 * Al ser estática, permite que cualquier vista (Clientes, Reservas, etc.)
 * sepa qué permisos tiene el usuario sin necesidad de pasar objetos entre ventanas.
 */
public class Sesion {

    // Variable estática que guarda el rol durante toda la ejecución
    private static String rol;

    /**
     * Guarda el rol del usuario que acaba de hacer login.
     * @param r El rol obtenido de la base de datos (ADMIN o RECEPCIONISTA).
     */
    public static void iniciarSesion(String r) {
        rol = r;
        // Opcional: Podrías registrar en el log quién entró
        Logger.log("[SESIÓN] Usuario validado con el rol: " + r);
    }

    /**
     * Devuelve el rol del usuario actual.
     * @return String con el rol, o "INVITADO" si no hay nadie conectado.
     */
    public static String getRol() {
        // Si el rol es nulo, devolvemos una cadena vacía o "INVITADO" para evitar errores
        return (rol != null) ? rol : "INVITADO";
    }

    /**
     * Limpia los datos de la sesión al cerrar el programa o desloguearse.
     */
    public static void cerrarSesion() {
        Logger.log("[SESIÓN] El usuario con rol " + rol + " ha cerrado la sesión.");
        rol = null;
    }

    /**
     * Método de utilidad para saber rápidamente si el usuario es administrador.
     */
    public static boolean esAdmin() {
        return "ADMIN".equalsIgnoreCase(rol);
    }
}
