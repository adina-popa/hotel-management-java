package view;

import util.Sesion;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

// Menu con la gestión del Hotel - PANEL DE CONTROL (Clientes, Habitaciones, Reservas)
public class Menu extends JFrame {
    public Menu() {
        String rol = Sesion.getRol();
        setTitle("Gestión Hotelera - Panel Principal");
        setSize(1000, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Cabecera
        JPanel panelNorte = new JPanel(new GridLayout(2, 1));
        panelNorte.setBackground(Color.WHITE);
        panelNorte.setBorder(new EmptyBorder(20, 25, 20, 25));

        JLabel lblTit = new JLabel("PANEL DE CONTROL", SwingConstants.LEFT);
        lblTit.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lblTit.setForeground(new Color(30, 55, 153));

        JLabel lblUser = new JLabel("Conectado como: " + rol);
        lblUser.setFont(new Font("Segoe UI", Font.ITALIC, 14));

        panelNorte.add(lblTit);
        panelNorte.add(lblUser);
        add(panelNorte, BorderLayout.NORTH);

        // Pestañas
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        // Añadimos las pestañas normales
        GestionClientes panelClientes = new GestionClientes(rol);
        GestionHabitaciones panelHabitaciones = new GestionHabitaciones(rol);
        GestionReservas panelReservas = new GestionReservas(rol, panelHabitaciones);

        tabs.addTab(" Clientes ", panelClientes);
        tabs.addTab(" Habitaciones ", panelHabitaciones);
        tabs.addTab(" Reservas ", panelReservas);

        // Pestaña especial solo para ADMIN
        if ("ADMIN".equals(rol)) {
            // Se asume que AltaUsuariosAdmin.java existe en el mismo paquete 'view'
            tabs.addTab(" Usuarios ", new AltaUsuariosAdmin());
        }

        add(tabs, BorderLayout.CENTER);

        // Botón Salir
        JPanel panelSur = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnSalir = new JButton("Cerrar Sesión");
        btnSalir.setBackground(new Color(192, 57, 43));
        btnSalir.setForeground(Color.WHITE);
        btnSalir.addActionListener(e -> {
            int r = JOptionPane.showConfirmDialog(this, "¿Desea cerrar sesión?", "Salir", JOptionPane.YES_NO_OPTION);
            if(r == JOptionPane.YES_OPTION) {
                Sesion.cerrarSesion();
                new VistaPrincipal().setVisible(true);
                dispose();
            }
        });
        panelSur.add(btnSalir);
        add(panelSur, BorderLayout.SOUTH);
    }
}