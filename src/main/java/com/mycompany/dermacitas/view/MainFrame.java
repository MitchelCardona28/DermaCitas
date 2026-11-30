package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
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
        setSize(1100, 720);
        setLocationRelativeTo(null);
        buildInterface();
    }

    private void buildInterface() {
        setLayout(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout());
        header.add(new JLabel("  DermaCitas  |  " + usuario.getRole()),
                BorderLayout.WEST);
        header.add(new JLabel(LocalDate.now().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "  "),
                BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel home = homePage();
        pages.add(home, "Inicio");
        pageMap.put("Inicio", home);
        if (usuario.getRole() != Role.AUDITOR) {
            JPanel appointments = new CitasView(usuario);
            pages.add(appointments, "Citas");
            pageMap.put("Citas", appointments);
        }
        JPanel availability = new DisponibilidadView(usuario);
        pages.add(availability, "Disponibilidad");
        pageMap.put("Disponibilidad", availability);

        if (hasInventoryAccess()) {
            JPanel inventory = new InventarioView(usuario);
            pages.add(inventory, "Inventario");
            pageMap.put("Inventario", inventory);
        }
        if (usuario.getRole() == Role.ADMINISTRADOR) {
            JPanel users = new UsuarioView(usuario);
            pages.add(users, "Usuarios");
            pageMap.put("Usuarios", users);
            JPanel catalogs = new CatalogosView(usuario);
            pages.add(catalogs, "Catálogos");
            pageMap.put("Catálogos", catalogs);
            JPanel staff = new AgendaAdministracionView(usuario);
            pages.add(staff, "Dermatólogos y horarios");
            pageMap.put("Dermatólogos y horarios", staff);
        }
        if (usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.AUDITOR) {
            JPanel reports = new ReportesView(usuario);
            pages.add(reports, "Reportes");
            pageMap.put("Reportes", reports);
            JPanel audit = new BitacoraView(usuario);
            pages.add(audit, "Bitácora");
            pageMap.put("Bitácora", audit);
        }
        JPanel passwordPage = new PasswordChangeView(usuario);
        pages.add(passwordPage, "Cambiar contraseña");
        pageMap.put("Cambiar contraseña", passwordPage);
        if (usuario.getRole() != Role.DERMATOLOGO
                && usuario.getRole() != Role.AUDITOR) {
            JPanel patients = new PacienteView(usuario);
            pages.add(patients, usuario.getRole() == Role.PACIENTE ? "Mis datos" : "Pacientes");
            pageMap.put(usuario.getRole() == Role.PACIENTE ? "Mis datos" : "Pacientes",
                    patients);
        }
        if (usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA) {
            JPanel reception = new RecepcionView(usuario);
            pages.add(reception, "Recepción");
            pageMap.put("Recepción", reception);
        }

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (String name : permittedModules()) {
            JButton button = new JButton(name);
            button.addActionListener(event -> showPage(name));
            navigation.add(button);
        }
        JButton logout = new JButton("Cerrar sesión");
        logout.addActionListener(event -> {
            dispose();
            new LoginView().setVisible(true);
        });
        navigation.add(logout);
        add(navigation, BorderLayout.SOUTH);
        add(pages, BorderLayout.CENTER);
        CardLayout layout = (CardLayout) pages.getLayout();
        layout.show(pages, "Inicio");
    }

    private JPanel homePage() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.add(new JLabel("Panel principal — " + usuario.getRole(),
                JLabel.CENTER), BorderLayout.NORTH);
        JTextArea information = new JTextArea(
                "DermaCitas: gestión administrativa de citas e inventario.\n"
                + "Seleccione un módulo para consultar o registrar información.");
        information.setEditable(false);
        information.setLineWrap(true);
        information.setWrapStyleWord(true);
        panel.add(new JScrollPane(information), BorderLayout.CENTER);
        return panel;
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
