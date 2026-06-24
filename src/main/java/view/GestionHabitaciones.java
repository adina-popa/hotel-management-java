package view;

import controller.HabitacionControlador;
import dao.HabitacionDAO;
import model.Habitacion;
import util.Validaciones;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Clase GestionHabitaciones: Panel de interfaz gráfica (UI) para el control del inventario del hotel.
 * Gestiona el ciclo de vida de los alojamientos (CRUD) y audita en tiempo real su disponibilidad y tarifas.
 */
public class GestionHabitaciones extends JPanel {
    // Componentes de la interfaz
    private HabitacionControlador ctrl;
    private JTable tabla;
    private DefaultTableModel modelo;
    private JTextField txtNumero, txtPrecio;
    private JComboBox<String> comboEstado; // Cambiamos el JTextField por un JComboBox

    public GestionHabitaciones(String rol) {
        // Inicialización del controlador
        ctrl = new HabitacionControlador(new HabitacionDAO());

        // Configuración estética del panel principal
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- 1. CONFIGURACIÓN DE LA TABLA ---
        // Añadimos la columna "ID" al principio para poder modificar correctamente en la DB
        modelo = new DefaultTableModel(new Object[]{"ID", "Nº Habitación", "Precio", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabla = new JTable(modelo);
        tabla.getTableHeader().setReorderingAllowed(false); // No permite mover columnas de sitio
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // Solo una fila seleccionada a la vez

        // Ocultamos la columna ID (índice 0) para que no sea visible para el usuario
        tabla.getColumnModel().getColumn(0).setMinWidth(0);
        tabla.getColumnModel().getColumn(0).setMaxWidth(0);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(0);

        add(new JScrollPane(tabla), BorderLayout.CENTER);

        // --- 2. LÓGICA DE ROLES (ADMIN / RECEPCIONISTA) ---
        if ("ADMIN".equalsIgnoreCase(rol)) {
            // Si es ADMINISTRADOR, creamos el panel con el formulario y los botones
            JPanel panelInferior = new JPanel(new BorderLayout());

            // Diseño del formulario
            JPanel panelForm = new JPanel(new GridLayout(3, 2, 10, 10));
            panelForm.setBorder(BorderFactory.createTitledBorder("Gestión de Habitaciones (Admin)"));

            txtNumero = new JTextField();
            txtPrecio = new JTextField();
            // Inicializamos el combo con las opciones permitidas
            comboEstado = new JComboBox<>(new String[]{"Libre", "Ocupada"});

            panelForm.add(new JLabel("  Número de Habitación:")); panelForm.add(txtNumero);
            panelForm.add(new JLabel("  Precio por Noche:")); panelForm.add(txtPrecio);
            panelForm.add(new JLabel("  Estado:")); panelForm.add(comboEstado);

            // Panel de botones de acción
            JPanel panelBotones = new JPanel();
            JButton btnIns = new JButton("Insertar");
            JButton btnMod = new JButton("Modificar");
            JButton btnEli = new JButton("Eliminar");
            JButton btnLim = new JButton("Limpiar");

            // Diseño visual del botón eliminar para alertar de su criticidad destructiva
            btnEli.setBackground(new Color(220, 53, 69));
            btnEli.setForeground(Color.WHITE);

            panelBotones.add(btnIns); panelBotones.add(btnMod); panelBotones.add(btnEli); panelBotones.add(btnLim);

            // Unimos formulario y botones en el panel inferior
            panelInferior.add(panelForm, BorderLayout.CENTER);
            panelInferior.add(panelBotones, BorderLayout.SOUTH);
            add(panelInferior, BorderLayout.SOUTH);

            // ASIGNACIÓN DE EVENTOS (Solo para el ADMINISTRADOR)
            btnIns.addActionListener(e -> ejecutarInsertar());
            btnMod.addActionListener(e -> ejecutarModificar());
            btnEli.addActionListener(e -> ejecutarEliminar());
            btnLim.addActionListener(e -> limpiar());

            // Al hacer clic en la tabla, los datos pasan a los cuadros de texto y al combo
            tabla.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int f = tabla.getSelectedRow();
                    if (f != -1) {
                        // Ajustamos los índices porque ahora la columna 0 es el ID
                        txtNumero.setText(modelo.getValueAt(f, 1).toString());
                        txtPrecio.setText(modelo.getValueAt(f, 2).toString());
                        // Seleccionamos en el combo el valor que viene de la tabla
                        comboEstado.setSelectedItem(modelo.getValueAt(f, 3).toString());
                        // Bloqueamos el número de habitación porque es la llave primaria visual
                        txtNumero.setEditable(false);
                    }
                }
            });

        } else {
            // Si el rol es RECEPCIONISTA, solo mostramos un mensaje informativo
            JLabel lblInfo = new JLabel("Consulta de Habitaciones - Sin permisos de edición");
            lblInfo.setForeground(Color.GRAY);
            lblInfo.setHorizontalAlignment(SwingConstants.CENTER);
            add(lblInfo, BorderLayout.SOUTH);
        }

