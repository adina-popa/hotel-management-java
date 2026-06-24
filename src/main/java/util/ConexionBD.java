package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Clase ConexionBD: Gestiona la conexión única con MySQL.
 * Implementa un control de estado para evitar repetir mensajes en consola.
 */
public class ConexionBD {

    // Parámetros de conexión para caracteres especiales (tildes, eñes)
    private static final String URL = "jdbc:mysql://localhost:3306/hotel?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASS = "1234";

    private static Connection conn;

    // INTERRUPTOR: Controla que el mensaje solo salga UNA vez en toda la ejecución
    private static boolean avisoMostrado = false;

    /**
     * Establece o devuelve la conexión activa.
     * Solo imprime el mensaje de éxito la primera vez que se invoca.
     */
    public static Connection conectar() {
        try {
            // 1. Si la conexión no existe o se cerró, intentamos abrirla
            if (conn == null || conn.isClosed()) {
                conn = DriverManager.getConnection(URL, USER, PASS);
            }

            // 2. BLOQUE SILENCIADOR:
            // Gracias a que 'avisoMostrado' es static, su valor persiste.
            // La primera vez es false, entra, imprime y lo cambia a true.
            // Las siguientes veces, al ser true, este bloque se ignora.
            if (!avisoMostrado) {
                System.out.println("Conectado con la base de datos.");

                // Si tienes la clase Logger, registramos el inicio
                Logger.log("[SISTEMA] Conexión inicial establecida con éxito.");

                avisoMostrado = true; // Cerramos el interruptor
            }

            return conn;

        } catch (SQLException e) {
            // Los errores sí los imprimimos siempre para poder detectar fallos
            System.out.println("Error de conexión: " + e.getMessage());
            return null;
        }
    }

    /**
     * Cierra la conexión de forma segura y limpia el objeto conn.
     */
    public static void cerrarConexion() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
                System.out.println("La conexión se ha cerrado correctamente.");

                // Registramos el cierre en el log
                Logger.log("[SISTEMA] Conexión cerrada correctamente.");

                // Importante: ponemos a null para que si se vuelve a llamar a conectar(),
                // sepa que debe crear una nueva.
                conn = null;
            }
        } catch (SQLException e) {
            System.out.println("Error al cerrar la conexión: " + e.getMessage());
        }
    }
}