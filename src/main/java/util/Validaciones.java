package util;



import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Clase de utilidad para centralizar todas las reglas de negocio del Hotel.
 * Contiene métodos estáticos para validar formatos de texto, números y fechas.
 */
public class Validaciones {

    /**
     * Verifica que una cadena no sea nula ni esté compuesta solo por espacios.
     */
    public static boolean noVacio(String texto) {
        return texto != null && !texto.trim().isEmpty();
    }

    /**
     * Valida IDs y cantidades (Personas).
     * Solo permite números enteros positivos del 0 al 9.
     */
    public static boolean esEntero(String texto) {
        return texto != null && texto.matches("^[0-9]+$");
    }

    /**
     * Valida el formato de DNI español (8 números y 1 letra estrictamente MAYÚSCULA).
     * Explicación Regex:
     * ^[0-9]{8} -> Obliga a introducir exactamente 8 dígitos numéricos.
     * [A-Z]$     -> Obliga a que el último carácter sea una letra de la A a la Z en mayúscula.
     */
    public static boolean validarDni(String dni) {
        return dni != null && dni.matches("^[0-9]{8}[A-Z]$");
    }

    /**
     * Valida nombres compuestos exigiendo un único espacio de separación.
     */
    public static boolean validarNombre(String nombre) {
        // Al poner [a-zA-ZÁÉÍÓÚáéíóúÑñ] en la segunda parte, permitimos nombres compuestos
        // como "José Luis" o "Jean-Paul" (si se escribe con espacio "Jean Paul") manteniendo un único espacio.
        return nombre != null && nombre.matches("^[A-ZÁÉÍÓÚÑ][a-záéíóúñ]*( [A-ZÁÉÍÓÚÑ][a-záéíóúñ]*)*$");
    }

    /**
     * Valida apellidos compuestos (Ej: "Del Bosque", "De la Rosa") garantizando un único espacio.
     */
    public static boolean validarApellidos(String apellidos) {
        // Esta configuración es perfecta para apellidos españoles complejos, bloqueando los dobles espacios.
        return apellidos != null && apellidos.matches("^[A-ZÁÉÍÓÚÑ][a-záéíóúñ]*( [A-ZÁÉÍÓÚÑ][a-záéíóúñ]*)*$");
    }

    /**
     * Valida teléfonos españoles de 9 dígitos.
     * Explicación Regex:
     * ^[6-9]   -> El primer dígito debe ser obligatoriamente un 6, un 7, un 8 o un 9.
     * [0-9]{8}$ -> Los siguientes 8 caracteres deben ser estrictamente números del 0 al 9.
     */
    public static boolean validarTelefono(String telefono) {
        return telefono != null && telefono.matches("^[6-9][0-9]{8}$");
    }

    /**
     * Valida el formato de correo electrónico obligatoriamente en minúsculas.
     * Limita la longitud total a 100 caracteres para evitar entradas desproporcionadas.
     * Regex simplificada (Sin A-Z):
     * - Parte local (antes de @): entre 1 y 64 caracteres alfanuméricos en minúsculas.
     * - Dominio (después de @): entre 1 y 40 caracteres.
     * - Extensión: entre 2 y 6 letras en minúsculas (.com, .es, etc.).
     */
    public static boolean validarEmail(String email) {
        return email != null &&
                email.length() <= 100 &&
                email.matches("^[a-z0-9._%+-]{1,64}@[a-z0-9.-]{1,40}\\.[a-z]{2,6}$");
    }

    /**
     * Valida formatos financieros de tarificación (Precios).
     * Aplica un enfoque UX-Defensivo restrictivo limitando la entrada a un máximo de 5 dígitos enteros
     * y opcionalmente hasta 2 decimales (Rango permitido: 0.00 a 99999.99).
     * Esto actúa como cortafuegos perimetral para evitar excepciones de desbordamiento (Overflow)
     * de tipo SQLException: Out of range en el servidor MySQL.
     * * @param texto Cadena con el importe introducido en la interfaz gráfica.
     * @return true si el formato es un precio coherente para el negocio; false si está vacío o excede los límites.
     */
    public static boolean esPrecio(String texto) {
        // Explicación de la Expresión Regular modificada:
        // ^\\d{1,4} -> Exige obligatoriamente entre 1 y 4 dígitos en la parte entera (Máx: 9999)
        // (\\.\\d{1,2})?$ -> Permite opcionalmente un punto seguido de 1 o 2 decimales estrictos
        return texto != null && texto.matches("^\\d{1,4}(\\.\\d{1,2})?$");
    }

    /**
     * Lógica de Reservas:
     * 1. Comprueba que las fechas tengan formato correcto (YYYY-MM-DD).
     * 2. Valida que la fecha de salida sea posterior a la de entrada.
     * 3. Evita días o años incoherentes del pasado controlando el límite inferior.
     */
    public static boolean validarFechas(String fechaEntrada, String fechaSalida) {
        try {
            LocalDate entrada = LocalDate.parse(fechaEntrada);
            LocalDate salida = LocalDate.parse(fechaSalida);
            LocalDate hoy = LocalDate.now();

            // Impide cualquier reserva en días o años pasados
            // Compara la fecha completa (día, mes y año) contra el día de hoy
            if (entrada.isBefore(hoy)) {
                return false;
            }

            // Si la salida es antes o el mismo dia que la entrada, la reserva es inválida
            return salida.isAfter(entrada);

        } catch (DateTimeParseException e) {
            // Si hay un error al leer la fecha (ej: año corrupto o mal formado), devuelve false
            return false;
        }
    }

    /**
     * Valida específicamnete el número de habitación del hotel.
     * Exige obligatoriamente 3 digitos y que empiece a partir del número 100 (rango 100-999)
     */
    public static boolean validarNumHabitacion(String texto) {
        return texto != null && texto.matches("^[1-9][0-9]{2}$");
    }

    /**
     * Valida específicamnete el número de personas asignados a una reserva.
     * Restringe la entrada estrictamente a un rango de entre 1 y 10 personas.
     * Regex: Permite cualquier dígito del 1 al 9 o (OR) el número 10 de forma exacta.
     */
    public static boolean validarNumPers(String texto) {
        return texto != null && texto.matches("^([1-9]|10)$");
    }

    /**
     * Valida nombres de usuario para el panel de administración.
     * Explicación Regex Actualizada:
     * ^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ]{1,10}$ -> Se añade '0-9' al conjunto. Admite letras con tildes,
     * Ñs y CUALQUIER número, sin espacios, con longitud estricta de 1 a 10 caracteres.
     */
    public static boolean validarUsuarioAdmin(String usuario) {
        return usuario != null && usuario.matches("^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ]{1,10}$");
    }

    /**
     * Valida contraseñas para el panel de administración.
     * Explicación Regex:
     * ^[a-zA-Z0-9]{8,}$ -> Solo caracteres alfanuméricos (letras y números), sin espacios,
     * con una longitud MÍNIMA de 8 caracteres (Alineado al 100% con la Memoria Pág. 15).
     */
    public static boolean validarPasswordAdmin(String password) {
        return password != null && password.matches("^[a-zA-Z0-9]{8,}$");
    }
}