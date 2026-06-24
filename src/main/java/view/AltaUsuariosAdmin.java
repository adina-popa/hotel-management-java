package view;

import controller.UsuarioControlador;
import dao.UsuarioDAO;
import model.Usuario;
import util.Validaciones;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Panel de administración avanzada para la gestión de usuarios (Alta, Baja, Modificación).
 * Implementa validaciones estrictas y una interfaz limpia con columnas ocultas.
 */
public class AltaUsuariosAdmin extends JPanel {

    // --- 1. ATRIBUTOS Y COMPONENTES VISUALES ---
    private JTextField txtU;                 // Campo de texto para introducir el Nombre de Usuario
    private JPasswordField txtP;             // Campo de máscara oculta para la Contraseña
    private JComboBox<String> cmb;           // Selector desplegable para definir el Rol (ADMIN/RECEPCIONISTA)
    private JTable tabla;                    // Cuadrícula visual para listar los usuarios existentes
    private DefaultTableModel modelo;        // Estructura interna de datos vinculada a la JTable
    private JScrollPane scrollTabla;         // Contenedor que añade barras de navegación a la tabla si desborda
    private JPanel panelTablaContenedor;     // Panel intermedio dinámico que agrupa la tabla y sus acciones

    private UsuarioControlador controlador;  // Controlador del patrón MVC que procesa las órdenes lógicas
    private int idSeleccionado = -1;         // Variable de control para capturar la Clave Primaria (ID) seleccionada

