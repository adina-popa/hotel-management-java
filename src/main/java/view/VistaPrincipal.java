package view;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import controller.UsuarioControlador;
import dao.UsuarioDAO;
import dao.ReservaDAO; // INYECCIÓN: Importamos el DAO de reservas para la automatización
import util.Sesion;
import java.net.URL;
import javax.swing.ImageIcon;
import java.awt.Image;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import util.ConexionBD;

/**
 * Clase VistaPrincipal: Ventana de acceso principal (Login) al sistema del hotel.
 * Gestiona la autenticación segura, el control de hilos de sesión y la desconexión limpia de la BD.
 */
public class VistaPrincipal extends JFrame {

    // Componentes de captura de datos (Credenciales de acceso)
    private JTextField txtUser;
    private JPasswordField txtPass;

    /**
     * Constructor de la ventana de Login. Configura el marco del contenedor,
     * ejecuta las rutinas de sincronización en lote y el apagado seguro.
     */
    public VistaPrincipal() {
        // Configuración de la ventana unificada y dimensiones estándar de pantalla
        setTitle("Hotel Plaza Central - Acceso");
        setSize(1000, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE); // Finaliza el proceso del sistema operativo al cerrar
        setLocationRelativeTo(null);            // Centra la ventana dinámicamente en el monitor del operario
        setLayout(new BorderLayout());

        // --- CAPA DE AUTOMATIZACIÓN CRÍTICA AL ARRANQUE ---
        // Instanciamos el DAO de reservas y ejecutamos de forma asíncrona/secuencial el loteador
        // Esto limpia y re-calcula las habitaciones libres/ocupadas según el calendario real HOY
        try {
            ReservaDAO resDAO = new ReservaDAO();
            resDAO.actualizarEstadosAutom();
        } catch (Exception ex) {
            System.out.println("-> [ALERTA] No se pudo ejecutar la sincronización automática inicial: " + ex.getMessage());
        }

        // --- ESCUDO DE PROTECCIÓN Y CIERRE SEGURO ---
        // Listener de ventana que intercepta el clic en la 'X' de Windows para evitar fugas de memoria
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                // Al apagar la interfaz, forzamos la desconexión física de la Base de Datos
                ConexionBD.cerrarConexion();
            }
        });

        // Inicialización y montaje del ecosistema visual
        initComponentes();
    }

    /**
     * Construye la maquetación visual combinando layouts simétricos para un acabado limpio.
     */
    private void initComponentes() {
        // Panel contenedor principal con GridBagLayout para garantizar el centrado absoluto del Login
        JPanel panelContenedor = new JPanel(new GridBagLayout());
        panelContenedor.setBackground(new Color(245, 245, 245)); // Gris claro de fondo corporativo
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL; // Fuerza la expansión uniforme a lo ancho

        // 1. COMPONENTE MARQUISTA: TÍTULO PRINCIPAL (Cabecera del Formulario)
        JLabel lblHotel = new JLabel("HOTEL PLAZA CENTRAL", SwingConstants.CENTER);
        lblHotel.setFont(new Font("Serif", Font.BOLD, 48));
        lblHotel.setForeground(new Color(30, 55, 153)); // Azul corporativo de la marca hotelera
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 40, 0); // Margen de separación inferior de 40 píxeles
        panelContenedor.add(lblHotel, gbc);

        // 2. CUADRO DE CREDENCIALES (Login Box)
        // Rejilla simétrica vertical de 7 filas para alinear etiquetas, entradas y acciones
        JPanel loginBox = new JPanel(new GridLayout(7, 1, 10, 10));
        loginBox.setBackground(Color.WHITE); // Fondo blanco limpio para contrastar con el panel trasero
        loginBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1), // Borde fino sutil
                new EmptyBorder(40, 60, 40, 60) // Relleno interno para desahogar los elementos
        ));

        JLabel lblLogin = new JLabel("INICIO DE SESIÓN", SwingConstants.CENTER);
        lblLogin.setFont(new Font("Segoe UI", Font.BOLD, 18));

        // Dimensionamiento estándar de los búferes de texto
        txtUser = new JTextField(20);
        txtPass = new JPasswordField(20); // Máscara oculta nativa para contraseñas de seguridad

        JButton btnLogin = new JButton("ACCEDER");
        JButton btnRegistro = new JButton("DAR DE ALTA");

        // Estilización corporativa y cromática de botones de acción
        btnLogin.setBackground(new Color(30, 55, 153));
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 14));

        btnRegistro.setBackground(Color.WHITE);
        btnRegistro.setForeground(new Color(30, 55, 153));

        // 3. ENLAZADO DE ESCUCHADORES DE EVENTOS (LISTENERS)
        btnLogin.addActionListener(e -> login());

        // REGLA DE SEGURIDAD OPERATIVA: Restringe el acceso al registro libre de operarios
        btnRegistro.addActionListener(e -> {
            JOptionPane.showMessageDialog(this,
                    "Para dar de alta a un nuevo usuario, debe iniciar sesión con una cuenta de ADMINISTRADOR.",
                    "Acceso Restringido",
                    JOptionPane.WARNING_MESSAGE);
        });

        // Inserción ordenada por capas en la rejilla interna
        loginBox.add(lblLogin);
        loginBox.add(new JLabel("Usuario:"));
        loginBox.add(txtUser);
        loginBox.add(new JLabel("Contraseña:"));
        loginBox.add(txtPass);
        loginBox.add(btnLogin);
        loginBox.add(btnRegistro);

        // Fijación del bloque de login en el corazón de la interfaz gráfica
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 0, 0); // Reseteo de márgenes externos
        panelContenedor.add(loginBox, gbc);

        add(panelContenedor, BorderLayout.CENTER);
    }

    /**
     * Valida las credenciales introducidas contra la BD a través del patrón MVC y gestiona los estados de sesión.
     */
    private void login() {
        UsuarioControlador ctrl = new UsuarioControlador(new dao.UsuarioDAO());

        String rol = ctrl.login(
                txtUser.getText(),
                new String(txtPass.getPassword())
        );

        if (rol != null) {
            Sesion.iniciarSesion(rol);

            // Al ser correcto el login, abrimos el menú de operaciones global
            new Menu().setVisible(true);

            // Destrucción física de la ventana de login actual para liberar recursos
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Login incorrecto", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}