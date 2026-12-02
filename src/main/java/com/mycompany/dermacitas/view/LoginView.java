package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.AutenticacionController;
import com.mycompany.dermacitas.model.Usuario;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Login screen mapped to CU-01. */
public class LoginView extends JFrame {
    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final AutenticacionController controller = new AutenticacionController();

    public LoginView() {
        super("DermaCitas | Inicio de sesión");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 500));
        setSize(820, 540);
        setLocationRelativeTo(null);
        buildInterface();
    }

    private void buildInterface() {
        JPanel content = new JPanel(new BorderLayout(24, 0));
        content.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        JPanel welcome = new JPanel(new GridBagLayout());
        welcome.setBackground(new java.awt.Color(32, 99, 108));
        welcome.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        GridBagConstraints welcomeConstraints = new GridBagConstraints();
        welcomeConstraints.gridx = 0;
        welcomeConstraints.anchor = GridBagConstraints.WEST;
        welcomeConstraints.fill = GridBagConstraints.HORIZONTAL;
        welcomeConstraints.weightx = 1;
        JLabel brand = new JLabel("DermaCitas");
        brand.setForeground(java.awt.Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(java.awt.Font.BOLD, 30f));
        welcomeConstraints.gridy = 0;
        welcome.add(brand, welcomeConstraints);
        JLabel description = new JLabel("<html>Gestión de citas<br>e inventario</html>");
        description.setForeground(new java.awt.Color(225, 241, 241));
        description.setFont(description.getFont().deriveFont(17f));
        welcomeConstraints.gridy = 1;
        welcomeConstraints.insets = new Insets(14, 0, 0, 0);
        welcome.add(description, welcomeConstraints);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(32, 20, 32, 20));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        constraints.insets = new Insets(0, 0, 6, 0);
        JLabel title = SwingStyle.title("Bienvenido");
        form.add(title, constraints);
        constraints.gridy++;
        constraints.insets = new Insets(0, 0, 26, 0);
        JLabel subtitle = new JLabel("Ingrese sus credenciales para continuar.");
        form.add(subtitle, constraints);

        constraints.gridwidth = 1;
        constraints.gridy++;
        constraints.insets = new Insets(0, 0, 8, 0);
        form.add(new JLabel("Nombre de usuario"), constraints);
        constraints.gridy++;
        constraints.insets = new Insets(0, 0, 18, 0);
        form.add(usernameField, constraints);
        constraints.gridy++;
        constraints.insets = new Insets(0, 0, 8, 0);
        form.add(new JLabel("Contraseña"), constraints);
        constraints.gridy++;
        constraints.insets = new Insets(0, 0, 24, 0);
        form.add(passwordField, constraints);

        JButton loginButton = new JButton("Iniciar sesión");
        loginButton.putClientProperty("JButton.buttonType", "default");
        loginButton.addActionListener(event -> authenticate());
        constraints.gridy++;
        constraints.insets = new Insets(0, 0, 0, 0);
        form.add(loginButton, constraints);

        SwingStyle.placeholder(usernameField, "Ej. usuario");
        SwingStyle.placeholder(passwordField, "Ingrese su contraseña");
        content.add(welcome, BorderLayout.WEST);
        content.add(form, BorderLayout.CENTER);
        setContentPane(content);
        getRootPane().setDefaultButton(loginButton);
        SwingStyle.apply(content);
        usernameField.requestFocusInWindow();
    }

    private void authenticate() {
        if (usernameField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese el nombre de usuario.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            usernameField.requestFocusInWindow();
            return;
        }
        if (passwordField.getPassword().length == 0) {
            JOptionPane.showMessageDialog(this, "Ingrese la contraseña.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            passwordField.requestFocusInWindow();
            return;
        }
        try {
            Usuario usuario = controller.login(
                    usernameField.getText().trim(), passwordField.getPassword());
            // The credentials are no longer needed on this screen: wipe the
            // buffer before handing control to the main shell (RNF-01).
            passwordField.setText("");
            dispose();
            new MainFrame(usuario).setVisible(true);
        } catch (IllegalArgumentException exception) {
            passwordField.setText("");
            passwordField.requestFocusInWindow();
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Inicio de sesión", JOptionPane.WARNING_MESSAGE);
        } catch (java.sql.SQLException exception) {
            // The session is not lost and the window stays open; show the real
            // reason so the operator can distinguish bad credentials from a
            // down or misconfigured database (RNF-09).
            JOptionPane.showMessageDialog(this,
                    "No fue posible conectar con la base de datos.\n"
                            + "Verifique db.properties y que MySQL esté disponible.\n\n"
                            + "Detalle: " + exception.getMessage(),
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalStateException exception) {
            JOptionPane.showMessageDialog(this,
                    "La configuración de conexión es inválida.\n\nDetalle: "
                            + exception.getMessage(),
                    "Error de configuración", JOptionPane.ERROR_MESSAGE);
        }
    }
}
