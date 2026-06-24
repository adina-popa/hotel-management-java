package model;

import java.util.Date;

/**
 * Clase Modelo Reserva: Representa la entidad central "reserva" del hotel.
 * Actúa como una entidad puente (objeto asociativo) que relaciona la tabla de Clientes
 * con la de Habitaciones, gestionando el ciclo de vida de las estancias operativas.
 */
public class Reserva {

    // Atributos mapeados directamente con las columnas de la tabla 'reserva' en MySQL
    private int idRes;            // Clave primaria (PK) autoincremental de la reserva en el servidor
    private Date fechaEntrada;    // Fecha de inicio de la estancia
    private Date fechaSalida;     // Fecha de finalización de la estancia
    private String estado;        // Estado del registro ("Finalizada", "Confirmada", "Cancelada")
    private double precioTotal;   // Importe económico acumulado totalizado de la estancia (Tarifa * noches)
    private int numPers;          // Aforo de huéspedes asignados a la habitación para esa estancia

    // Claves Foráneas (FK) técnicas necesarias para mantener la integridad referencial en la base de datos
    private int idCliente;        // Corresponde a id_cli (FK) en la tabla CLIENTE
    private int idHabitacion;     // Corresponde a id_hab (FK) en la tabla HABITACION

    // ATRIBUTOS DE ABSTRACCIÓN VISUAL: No existen de forma física en la tabla 'reserva',
    // pero se pueblan mediante consultas JOIN en el DAO para renderizar información legible
    // en la JTable (DNI del cliente y número de habitación real) en lugar de IDs numéricos internos.
    private String numeroHabVisual;  // Número de la habitación (Ej: "101") para la interfaz de usuario
    private String dniClienteVisual; // DNI del cliente (Ej: "12345678X") para la interfaz de usuario

    // Constructor vacío estándar, requerido para instanciaciones limpias en memoria o mapeos DAO
    public Reserva() {}

    /**
     * Constructor sin idRes: Utilizado por los formularios de inserción en la interfaz gráfica.
     * Delega la responsabilidad de generar la clave primaria al mecanismo Auto_Increment del servidor SQL.
     */
    public Reserva(Date fechaEntrada, Date fechaSalida, String estado, double precioTotal, int numPers, int idCliente, int idHabitacion) {
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.estado = estado;
        this.precioTotal = precioTotal;
        this.numPers = numPers;
        this.idCliente = idCliente;
        this.idHabitacion = idHabitacion;
    }

    /**
     * Constructor completo con parámetros relacionales: Se emplea para reconstruir los objetos de negocio
     * cuando se ejecutan consultas de listado o búsquedas avanzadas desde la capa DAO de persistencia.
     */
    public Reserva(int idRes, Date fechaEntrada, Date fechaSalida, String estado, double precioTotal, int numPers, int idCliente, int idHabitacion) {
        this.idRes = idRes;
        this.fechaEntrada = fechaEntrada;
        this.fechaSalida = fechaSalida;
        this.estado = estado;
        this.precioTotal = precioTotal;
        this.numPers = numPers;
        this.idCliente = idCliente;
        this.idHabitacion = idHabitacion;
    }

    // GETTERS Y SETTERS
    public int getIdRes() {
        return idRes;
    }

    public void setIdRes(int idRes) {
        this.idRes = idRes;
    }

    public Date getFechaEntrada() {
        return fechaEntrada;
    }

    public void setFechaEntrada(Date fechaEntrada) {
        this.fechaEntrada = fechaEntrada;
    }

    public Date getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(Date fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public double getPrecioTotal() {
        return precioTotal;
    }

    public void setPrecioTotal(double precioTotal) {
        this.precioTotal = precioTotal;
    }

    public int getNumPers() {
        return numPers;
    }

    public void setNumPers(int numPers) {
        this.numPers = numPers;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(int idCliente) {
        this.idCliente = idCliente;
    }

    public int getIdHabitacion() {
        return idHabitacion;
    }

    public void setIdHabitacion(int idHabitacion) {
        this.idHabitacion = idHabitacion;
    }

    public String getNumeroHabVisual() {
        return numeroHabVisual;
    }

    public void setNumeroHabVisual(String numeroHabVisual) {
        this.numeroHabVisual = numeroHabVisual;
    }

    public String getDniClienteVisual() {
        return dniClienteVisual;
    }

    public void setDniClienteVisual(String dniClienteVisual) {
        this.dniClienteVisual = dniClienteVisual;
    }

    // Método toString(): Sobrescrito para la inspección completa del estado del objeto compuesto en consola (Debugging)
    @Override
    public String toString() {
        return "Reserva{" +
                "idRes=" + idRes +
                ", fechaEntrada=" + fechaEntrada +
                ", fechaSalida=" + fechaSalida +
                ", estado='" + estado + '\'' +
                ", precioTotal=" + precioTotal +
                ", numPers=" + numPers +
                ", idCliente=" + idCliente +
                ", idHabitacion=" + idHabitacion +
                ", numeroHabVisual='" + numeroHabVisual + '\'' +
                ", dniClienteVisual='" + dniClienteVisual + '\'' +
                '}';
    }
}
