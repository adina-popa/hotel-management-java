package model;

/**
 * Clase Modelo Habitacion: Representa la entidad "habitacion" de la base de datos.
 * Actúa como un objeto de transferencia de datos (POJO) entre las distintas capas del sistema (MVC).
 */
public class Habitacion {

    // Atributos de la clase mapeados directamente con las columnas de la tabla en MySQL
    private int idHab;     // Clave primaria (PK) autoincremental gestionada por el motor de la base de datos
    private int numero;    // Número identificador visual del alojamiento (Ej: 101, 204)
    private double precio;  // Tarifa monetaria por noche (Mapeado como DECIMAL en el esquema DDL)
    private String estado;  // Estado operativo restringido por lógica de negocio ("Libre" u "Ocupada")

    // Constructor vacío estándar, necesario para inicializaciones limpias o mapeos de frameworks
    public Habitacion() {}

    // Constructor completo: Se utiliza para empaquetar los registros extraídos desde MySQL (incluye el ID real)
    public Habitacion(int idHab, int numero, double precio, String estado) {
        this.idHab = idHab;
        this.numero = numero;
        this.precio = precio;
        this.estado = estado;
    }

    // Constructor sin ID: Se emplea en los formularios de inserción, delegando la generación del ID a MySQL (Auto_Increment)
    public Habitacion(int numero, double precio, String estado) {
        this.numero = numero;
        this.precio = precio;
        this.estado = estado;
    }

    // GETTERS Y SETTERS
    public int getIdHab() {
        return idHab;
    }

    public void setIdHab(int idHab) {
        this.idHab = idHab;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    // Método toString(): Sobrescrito para facilitar el volcado de datos en tareas de depuración (Debugging)
    @Override
    public String toString() {
        return "Habitacion{" +
                "idHab=" + idHab +
                ", numero=" + numero +
                ", precio=" + precio +
                ", estado='" + estado + '\'' +
                '}';
    }
}