package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.view.components.Card;
import com.mycompany.dermacitas.view.components.IconPainter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Dashboard shown on the home page of {@link MainFrame} (Fig. 21).
 *
 * <p>
 * Extracted from the frame so the shell only orchestrates navigation. The
 * shortcuts are derived from the role, which keeps the entry points aligned
 * with the permissions granted by RF-02.
 * </p>
 */
public class HomePanel extends JPanel {

    private final Usuario usuario;
    private final Consumer<String> onNavigate;

    /** Creates the dashboard for the authenticated user. */
    public HomePanel(Usuario usuario, Consumer<String> onNavigate) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        this.onNavigate = onNavigate;
        add(SwingStyle.pageHeader("Panel principal",
                "Resumen de su jornada y accesos rápidos para su rol."),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, SwingStyle.GAP));
        body.setOpaque(false);
        body.add(welcomeCard(), BorderLayout.NORTH);
        body.add(shortcutGrid(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        SwingStyle.apply(this);
    }

    private Card welcomeCard() {
        Card card = new Card(SwingStyle.BRAND, 16, false);
        card.setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));
        JPanel column = new JPanel(new GridLayout(2, 1, 0, 8));
        column.setOpaque(false);
        JLabel title = new JLabel("¡Hola, " + usuario.getUsername() + "!");
        title.setFont(SwingStyle.H1);
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Ha iniciado sesión como "
                + usuario.getRole() + ". Use el menú o los accesos "
                + "rápidos para comenzar.");
        subtitle.setFont(SwingStyle.BODY);
        subtitle.setForeground(new Color(209, 250, 245));
        column.add(title);
        column.add(subtitle);
        card.add(column, BorderLayout.CENTER);
        return card;
    }

    private JPanel shortcutGrid() {
        String[][] shortcuts = shortcutsForRole();
        int columns = Math.max(1, Math.min(3, shortcuts.length));
        int rows = (int) Math.ceil(shortcuts.length / (double) columns);
        JPanel grid = new JPanel(new GridLayout(rows, columns, SwingStyle.GAP,
                SwingStyle.GAP));
        grid.setOpaque(false);
        for (String[] shortcut : shortcuts) {
            grid.add(shortcutCard(shortcut[0], shortcut[1], shortcut[2]));
        }
        return grid;
    }

    private Card shortcutCard(String module, String title, String description) {
        Card card = Card.interactive();
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (onNavigate != null) {
                    onNavigate.accept(module);
                }
            }
        });

        JPanel badge = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        badge.setOpaque(false);
        badge.add(new JLabel(iconFor(module)));

        JLabel name = new JLabel(title);
        name.setFont(SwingStyle.H3);
        name.setForeground(SwingStyle.TEXT);

        JLabel detail = SwingStyle.captionBlock(description, 240);

        JPanel content = new JPanel(new GridLayout(3, 1, 0, 6));
        content.setOpaque(false);
        content.add(badge);
        content.add(name);
        content.add(detail);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private static Icon iconFor(String module) {
        IconPainter.Glyph glyph = switch (module) {
            case "Citas" -> IconPainter.Glyph.CALENDAR;
            case "Disponibilidad" -> IconPainter.Glyph.CLOCK;
            case "Recepción" -> IconPainter.Glyph.PATIENT;
            case "Pacientes", "Mis datos", "Usuarios" -> IconPainter.Glyph.USER;
            case "Inventario" -> IconPainter.Glyph.INVENTORY;
            case "Reportes" -> IconPainter.Glyph.REPORT;
            case "Bitácora" -> IconPainter.Glyph.LOG;
            case "Dermatólogos y horarios" -> IconPainter.Glyph.DOCTOR;
            case "Cambiar contraseña" -> IconPainter.Glyph.LOCK;
            default -> IconPainter.Glyph.HOME;
        };
        return new IconPainter(glyph, SwingStyle.BRAND, 22);
    }

    private String[][] shortcutsForRole() {
        return switch (usuario.getRole()) {
            case ADMINISTRADOR -> new String[][] {
                    { "Citas", "Agenda de citas", "Consulte, agende y reprograme citas del día." },
                    { "Recepción", "Panel de recepción", "Busque pacientes y registre ingresos." },
                    { "Inventario", "Inventario", "Movimientos, existencias y alertas de stock." },
                    { "Reportes", "Reportes", "Ocupación de citas e inventario por periodo." },
                    { "Dermatólogos y horarios", "Especialistas", "Gestión de dermatólogos y horarios." },
                    { "Usuarios", "Cuentas de personal", "Recepción y auditoría con control por rol." }
            };
            case RECEPCIONISTA -> new String[][] {
                    { "Recepción", "Panel de recepción", "Búsqueda por documento e ingreso." },
                    { "Citas", "Agenda de citas", "Agendamiento y reprogramación." },
                    { "Pacientes", "Pacientes", "Registro y actualización de datos." },
                    { "Inventario", "Inventario", "Entradas, salidas y alertas." },
                    { "Disponibilidad", "Disponibilidad", "Horarios libres por fecha y servicio." },
                    { "Cambiar contraseña", "Mi contraseña", "Actualice su contraseña de acceso." }
            };
            case DERMATOLOGO -> new String[][] {
                    { "Citas", "Agenda diaria", "Citas del día y resultado de atención." },
                    { "Disponibilidad", "Disponibilidad", "Horarios libres por fecha y servicio." },
                    { "Cambiar contraseña", "Mi contraseña", "Actualice su contraseña de acceso." }
            };
            case PACIENTE -> new String[][] {
                    { "Citas", "Mis citas", "Consulte, agende, reprograme o cancele." },
                    { "Disponibilidad", "Disponibilidad", "Consulte horarios disponibles." },
                    { "Mis datos", "Mis datos", "Actualice su teléfono, correo y dirección." },
                    { "Cambiar contraseña", "Mi contraseña", "Actualice su contraseña de acceso." }
            };
            case AUDITOR -> new String[][] {
                    { "Reportes", "Reportes", "Indicadores agregados, sin datos personales." },
                    { "Bitácora", "Bitácora", "Consulta de operaciones críticas." },
                    { "Inventario", "Inventario", "Existencias y movimientos (solo lectura)." },
                    { "Disponibilidad", "Disponibilidad", "Ocupación agregada de agendas." },
                    { "Cambiar contraseña", "Mi contraseña", "Actualice su contraseña de acceso." }
            };
        };
    }

    /** Role of the dashboard owner, exposed for layout diagnostics. */
    public Role role() {
        return usuario.getRole();
    }
}
