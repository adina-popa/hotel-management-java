package main;

import util.ConexionBD;
import util.Logger;
import view.VistaPrincipal;

/**
 * Clase principal para iniciar el programa.
 * Acceso: Usuario: admin | Contraseña: admin123
 * Acceso cuentas recepcionistas: recep1 | recep1234, recep2 | recep1234
 */
public class Main {

    public static void main(String[] args) {

        // 1. Iniciamos la conexión a la BBDD al arrancar.
        // Gracias al "flag" en ConexionBD, solo saldrá un mensaje en consola.
        ConexionBD.conectar();

        // 2. Registramos el inicio en el archivo log.txt.
        Logger.log("[SISTEMA] --- Aplicación Hotel Iniciada ---");

        // 3. Mostramos la interfaz principal.
        VistaPrincipal vista = new VistaPrincipal();
        vista.setVisible(true);

        // NOTA: El cierre de la conexión (cerrarConexion) se ejecuta ahora
        // en el WindowListener de VistaPrincipal cuando el usuario pulsa la 'X'.
    }
}