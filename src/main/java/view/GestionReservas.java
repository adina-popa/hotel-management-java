package view;

// Importaciones de controladores, modelos, herramientas de persistencia (DAO) y utilidades
import controller.ReservaControlador;
import dao.ReservaDAO;
import model.Reserva;
import dao.ClienteDAO;       // Capa de persistencia para extraer información de clientes
import dao.HabitacionDAO;    // Capa de persistencia para extraer información de habitaciones
import util.Validaciones;    // Clase con métodos de validación estáticos (fechas, enteros, formatos)
import com.toedter.calendar.JDateChooser; // Componente visual externo para selección fluida de fechas
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.List;

/**
 * Clase GestionReservas: Panel de interfaz gráfica (UI) para la administración del hotel.
 * Controla el flujo completo de estancias (CRUD) e integra automatizaciones (precios).
 */
public class GestionReservas extends JPanel {
    // Objeto controlador encargado de comunicar la interfaz visual con la lógica de negocio
    private ReservaControlador ctrl;

    // Variable de control para evitar que los eventos automáticos pisen los combos al modificar
    private boolean cargandoDatosModificacion = false;

    // Componentes de la cuadrícula de datos
    private JTable tabla;
    private DefaultTableModel modelo;

    // Componentes interactivos del formulario de entrada
    private JDateChooser fEntrada, fSalida;
    private JTextField txtIdRes, txtPrecio, txtPers;

    // Desplegables indexados para evitar errores de escritura manual por el usuario
    private JComboBox<String> comboEstado;
    private JComboBox<String> cmbClientes;      // Filtro dinámico alimentado con los DNIS de la BD
    private JComboBox<String> cmbHabitaciones;  // Filtro dinámico alimentado con los Números de Habitación

    // Variable de estado que guarda el clon original seleccionado para comparar variaciones reales
    private Reserva reservaSeleccionadaOriginal = null;

    // BANDERA CRÍTICA DE CONTROL: Detiene el cálculo automático de precios mientras se están mapeando datos
    private boolean cargandoDatosEnFormulario = false;

    // Formateador homogéneo de fechas para cumplir con la sintaxis estándar de la BD (AAAA-MM-DD)
    private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

    private GestionHabitaciones panelHabitaciones;

