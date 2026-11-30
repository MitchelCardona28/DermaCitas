package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.model.Usuario;
import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Role-adapted main shell for DermaCitas. */
public class MainFrame extends JFrame {
    private final Usuario usuario;

    public MainFrame(Usuario usuario) {
        super("DermaCitas");
        this.usuario = usuario;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
        buildInterface();
    }

    private void buildInterface() {
        setLayout(new BorderLayout());
        JPanel menu = new JPanel();
        menu.add(new JLabel("Rol: " + usuario.getRole()));

        switch (usuario.getRole()) {
            case ADMINISTRADOR -> {
                menu.add(new JButton("Usuarios"));
                menu.add(new JButton("Pacientes"));
                menu.add(new JButton("Catálogos"));
                menu.add(new JButton("Dermatólogos"));
                menu.add(new JButton("Consultorios"));
                menu.add(new JButton("Citas"));
                menu.add(new JButton("Inventario"));
                menu.add(new JButton("Reportes"));
                menu.add(new JButton("Bitácora"));
            }
            case RECEPCIONISTA -> {
                menu.add(new JButton("Recepción"));
                menu.add(new JButton("Pacientes"));
                menu.add(new JButton("Citas"));
                menu.add(new JButton("Inventario"));
            }
            case DERMATOLOGO -> {
                menu.add(new JButton("Mi agenda"));
            }
            case PACIENTE -> {
                menu.add(new JButton("Mis citas"));
                menu.add(new JButton("Mis datos"));
            }
            case AUDITOR -> {
                menu.add(new JButton("Reportes"));
                menu.add(new JButton("Inventario"));
                menu.add(new JButton("Bitácora"));
            }
        }
        menu.add(new JButton("Cambiar contraseña"));
        add(menu, BorderLayout.NORTH);
        add(new JLabel("Panel principal de " + usuario.getRole(),
                JLabel.CENTER), BorderLayout.CENTER);
    }
}
