package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.AutenticacionController;
import com.mycompany.dermacitas.model.Usuario;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

/** Password-change screen for CU-02. */
public class PasswordChangeView extends JPanel {
    private final Usuario usuario;
    private final AutenticacionController controller = new AutenticacionController();
    private final JPasswordField current = new JPasswordField(20);
    private final JPasswordField replacement = new JPasswordField(20);
    private final JPasswordField confirmation = new JPasswordField(20);

    public PasswordChangeView(Usuario usuario) {
        this.usuario = usuario;
        build();
        SwingStyle.apply(this);
    }

    private void build() {
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.anchor = GridBagConstraints.WEST;
        addField("Contraseña actual", current, c, 0);
        addField("Nueva contraseña", replacement, c, 1);
        addField("Confirmar contraseña", confirmation, c, 2);
        JButton save = new JButton("Actualizar contraseña");
        save.addActionListener(event -> save());
        c.gridx = 1;
        c.gridy = 3;
        add(save, c);
    }

    private void addField(String label, JPasswordField field,
                          GridBagConstraints c, int row) {
        c.gridx = 0;
        c.gridy = row;
        add(new JLabel(label), c);
        c.gridx = 1;
        add(field, c);
    }

    private void save() {
        try {
            controller.changePassword(usuario, current.getPassword(),
                    replacement.getPassword(), confirmation.getPassword());
            JOptionPane.showMessageDialog(this, "Contraseña actualizada.");
            current.setText("");
            replacement.setText("");
            confirmation.setText("");
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (java.sql.SQLException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible actualizar la contraseña por un error de conexión.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
