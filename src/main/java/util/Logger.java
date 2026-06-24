package util;

import model.Cliente;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Clase Logger: Componente de auditoría perimetral y exportación de archivos del hotel.
 * Registra de forma persistente las acciones del sistema en un fichero físico (log.txt)
 * y genera reportes formateados de la base de datos de clientes.
 */
public class Logger {

    // Rutas físicas fijas para el almacenamiento de ficheros planos en el disco del servidor
    private static final String LOG_FILE = "log.txt";
    private static final String CLIENTES_FILE = "reporte_clientes.txt";

    // Formateador homogéneo de marcas de tiempo según el estándar europeo (Día-Mes-Año Hora:Minutos:Segundos)
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    // VARIABLE DE CONTROL CRÍTICA: Guarda en caché el último mensaje para mitigar bucles y repeticiones infinitas en el archivo
    private static String ultimoMensaje = "";

    /**
     * Escribe una línea de auditoría en el archivo log.txt anteponiendo la fecha y hora actual.
     * Implementa un escudo protector anti-duplicados idénticos en ráfaga.
     * @param mensaje Texto descriptivo de la acción del usuario o error del sistema.
     */
    public static void log(String mensaje) {
        // Escudo de control: Si el mensaje es exactamente igual al anterior, abortamos la escritura para no saturar el disco
        if (mensaje.equals(ultimoMensaje)) {
            return;
        }

        // Bloque try-with-resources que autocierra el flujo. El parámetro 'true' activa el modo Append (añadir al final sin borrar)
        try (FileWriter fw = new FileWriter(LOG_FILE, true)) {
            String fecha = LocalDateTime.now().format(formatter);
            fw.write(fecha + " - " + mensaje + "\n");

            // Actualizamos la caché de control del último mensaje procesado con éxito
            ultimoMensaje = mensaje;

        } catch (IOException e) {
            System.out.println("Error crítico de E/S al escribir en el log: " + e.getMessage());
        }
    }

    /**
     * Genera un informe físico estructurado y legible con el censo completo de huéspedes actuales.
     * Rescribe el archivo desde cero en cada ejecución para garantizar información fresca.
     * @param lista Colección de objetos Cliente extraída previamente desde el ClienteDAO.
     */
    public static void exportarClientes(List<Cliente> lista) {
        // El parámetro 'false' limpia el archivo por completo antes de inyectar los nuevos datos (Modo Sobrescritura)
        try (FileWriter fw = new FileWriter(CLIENTES_FILE, false)) {
            fw.write("==========================================\n");
            fw.write("      REPORTE DE CLIENTES DEL HOTEL       \n");
            fw.write("      Generado el: " + LocalDateTime.now().format(formatter) + "\n");
            fw.write("==========================================\n\n");

            // Recorrido secuencial y vaciado del buffer fila por fila con separadores estéticos
            for (Cliente c : lista) {
                fw.write("DNI: " + c.getDni() + " | " + c.getNombre() + " " + c.getApellidos() + "\n");
                fw.write("------------------------------------------\n");
            }

            // Notificación cruzada al sistema de logs para dejar constancia de la exportación administrativa
            log("SISTEMA: Se ha generado un reporte de clientes de forma satisfactoria.");

        } catch (IOException e) {
            // En caso de fallo de hardware o permisos, se desvía la excepción hacia el log de errores principal
            log("ERROR: Fallo crítico de entrada/salida al exportar la lista de clientes.");
        }
    }
}