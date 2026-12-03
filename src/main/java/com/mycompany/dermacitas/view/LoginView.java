package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.AutenticacionController;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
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
import javax.swing.SwingUtilities;

/**
 * Login screen mapped to CU-01.
 *
 * <p>
 * Modern split layout: a branded panel on the left (identity and value
 * proposition) and an elevated form card on the right with inline validation
 * feedback (RNF-08), masked password input (RNF-01) and a clear primary CTA.
 * </p>
 */
public class LoginView extends JFrame {
    private static final Color BRAND_GRADIENT_START = new Color(13, 94, 88);
    private static final Color BRAND_GRADIENT_END = new Color(17, 129, 120);

    private final JTextField usernameField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JLabel feedback = new JLabel(" ");
    private final AutenticacionController controller = new AutenticacionController();

    /** Builds the login window. */
    public LoginView() {
        super("DermaCitas | Inicio de sesión");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(880, 560));
        setSize(960, 620);
        setLocationRelativeTo(null);
        buildInterface();
    }

    private void buildInterface() {
        JPanel content = new JPanel(new BorderLayout());
        content.add(buildBrandPanel(), BorderLayout.WEST);
        content.add(buildFormPanel(), BorderLayout.CENTER);
        setContentPane(content);
        SwingStyle.apply(content);
        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    private JPanel buildBrandPanel() {
        JPanel panel = new GradientPanel();
        panel.setPreferredSize(new Dimension(380, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JLabel mark = new JLabel("DERMACITAS");
        mark.setForeground(new Color(186, 230, 253));
        mark.setFont(SwingStyle.SMALL_BOLD.deriveFont(12f));
        panel.add(mark, c);

        JLabel brand = new JLabel("<html>Gestión de citas<br>e inventario dermatológico</html>");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font(SwingStyle.H1.getFamily(), Font.BOLD, 30));
        c.gridy = 1;
        c.insets = new Insets(16, 0, 0, 0);
        panel.add(brand, c);

        JLabel description = new JLabel("<html><div width='250'>Agende, "
                + "reprograme y controle la atención de sus pacientes, "
                + "con trazabilidad completa por rol.</div></html>");
        description.setForeground(new Color(209, 250, 245));
        description.setFont(SwingStyle.BODY.deriveFont(15f));
        c.gridy = 2;
        c.insets = new Insets(18, 0, 0, 0);
        panel.add(description, c);

        JPanel features = new JPanel(new GridBagLayout());
        features.setOpaque(false);
        GridBagConstraints f = new GridBagConstraints();
        f.gridx = 0;
        f.anchor = GridBagConstraints.WEST;
        f.fill = GridBagConstraints.HORIZONTAL;
        f.weightx = 1;
        String[] items = {
            "•  Disponibilidad en tiempo real",
            "•  Inventario con alertas de stock mínimo",
            "•  Reportes con gráficas por periodo"
        };
        for (int i = 0; i < items.length; i++) {
            JLabel item = new JLabel(items[i]);
            item.setForeground(new Color(226, 252, 249));
            item.setFont(SwingStyle.SMALL);
            f.gridy = i;
            f.insets = new Insets(i == 0 ? 0 : 10, 0, 0, 0);
            features.add(item, f);
        }
        c.gridy = 3;
        c.weighty = 1;
        c.anchor = GridBagConstraints.SOUTHWEST;
        c.insets = new Insets(28, 0, 0, 0);
        panel.add(features, c);
        return panel;
    }

    private JPanel buildFormPanel() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(SwingStyle.BACKGROUND);

        Card form = new Card();
        form.setBorder(BorderFactory.createEmptyBorder(32, 36, 32, 36));

        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JLabel title = new JLabel("Bienvenido de nuevo");
        title.setFont(SwingStyle.H1);
        title.setForeground(SwingStyle.TEXT);
        body.add(title, c);

        c.gridy = 1;
        c.insets = new Insets(6, 0, 26, 0);
        JLabel subtitle = SwingStyle.caption(
                "Ingrese sus credenciales para acceder al sistema.");
        subtitle.setFont(SwingStyle.BODY);
        body.add(subtitle, c);

        c.gridwidth = 1;
        c.gridy = 2;
        c.insets = new Insets(0, 0, 6, 0);
        body.add(fieldLabel("Nombre de usuario"), c);
        c.gridy = 3;
        c.insets = new Insets(0, 0, 18, 0);
        body.add(usernameField, c);

        c.gridy = 4;
        c.insets = new Insets(0, 0, 6, 0);
        body.add(fieldLabel("Contraseña"), c);
        c.gridy = 5;
        c.insets = new Insets(0, 0, 6, 0);
        body.add(passwordField, c);

        feedback.setFont(SwingStyle.SMALL);
        feedback.setForeground(SwingStyle.DANGER);
        c.gridy = 6;
        c.insets = new Insets(0, 0, 16, 0);
        body.add(feedback, c);

        JButton loginButton = SwingStyle.primaryButton("Iniciar sesión");
        loginButton.setPreferredSize(new Dimension(240, 44));
        loginButton.setMinimumSize(new Dimension(180, 44));
        loginButton.addActionListener(event -> authenticate());
        c.gridy = 7;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, 0);
        body.add(loginButton, c);

        c.gridy = 8;
        c.insets = new Insets(20, 0, 0, 0);
        JLabel footnote = SwingStyle.caption(
                "Acceso restringido a personal y pacientes autorizados.");
        body.add(footnote, c);

        form.add(body, BorderLayout.CENTER);
        // Fixed width for a comfortable reading measure; the height is read
        // from the assembled body so the card is never collapsed.
        form.setPreferredSize(new Dimension(420, form.getPreferredSize().height));

        GridBagConstraints outer = new GridBagConstraints();
        outer.insets = new Insets(40, 40, 40, 40);
        outer.anchor = GridBagConstraints.CENTER;
        wrapper.add(form, outer);

        SwingStyle.placeholder(usernameField, "Ej. receptor01");
        SwingStyle.placeholder(passwordField, "Ingrese su contraseña");
        getRootPane().setDefaultButton(loginButton);
        clearFeedbackOnTyping();
        return wrapper;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SwingStyle.SMALL_BOLD);
        label.setForeground(SwingStyle.TEXT_MUTED);
        return label;
    }

    private void clearFeedbackOnTyping() {
        usernameField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent event) {
                feedback.setText(" ");
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent event) {
                feedback.setText(" ");
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent event) {
            }
        });
    }

    private void fail(String message, JTextField focusTarget) {
        feedback.setText(message);
        if (focusTarget != null) {
            focusTarget.requestFocusInWindow();
        }
    }

    private void authenticate() {
        if (usernameField.getText().trim().isEmpty()) {
            fail("Ingrese el nombre de usuario.", usernameField);
            return;
        }
        if (passwordField.getPassword().length == 0) {
            fail("Ingrese la contraseña.", passwordField);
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
            fail(exception.getMessage(), passwordField);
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

    /** Vertical brand gradient with a soft decorative circle. */
    private static final class GradientPanel extends JPanel {
        private GradientPanel() {
            super(new GridBagLayout());
            setOpaque(true);
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            // The panel is opaque, so the UI delegate must paint the base
            // background first; the gradient is then drawn on top of it.
            super.paintComponent(graphics);
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new java.awt.GradientPaint(0, 0, BRAND_GRADIENT_START,
                        getWidth(), getHeight(), BRAND_GRADIENT_END));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(getWidth() - 180, 60, 260, 260);
                g2.fillOval(-80, getHeight() - 220, 300, 300);
            } finally {
                g2.dispose();
            }
        }
    }
}
