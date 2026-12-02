package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.view.components.IconPainter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * Role-adapted main shell for DermaCitas (Fig. 21).
 *
 * <p>
 * Composition: a slim brand header, a fixed sidebar navigation with icon
 * and active-state highlighting and a {@link CardLayout} content area. The home
 * page is a dashboard with a welcome card and shortcut tiles scoped to the
 * permissions of the authenticated role (RF-02).
 * </p>
 */
public class MainFrame extends JFrame {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern(
            "EEEE d 'de' MMMM 'de' yyyy", java.util.Locale.forLanguageTag("es-CO"));
    private static final int SIDEBAR_WIDTH = 248;

    private final Usuario usuario;
    private final JPanel pages = new JPanel(new CardLayout());
    private final Map<String, JPanel> pageMap = new LinkedHashMap<>();
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();

    /** Builds the shell for the authenticated user. */
    public MainFrame(Usuario usuario) {
        super("DermaCitas · " + usuario.getRole());
        this.usuario = usuario;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 700));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        buildInterface();
    }

    private void buildInterface() {
        setLayout(new BorderLayout());
        pages.setBackground(SwingStyle.BACKGROUND);
        // The content area must be opaque so the frame's background does not
        // repaint over the sidebar surface and page headers.
        pages.setOpaque(true);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildNavigation(), BorderLayout.WEST);
        add(pages, BorderLayout.CENTER);

        JPanel home = new HomePanel(usuario, this::select);
        pages.add(home, "Inicio");
        pageMap.put("Inicio", home);
        if (usuario.getRole() != Role.AUDITOR) {
            addPage("Citas", new CitasView(usuario));
        }
        addPage("Disponibilidad", new DisponibilidadView(usuario));

        if (hasInventoryAccess()) {
            addPage("Inventario", new InventarioView(usuario));
        }
        if (usuario.getRole() == Role.ADMINISTRADOR) {
            addPage("Usuarios", new UsuarioView(usuario));
            addPage("Catálogos", new CatalogosView(usuario));
            addPage("Dermatólogos y horarios", new AgendaAdministracionView(usuario));
        }
        if (usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.AUDITOR) {
            addPage("Reportes", new ReportesView(usuario));
            addPage("Bitácora", new BitacoraView(usuario));
        }
        addPage("Cambiar contraseña", new PasswordChangeView(usuario));
        if (usuario.getRole() != Role.DERMATOLOGO
                && usuario.getRole() != Role.AUDITOR) {
            addPage(usuario.getRole() == Role.PACIENTE ? "Mis datos" : "Pacientes",
                    new PacienteView(usuario));
        }
        if (usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA) {
            addPage("Recepción", new RecepcionView(usuario));
        }

        select("Inicio");
        SwingStyle.apply(this);
    }

    /* ------------------------------------------------------------------ */
    /* Header and navigation */
    /* ------------------------------------------------------------------ */

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SwingStyle.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, SwingStyle.BORDER),
                new EmptyBorder(14, 24, 14, 24)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEADING, 12, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel("D");
        logo.setOpaque(true);
        logo.setBackground(SwingStyle.BRAND);
        logo.setForeground(Color.WHITE);
        logo.setFont(SwingStyle.H2);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setBorder(new EmptyBorder(4, 10, 4, 10));
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel name = new JLabel("DermaCitas");
        name.setFont(SwingStyle.H2);
        name.setForeground(SwingStyle.TEXT);
        JLabel tagline = SwingStyle.caption("Gestión de citas e inventario");
        titles.add(name);
        titles.add(tagline);
        brand.add(logo);
        brand.add(titles);
        header.add(brand, BorderLayout.WEST);

        JPanel context = new JPanel(new FlowLayout(FlowLayout.TRAILING, 16, 0));
        context.setOpaque(false);
        JLabel date = SwingStyle.caption(
                LocalDate.now().format(DATE_FORMAT));
        context.add(date);
        context.add(userChip());
        header.add(context, BorderLayout.EAST);
        return header;
    }

    private JPanel userChip() {
        JPanel chip = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SwingStyle.BRAND_SOFT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(graphics);
            }
        };
        chip.setOpaque(false);
        chip.setBorder(new EmptyBorder(6, 12, 6, 16));

        String initial = usuario.getUsername() == null || usuario.getUsername().isBlank()
                ? "U"
                : usuario.getUsername().substring(0, 1).toUpperCase();
        JLabel avatar = new JLabel(initial, SwingConstants.CENTER);
        avatar.setOpaque(true);
        avatar.setBackground(SwingStyle.BRAND);
        avatar.setForeground(Color.WHITE);
        avatar.setFont(SwingStyle.SMALL_BOLD);
        avatar.setPreferredSize(new Dimension(26, 26));

        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        JLabel user = new JLabel(usuario.getUsername());
        user.setFont(SwingStyle.SMALL_BOLD);
        user.setForeground(SwingStyle.TEXT);
        JLabel role = SwingStyle.caption(usuario.getRole().toString());
        text.add(user);
        text.add(role);

        chip.add(avatar, BorderLayout.WEST);
        chip.add(text, BorderLayout.CENTER);
        return chip;
    }

    private JPanel buildNavigation() {
        JPanel navigation = new JPanel(new BorderLayout());
        navigation.setBackground(SwingStyle.NEUTRAL_SURFACE);
        navigation.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
        navigation.setMinimumSize(new Dimension(SIDEBAR_WIDTH, 0));
        navigation.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, SwingStyle.BORDER),
                new EmptyBorder(18, 12, 18, 12)));

        JPanel moduleButtons = new JPanel(new GridLayout(0, 1, 0, 4));
        moduleButtons.setOpaque(false);
        for (String name : permittedModules()) {
            NavButton button = new NavButton(name, iconFor(name));
            button.addActionListener(event -> select(name));
            navButtons.put(name, button);
            moduleButtons.add(button);
        }
        moduleButtons.add(new JPanel() {
            {
                setOpaque(false);
            }
        });

        JButton logout = new JButton("Cerrar sesión", new IconPainter(
                IconPainter.Glyph.KO, SwingStyle.DANGER, 18));
        logout.setFont(SwingStyle.H3);
        logout.setForeground(SwingStyle.DANGER);
        logout.setHorizontalAlignment(SwingConstants.LEFT);
        logout.setIconTextGap(12);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.putClientProperty("JButton.buttonType", "borderless");
        logout.addActionListener(event -> {
            dispose();
            new LoginView().setVisible(true);
        });

        JScrollPane scroll = new JScrollPane(moduleButtons);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        navigation.add(scroll, BorderLayout.CENTER);
        navigation.add(logout, BorderLayout.SOUTH);
        return navigation;
    }

    private Icon iconFor(String module) {
        IconPainter.Glyph glyph = switch (module) {
            case "Inicio" -> IconPainter.Glyph.HOME;
            case "Citas" -> IconPainter.Glyph.CALENDAR;
            case "Disponibilidad" -> IconPainter.Glyph.CLOCK;
            case "Recepción" -> IconPainter.Glyph.PATIENT;
            case "Pacientes", "Mis datos" -> IconPainter.Glyph.USER;
            case "Inventario" -> IconPainter.Glyph.INVENTORY;
            case "Usuarios" -> IconPainter.Glyph.USER;
            case "Catálogos" -> IconPainter.Glyph.REPORT;
            case "Dermatólogos y horarios" -> IconPainter.Glyph.DOCTOR;
            case "Reportes" -> IconPainter.Glyph.REPORT;
            case "Bitácora" -> IconPainter.Glyph.LOG;
            case "Cambiar contraseña" -> IconPainter.Glyph.LOCK;
            default -> IconPainter.Glyph.HOME;
        };
        return new IconPainter(glyph, SwingStyle.TEXT_MUTED, 18);
    }

    /* ------------------------------------------------------------------ */
    /* Navigation plumbing */
    /* ------------------------------------------------------------------ */

    private boolean hasInventoryAccess() {
        return usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA
                || usuario.getRole() == Role.AUDITOR;
    }

    private void addPage(String name, JPanel page) {
        pages.add(page, name);
        pageMap.put(name, page);
    }

    private void select(String name) {
        JPanel panel = pageMap.get(name);
        if (panel == null) {
            panel = new ModuleNoticeView(name, usuario.getRole());
            pages.add(panel, name);
            pageMap.put(name, panel);
        }
        ((CardLayout) pages.getLayout()).show(pages, name);
        navButtons.forEach((key, button) -> button.setActive(key.equals(name)));
    }

    private String[] permittedModules() {
        return switch (usuario.getRole()) {
            case ADMINISTRADOR -> new String[] {
                    "Inicio", "Disponibilidad", "Citas", "Recepción", "Inventario", "Pacientes", "Usuarios",
                    "Catálogos", "Dermatólogos y horarios", "Reportes", "Bitácora",
                    "Cambiar contraseña"
            };
            case RECEPCIONISTA -> new String[] {
                    "Inicio", "Disponibilidad", "Citas", "Inventario", "Pacientes", "Recepción",
                    "Cambiar contraseña"
            };
            case DERMATOLOGO -> new String[] {
                    "Inicio", "Disponibilidad", "Citas", "Cambiar contraseña"
            };
            case PACIENTE -> new String[] {
                    "Inicio", "Disponibilidad", "Citas", "Mis datos", "Cambiar contraseña"
            };
            case AUDITOR -> new String[] {
                    "Inicio", "Disponibilidad", "Inventario", "Reportes", "Bitácora",
                    "Cambiar contraseña"
            };
        };
    }

    /**
     * Sidebar item with rounded active/hover background, icon and label.
     */
    private static final class NavButton extends JButton {
        private boolean active;
        private boolean hovered;

        private NavButton(String text, Icon icon) {
            super(text, icon);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(SwingStyle.H3);
            setIconTextGap(12);
            setForeground(SwingStyle.TEXT);
            setBorder(new EmptyBorder(9, 12, 9, 12));
            setHorizontalTextPosition(SwingConstants.RIGHT);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hovered = false;
                    repaint();
                }
            });
        }

        private void setActive(boolean active) {
            this.active = active;
            setForeground(active ? SwingStyle.BRAND_DARK : SwingStyle.TEXT);
            setFont(active ? SwingStyle.H3 : SwingStyle.H3.deriveFont(Font.PLAIN));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                if (active) {
                    g2.setColor(SwingStyle.BRAND_SOFT);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    g2.setColor(SwingStyle.BRAND);
                    g2.fillRoundRect(0, 4, 4, getHeight() - 8, 4, 4);
                } else if (hovered) {
                    g2.setColor(new Color(241, 245, 249));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(graphics);
        }
    }
}
