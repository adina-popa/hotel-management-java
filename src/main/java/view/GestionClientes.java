package view;

import controller.ClienteControlador;
import dao.ClienteDAO;
import model.Cliente;
import util.Validaciones;
import util.Logger; // <-- INYECCIÓN: Importamos la utilidad de auditoría y flujos de archivos
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Clase GestionClientes: Panel modular (JPanel) encargado del CRUD de huéspedes.
 * Integra un sistema de control perimetral por roles (Admin/Recepcionista),
 * validaciones acumulativas complejas y un motor de exportación a archivos físicos.
 */
public class GestionClientes extends JPanel {
    private ClienteControlador ctrl;
    private JTable tabla;
    private DefaultTableModel modelo;
    private JTextField txtDni, txtNombre, txtApellidos, txtTel, txtEmail;

    // VARIABLE DE CONTROL CRÍTICA: Almacena el ID relacional de la persona seleccionada en JTable
    private int idSeleccionado = -1;

    /**
     * Constructor del módulo de Clientes. Configura la interfaz visual según privilegios de rol.
     * @param rol Nivel de acceso extraído de la sesión global ("ADMIN" o "RECEPCIONISTA").
     */
    public GestionClientes(String rol) {
        // Inicialización acoplada del controlador y capa DAO
        ctrl = new ClienteControlador(new ClienteDAO());
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- 1. CONFIGURACIÓN DEL MODELO DE DATOS DE LA TABLA ---
        // Deshabilitamos la edición directa sobre las celdas del JTable para proteger la integridad visual
        modelo = new DefaultTableModel(new Object[]{"ID", "DNI", "Nombre", "Apellidos", "Teléfono", "Email"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Bloquea reescritura directa en cuadrícula
            }
        };

        tabla = new JTable(modelo);

        // ESTRATEGIA ESTÉTICA DE SEGURIDAD: Ocultamos la columna del ID primario en la vista del usuario,
        // pero permanece en el modelo interno (columna 0) para indexar las consultas SQL de actualización.
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));

        tabla.getTableHeader().setReorderingAllowed(false); // Impide que el operario arrastre y desordene las columnas
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // Fuerza selección única de fila
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        // --- 2. RENDERIZADO DINÁMICO SEGÚN ROL OPERATIVO ---
        if ("ADMIN".equalsIgnoreCase(rol)) {
            JPanel panelInferior = new JPanel(new BorderLayout());
            JPanel panelForm = new JPanel(new GridLayout(5, 2, 10, 10));
            panelForm.setBorder(BorderFactory.createTitledBorder("Gestión de Clientes (Modo Administrador)"));

            txtDni = new JTextField(); txtNombre = new JTextField();
            txtApellidos = new JTextField(); txtTel = new JTextField(); txtEmail = new JTextField();

            panelForm.add(new JLabel("  DNI:")); panelForm.add(txtDni);
            panelForm.add(new JLabel("  Nombre:")); panelForm.add(txtNombre);
            panelForm.add(new JLabel("  Apellidos:")); panelForm.add(txtApellidos);
            panelForm.add(new JLabel("  Teléfono:")); panelForm.add(txtTel);
            panelForm.add(new JLabel("  Email:")); panelForm.add(txtEmail);

            // PANEL DE ACCIONES ADMINISTRATIVAS (BOTONERA)
            JPanel panelBotones = new JPanel();
            JButton btnIns = new JButton("Insertar");
            JButton btnMod = new JButton("Modificar");
            JButton btnEli = new JButton("Eliminar");
            JButton btnLim = new JButton("Limpiar");

            // Diseño visual del botón eliminar para alertar de su criticidad destructiva
            btnEli.setBackground(new Color(220, 53, 69));
            btnEli.setForeground(Color.WHITE);

            // --- NUEVO COMPONENTE INYECTADO: BOTÓN DE EXPORTACIÓN ---
            JButton btnExportar = new JButton("Exportar Reporte");

            // Estilización cromática diferencial para la acción de salida de archivos
            btnExportar.setBackground(new Color(38, 166, 91)); // Verde corporativo empresarial
            btnExportar.setForeground(Color.WHITE);
            btnExportar.setFont(new Font("Segoe UI", Font.BOLD, 12));

            // Inserción ordenada en la barra de utilidades inferior
            panelBotones.add(btnIns);
            panelBotones.add(btnMod);
            panelBotones.add(btnEli);
            panelBotones.add(btnLim);
            panelBotones.add(btnExportar); // <-- Registro visual del nuevo botón

            panelInferior.add(panelForm, BorderLayout.CENTER);
            panelInferior.add(panelBotones, BorderLayout.SOUTH);
            add(panelInferior, BorderLayout.SOUTH);

            // --- VINCULACIÓN DE ESCUCHADORES DE EVENTOS (LISTENERS) ---
            btnIns.addActionListener(e -> ejecutarInsertar());
            btnMod.addActionListener(e -> ejecutarModificar());
            btnEli.addActionListener(e -> ejecutarEliminar());
            btnLim.addActionListener(e -> limpiar());

            // --- LISTENERS INYECTADO: DISPARADOR DEL EXPORTADOR BUFFERED ---
            btnExportar.addActionListener(e -> ejecutarExportacion());

            // EVENTO DE INTERCEPCIÓN DEL RATÓN (MOUSE CLICK EN TABLA)
            tabla.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int f = tabla.getSelectedRow();
                    if (f != -1) {
                        // Rescate del ID oculto en la columna 0 de la fila seleccionada
                        idSeleccionado = (int) modelo.getValueAt(f, 0);
                        txtDni.setText(modelo.getValueAt(f, 1).toString());
                        txtNombre.setText(modelo.getValueAt(f, 2).toString());
                        txtApellidos.setText(modelo.getValueAt(f, 3).toString());
                        txtTel.setText(modelo.getValueAt(f, 4).toString());
                        txtEmail.setText(modelo.getValueAt(f, 5).toString());
                        txtDni.setEditable(false); // Bloqueo de seguridad: No se permite alterar claves DNI en edición
                    }
                }
            });

        } else {
            // Capa de restricción visual para recepcionistas (Modo lectura)
            JLabel lblInfo = new JLabel("Consulta de Clientes - Sin permisos de edición");
            lblInfo.setForeground(Color.GRAY);
            lblInfo.setHorizontalAlignment(SwingConstants.CENTER);
            add(lblInfo, BorderLayout.SOUTH);
        }

        // Carga automática inicial del búfer de datos
        listar();
    }

    /**
     * Extrae el censo completo de huéspedes desde el controlador y lo escribe en formato físico.
     */
    private void ejecutarExportacion() {
        // 1. Invocación transaccional a la base de datos a través del controlador
        List<Cliente> listaParaExportar = ctrl.listarClientes();

        // 2. Control de seguridad: Validamos si la tabla contiene registros válidos antes de abrir flujos I/O
        if (listaParaExportar != null && !listaParaExportar.isEmpty()) {

            // 3. Invocación al flujo físico de salida FileWriter encapsulado en la utilidad estática Logger
            Logger.exportarClientes(listaParaExportar);

            // 4. Feedback informativo visual en caliente para el operario del sistema
            JOptionPane.showMessageDialog(this,
                    "¡Fichero de auditoría de huéspedes generado con éxito!\n" +
                            "Ubicación del reporte: [raíz del proyecto]/reporte_clientes.txt",
                    "Exportación Exitosa",
                    JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Operación cancelada: La base de datos relacional de clientes está vacía.",
                    "Aviso del Sistema",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Recoge los datos del formulario, aplica filtros de formato e intenta su inserción física.
     */
    private void ejecutarInsertar() {
        // Sanitización inicial
        String dni = txtDni.getText().trim();
        String nombre = txtNombre.getText().trim();
        String apellidos = txtApellidos.getText().trim();
        String tel = txtTel.getText().trim();

        // MOTOR RECONOCEDOR DE EXPRESIONES REGULARES (REGEX)
        if (validarTodo()) {
            // Volvemos a leer el email DESPUÉS de validarTodo(),
            // ya que validarTodo() se ha encargado de limpiar y transformar el JTextField a minúsculas.
            String email = txtEmail.getText().trim();

            // Envío del registro hacia la capa transaccional del controlador
            boolean exito = ctrl.insertarCliente(dni, nombre, apellidos, tel, email);

            if (exito) {
                JOptionPane.showMessageDialog(this, "Cliente guardado con éxito.");
                listar();
                limpiar();
            } else {
                // Alerta de restricción por integridad de claves Unique de SQL
                JOptionPane.showMessageDialog(this,
                        "ERROR: No se pudo registrar el cliente.\n\n" +
                                "Posibles causas:\n" +
                                "- El DNI (" + dni + ") ya existe en el sistema.\n" +
                                "- El Email (" + email + ") ya pertenece a otro cliente.",
                        "Error de Duplicidad",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Compara los estados de los cuadros de texto frente al modelo para optimizar las peticiones SQL Update.
     */
    private void ejecutarModificar() {
        if (idSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un cliente de la tabla.");
            return;
        }

        if (validarTodo()) {
            int fila = tabla.getSelectedRow();

            // Capturamos el email ya normalizado en minúsculas por validarTodo()
            String emailLimpio = txtEmail.getText().trim();

            // DETECTOR DE INMUTABILIDAD: Compara usando el email ya limpio
            boolean sinCambios =
                    txtDni.getText().trim().equals(modelo.getValueAt(fila, 1).toString()) &&
                            txtNombre.getText().trim().equals(modelo.getValueAt(fila, 2).toString()) &&
                            txtApellidos.getText().trim().equals(modelo.getValueAt(fila, 3).toString()) &&
                            txtTel.getText().trim().equals(modelo.getValueAt(fila, 4).toString()) &&
                            emailLimpio.equals(modelo.getValueAt(fila, 5).toString());

            if (sinCambios) {
                JOptionPane.showMessageDialog(this,
                        "No se han detectado cambios. Modifica algún campo para actualizar.",
                        "Sin cambios",
                        JOptionPane.INFORMATION_MESSAGE);
                return; // Aborta el envío hacia el controlador ahorrando ancho de banda de red
            }

            // Pasamos 'emailLimpio' en el último parámetro
            boolean exito = ctrl.actualizarCliente(idSeleccionado, txtDni.getText().trim(),
                    txtNombre.getText().trim(), txtApellidos.getText().trim(),
                    txtTel.getText().trim(), emailLimpio);

            if (exito) {
                JOptionPane.showMessageDialog(this, "Cliente actualizado correctamente.");
                listar();
                limpiar();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Error al actualizar: El email ya está registrado por otro cliente o contiene un formato inválido.",
                        "Aviso",
                        JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /**
     * Solicita confirmación administrativa antes de destruir un registro de la base de datos relacional.
     */
    private void ejecutarEliminar() {
        int fila = tabla.getSelectedRow();

        if (fila == -1) {
            JOptionPane.showMessageDialog(this,
                    "Operación cancelada: No has seleccionado ningún cliente de la tabla.",
                    "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int filaModelo = tabla.convertRowIndexToModel(fila);
        String dniParaBorrar = modelo.getValueAt(filaModelo, 1).toString();
        String nombreCliente = modelo.getValueAt(filaModelo, 2).toString();

        // ESCUDO PREVENTIVO: Comprobamos si tiene reservas antes de preguntar nada
        int totalReservas = new dao.ReservaDAO().contarReservasPorDniCliente(dniParaBorrar);

        if (totalReservas > 0) {
            JOptionPane.showMessageDialog(this,
                    "ACCIÓN DENEGADA:\n" +
                            "El cliente " + nombreCliente + " tiene " + totalReservas + " reserva(s) registradas en el sistema.\n\n" +
                            "No se puede eliminar de forma física para no dejar habitaciones huérfanas.\n" +
                            "Por favor, gestione o anule primero las reservas de este cliente antes de darlo de baja.",
                    "Integridad de Datos Protegida",
                    JOptionPane.ERROR_MESSAGE);
            return; // Detiene el proceso y no llega a la ventana de confirmación
        }

        // VENTANA EMERGENTE DE CONFIRMACIÓN
        int resp = JOptionPane.showConfirmDialog(this,
                "¿Seguro que quieres eliminar al cliente: " + nombreCliente + " con DNI: " + dniParaBorrar + "?",
                "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (resp == JOptionPane.YES_OPTION) {
            // Ejecución transaccional referenciada por clave de cadena String
            if (ctrl.eliminarCliente(dniParaBorrar)) {
                JOptionPane.showMessageDialog(this, "Cliente eliminado correctamente.");
                listar();
                limpiar();
            } else {
                JOptionPane.showMessageDialog(this, "Error: No se pudo eliminar el cliente en la base de datos.", "Error SQL", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Sistema del motor analítico acumulativo. Inspecciona simultáneamente todos los inputs
     * mediante la clase util.Validaciones y encapsula los reportes estructurados.
     * @return true si todos los buffers cumplen con los estándares criptográficos y de formato exigidos.
     */
    private boolean validarTodo() {
        // Inicialización del búfer de concatenación dinámica de strings para acumular múltiples fallos
        StringBuilder errores = new StringBuilder();

        // 1. Análisis sintáctico del Documento de Identidad (8 dígitos y 1 control de letra alfabética)
        if (!Validaciones.validarDni(txtDni.getText().trim())) {
            errores.append("- DNI: Formato incorrecto (8 números y 1 letra MAYÚSCULA).\n");
        }

        // 2. Control nominal (Capitalización inicial forzosa obligatoria y descarte numérico/espacios múltiples)
        if (!Validaciones.validarNombre(txtNombre.getText().trim())) {
            errores.append("- Nombre: Debe comenzar por MAYÚSCULA, no contener números ni símbolos, y usar un único espacio entre palabras compuestas.\n");
        }

        // 3. Control de apellidos
        if (!Validaciones.validarApellidos(txtApellidos.getText().trim())) {
            errores.append("- Apellidos: Deben comenzar por MAYÚSCULA, no contener números ni símbolos, y usar un único espacio si son compuestos.\n");
        }

        // 4. Formato telefónico (Estándar de telecomunicaciones fijo/móvil de España)
        if (!Validaciones.validarTelefono(txtTel.getText().trim())) {
            errores.append("- Teléfono: Debe tener 9 dígitos y comenzar por 6, 7, 8 o 9.\n");
        }

        // 5. Formato de correo electrónico (Validación por patrón estructurado en minúsculas)
        String emailNormalizado = txtEmail.getText().trim().toLowerCase(); // 🌟 Captura y fuerza minúsculas

        if (!Validaciones.validarEmail(emailNormalizado)) {
            errores.append("- Email: Formato inválido o demasiado largo (máx. 100 caracteres, ejemplo: usuario@dominio.com).\n");
        } else {
            // Actualizas el campo visual para que el operario vea el cambio en vivo en la pantalla
            txtEmail.setText(emailNormalizado);
        }

        // --- COMPROBACIÓN FINAL DE BÚFER DE ERRORES ---
        if (errores.length() > 0) {
            // Despliegue unificado de todas las fallas detectadas en un solo cuadro de diálogo inteligente
            JOptionPane.showMessageDialog(this,
                    "Por favor, corrija los siguientes errores:\n\n" + errores.toString(),
                    "Errores de Validación",
                    JOptionPane.ERROR_MESSAGE);
            return false; // Bloquea el hilo conductor del formulario
        }

        return true; // Formulario limpio y verificado con éxito
    }

    /**
     * Sincroniza y vacía los registros antiguos para refrescar el JTable con la información viva de la BD.
     */
    private void listar() {
        modelo.setRowCount(0); // Reseteo total del buffer visual
        List<Cliente> lista = ctrl.listarClientes();
        for (Cliente c : lista) {
            // Inyección fila por fila conservando el puntero relacional del ID primario en la celda oculta [0]
            modelo.addRow(new Object[]{c.getIdPers(), c.getDni(), c.getNombre(), c.getApellidos(), c.getTelefono(), c.getEmail()});
        }
    }

    /**
     * Resetea los buffers gráficos de escritura e inicializa las banderas lógicas de selección de filas.
     */
    private void limpiar() {
        if (txtDni != null) {
            txtDni.setText(""); txtNombre.setText(""); txtApellidos.setText("");
            txtTel.setText(""); txtEmail.setText("");
            txtDni.setEditable(true); // Restaura la capacidad de escritura sobre el DNI
            idSeleccionado = -1;      // Libera la caché del puntero relacional del ID seleccionado
        }
        tabla.clearSelection(); // Limpia el foco visual de las filas seleccionadas de la cuadrícula
    }
}