package model;

/**
 * Clase Padre Persona: Define la estructura base y los atributos comunes para las entidades del sistema.
 * Sirve como superclase en el modelo del dominio para aplicar los principios de herencia (POO),
 * permitiendo que clases como Cliente o Empleado reutilicen este comportamiento.
 */
public class Persona {

    // Atributos generales de identidad mapeados con las columnas correspondientes en la base de datos
    private int idPers;        // Clave primaria (PK) autoincremental de la entidad persona en MySQL
    private String dni;        // Documento Nacional de Identidad (Sujeto a validación estricta por Regex)
    private String nombre;     // Nombre del individuo (Sujeto a filtrado de nombres compuestos)
    private String apellidos;  // Apellidos (Sujeto a filtrado de espacios marginales redundantes)
    private String telefono;   // Teléfono de contacto (Restringido a 9 dígitos numéricos estándar)
    private String email;      // Dirección de correo electrónico (Sujeta a máscara de validación web)

    // Constructor vacío estándar, vital para la inicialización limpia u operaciones de mapeo de datos
    public Persona() {}

    // Constructor completo: Se utiliza al recuperar registros completos del sistema relacional (incluye el ID persistido)
    public Persona(int idPers, String dni, String nombre, String apellidos, String telefono, String email) {
        this.idPers = idPers;
        this.dni = dni;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.telefono = telefono;
        this.email = email;
    }

    // Constructor sin ID: Empleado para flujos de inserción de nuevas personas, delegando la clave al Auto_Increment de MySQL
    public Persona(String dni, String nombre, String apellidos, String telefono, String email) {
        this.dni = dni;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.telefono = telefono;
        this.email = email;
    }

    // GETTERS Y SETTERS
    public int getIdPers() {
        return idPers;
    }

    public void setIdPers(int idPers) {
        this.idPers = idPers;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    // Método toString(): Sobrescrito para volcar el estado del objeto en consola durante el desarrollo (Debugging)
    @Override
    public String toString() {
        return "Persona{" +
                "idPers=" + idPers +
                ", dni='" + dni + '\'' +
                ", nombre='" + nombre + '\'' +
                ", apellidos='" + apellidos + '\'' +
                ", telefono='" + telefono + '\'' +
                ", email='" + email + '\'' +
                '}';
    }
}

