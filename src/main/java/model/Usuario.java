package model;

/**
 * Clase Modelo Usuario: Representa la entidad "usuario" en el sistema de persistencia.
 * Almacena las credenciales de acceso y los privilegios asignados para la autenticación (Login)
 * y el control de acceso basado en roles (RBAC) dentro de la aplicación.
 */
public class Usuario {

    // Atributos de la clase mapeados directamente con las columnas de la tabla 'usuario' en MySQL
    private int idUs;         // Clave primaria (PK) autoincremental para la indexación de usuarios
    private String usuario;   // Nombre de usuario único (Login ID) sujeto a restricciones dimensionales
    private String password;  // Contraseña de acceso al sistema (Tratada de forma restrictiva por seguridad)
    private String rol;       // Nivel de privilegio asignado en el sistema (Estrictamente "ADMIN" o "RECEPCIONISTA")

    // Constructor vacío estándar, requerido para la instanciación limpia u operaciones de mapeo en el DAO
    public Usuario() {}

    /**
     * Constructor sin ID: Utilizado por el formulario de gestión de administración (Dar de alta).
     * Delega la asignación del identificador único al mecanismo Auto_Increment de MySQL.
     */
    public Usuario(String usuario, String password, String rol) {
        this.usuario = usuario;
        this.password = password;
        this.rol = rol;
    }

    /**
     * Constructor completo: Empleado para reconstruir el objeto de negocio con todas sus propiedades
     * cuando se recuperan los registros desde la base de datos tras el proceso de Login o listado de auditoría.
     */
    public Usuario(int idUs, String usuario, String password, String rol) {
        this.idUs = idUs;
        this.usuario = usuario;
        this.password = password;
        this.rol = rol;
    }

    // GETTERS Y SETTERS
    public int getIdUs() {
        return idUs;
    }

    public void setIdUs(int idUs) {
        this.idUs = idUs;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    // Método toString(): Sobrescrito para la inspección del objeto en flujos de prueba (Debugging).
    @Override
    public String toString() {
        return "Usuario{" +
                "idUs=" + idUs +
                ", usuario='" + usuario + '\'' +
                ", password='" + password + '\'' +
                ", rol='" + rol + '\'' +
                '}';
    }
}