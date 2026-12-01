package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Role-adapted main shell for DermaCitas. */
public class MainFrame extends JFrame {
    private final Usuario usuario;
    private final JPanel pages = new JPanel(new CardLayout());
    private final Map<String, JPanel> pageMap = new LinkedHashMap<>();

    public MainFrame(Usuario usuario) {
        super("DermaCitas");
        this.usuario = usuario;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1200, 800);
        setLocationRelativeTo(null);
        buildInterface();
    }

    private void buildInterface() {
        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        add(buildNavigation(), BorderLayout.WEST);
        add(pages, BorderLayout.CENTER);

        JPanel home = homePage();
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

        ((CardLayout) pages.getLayout()).show(pages, "Inicio");
        SwingStyle.apply(this);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0,
                        new Color(226, 232, 238)),
                BorderFactory.createEmptyBorder(14, 22, 14, 22)));
        JLabel title = new JLabel("DermaCitas");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel context = new JLabel(usuario.getRole() + "  ·  "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        header.add(title, BorderLayout.WEST);
        header.add(context, BorderLayout.EAST);
        return header;
    }

    private JPanel buildNavigation() {
        JPanel navigation = new JPanel(new BorderLayout(0, 16));
        navigation.setPreferredSize(new Dimension(230, 0));
        navigation.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1,
                        new Color(226, 232, 238)),
                BorderFactory.createEmptyBorder(18, 12, 18, 12)));

        JPanel moduleButtons = new JPanel();
        moduleButtons.setOpaque(false);
        moduleButtons.setLayout(new javax.swing.BoxLayout(
                moduleButtons, javax.swing.BoxLayout.Y_AXIS));
        for (String name : permittedModules()) {
            JButton button = new JButton(name);
            button.setHorizontalAlignment(JButton.LEFT);
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            button.setAlignmentX(LEFT_ALIGNMENT);
            button.addActionListener(event -> showPage(name));
            moduleButtons.add(button);
            moduleButtons.add(javax.swing.Box.createVerticalStrut(5));
        }

        JButton logout = new JButton("Cerrar sesión");
        logout.setHorizontalAlignment(JButton.LEFT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        logout.setAlignmentX(LEFT_ALIGNMENT);
        logout.addActionListener((ActionEvent event) -> {
            dispose();
            new LoginView().setVisible(true);
        });
        navigation.add(new JScrollPane(moduleButtons), BorderLayout.CENTER);
        navigation.add(logout, BorderLayout.SOUTH);
        return navigation;
    }

    private JPanel homePage() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        JLabel heading = SwingStyle.title("Panel principal");
        panel.add(heading, BorderLayout.NORTH);
        JTextArea information = new JTextArea(
                "Bienvenido/a. Desde el menú puede gestionar las funciones habilitadas "
                + "para su rol.\n\nDermaCitas: gestión administrativa de citas e inventario.");
        information.setEditable(false);
        information.setLineWrap(true);
        information.setWrapStyleWord(true);
        information.setOpaque(false);
        information.setFont(information.getFont().deriveFont(15f));
        panel.add(information, BorderLayout.CENTER);
        SwingStyle.apply(panel);
        return panel;
    }

    private void addPage(String name, JPanel page) {
        pages.add(page, name);
        pageMap.put(name, page);
    }

    private boolean hasInventoryAccess() {
        return usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA
                || usuario.getRole() == Role.AUDITOR;
    }

    private String[] permittedModules() {
        return switch (usuario.getRole()) {
            case ADMINISTRADOR -> new String[]{
                "Inicio", "Disponibilidad", "Citas", "Recepción", "Inventario", "Pacientes", "Usuarios",
                "Catálogos", "Dermatólogos y horarios", "Reportes", "Bitácora",
                "Cambiar contraseña"
            };
            case RECEPCIONISTA -> new String[]{
                "Inicio", "Disponibilidad", "Citas", "Inventario", "Pacientes", "Recepción",
                "Cambiar contraseña"
            };
            case DERMATOLOGO -> new String[]{
                "Inicio", "Disponibilidad", "Citas", "Cambiar contraseña"
            };
            case PACIENTE -> new String[]{
                "Inicio", "Disponibilidad", "Citas", "Mis datos", "Cambiar contraseña"
            };
            case AUDITOR -> new String[]{
                "Inicio", "Disponibilidad", "Inventario", "Reportes", "Bitácora",
                "Cambiar contraseña"
            };
        };
    }

    private void showPage(String name) {
        JPanel panel = pageMap.get(name);
        if (panel == null) {
            panel = new ModuleNoticeView(name, usuario.getRole());
            pages.add(panel, name);
            pageMap.put(name, panel);
        }
        ((CardLayout) pages.getLayout()).show(pages, name);
    }
}