    /**
     * Constructor del Panel de Gestión. Maqueta los elementos y activa la escucha de eventos.
     * @param rol Nivel de privilegios del usuario logueado ("ADMIN" o "RECEPCIONISTA").
     * @param panelHabitaciones Referencia al panel de habitaciones para refrescar su tabla en tiempo real.
     */
    public GestionReservas(String rol, GestionHabitaciones panelHabitaciones) {
        this.panelHabitaciones = panelHabitaciones;

        // Inicialización del controlador inyectándole su respectiva conexión de datos (DAO)
        ctrl = new ReservaControlador(new ReservaDAO());

        // Configuración de la estética y márgenes del panel principal
        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- 1. DISEÑO DE LA TABLA COMPONENTES ---
        String[] col = {"ID", "Entrada", "Salida", "Estado", "Precio Total", "Nº Personas", "DNI Cliente", "ID interno", "Nº Habitación"};
        modelo = new DefaultTableModel(col, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabla = new JTable(modelo);

        // Ocultación de la Columna 0 (ID Técnico de Reserva) por estética y limpieza visual
        tabla.getColumnModel().getColumn(0).setMinWidth(0);
        tabla.getColumnModel().getColumn(0).setMaxWidth(0);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(0);

        // Ocultación de la Columna 7 (ID Técnico de la Habitación) necesario para búsquedas pero invisible en UI
        tabla.getColumnModel().getColumn(7).setMinWidth(0);
        tabla.getColumnModel().getColumn(7).setMaxWidth(0);
        tabla.getColumnModel().getColumn(7).setPreferredWidth(0);

        // Agrega barra de scroll automática para la navegación de registros masivos
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        // --- 2. MAQUETACIÓN E INICIALIZACIÓN DEL FORMULARIO ---
        JPanel panelInferior = new JPanel(new BorderLayout());
        JPanel panelForm = new JPanel(new GridLayout(4, 4, 10, 10)); // Estructura de cuadrícula simétrica 4x4
        panelForm.setBorder(BorderFactory.createTitledBorder("Gestión de Reservas - Sesión: " + rol));

        txtIdRes = new JTextField(); txtIdRes.setEditable(false); // Campo clave protegido e inalterable
        fEntrada = new JDateChooser(); fSalida = new JDateChooser();

        // El precio total se bloquea; el usuario no puede asignarlo a mano, se calcula de forma automática
        txtPrecio = new JTextField(); txtPrecio.setEditable(false);
        txtPrecio.setBackground(new Color(240, 240, 240)); // Visual grisáceo de bloqueo de escritura
        txtPers = new JTextField();

        comboEstado = new JComboBox<>(new String[]{"Confirmada", "Cancelada", "Finalizada"});

        cmbClientes = new JComboBox<>();
        cmbHabitaciones = new JComboBox<>();

        // Carga inicial y única de combos disponibles desde la BD al arrancar la pantalla
        cargarCombosInteligentes();

        // Registro ordenado de etiquetas y campos dentro de la cuadrícula gráfica
        panelForm.add(new JLabel("Fecha Entrada:")); panelForm.add(fEntrada);
        panelForm.add(new JLabel("Fecha Salida:")); panelForm.add(fSalida);
        panelForm.add(new JLabel("Estado:")); panelForm.add(comboEstado);
        panelForm.add(new JLabel("Precio Total (€):")); panelForm.add(txtPrecio);
        panelForm.add(new JLabel("Nº Personas:")); panelForm.add(txtPers);
        panelForm.add(new JLabel("Seleccionar Cliente (DNI):")); panelForm.add(cmbClientes);
        panelForm.add(new JLabel("Seleccionar Habitación (Nº):")); panelForm.add(cmbHabitaciones);

        // --- 3. ÁREA DE CONTROL DE ACCIONES (BOTONES) ---
        JPanel pBotones = new JPanel();
        JButton btnIns = new JButton("Insertar");
        JButton btnMod = new JButton("Modificar");
        JButton btnEli = new JButton("Eliminar");
        JButton btnLim = new JButton("Limpiar");

        // Diseño visual del botón eliminar para alertar de su criticidad destructiva
        btnEli.setBackground(new Color(220, 53, 69));
        btnEli.setForeground(Color.WHITE);

        pBotones.add(btnIns);
        pBotones.add(btnMod);
        // Ajustado: El recepcionista ahora también tiene facultades para gestionar eliminaciones
        pBotones.add(btnEli);
        pBotones.add(btnLim);

        // Ensamblado estructural de las secciones del formulario
        panelInferior.add(panelForm, BorderLayout.CENTER);
        panelInferior.add(pBotones, BorderLayout.SOUTH);
        add(panelInferior, BorderLayout.SOUTH);

        // --- 4. ASIGNACIÓN DE ESCUCHADORES DE EVENTOS ---
        btnIns.addActionListener(e -> ejecutarInsertar());
        btnMod.addActionListener(e -> ejecutarModificar());
        btnEli.addActionListener(e -> ejecutarEliminar());
        btnLim.addActionListener(e -> limpiar());

        // Eventos reactivos en tiempo real: recalculan precio y refrescan habitaciones disponibles para esas fechas
        fEntrada.addPropertyChangeListener("date", e -> {
            if (!cargandoDatosEnFormulario && fEntrada.getDate() != null) {
                System.out.println("-> [DEBUG UI] Ha cambiado la fecha de Entrada. Actualizando habitaciones...");
                cargarCombosInteligentes();
                calcularImporteTotal();
            }
        });

        fSalida.addPropertyChangeListener("date", e -> {
            // Si la tabla está volcando datos en este instante, ABORTAMOS inmediatamente
            if (cargandoDatosEnFormulario) {
                return;
            }

            if (fSalida.getDate() != null) {
                // Miramos si hay una reserva cargada en el formulario comprobando el ID
                String idActual = txtIdRes.getText().trim();
                boolean esModificacion = !idActual.isEmpty();

                // Si estamos modificando una reserva existente, NO recargamos los combos.
                // Solo recalculamos el importe total de las noches (el precio), manteniendo el DNI y la Habitación fijos.
                if (esModificacion) {
                    System.out.println("-> [DEBUG UI] Modificando fecha de salida en reserva existente. Recalculando solo precio...");
                    calcularImporteTotal();
                }
                // Si el ID está vacío, significa que es una reserva NUEVA desde cero. Aquí sí actualizamos todo.
                else {
                    System.out.println("-> [DEBUG UI] Nueva reserva detectada. Actualizando habitaciones libres e importe...");
                    cargarCombosInteligentes();
                    calcularImporteTotal();
                }
            }
        });
        cmbHabitaciones.addActionListener(e -> calcularImporteTotal());

        // Escuchador reactivo para el teclado: calcula el importe dinámico al vuelo al escribir personas
        txtPers.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void changedUpdate(javax.swing.event.DocumentEvent e) { calcularImporteTotal(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { calcularImporteTotal(); }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { calcularImporteTotal(); }
        });

        // Evento que detecta cuando el usuario hace clic sobre una celda de la tabla
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int filaVisual = tabla.getSelectedRow();
                if (filaVisual != -1) {
                    // Mapeo obligatorio: Convierte la coordenada visual de la UI a la coordenada real del modelo de datos
                    int f = tabla.convertRowIndexToModel(filaVisual);

                    // Activamos la bandera protectora para que el autocalculador de precios no se vuelva loco
                    cargandoDatosEnFormulario = true;

                    // Volcado de celdas de la fila seleccionada hacia los campos del formulario
                    txtIdRes.setText(modelo.getValueAt(f, 0).toString());

                    java.util.Date dateEntrada = (java.util.Date) modelo.getValueAt(f, 1);
                    java.util.Date dateSalida = (java.util.Date) modelo.getValueAt(f, 2);

                    fEntrada.setDate(dateEntrada);
                    fSalida.setDate(dateSalida);
                    comboEstado.setSelectedItem(modelo.getValueAt(f, 3).toString());
                    txtPrecio.setText(modelo.getValueAt(f, 4).toString());
                    txtPers.setText(modelo.getValueAt(f, 5).toString());

                    cmbClientes.setSelectedItem(modelo.getValueAt(f, 6).toString());

                    // COMPORTAMIENTO INTELIGENTE DEL COMBO HABITACIONES
                    String numHabTabla = modelo.getValueAt(f, 8).toString();
                    int idHabTablaReal = Integer.parseInt(modelo.getValueAt(f, 7).toString());

                    // 1. Cargamos de forma correcta las habitaciones libres usando el filtro de fechas dinámico unificado
                    cmbHabitaciones.removeAllItems();
                    String fechaEStr = sdf.format(dateEntrada);
                    String fechaSStr = sdf.format(dateSalida);
                    List<String> disponibles = new HabitacionDAO().obtenerHabitacionesDisponiblesDinamico(fechaEStr, fechaSStr);

                    if (disponibles != null) {
                        for (String num : disponibles) {
                            cmbHabitaciones.addItem(num);
                        }
                    }

                    // 2. Comprobamos si el número de habitación de la fila pinchada ya se encuentra en la lista de libres
                    boolean contieneHabitacion = false;
                    for (int i = 0; i < cmbHabitaciones.getItemCount(); i++) {
                        if (cmbHabitaciones.getItemAt(i).equals(numHabTabla)) {
                            contieneHabitacion = true;
                            break;
                        }
                    }

                    // 3. Si no contiene el número (porque está asignada a esta reserva), la inyectamos forzadamente
                    if (!contieneHabitacion) {
                        cmbHabitaciones.addItem(numHabTabla);
                    }

                    // 4. Ahora seleccionamos la habitación con total seguridad y estabilidad visual
                    cmbHabitaciones.setSelectedItem(numHabTabla);

                    // Clonamos el estado original para guardarlo en memoria de forma fidedigna
                    reservaSeleccionadaOriginal = new Reserva();
                    reservaSeleccionadaOriginal.setIdRes(Integer.parseInt(modelo.getValueAt(f, 0).toString()));
                    reservaSeleccionadaOriginal.setFechaEntrada(dateEntrada);
                    reservaSeleccionadaOriginal.setFechaSalida(dateSalida);
                    reservaSeleccionadaOriginal.setEstado(modelo.getValueAt(f, 3).toString());
                    reservaSeleccionadaOriginal.setPrecioTotal(Double.parseDouble(modelo.getValueAt(f, 4).toString()));
                    reservaSeleccionadaOriginal.setNumPers(Integer.parseInt(modelo.getValueAt(f, 5).toString()));
                    reservaSeleccionadaOriginal.setDniClienteVisual(modelo.getValueAt(f, 6).toString());
                    reservaSeleccionadaOriginal.setIdHabitacion(idHabTablaReal); // Asignación estricta del ID real leído de la tabla
                    reservaSeleccionadaOriginal.setNumeroHabVisual(numHabTabla);

                    // Liberamos la bandera; el formulario ya está cargado de forma segura
                    cargandoDatosEnFormulario = false;
                }
            }
        });

        // ESCUDO DE ACTUALIZACIÓN EN CALIENTE
        this.addAncestorListener(new javax.swing.event.AncestorListener() {
            @Override
            public void ancestorAdded(javax.swing.event.AncestorEvent event) {
                if (cmbClientes != null) {
                    System.out.println("-> [DEBUG UI] Reservas en primer plano. Sincronizando combos...");
                    Object clienteSeleccionado = cmbClientes.getSelectedItem();
                    Object habSeleccionada = cmbHabitaciones.getSelectedItem();

                    cargarCombosInteligentes();

                    if (clienteSeleccionado != null) cmbClientes.setSelectedItem(clienteSeleccionado);
                    if (habSeleccionada != null) cmbHabitaciones.setSelectedItem(habSeleccionada);
                }
            }

            // Métodos obligatorios de la interfaz de eventos Swing (sin comportamiento requerido)
            @Override
            public void ancestorRemoved(javax.swing.event.AncestorEvent event) {}

            @Override
            public void ancestorMoved(javax.swing.event.AncestorEvent event) {}
        });

        // Sincronización inicial de la tabla al abrir el panel (Última línea del constructor)
        listar();
    }

    // --- 5. MÉTODOS DE LÓGICA INTERNA Y VALIDACIONES ---

    /**
     * Consulta las clases DAO para alimentar dinámicamente las opciones seleccionables de los Combos.
     * Utiliza el nuevo motor dinámico indexado de exclusión cronológica.
     */
    private void cargarCombosInteligentes() {
        cmbClientes.removeAllItems();
        cmbHabitaciones.removeAllItems();

        // 1. Cargar DNIS de clientes
        List<String> dnis = new ClienteDAO().listarDnisClientes();
        if (dnis != null) {
            for (String dni : dnis) {
                cmbClientes.addItem(dni);
            }
        }

        // 2. Cargar habitaciones filtradas dinámicamente por las fechas de los calendarios
        String fechaEStr = "";
        String fechaSStr = "";

        if (fEntrada.getDate() != null && fSalida.getDate() != null) {
            fechaEStr = sdf.format(fEntrada.getDate());
            fechaSStr = sdf.format(fSalida.getDate());
        }

        // Llamamos al método dinámico unificado de tu HabitacionDAO
        List<String> habitacionesLibres = new HabitacionDAO().obtenerHabitacionesDisponiblesDinamico(fechaEStr, fechaSStr);
        if (habitacionesLibres != null) {
            for (String num : habitacionesLibres) {
                cmbHabitaciones.addItem(num);
            }
        }
    }

    /**
     * Automatización Aritmética Temporal: Multiplica las noches totales por el precio base
     * de la habitación elegida, aplicando un suplemento dinámico según el número de personas.
     */
    private void calcularImporteTotal() {
        // Bloqueo preventivo: si estamos volcando datos desde la tabla, cancelamos cálculos automáticos
        if (cargandoDatosEnFormulario) return;

        try {
            // Si faltan parámetros de entrada básicos o el campo de personas está vacío, reseteamos a 0.00
            String persTexto = txtPers.getText().trim();
            if (fEntrada.getDate() == null || fSalida.getDate() == null ||
                    cmbHabitaciones.getSelectedItem() == null || persTexto.isEmpty()) {
                txtPrecio.setText("0.00");
                return;
            }

            // Validación rápida de que el número de personas sea un entero válido mayor a 0
            if (!Validaciones.esEntero(persTexto)) {
                txtPrecio.setText("0.00");
                return;
            }
            int numPersonas = Integer.parseInt(persTexto);
            if (numPersonas <= 0) {
                txtPrecio.setText("0.00");
                return;
            }

            // Conversión de formato Date a LocalDate para realizar cálculos cronológicos modernos
            LocalDate entrada = fEntrada.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate salida = fSalida.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

            // Validación de control: la salida nunca puede ser igual o menor a la entrada
            if (!salida.isAfter(entrada)) {
                txtPrecio.setText("0.00");
                return;
            }

            // Cálculo absoluto de noches de diferencia entre ambas fechas
            long noches = ChronoUnit.DAYS.between(entrada, salida);

            // Extracción de tarifa base por noche desde la base de datos usando el número de habitación
            int numHab = Integer.parseInt(cmbHabitaciones.getSelectedItem().toString());
            double precioBasePorNoche = new HabitacionDAO().obtenerPrecioPorNumero(numHab);

            // --- ALGORITMO DE COSTE DINÁMICO POR PERSONAS ---
            double factorPersonas = 1.0;
            if (numPersonas > 1) {
                factorPersonas += (numPersonas - 1) * 0.25;
            }

            double precioFinalPorNoche = precioBasePorNoche * factorPersonas;

            // Operación final: Noches × Precio de Habitación Ajustado por Huéspedes
            double totalCalculado = noches * precioFinalPorNoche;

            // Volcado al campo de texto formateando los decimales correctamente para SQL
            txtPrecio.setText(String.format("%.2f", totalCalculado).replace(",", "."));

        } catch (Exception e) {
            System.out.println("Error en el cálculo dinámico de importes: " + e.getMessage());
            txtPrecio.setText("0.00"); // Escudo protector contra excepciones
        }
    }

    /**
     * Procesa la inserción de nuevos registros controlando duplicados directos en caliente sobre la tabla visual.
     */
    private void ejecutarInsertar() {

        // Pasamos el argumento "INSERTAR" para que valide con tu mensaje personalizado de auditoría
        if (validarCampos("INSERTAR")) {
            // Conversión de campos del formulario a variables locales de control
            String fechaEForm = sdf.format(fEntrada.getDate());
            String fechaSForm = sdf.format(fSalida.getDate());
            String estadoForm = comboEstado.getSelectedItem().toString().trim();
            String dniForm = cmbClientes.getSelectedItem().toString().trim();
            String numHabForm = cmbHabitaciones.getSelectedItem().toString().trim();

            // FILTRO DE ESTADO INICIAL (UX-DEFENSIVO): Impide forzar estados no válidos en nuevas altas
            if (estadoForm.equalsIgnoreCase("Cancelada") || estadoForm.equalsIgnoreCase("Finalizada")) {
                JOptionPane.showMessageDialog(this,
                        "REGLA DE NEGOCIO OPERACIONAL:\n" +
                                "Una nueva reserva solo puede registrarse inicialmente en estado 'Confirmada'.\n" +
                                "Los estados 'Cancelada' o 'Finalizada' no son válidos para nuevas altas;\n" +
                                "solo pueden aplicarse modificando estancias ya existentes en el sistema.",
                        "Estado Inicial No Válido",
                        JOptionPane.ERROR_MESSAGE);

                // Reajustamos visualmente a Confirmada para guiar al usuario
                comboEstado.setSelectedItem("Confirmada");
                return; // Interrumpe y congela la inserción por completo
            }

            // Traducción visual: Convertimos los DNI/Números visibles a los IDs Autonuméricos reales de las tablas SQL
            int idClienteReal = new ClienteDAO().obtenerIdPorDni(dniForm);
            int idHabReal = new HabitacionDAO().obtenerIdPorNumero(Integer.parseInt(numHabForm));

            // Control de anomalías de base de datos
            if (idClienteReal == -1 || idHabReal == -1) {
                JOptionPane.showMessageDialog(this, "ERROR: Integridad de datos corrupta en los combos.");
                return;
            }

            // --- ESCUDO ANTI-DUPLICADOS IDÉNTICOS (EVITA DOBLE CLIC EN EL BOTÓN) ---
            for (int i = 0; i < modelo.getRowCount(); i++) {
                String fEntradaTablaStr = (modelo.getValueAt(i, 1) instanceof java.util.Date) ?
                        sdf.format((java.util.Date) modelo.getValueAt(i, 1)) : modelo.getValueAt(i, 1).toString();

                String fSalidaTablaStr = (modelo.getValueAt(i, 2) instanceof java.util.Date) ?
                        sdf.format((java.util.Date) modelo.getValueAt(i, 2)) : modelo.getValueAt(i, 2).toString();

                String estadoTabla = modelo.getValueAt(i, 3).toString().trim();
                String dniTabla = modelo.getValueAt(i, 6).toString().trim();
                int idHabitacionTabla = Integer.parseInt(modelo.getValueAt(i, 7).toString());

                // Validación estricta de clonado idéntico de reserva activa
                boolean esMismaReserva = fEntradaTablaStr.equals(fechaEForm) &&
                        fSalidaTablaStr.equals(fechaSForm) &&
                        estadoTabla.equalsIgnoreCase("Confirmada") &&
                        dniTabla.equalsIgnoreCase(dniForm) &&
                        idHabitacionTabla == idHabReal;

                if (esMismaReserva) {
                    JOptionPane.showMessageDialog(this,
                            "ERROR: Ya existe una reserva idéntica para este cliente y habitación en esas fechas.",
                            "Registro Duplicado",
                            JOptionPane.ERROR_MESSAGE);
                    return; // Detiene e interrumpe la inserción
                }
            }

            // --- DETECCIÓN DE RESERVA CANCELADA/FINALIZADA REUTILIZABLE ---
            for (int i = 0; i < modelo.getRowCount(); i++) {
                String fEntradaTablaStr = (modelo.getValueAt(i, 1) instanceof java.util.Date) ?
                        sdf.format((java.util.Date) modelo.getValueAt(i, 1)) : modelo.getValueAt(i, 1).toString();
                String fSalidaTablaStr = (modelo.getValueAt(i, 2) instanceof java.util.Date) ?
                        sdf.format((java.util.Date) modelo.getValueAt(i, 2)) : modelo.getValueAt(i, 2).toString();
                String estadoTabla = modelo.getValueAt(i, 3).toString().trim();
                String dniTabla = modelo.getValueAt(i, 6).toString().trim();
                int idHabitacionTabla = Integer.parseInt(modelo.getValueAt(i, 7).toString());

                boolean esReutilizable = fEntradaTablaStr.equals(fechaEForm) &&
                        fSalidaTablaStr.equals(fechaSForm) &&
                        (estadoTabla.equalsIgnoreCase("Cancelada") || estadoTabla.equalsIgnoreCase("Finalizada")) &&
                        dniTabla.equalsIgnoreCase(dniForm) &&
                        idHabitacionTabla == idHabReal;

                if (esReutilizable) {
                    if (estadoTabla.equalsIgnoreCase("Finalizada")) {
                        JOptionPane.showMessageDialog(this,
                                "Esta estancia ya fue completada en el pasado y no puede volver a modificarse.",
                                "Estancia finalizada",
                                JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    // Convertimos el día de HOY a texto "AAAA-MM-DD" para comparar solo días limpios sin horas ni minutos
                    String hoyStr = sdf.format(new java.util.Date());

                    // Si la fecha de salida de la tabla es alfabéticamente menor que HOY, significa que pertenece al pasado
                    if (fSalidaTablaStr.compareTo(hoyStr) < 0) {
                        JOptionPane.showMessageDialog(this,
                                "ERROR: No se puede reactivar esta reserva.\n" +
                                        "Las fechas originales de la estancia ya han expirado.\n" +
                                        "Si el cliente desea una nueva estancia, registre una reserva desde cero con fechas actuales.",
                                "Fechas Caducadas",
                                JOptionPane.ERROR_MESSAGE);
                        return; // Rompe el flujo e impide la reactivación
                    }

                    // Si pasa el filtro de fecha (es una reserva cancelada para el FUTURO), se le pregunta al usuario:
                    int respuesta = JOptionPane.showConfirmDialog(this,
                            "La reserva fue cancelada anteriormente.\n" +
                                    "¿Deseas reactivarla como Confirmada?",
                            "Reserva cancelada",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.QUESTION_MESSAGE);

                    if (respuesta == JOptionPane.YES_OPTION) {
                        int idResExistente = Integer.parseInt(modelo.getValueAt(i, 0).toString());
                        if (ctrl.actualizar(idResExistente, new java.sql.Date(fEntrada.getDate().getTime()),
                                new java.sql.Date(fSalida.getDate().getTime()), "Confirmada",
                                Double.parseDouble(txtPrecio.getText().trim()),
                                Integer.parseInt(txtPers.getText().trim()),
                                idClienteReal, idHabReal)) {
                            JOptionPane.showMessageDialog(this, "Reserva reactivada como Confirmada correctamente.");
                            listar();
                            panelHabitaciones.refrescarTabla();
                            limpiar();
                        } else {
                            JOptionPane.showMessageDialog(this, "Error al reactivar la reserva.",
                                    "Error", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                    return; // Fin del proceso
                }
            }

            // Envío seguro de variables hacia el controlador para la ejecución final del INSERT SQL
            if (ctrl.insertar(new java.sql.Date(fEntrada.getDate().getTime()), new java.sql.Date(fSalida.getDate().getTime()),
                    estadoForm, Double.parseDouble(txtPrecio.getText().trim()), Integer.parseInt(txtPers.getText().trim()),
                    idClienteReal, idHabReal)) {
                JOptionPane.showMessageDialog(this, "Reserva creada con éxito.");
                listar();
                panelHabitaciones.refrescarTabla(); // Refresca habitaciones en tiempo real
                limpiar();
            } else {
                JOptionPane.showMessageDialog(this, "Error: La habitación ya se encuentra ocupada por un tercero en esas fechas.");
            }
        }
    }

    /**
     * Modifica reservas. Aplica un control defensivo estricto para impedir la alteración
     * de estancias históricas o estados consolidados (Bloqueo de Reapertura, Caducidad y En Curso).
     */
    private void ejecutarModificar() {
        int filaVisual = tabla.getSelectedRow();
        if (filaVisual == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione una reserva de la tabla.");
            return;
        }

        int filaModelo = tabla.convertRowIndexToModel(filaVisual);
        String estadoAntiguo = modelo.getValueAt(filaModelo, 3).toString().trim();
        String estadoForm = comboEstado.getSelectedItem().toString().trim();

        // Necesitamos extraer las fechas actuales de la tabla para evaluar las reglas operativas antes de validar el formulario
        String fEntradaTablaActual = (modelo.getValueAt(filaModelo, 1) instanceof java.util.Date) ?
                sdf.format((java.util.Date) modelo.getValueAt(filaModelo, 1)) : modelo.getValueAt(filaModelo, 1).toString();

        String fSalidaTablaActual = (modelo.getValueAt(filaModelo, 2) instanceof java.util.Date) ?
                sdf.format((java.util.Date) modelo.getValueAt(filaModelo, 2)) : modelo.getValueAt(filaModelo, 2).toString();

        // Variable unificada de HOY en formato texto para los cortafuegos del método
        String hoyStr = sdf.format(new java.util.Date());

        // SÚPER CORTAFUEGOS: Bloqueo absoluto de modificaciones en el histórico cerrado (Pasado de fecha de hoy)
        if (fSalidaTablaActual.compareTo(hoyStr) < 0 &&
                (estadoAntiguo.equalsIgnoreCase("Finalizada") || estadoAntiguo.equalsIgnoreCase("Cancelada"))) {

            JOptionPane.showMessageDialog(this,
                    "ACCIÓN DENEGADA:\n" +
                            "Esta reserva pertenece al histórico pasado y ya se encuentra '" + estadoAntiguo + "'.\n" +
                            "No se permite alterar ningún dato de estancias cerradas y consolidadas.",
                    "Registro Histórico Bloqueado",
                    JOptionPane.ERROR_MESSAGE);

            limpiar(); // Limpia el formulario para restaurar la interfaz visual
            return; // Aborta por completo el proceso de guardado
        }

        // CORTAFUEGOS 1: Si se intenta modificar una reserva que YA ESTABA FINALIZADA
        if (estadoAntiguo.equalsIgnoreCase("Finalizada") && !estadoForm.equalsIgnoreCase("Finalizada")) {
            JOptionPane.showMessageDialog(this,
                    "ACCIÓN DENEGADA:\n" +
                            "Esta reserva ya consta como 'Finalizada' en el histórico del hotel.\n" +
                            "Por motivos de auditoría, las estancias completadas no pueden volver a abrirse.",
                    "Transacción Consolidada",
                    JOptionPane.ERROR_MESSAGE);

            comboEstado.setSelectedItem("Finalizada");
            return;
        }

        // CORTAFUEGOS 2: IMPEDIR CANCELAR RESERVAS QUE YA ESTÁN EN CURSO O EMPEZARON
        if (!estadoAntiguo.equalsIgnoreCase("Cancelada") && estadoForm.equalsIgnoreCase("Cancelada")) {
            // Si la fecha de check-in es igual o anterior al día de hoy, la estancia ya arrancó
            if (fEntradaTablaActual.compareTo(hoyStr) <= 0) {
                JOptionPane.showMessageDialog(this,
                        "ACCIÓN DENEGADA:\n" +
                                "No se puede cancelar una reserva que ya está en curso.\n" +
                                "Si el cliente se marcha antes, modifique la fecha de salida.",
                        "Reserva en Curso",
                        JOptionPane.WARNING_MESSAGE);

                comboEstado.setSelectedItem(estadoAntiguo); // Restauramos el estado previo en el combo
                return; // Aborta la modificación de forma inmediata
            }
        }

        // CORTAFUEGOS 3: Si se intenta pasar de CANCELADA a CONFIRMADA estando ya CADUCADA (En el pasado)
        if (estadoAntiguo.equalsIgnoreCase("Cancelada") && estadoForm.equalsIgnoreCase("Confirmada")) {
            // Bloqueo de reactivación si las fechas ya PASaron en el calendario
            if (fSalidaTablaActual.compareTo(hoyStr) < 0) {
                JOptionPane.showMessageDialog(this,
                        "ACCIÓN DENEGADA:\n" +
                                "No se puede reactivar esta reserva cancelada porque sus fechas originales ya han expirado.\n" +
                                "Las estancias del pasado no pueden volver a confirmarse.\n" +
                                "Si el cliente desea venir en otra fecha, registre una nueva reserva.",
                        "Plazo de Reserva Expirado",
                        JOptionPane.ERROR_MESSAGE);

                comboEstado.setSelectedItem("Cancelada");
                return;
            }
        }

        // CORTAFUEGOS 4: IMPEDIR MODIFICAR O PASAR A FINALIZADA UNA RESERVA ANTIGUA QUE ESTABA CANCELADA
        if (estadoAntiguo.equalsIgnoreCase("Cancelada") && !estadoForm.equalsIgnoreCase("Cancelada")) {
            // Si la estancia ya pasó en el tiempo
            if (fSalidaTablaActual.compareTo(hoyStr) < 0) {
                JOptionPane.showMessageDialog(this,
                        "No se puede alterar una reserva antigua que fue cancelada.\n" +
                                "Esta estancia pertenece al pasado y nunca llegó a realizarse.",
                        "Reserva Histórica Cancelada",
                        JOptionPane.WARNING_MESSAGE);

                comboEstado.setSelectedItem("Cancelada"); // Restauramos el estado original "Cancelada"
                return; // Aborta y frena cualquier intento de guardado
            }
        }

        // Ahora pasamos "MODIFICAR" como argumento para coordinarse con validarCampos
        if (validarCampos("MODIFICAR")) {

            // Extracción del resto de datos del formulario para evaluar cambios
            String fEntradaForm = fEntrada.getDate() != null ? sdf.format(fEntrada.getDate()) : "";
            String fSalidaForm = fSalida.getDate() != null ? sdf.format(fSalida.getDate()) : "";
            String personasForm = txtPers.getText().trim();
            String dniForm = cmbClientes.getSelectedItem().toString().trim();
            String numHabForm = cmbHabitaciones.getSelectedItem().toString().trim();

            int idHabRealForm = new dao.HabitacionDAO().obtenerIdPorNumero(Integer.parseInt(numHabForm));

            // VERIFICACIÓN DE CAMBIOS (EVITA CONSULTAS SQL REPETIDAS)
            boolean sinCambios = fEntradaTablaActual.equals(fEntradaForm) &&
                    fSalidaTablaActual.equals(fSalidaForm) &&
                    estadoAntiguo.equalsIgnoreCase(estadoForm) &&
                    modelo.getValueAt(filaModelo, 5).toString().trim().equals(personasForm) &&
                    modelo.getValueAt(filaModelo, 6).toString().trim().equalsIgnoreCase(dniForm) &&
                    Integer.parseInt(modelo.getValueAt(filaModelo, 7).toString()) == idHabRealForm;

            if (sinCambios) {
                JOptionPane.showMessageDialog(this,
                        "No se han detectado cambios. Modifica algún campo para actualizar.",
                        "Sin cambios",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            // Si pasa por aquí es una Cancelada FUTURA que se quiere Confirmar (Requiere confirmación del usuario)
            if (estadoAntiguo.equalsIgnoreCase("Cancelada") && estadoForm.equalsIgnoreCase("Confirmada")) {
                int seguro = JOptionPane.showConfirmDialog(this,
                        "ATENCIÓN: Esta reserva se encuentra actualmente 'Cancelada'.\n" +
                                "¿Está completamente seguro de que desea volver a CONFIRMARLA?\n" +
                                "Por favor, verifique que la habitación solicitada siga disponible.",
                        "Confirmar Reactivación de Reserva",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);

                if (seguro != JOptionPane.YES_OPTION) {
                    comboEstado.setSelectedItem("Cancelada");
                    return;
                }
            }

            // PERSISTENCIA EN LA BASE DE DATOS
            int idCliReal = new dao.ClienteDAO().obtenerIdPorDni(dniForm);
            int idHabReal = new dao.HabitacionDAO().obtenerIdPorNumero(Integer.parseInt(numHabForm));
            int idResActual = Integer.parseInt(txtIdRes.getText().trim());
            String precioForm = txtPrecio.getText().trim();

            if (ctrl.actualizar(idResActual, new java.sql.Date(fEntrada.getDate().getTime()),
                    new java.sql.Date(fSalida.getDate().getTime()), estadoForm, Double.parseDouble(precioForm),
                    Integer.parseInt(personasForm), idCliReal, idHabReal)) {

                JOptionPane.showMessageDialog(this, "Reserva actualizada correctamente.");

                // 1. Refresca la tabla de la propia pestaña de reservas
                listar();

                // Sincroniza en MySQL los estados ("Ocupada"/"Libre") basándose en el cambio que acabas de hacer
                new dao.ReservaDAO().actualizarEstadosAutom();

                // 2. Le dice al panel relacional de las habitaciones que vuelva a leer la BD y se repinte
                if (panelHabitaciones != null) {
                    panelHabitaciones.refrescarTabla();
                }

                limpiar();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Error al actualizar: La habitación está ocupada por un tercero en el intervalo seleccionado.",
                        "Denegado",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Ejecuta la orden DELETE física en BD controlando preselecciones vacías y añadiendo confirmación de seguridad.
     * Modificado: Ahora unifica las alertas en textos cortos operativos y refresca de forma inmediata tanto las reservas como las habitaciones.
     */
    private void ejecutarEliminar() {
        int filaVisual = tabla.getSelectedRow();
        if (filaVisual == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione primero una reserva de la tabla para poder eliminarla.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int filaModelo = tabla.convertRowIndexToModel(filaVisual);

        // 1. ESCUDO DE SEGURIDAD OPERATIVA: Extraemos los datos clave para la validación cronológica
        String fEntradaTablaStr = (modelo.getValueAt(filaModelo, 1) instanceof java.util.Date) ?
                sdf.format((java.util.Date) modelo.getValueAt(filaModelo, 1)) : modelo.getValueAt(filaModelo, 1).toString();

        String fSalidaTablaStr = (modelo.getValueAt(filaModelo, 2) instanceof java.util.Date) ?
                sdf.format((java.util.Date) modelo.getValueAt(filaModelo, 2)) : modelo.getValueAt(filaModelo, 2).toString();

        // Capturamos el estado actual de la reserva en la tabla
        String estadoTabla = modelo.getValueAt(filaModelo, 3).toString().trim();

        // Capturamos el día de HOY en limpio (formato AAAA-MM-DD)
        String hoyStr = sdf.format(new java.util.Date());

        // RESERVAS EN CURSO O LLEGADAS DE HOY ACTIVAS
        // Si ya ha empezado o empieza hoy, y no ha terminado ni está ya cancelada
        if (fEntradaTablaStr.compareTo(hoyStr) <= 0 && fSalidaTablaStr.compareTo(hoyStr) > 0 && !estadoTabla.equalsIgnoreCase("Cancelada")) {
            JOptionPane.showMessageDialog(this,
                    "No se puede eliminar una reserva que ya está en curso o llega hoy.\n" +
                            "Si el cliente se marcha antes, modifique la fecha de salida.",
                    "Reserva Activa",
                    JOptionPane.WARNING_MESSAGE);
            return; // Bloquea el borrado físico
        }

        // HISTÓRICO CONSOLIDADO (Reservas antiguas que ya pasaron del todo)
        if (fSalidaTablaStr.compareTo(hoyStr) <= 0) {
            JOptionPane.showMessageDialog(this,
                    "No se puede eliminar una reserva de días pasados que ya ha concluido o que va a finalizar pronto.\n" +
                            "Las estancias del pasado deben conservarse en el historial por auditoría.",
                    "Reserva Antigua",
                    JOptionPane.WARNING_MESSAGE);
            return; // Bloquea el borrado físico
        }

        // 2. CONTROL DE CONFIRMACIÓN: Para reservas futuras o canceladas legítimas
        int resp = JOptionPane.showConfirmDialog(this,
                "¿Seguro que desea eliminar la reserva seleccionada de forma permanente?\nEsta acción liberará la habitación automáticamente.",
                "Confirmar Eliminación",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (resp == JOptionPane.YES_OPTION) {
            int idParaBorrar = Integer.parseInt(modelo.getValueAt(filaModelo, 0).toString());

            if (ctrl.eliminar(idParaBorrar)) {
                JOptionPane.showMessageDialog(this, "Reserva eliminada correctamente.");
                listar();

                // Sincronización en caliente por lotes: devuelve la habitación al estado "Libre" ipso facto
                new dao.ReservaDAO().actualizarEstadosAutom();
                panelHabitaciones.refrescarTabla();

                limpiar();
            } else {
                JOptionPane.showMessageDialog(this, "Error: No se pudo eliminar la reserva de la base de datos.", "Error SQL", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Evalúa la coherencia lógica de las entradas y acumula los posibles fallos del formulario.
     * Aplica una estrategia de validación UX-Defensiva Escalonada para interceptar anomalías
     * antes de interactuar con la base de datos o realizar conversiones de tipo.
     * @param accion Indica qué botón invoca la validación ("INSERTAR" o "MODIFICAR").
     * @return true si todos los campos cumplen con las reglas de negocio; false si se detectan fallos.
     */
    private boolean validarCampos(String accion) {
        StringBuilder errores = new StringBuilder();

        // 1. EXTRACCIÓN Y CONTROL CRONOLÓGICO DE FECHAS
        String fEntradaStr = (fEntrada.getDate() != null) ? sdf.format(fEntrada.getDate()) : "";
        String fSalidaStr = (fSalida.getDate() != null) ? sdf.format(fSalida.getDate()) : "";

        if (!Validaciones.noVacio(fEntradaStr) || !Validaciones.noVacio(fSalidaStr)) {
            errores.append("- Debe seleccionar tanto la fecha de entrada como la de salida.\n");

        } else {
            boolean fechasValidas = true;

            // OBTENEMOS EL DÍA DE HOY TOTALMENTE LIMPIO (SIN HORAS) PARA COMPARACIONES
            java.util.Date hoyLimpio = null;
            try {
                java.util.Calendar calHoy = java.util.Calendar.getInstance();
                calHoy.set(java.util.Calendar.HOUR_OF_DAY, 0); calHoy.set(java.util.Calendar.MINUTE, 0);
                calHoy.set(java.util.Calendar.SECOND, 0); calHoy.set(java.util.Calendar.MILLISECOND, 0);
                hoyLimpio = calHoy.getTime();
            } catch (Exception e) { }

            try {
                java.util.Date entrada = sdf.parse(fEntradaStr);
                java.util.Date salida = sdf.parse(fSalidaStr);

                // A) Validación matemática obligatoria para TODOS
                if (!salida.after(entrada)) {
                    errores.append("- RESTRICCIÓN DE SECUENCIA: La fecha de salida debe ser estrictamente posterior a la de entrada.\n");
                    fechasValidas = false;
                }

                // B) CONTROL DE AUDITORÍA EN EL PASADO
                if (entrada.before(hoyLimpio)) {
                    // Si la entrada es del pasado y venimos explícitamente del botón INSERTAR.
                    if (accion.equalsIgnoreCase("INSERTAR")) {
                        errores.append("- CONTROL DE AUDITORÍA DE INSERCIÓN: No se permite registrar o clonar estancias con fechas de entrada que pertenezcan al pasado (").append(fEntradaStr).append(").\n");
                        errores.append("  Para reservas nuevas o clonadas, establezca un rango temporal a partir de hoy.\n");
                        fechasValidas = false;
                    }
                    // Si la acción es "MODIFICAR", este bloque se ignora por completo
                    // y le dejará cambiar los datos de la reserva en curso perfectamente.
                }

            } catch (java.text.ParseException e) {
                errores.append("- Error interno al procesar el formato de las fechas del formulario.\n");
                fechasValidas = false;
            }

            // CONTROL DE ESTADO FINALIZADA
            if (fechasValidas && hoyLimpio != null) {
                try {
                    java.util.Date salida = sdf.parse(fSalidaStr);
                    String estado = comboEstado.getSelectedItem().toString().trim();
                    if (estado.equalsIgnoreCase("Finalizada")) {
                        if (hoyLimpio.before(salida)) {
                            errores.append("- RESTRICCIÓN DE CIERRE DE ESTANCIA: No se puede establecer el estado como 'Finalizada'\n");
                            errores.append("  hasta que se alcance o supere la fecha de salida (").append(fSalidaStr).append(").\n");
                            errores.append("  El cliente aún no ha completado sus noches. Deje el estado en 'Confirmada'.\n");
                        }
                    }
                } catch (java.text.ParseException e) {
                    errores.append("- Error interno al procesar el formato de las fechas del formulario.\n");
                }
            }
        }

        // 2. VALIDACIÓN DE ASOCIACIONES (INTEGRIDAD REFERENCIAL EN COMBOS)
        if (cmbClientes.getSelectedItem() == null) {
            errores.append("- Debe existir un cliente seleccionado.\n");
        }
        if (cmbHabitaciones.getSelectedItem() == null) {
            errores.append("- Debe existir una habitación seleccionada.\n");
        }

        // 3. VALIDACIÓN ESCALONADA DEL AFORO (Nº PERSONAS)
        String persTexto = txtPers.getText().trim();

        if (!Validaciones.noVacio(persTexto)) {
            errores.append("- El campo Nº Personas no puede estar vacío.\n");
        } else if (persTexto.startsWith("-")) {
            errores.append("- El número de personas no puede ser un número negativo.\n");
        } else if (!Validaciones.esEntero(persTexto)) {
            errores.append(" - El número de personas debe ser un número entero.\n");
        } else if (!Validaciones.validarNumPers(persTexto)) {
            errores.append(" - El número de personas debe estar entre 1 y 10 incluido.\n");
        }

        // 4. VALIDACIÓN DE FORMATO FINANCIERO (PRECIO DE LA ESTANCIA)
        String precioTexto = txtPrecio.getText().trim();

        if (!Validaciones.noVacio(precioTexto)) {
            errores.append("- El campo Precio no puede estar vacío.\n");
        } else if (precioTexto.equals("0.00")) {
            errores.append("- El precio de la estancia no se ha podido calcular. Revisa las fechas y el aforo.\n");
        } else {
            try {
                double precioEvaluar = Double.parseDouble(precioTexto);
                if (precioEvaluar < 0) {
                    errores.append("- El precio calculado no puede ser un valor negativo.\n");
                }
            } catch (NumberFormatException e) {
                errores.append("- El precio debe ser un número válido (ej: 150 o 150.75).\n");
            }
        }

        // 5. EVALUACIÓN FINAL
        if (errores.length() > 0) {
            JOptionPane.showMessageDialog(this, errores.toString(), "Errores de Validación", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    /**
     * Vuelca todos los registros almacenados en la base de datos hacia la cuadrícula visual de la tabla.
     */
    private void listar() {
        modelo.setRowCount(0); // Resetea y limpia las filas visuales previas para evitar duplicados en la cuadrícula
        List<Reserva> listaReservas = ctrl.listar(); // Llamada al controlador para extraer registros actualizados

        // Recorrido ordenado e inserción fila a fila mapeando las propiedades del objeto Reserva
        for (Reserva r : listaReservas) {
            modelo.addRow(new Object[]{
                    r.getIdRes(),
                    r.getFechaEntrada(),
                    r.getFechaSalida(),
                    r.getEstado(),
                    r.getPrecioTotal(),
                    r.getNumPers(),
                    r.getDniClienteVisual(),
                    r.getIdHabitacion(),
                    r.getNumeroHabVisual()
            });
        }
    }

    /**
     * Blanquea la memoria de los campos gráficos de entrada de datos y restablece selectores.
     */
    private void limpiar() {
        // Congelamos listeners reactivos para evitar distorsiones
        cargandoDatosEnFormulario = true;

        txtIdRes.setText("");
        fEntrada.setDate(null);
        fSalida.setDate(null);
        comboEstado.setSelectedIndex(0);
        txtPrecio.setText("0.00");
        txtPers.setText("");

        if (cmbClientes.getItemCount() > 0) cmbClientes.setSelectedIndex(0);
        if (cmbHabitaciones.getItemCount() > 0) cmbHabitaciones.setSelectedIndex(0);

        tabla.clearSelection();
        reservaSeleccionadaOriginal = null;

        // Descongelamos la bandera y forzamos la actualización de los combos desde la BD
        cargandoDatosEnFormulario = false;
        cargarCombosInteligentes();
    }
}