package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.AutenticacionController;
import com.mycompany.dermacitas.model.Usuario;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Login screen mapped to CU-01. */
public class LoginView extends JFrame {
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final AutenticacionController controller = new AutenticacionController();

    public LoginView() {
        super("DermaCitas - Inicio de sesión");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 260);
        setLocationRelativeTo(null);
        buildInterface();
    }

    private void buildInterface() {
        setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(8, 8, 8, 8);
        constraints.fill = GridBagConstraints.HORIZONTAL;

        constraints.gridx = 0;
        constraints.gridy = 0;
        add(new JLabel("Usuario"), constraints);
        constraints.gridx = 1;
        add(usernameField, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        add(new JLabel("Contraseña"), constraints);
        constraints.gridx = 1;
        add(passwordField, constraints);

        JButton loginButton = new JButton("Iniciar sesión");
        loginButton.addActionListener(event -> authenticate());
        constraints.gridx = 1;
        constraints.gridy = 2;
        add(loginButton, constraints);

        getRootPane().setDefaultButton(loginButton);
    }

    private void authenticate() {
        if (usernameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese el nombre de usuario.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Usuario usuario = controller.login(
                    usernameField.getText().trim(), passwordField.getPassword());
            dispose();
            new MainFrame(usuario).setVisible(true);
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Inicio de sesión", JOptionPane.WARNING_MESSAGE);
        } catch (java.sql.SQLException | IllegalStateException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible conectar con la base de datos. Verifique db.properties.",
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
        }
    }
}