        // Carga inicial de datos desde la base de datos
        listar();
    }

    // MÉTODOS DE LÓGICA DE NEGOCIO

    // Inserta una nueva habitación previa validación de duplicados y control de estado defensivo
    private void ejecutarInsertar() {
        String numStr = txtNumero.getText().trim();
        if (validarCampos()) {
            // VALIDACIÓN DE DUPLICADOS: Evita que se use un número de habitación ya registrado
            if (existeEnTabla(numStr)) {
                JOptionPane.showMessageDialog(this, "ERROR: La habitación " + numStr + " ya existe.");
                return;
            }

            // Obtenemos el estado directamente del combo seleccionado por el usuario
            String estado = comboEstado.getSelectedItem().toString();

            // FILTRO DE CONTROL: Si el usuario se equivoca e intenta crearla como Ocupada
            if (estado.equalsIgnoreCase("Ocupada")) {
                JOptionPane.showMessageDialog(this,
                        "ERROR DE CONSISTENCIA:\n" +
                                "Una habitación nueva no puede registrarse directamente como 'Ocupada'.\n" +
                                "Debe crearse como 'Libre'. El estado cambiará automáticamente a 'Ocupada'\n" +
                                "cuando se le asigne una reserva activa en el sistema.",
                        "Operación Cancelada",
                        JOptionPane.ERROR_MESSAGE);

                // Forzamos visualmente que el combo vuelva a marcar 'Libre' para ayudar al recepcionista
                comboEstado.setSelectedItem("Libre");

                return;
            }

            // Solo se llegará aquí si la habitación era "Libre"
            // Ejecución a través del controlador
            ctrl.insertar(Integer.parseInt(numStr), Double.parseDouble(txtPrecio.getText().trim()), estado);

            // Muestra ÚNICAMENTE el mensaje de éxito al estar todo correcto
            JOptionPane.showMessageDialog(this, "Habitación insertada con éxito.");
            listar();
            limpiar();
        }
    }

    // Actualiza los datos de la habitación seleccionada usando su ID real con doble escudo defensivo
    private void ejecutarModificar() {
        int fila = tabla.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione una habitación de la tabla.");
            return;
        }

        if (validarCampos()) {
            // 1. Extraemos datos antiguos y nuevos para comparar
            String numAntiguo = modelo.getValueAt(fila, 1).toString();
            String precioAntiguo = modelo.getValueAt(fila, 2).toString();
            String estadoAntiguo = modelo.getValueAt(fila, 3).toString().trim();

            String numNuevo = txtNumero.getText().trim();
            String precioNuevo = txtPrecio.getText().trim();
            String estadoNuevo = comboEstado.getSelectedItem().toString().trim();

            // 2. COMPARACIÓN PREVENTIVA (Si no ha tocado nada, salimos para evitar consultas SQL)
            if (numNuevo.equals(numAntiguo) && precioNuevo.equals(precioAntiguo) && estadoNuevo.equals(estadoAntiguo)) {
                JOptionPane.showMessageDialog(this, "No se han detectado cambios. Modifica algún campo para actualizar.",
                        "Sin cambios", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            // 3. CONTROL DE SEGURIDAD OPERATIVA (DOBLE ESCUDO DE ESTADOS)

            // Si intentan ponerla como LIBRE pero antes estaba OCUPADA (Protección de calendario)
            if (estadoAntiguo.equalsIgnoreCase("Ocupada") && estadoNuevo.equalsIgnoreCase("Libre")) {
                JOptionPane.showMessageDialog(this,
                        "AVISO DEL SISTEMA:\n" +
                                "Esta habitación figura como 'Ocupada' debido a una reserva activa en el calendario.\n" +
                                "Para liberarla de forma segura, debe gestionar el check-out o la cancelación\n" +
                                "desde la pestaña 'Reservas'. El sistema mantendrá el estado actualizado.",
                        "Estado Controlado por Calendario", JOptionPane.WARNING_MESSAGE);

                // Revertimos el componente visual al estado real ("Ocupada") para deshacer la selección errónea
                comboEstado.setSelectedItem("Ocupada");

                return;
            }

            // Si intentan ponerla como OCUPADA de forma manual pero antes NO lo estaba (Anti-error humano)
            if (!estadoAntiguo.equalsIgnoreCase("Ocupada") && estadoNuevo.equalsIgnoreCase("Ocupada")) {
                JOptionPane.showMessageDialog(this,
                        "ACCIÓN DENEGADA:\n" +
                                "No se permite cambiar el estado de una habitación a 'Ocupada' de forma manual.\n\n" +
                                "Por razones de consistencia e integridad, las habitaciones solo pasan\n" +
                                "al estado 'Ocupada' automáticamente si existe una estancia contratada hoy.\n" +
                                "Por favor, registre una entrada real desde la pestaña 'Reservas'.",
                        "Violación de Regla de Negocio",
                        JOptionPane.ERROR_MESSAGE);

                // Revertimos el componente visual al estado real que tenía en la tabla
                comboEstado.setSelectedItem(estadoAntiguo);
                return; // Cancela por completo el guardado en la base de datos
            }

            // 4. Procedemos con la actualización en la Base de Datos si pasó los controles
            int idHab = Integer.parseInt(modelo.getValueAt(fila, 0).toString());
            int numHabInt = Integer.parseInt(numNuevo);
            double precioDouble = Double.parseDouble(precioNuevo);

            if (ctrl.actualizar(idHab, numHabInt, precioDouble, estadoNuevo)) {
                JOptionPane.showMessageDialog(this, "Habitación actualizada correctamente.");
                listar();
                limpiar();

                // Forzamos una sincronización por lotes para que el reloj del sistema vuelva a revisar todo
                new dao.ReservaDAO().actualizarEstadosAutom();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Error al actualizar:\nEl número de habitación " + numHabInt + " ya existe en otra habitación.",
                        "Error de Duplicidad", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Elimina el registro tras confirmar con el usuario aplicando un escudo anti-huérfanos
    private void ejecutarEliminar() {
        int fila = tabla.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione la habitación a eliminar.");
            return;
        }

        // Usamos el número de habitación (columna 1) para eliminar según el DAO
        int num = Integer.parseInt(modelo.getValueAt(fila, 1).toString());

        // Consultamos al ReservaDAO si esta habitación tiene alguna estancia confirmada activa
        boolean tieneReservas = new dao.ReservaDAO().comprobarReservasActivasPorHabitacion(num);

        if (tieneReservas) {
            JOptionPane.showMessageDialog(this,
                    "ACCIÓN DENEGADA:\n" +
                            "La habitación Nº " + num + " tiene reservas activas asignadas en el calendario.\n\n" +
                            "Por motivos de seguridad e integridad del hotel, no se puede eliminar.\n" +
                            "Primero debe reubicar a los clientes en otras habitaciones disponibles\n" +
                            "o cancelar sus estancias desde la pestaña 'Reservas'.",
                    "Violación de Regla de Negocio",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Si la habitación no tiene reservas activas, el flujo continúa con total normalidad
        int confirm = JOptionPane.showConfirmDialog(this, "¿Eliminar habitación " + num + "?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            ctrl.eliminar(num);
            listar();
            limpiar();
        }
    }

    // Método público para permitir el refresco desde otras vistas
    public void refrescarTabla() {
        listar();
    }

    // Carga los datos de la DB y refresca la tabla visual incluyendo el ID oculto
    private void listar() {
        modelo.setRowCount(0);
        List<Habitacion> lista = ctrl.listar();
        for (Habitacion h : lista) {
            // Añadimos el ID real de la base de datos en la primera columna
            modelo.addRow(new Object[]{ h.getIdHab(), h.getNumero(), h.getPrecio(), h.getEstado() });
        }
    }

    /**
     * MOTOR DE VALIDACIÓN ACUMULATIVA DE CAMPOS: Evalúa los criterios de integridad
     * utilizando EXCLUSIVAMENTE los métodos estáticos de la clase técnica 'Validaciones'.
     */
    private boolean validarCampos() {
        StringBuilder errores = new StringBuilder();

        String numHab = txtNumero.getText().trim();
        String precioStr = txtPrecio.getText().trim();

        // 1. VALIDACIÓN DEL NÚMERO DE HABITACIÓN
        if (!Validaciones.noVacio(numHab)) {
            errores.append("- El número de habitación no puede estar vacío o contener solo espacios.\n");
        } else if (numHab.trim().startsWith("-")) {
            errores.append("- El número de habitación no puede ser un número negativo.\n");
        } else if (!Validaciones.validarNumHabitacion(numHab)) {
            errores.append("- El número de habitación no es válido. Debe tener obligatoriamente 3 digitos y comenzar a partir del 100 (Ej: 101, 300).\n");
        }

        // 2. VALIDACIÓN DEL PRECIO
        if (!Validaciones.noVacio(precioStr)) {
            errores.append("- El campo Precio no puede estar vacío o contener solo espacios.\n");
        }
        // Filtro Sintáctico (Intercepta letras, símbolos y números negativos de raíz)
        else if (!Validaciones.esPrecio(precioStr)) {
            // Al usar ^\d{1,4}(\.\d{1,2})?$, cualquier signo menos "-" hará que la regex devuelva false
            errores.append("- El precio no es válido. Debe ser un importe entero o decimal positivo, de hasta 4 dígitos enteros (Máx: 9999.99) y dos decimales.\n");
        }
        // Filtro Semántico (Evalúa la viabilidad matemática una vez que la cadena es segura)
        else {
            // Parseo matemático 100% blindado contra excepciones de formato (NumberFormatException)
            double p = Double.parseDouble(precioStr);
            if (p <= 0) {
                // Atrapa el valor "0" o "0.00" que sí pasan la expresión regular pero no sirven para el negocio
                errores.append("- El precio por noche de la tarifa debe ser estrictamente mayor a 0.\n");
            }
        }

        // --- EVALUACIÓN DE COMPROBACIÓN ACUMULATIVA ---
        if (errores.length() > 0) {
            JOptionPane.showMessageDialog(this,
                    "Se han encontrado los siguientes errores de formato:\n\n" + errores.toString(),
                    "Errores de Validación",
                    JOptionPane.ERROR_MESSAGE);
            return false; // Intercepta el flujo operativo bloqueando el envío a base de datos
        }

        return true; // Éxito en las políticas de validación
    }

    /**
     * Realiza un barrido lineal sobre el modelo visual para detectar duplicidades antes de persistir datos en red.
     */
    private boolean existeEnTabla(String numBuscado) {
        for (int i = 0; i < modelo.getRowCount(); i++) {
            if (modelo.getValueAt(i, 1).toString().equals(numBuscado)) return true;
        }
        return false;
    }

    /**
     * Restablece los componentes a su estado inicial de limpieza.
     */
    private void limpiar() {
        if (txtNumero != null) {
            txtNumero.setText("");
            txtPrecio.setText("");
            comboEstado.setSelectedIndex(0); // Restablece el índice por defecto ("Libre")
            txtNumero.setEditable(true); // Restaura la edición del campo clave para nuevas inserciones
        }
        tabla.clearSelection(); // Desmarca selecciones de la cuadrícula
    }
}