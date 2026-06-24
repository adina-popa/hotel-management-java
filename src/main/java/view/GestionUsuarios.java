package view;

import controller.UsuarioControlador;
import dao.UsuarioDAO;
import model.Usuario;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Clase GestionUsuarios: Vista (JPanel) para la administración de las cuentas de acceso.
 * Permite listar los usuarios del sistema y dar de alta nuevas credenciales con roles específicos.
 */
public class GestionUsuarios extends JPanel {
    private UsuarioControlador controlador;
    private JTable tablaUsuarios;
    private DefaultTableModel modelo;
    private JTextField txtUsuario, txtIdUs;
    private JPasswordField txtPassword;
    private JComboBox<String> comboRol;

    public GestionUsuarios() {
        // Inicialización del controlador acoplado a su capa DAO correspondientemente
        controlador = new UsuarioControlador(new UsuarioDAO());

        // Configuración visual del contenedor principal (Márgenes y distribución)
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // --- 1. CONFIGURACIÓN DE LA TABLA DE USUARIOS ---
        // Sobrescribimos 'isCellEditable' para impedir que el usuario altere el texto de las celdas directamente
        modelo = new DefaultTableModel(new Object[]{"ID", "Usuario", "Rol"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tablaUsuarios = new JTable(modelo);

        // Forzamos a que respete el redimensionamiento automático para el truco de ocultación visual
        tablaUsuarios.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        add(new JScrollPane(tablaUsuarios), BorderLayout.CENTER);

        // --- 2. FORMULARIO DE INTRODUCCIÓN DE DATOS ---
        JPanel contenedorInferior = new JPanel();
        contenedorInferior.setLayout(new BoxLayout(contenedorInferior, BoxLayout.Y_AXIS));

        // Rejilla estructurada para etiquetas y cuadros de texto
        JPanel panelCampos = new JPanel(new GridLayout(3, 2, 5, 5));
        panelCampos.setBorder(BorderFactory.createTitledBorder("Datos de Registro"));

        txtIdUs = new JTextField(); // Campo auxiliar invisible para almacenar el ID en memoria técnica
        txtUsuario = new JTextField();
        txtPassword = new JPasswordField();
        comboRol = new JComboBox<>(new String[]{"ADMIN", "RECEPCIONISTA"}); // Roles limitados por negocio

        panelCampos.add(new JLabel("Usuario:"));
        panelCampos.add(txtUsuario);
        panelCampos.add(new JLabel("Password:"));
        panelCampos.add(txtPassword);
        panelCampos.add(new JLabel("Rol:"));
        panelCampos.add(comboRol);

        // --- 3. PANEL DE BOTONES / ACCIONES ---
        JPanel panelAcciones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        JButton btnInsertar = new JButton("DAR DE ALTA");
        JButton btnVer = new JButton("VER USUARIOS");

        // Estilo corporativo unificado en tonos azules
        btnInsertar.setBackground(new Color(30, 60, 150));
        btnInsertar.setForeground(Color.WHITE);
        btnVer.setBackground(new Color(30, 60, 150));
        btnVer.setForeground(Color.WHITE);

        panelAcciones.add(btnInsertar);
        panelAcciones.add(btnVer);

        // Ensamblado de componentes del bloque inferior
        contenedorInferior.add(panelCampos);
        contenedorInferior.add(panelAcciones);
        add(contenedorInferior, BorderLayout.SOUTH);

        // --- 4. CONTROLADORES DE EVENTOS (LISTENERS) ---
        btnVer.addActionListener(e -> cargarTabla());
        btnInsertar.addActionListener(e -> ejecutarInsertar());

        // Evento de selección por ratón: Al hacer clic en la tabla, cargamos los datos en el formulario
        tablaUsuarios.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tablaUsuarios.getSelectedRow();
                if (fila != -1) {
                    // El ID se recupera de la columna 0, aunque visualmente no se muestre en pantalla
                    txtIdUs.setText(modelo.getValueAt(fila, 0).toString());
                    txtUsuario.setText(modelo.getValueAt(fila, 1).toString());
                    comboRol.setSelectedItem(modelo.getValueAt(fila, 2).toString());
                    txtPassword.setText(""); // Por seguridad, la contraseña nunca se carga de vuelta a la vista
                }
            }
        });

        // Carga inicial automática al abrir el panel
        cargarTabla();
    }

    /**
     * MÉTODO CLAVE DE INTERFAZ: Oculta la columna del ID de forma agresiva.
     * Setea los tres anchos a 0 e impide que el usuario final la estire con el ratón.
     * De esta forma, el ID sigue existiendo en el modelo de datos pero es 100% invisible.
     */
    private void ocultarColumnaId() {
        if (tablaUsuarios.getColumnCount() > 0) {
            tablaUsuarios.getColumnModel().getColumn(0).setMinWidth(0);
            tablaUsuarios.getColumnModel().getColumn(0).setMaxWidth(0);
            tablaUsuarios.getColumnModel().getColumn(0).setPreferredWidth(0);
            tablaUsuarios.getColumnModel().getColumn(0).setResizable(false);
        }
    }

    /**
     * Consulta la base de datos a través del controlador y refresca la tabla visual.
     */
    public void cargarTabla() {
        modelo.setRowCount(0); // Limpieza de filas previas para evitar duplicidad visual
        List<Usuario> lista = controlador.listarUsuarios();
        if (lista != null) {
            for (Usuario u : lista) {
                modelo.addRow(new Object[]{u.getIdUs(), u.getUsuario(), u.getRol()});
            }
        }
        // Forzamos la ocultación del ID inmediatamente después de poblar las filas
        ocultarColumnaId();
    }

    /**
     * Procesa la inserción defensiva de un nuevo usuario en el sistema.
     */
    private void ejecutarInsertar() {
        // Sanitización de espacios marginales en blanco
        String user = txtUsuario.getText().trim();
        String pass = new String(txtPassword.getPassword()).trim();
        String rol = comboRol.getSelectedItem().toString();

        // Validación de campos obligatorios vacíos
        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Rellene todos los campos.");
            return;
        }

        // CONTROL DEFENSIVO LOCAL: Evita realizar una petición innecesaria a MySQL si el usuario ya existe en la JTable
        if (existeEnTabla(user)) {
            JOptionPane.showMessageDialog(this, "El usuario ya existe.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Envío al controlador. Si la persistencia es correcta, refresca y resetea la vista
        if (controlador.insertarUsuario(new Usuario(user, pass, rol))) {
            JOptionPane.showMessageDialog(this, "Usuario creado.");
            cargarTabla();
            limpiarCampos();
        }
    }

    /**
     * Restablece el estado por defecto de los componentes del formulario.
     */
    private void limpiarCampos() {
        txtIdUs.setText("");
        txtUsuario.setText("");
        txtPassword.setText("");
        comboRol.setSelectedIndex(0);
        tablaUsuarios.clearSelection();
    }

    /**
     * Recorre las filas cargadas en la interfaz para validar duplicados de nombres de usuario sin distinguir mayúsculas.
     */
    private boolean existeEnTabla(String userBuscado) {
        for (int i = 0; i < modelo.getRowCount(); i++) {
            if (modelo.getValueAt(i, 1).toString().equalsIgnoreCase(userBuscado)) return true;
        }
        return false;
    }
}