    /**
     * Constructor de la Ventana. Configura la estética visual y los Listeners reactivos.
     */
    public AltaUsuariosAdmin() {
        // Inicialización del controlador acoplándolo a su respectivo objeto de acceso a datos (DAO)
        controlador = new UsuarioControlador(new UsuarioDAO());

        // Configuración del gestor de diseño principal (BorderLayout con espaciado de 10 píxeles)
        setLayout(new BorderLayout(10, 10));
        // Aplicación de márgenes perimetrales de 20 píxeles para despegar los elementos de los bordes del monitor
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- 2. CONFIGURACIÓN DE LA TABLA (ZONA CENTRAL - VISTA DE REGISTROS) ---
        panelTablaContenedor = new JPanel(new BorderLayout(5, 5));
        panelTablaContenedor.setVisible(false); // Oculto por defecto; se activa al pulsar "VER USUARIOS"

        // Inicialización del modelo definiendo las cabeceras de columna
        modelo = new DefaultTableModel(new Object[]{"ID", "Usuario", "Rol"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Bloquea la edición directa sobre las celdas de la tabla para proteger la integridad
            }
        };

        tabla = new JTable(modelo);
        // Fuerza a que las columnas se distribuyan proporcionalmente por todo el espacio disponible
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        scrollTabla = new JScrollPane(tabla);

        // Subpanel inferior de la tabla para organizar los botones de acción en una fila horizontal equilibrada
        JPanel panelGestionTabla = new JPanel(new GridLayout(1, 2, 10, 0));
        JButton btnModificar = new JButton("MODIFICAR");
        JButton btnEliminar = new JButton("ELIMINAR");

        // Personalización de estilos (Colores corporativos tácticos para evitar errores del operario)
        btnModificar.setBackground(new Color(50, 120, 50)); // Verde para indicar alteración segura
        btnModificar.setForeground(Color.WHITE);
        btnEliminar.setBackground(new Color(150, 30, 30));  // Rojo como advertencia de destrucción destructiva
        btnEliminar.setForeground(Color.WHITE);

        // Inserción de componentes en sus contenedores ordenados por jerarquía
        panelGestionTabla.add(btnModificar);
        panelGestionTabla.add(btnEliminar);

        panelTablaContenedor.add(scrollTabla, BorderLayout.CENTER);
        panelTablaContenedor.add(panelGestionTabla, BorderLayout.SOUTH);
        add(panelTablaContenedor, BorderLayout.CENTER); // Posicionamiento en el corazón del panel


        // --- 3. CONFIGURACIÓN DEL FORMULARIO DE CAPTURA (ZONA INFERIOR) ---
        JPanel panelCentrador = new JPanel(new GridBagLayout()); // GridBagLayout se usa exclusivamente para centrar el bloque
        JPanel form = new JPanel(new GridLayout(8, 1, 5, 5));   // Rejilla vertical de 8 filas para los campos
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.GRAY), new EmptyBorder(20, 20, 20, 20)
        ));

        // Inicialización de cajas y selectores numéricos/alfanuméricos
        txtU = new JTextField(15);
        txtP = new JPasswordField(15);
        cmb = new JComboBox<>(new String[]{"RECEPCIONISTA", "ADMIN"});

        // Botones maestros del formulario principal
        JPanel panelBotonesForm = new JPanel(new GridLayout(1, 2, 10, 0));
        JButton btnAlta = new JButton("DAR DE ALTA");
        JButton btnVer = new JButton("VER USUARIOS");

        btnAlta.setBackground(new Color(30, 55, 153)); // Azul estándar de inserción
        btnAlta.setForeground(Color.WHITE);
        btnVer.setBackground(new Color(30, 55, 153));
        btnVer.setForeground(Color.WHITE);

        panelBotonesForm.add(btnAlta);
        panelBotonesForm.add(btnVer);

        // Construcción estructural del formulario añadiendo parejas de Etiqueta -> Componente
        form.add(new JLabel("Usuario:")); form.add(txtU);
        form.add(new JLabel("Contraseña:")); form.add(txtP);
        form.add(new JLabel("Rol:")); form.add(cmb);
        form.add(new JLabel("")); // Separador visual vacío
        form.add(panelBotonesForm);

        panelCentrador.add(form);
        add(panelCentrador, BorderLayout.SOUTH); // Fijado en la base de la pantalla


        // --- 4. MAPEO Y CAPTURA DE EVENTOS DE USUARIO ---
        // Evento de Selección en Tabla: Captura datos de la fila clicada y los traslada al formulario
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tabla.getSelectedRow();
                if (fila != -1) {
                    // Extrae el ID técnico oculto de la columna 0 para saber qué registro alterar en la base de datos
                    idSeleccionado = (int) modelo.getValueAt(fila, 0);
                    txtU.setText(modelo.getValueAt(fila, 1).toString());
                    cmb.setSelectedItem(modelo.getValueAt(fila, 2).toString());
                    txtP.setText(""); // Se vacía por motivos de seguridad informática (obliga a reescribirla si se quiere cambiar)

                    // CONTROL DE COMPONENTES EN CALIENTE: Si es el Admin Supremo deshabilitamos las acciones de peligro
                    if (idSeleccionado == 1) {
                        btnModificar.setEnabled(false);
                        btnEliminar.setEnabled(false);
                    } else {
                        btnModificar.setEnabled(true);
                        btnEliminar.setEnabled(true);
                    }
                }
            }
        });

        // Evento para desocultar y refrescar la tabla del backend al hacer clic en "VER USUARIOS"
        btnVer.addActionListener(e -> {
            cargarTabla();
            panelTablaContenedor.setVisible(true); // Hace visible la zona superior de la tabla
            revalidate(); repaint();              // Fuerza al motor gráfico a re-dibujar la ventana
        });

        // Vinculación directa de los botones físicos con sus respectivos métodos lógicos de control
        btnAlta.addActionListener(e -> ejecutarAlta());
        btnModificar.addActionListener(e -> ejecutarModificar());
        btnEliminar.addActionListener(e -> ejecutarEliminar());
    }

    // --- 5. MÉTODOS DE CONTROL DE NEGOCIO Y PERSISTENCIA ---
    /**
     * Procesa la inserción física de un nuevo usuario aplicando lógica acumulativa de fallos.
     */
    private void ejecutarAlta() {
        StringBuilder errores = new StringBuilder(); // Acumulador dinámico de mensajes informativos
        String u = txtU.getText().trim();
        String p = new String(txtP.getPassword()).trim();
        String r = cmb.getSelectedItem().toString();

        // VALIDACIÓN LOGÍSTICA DEL NOMBRE: Permite números gracias al Regex Alfanumérico actualizado
        if (u.isEmpty()) {
            errores.append("- El nombre de usuario es obligatorio.\n");
        } else if (!Validaciones.validarUsuarioAdmin(u)) {
            errores.append("- El nombre de usuario debe tener hasta 10 caracteres alfanuméricos (letras y/o números, sin espacios).\n");
        }

        // VALIDACIÓN LOGÍSTICA DE LA CREDENCIAL
        if (p.isEmpty()) {
            errores.append("- La contraseña no puede estar vacía.\n");
        } else if (!Validaciones.validarPasswordAdmin(p)) {
            errores.append("- La contraseña debe ser alfanumérica y tener como máximo 8 caracteres.\n");
        }

        // CONTROL DE SALVAGUARDA: Si hay texto acumulado, detiene la inserción y despliega los avisos
        if (errores.length() > 0) {
            JOptionPane.showMessageDialog(this,
                    "Se han detectado los siguientes fallos:\n\n" + errores.toString(),
                    "Validación de Datos",
                    JOptionPane.WARNING_MESSAGE);
            return; // Aborta la operación de forma segura
        }

        // CONTROL CRÍTICO DE DUPLICADOS EN BD: Evita excepciones SQL de Clave Única Violada
        if (controlador.existeUsuario(u)) {
            JOptionPane.showMessageDialog(this,
                    "ERROR: El nombre de usuario '" + u + "' ya está registrado.\n" +
                            "No se ha insertado para evitar registros duplicados.",
                    "Registro Duplicado",
                    JOptionPane.ERROR_MESSAGE);
            return; // Aborta para no saturar el servidor con peticiones destinadas a fallar
        }

        // Persistencia a través del controlador hacia la Base de Datos
        if (controlador.insertarUsuario(new Usuario(u, p, r))) {
            JOptionPane.showMessageDialog(this, "Usuario creado correctamente.");
            limpiar();     // Vacía los campos de texto
            cargarTabla(); // Sincroniza la tabla de inmediato
        } else {
            JOptionPane.showMessageDialog(this, "Error crítico al crear el usuario en la Base de Datos.");
        }
    }

    /**
     * Modifica los datos de un usuario existente previniendo colisiones de nombres clonados.
     */
    private void ejecutarModificar() {
        // Cláusula de seguridad: Si no se ha clicado una fila, idSeleccionado se mantendrá en -1
        if (idSeleccionado == -1) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario en la tabla para modificar.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // --- ESCUDO DE SEGURIDAD ABSOLUTA: BLOQUEO CONTRA LA MODIFICACIÓN DE LA CUENTA PRINCIPAL ---
        if (idSeleccionado == 1) {
            JOptionPane.showMessageDialog(this,
                    "Acción denegada: El Administrador principal (ID 1) es inalterable por motivos de seguridad del sistema.",
                    "Seguridad del Sistema",
                    JOptionPane.ERROR_MESSAGE);
            limpiar(); // Resetea el formulario para limpiar el intento de intrusión
            return;    // Corta el flujo de ejecución por completo antes de ir a BD
        }

        StringBuilder errores = new StringBuilder();
        String u = txtU.getText().trim();
        String p = new String(txtP.getPassword()).trim();
        String r = cmb.getSelectedItem().toString();

        // Validaciones en caliente de los campos mutados
        if (u.isEmpty()) {
            errores.append("- El nombre de usuario no puede quedar vacío.\n");
        } else if (!Validaciones.validarUsuarioAdmin(u)) {
            errores.append("- El nombre modificado debe tener hasta 10 caracteres alfanuméricos (sin espacios).\n");
        }

        if (p.isEmpty()) {
            errores.append("- Debe introducir la contraseña actual o una nueva para modificar.\n");
        } else if (!Validaciones.validarPasswordAdmin(p)) {
            errores.append("- La contraseña debe ser alfanumérica y tener al menos 8 caracteres.\n");
        }

        if (errores.length() > 0) {
            JOptionPane.showMessageDialog(this,
                    "Se han detectado los siguientes fallos:\n\n" + errores.toString(),
                    "Validación de Datos",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // CONTROL DE DUPLICADOS CRUZADOS: Evita renombrar un usuario usando el nombre de OTRA persona de la tabla
        String nombreFilaOriginal = modelo.getValueAt(tabla.getSelectedRow(), 1).toString();
        if (controlador.existeUsuario(u) && !u.equalsIgnoreCase(nombreFilaOriginal)) {
            JOptionPane.showMessageDialog(this,
                    "ERROR: El nombre '" + u + "' ya está en uso por otro usuario.",
                    "Registro Duplicado",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Ejecución de la query UPDATE parametrizada en el backend
        if (controlador.modificarUsuario(new Usuario(idSeleccionado, u, p, r))) {
            JOptionPane.showMessageDialog(this, "Usuario actualizado correctamente.");
            cargarTabla();
            limpiar();
        }
    }

    /**
     * Realiza un borrado físico condicionado para proteger cuentas maestras esenciales.
     */
    private void ejecutarEliminar() {
        int fila = tabla.getSelectedRow();
        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Por favor, selecciona un usuario de la tabla.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = (int) modelo.getValueAt(fila, 0);

        // REGLA DE SEGURIDAD ABSOLUTA DEL SISTEMA: Impide dejar el software huérfano sin administrador de control
        if (id == 1) {
            JOptionPane.showMessageDialog(this,
                    "Acción denegada: El Administrador principal (ID 1) es vital para el sistema y no puede ser eliminado.",
                    "Seguridad del Sistema",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Cuadro de confirmación de doble paso para prevenir clics involuntarios destructivos
        int resp = JOptionPane.showConfirmDialog(this, "¿Seguro que desea eliminar este usuario?", "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resp == JOptionPane.YES_OPTION) {
            if (controlador.eliminarUsuario(id)) {
                JOptionPane.showMessageDialog(this, "Usuario eliminado correctamente.");
                cargarTabla();
                limpiar();
            }
        }
    }

    /**
     * Oculta visualmente la columna ID (índice 0) estableciendo sus dimensiones físicas a cero.
     * Mantiene el ID en memoria para consultas lógicas pero limpio de cara al usuario.
     */
    private void ocultarColumnaId() {
        if (tabla.getColumnCount() > 0) {
            tabla.getColumnModel().getColumn(0).setMinWidth(0);
            tabla.getColumnModel().getColumn(0).setMaxWidth(0);
            tabla.getColumnModel().getColumn(0).setPreferredWidth(0);
            tabla.getColumnModel().getColumn(0).setResizable(false); // Evita que se pueda expandir manualmente arrastrando
        }
    }

    /**
     * Consulta al controlador y repobla la JTable con la información limpia del servidor de BD.
     */
    private void cargarTabla() {
        modelo.setRowCount(0); // Vacía los registros antiguos para evitar duplicados en cascada al refrescar
        List<Usuario> lista = controlador.listarUsuarios();
        if (lista != null) {
            for (Usuario user : lista) {
                // Inserción secuencial respetando las columnas declaradas en el constructor
                modelo.addRow(new Object[]{user.getIdUs(), user.getUsuario(), user.getRol()});
            }
        }
        ocultarColumnaId(); // Aplica el enmascaramiento inmediatamente después de cargar las filas
    }

    /**
     * Restablece los inputs y selectores del formulario a sus valores por defecto de fábrica.
     */
    private void limpiar() {
        txtU.setText(""); txtP.setText("");
        cmb.setSelectedIndex(0);  // Retorna al primer rol de la lista
        idSeleccionado = -1;       // Restablece la variable de control al estado neutro
        tabla.clearSelection();    // Rompe cualquier sombreado o enfoque activo en la cuadrícula
    }
}