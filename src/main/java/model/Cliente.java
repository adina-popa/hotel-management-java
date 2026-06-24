package model;

/**
 * Clase Cliente: Representa la entidad "cliente" del hotel en el modelo de datos.
 * Aplica el principio de HERENCIA al extender (extends) de la superclase Persona,
 * lo que le permite reutilizar de forma limpia todos sus atributos y métodos de acceso.
 */
public class Cliente extends Persona {

    // Constructor vacío estándar, requerido para inicializaciones limpias en la capa de datos
    public Cliente() {}

    /**
     * Constructor completo: Se utiliza para empaquetar los clientes extraídos de MySQL.
     * Invoca mediante 'super()' al constructor completo de la clase padre Persona
     * para mapear la identidad completa junto con el ID persistido.
     */
    public Cliente(int idPers, String dni, String nombre, String apellidos, String telefono, String email) {
        super(idPers, dni, nombre, apellidos, telefono, email);
    }

    /**
     * Constructor sin ID: Empleado en los formularios de la interfaz visual para altas de clientes.
     * Invoca mediante 'super()' al constructor sin ID de la clase padre, dejando que
     * el motor relacional de MySQL autoincremente la clave primaria.
     */
    public Cliente(String dni, String nombre, String apellidos, String telefono, String email) {
        super(dni, nombre, apellidos, telefono, email);
    }
}