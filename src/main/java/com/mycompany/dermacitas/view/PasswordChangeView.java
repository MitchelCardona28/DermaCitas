package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.AutenticacionController;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

/**
 * Password-change screen for CU-02.
 *
 * <p>
 * Centered card with the three password fields, a visible password policy
 * helper (RNF-01) and inline confirmation feedback.
 * </p>
 */
public class PasswordChangeView extends JPanel {
    private final Usuario usuario;
    private final AutenticacionController controller = new AutenticacionController();
    private final JPasswordField current = new JPasswordField(20);
    private final JPasswordField replacement = new JPasswordField(20);
    private final JPasswordField confirmation = new JPasswordField(20);

    /** Builds the password-change screen. */
    public PasswordChangeView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        add(SwingStyle.pageHeader("Cambiar contraseña",
                "Actualice su contraseña de acceso al sistema."),
                BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        SwingStyle.apply(this);
    }

    private JPanel buildCenter() {
        Card card = new Card();
        card.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        JPanel form = SwingStyle.form();
        SwingStyle.placeholder(current, "Contraseña actual");
        SwingStyle.placeholder(replacement, "Nueva contraseña");
        SwingStyle.placeholder(confirmation, "Repita la nueva contraseña");
        int row = 0;
        row = SwingStyle.addField(form, row, "Contraseña actual", current);
        row = SwingStyle.addField(form, row, "Nueva contraseña", replacement);
        row = SwingStyle.addField(form, row, "Confirmar contraseña", confirmation);

        JLabel policy = SwingStyle.captionBlock(
                "Mínimo 8 caracteres, con al menos una mayúscula, "
                        + "una minúscula y un número.", 380);
        SwingStyle.addFullRow(form, row++, policy);

        JButton save = SwingStyle.primaryButton("Actualizar contraseña");
        save.addActionListener(event -> save());
        SwingStyle.addFullRow(form, row, SwingStyle.actionRow(save));

        card.add(form, BorderLayout.CENTER);
        // Width for a comfortable measure; height stays the content's natural
        // size (a 0 height would collapse the card inside GridBagLayout).
        card.setPreferredSize(new Dimension(480, card.getPreferredSize().height));

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        return center;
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
