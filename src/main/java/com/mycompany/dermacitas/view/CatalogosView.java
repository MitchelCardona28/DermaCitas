package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CatalogoController;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Specialty and service catalog screen for CU-06.
 *
 * <p>
 * Tabbed navigation (Especialidades / Servicios) where each tab is a card
 * with a pill-rendered state column and a consistent action row.
 * </p>
 */
public class CatalogosView extends JPanel {
    private final Usuario usuario;
    private final CatalogoController controller = new CatalogoController();
    private final DefaultTableModel specialtyModel = model(
            "ID", "Especialidad", "Descripción", "Estado");
    private final DefaultTableModel serviceModel = model(
            "ID", "Especialidad", "Servicio", "Duración", "Precio", "Estado",
            "Descripción");
    private final JTable specialtyTable = new JTable(specialtyModel);
    private final JTable serviceTable = new JTable(serviceModel);

    /** Builds the catalogs screen. */
    public CatalogosView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        add(SwingStyle.pageHeader("Catálogos",
                "Gestione especialidades y servicios de la clínica"),
                BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Especialidades", SwingStyle.tabContent(specialtyPanel()));
        tabs.addTab("Servicios", SwingStyle.tabContent(servicePanel()));
        add(tabs, BorderLayout.CENTER);
        cargar();
        SwingStyle.apply(this);
    }

    private JPanel specialtyPanel() {
        Card card = new Card();
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.setOpaque(false);
        JButton create = SwingStyle.primaryButton("Nueva especialidad");
        create.addActionListener(event -> crearEspecialidad());
        JButton edit = SwingStyle.secondaryButton("Editar");
        edit.addActionListener(event -> editarEspecialidad());
        JButton toggle = SwingStyle.dangerButton("Activar / baja");
        toggle.addActionListener(event -> cambiarEstadoEspecialidad());
        JButton refresh = SwingStyle.secondaryButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        actions.add(create);
        actions.add(edit);
        actions.add(toggle);
        actions.add(refresh);

        card.add(header("Especialidades", actions), BorderLayout.NORTH);
        card.add(SwingStyle.scroll(specialtyTable), BorderLayout.CENTER);
        specialtyTable.getColumnModel().getColumn(3)
                .setCellRenderer(SwingStyle.statusRenderer());
        setWidths(specialtyTable, 54, 200, 330, 96);
        return card;
    }

    private JPanel servicePanel() {
        Card card = new Card();
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.setOpaque(false);
        JButton create = SwingStyle.primaryButton("Nuevo servicio");
        create.addActionListener(event -> crearServicio());
        JButton edit = SwingStyle.secondaryButton("Editar");
        edit.addActionListener(event -> editarServicio());
        JButton toggle = SwingStyle.dangerButton("Activar / baja");
        toggle.addActionListener(event -> cambiarEstado());
        JButton refresh = SwingStyle.secondaryButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        actions.add(create);
        actions.add(edit);
        actions.add(toggle);
        actions.add(refresh);

        card.add(header("Servicios", actions), BorderLayout.NORTH);
        card.add(SwingStyle.scroll(serviceTable), BorderLayout.CENTER);
        serviceTable.getColumnModel().getColumn(5)
                .setCellRenderer(SwingStyle.statusRenderer());
        setWidths(serviceTable, 44, 150, 200, 90, 100, 96, 240);
        return card;
    }

    private JPanel header(String title, JPanel actions) {
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(SwingStyle.sectionTitle(title), BorderLayout.WEST);
        head.add(actions, BorderLayout.EAST);
        return head;
    }

    /**
     * Assigns proportional column widths so descriptive columns (name,
     * description) keep their text readable instead of the default equal split.
     */
    private static void setWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setMinWidth(
                    i == 0 ? 44 : 70);
        }
    }

    private void crearEspecialidad() {
        JTextField name = new JTextField();
        JTextField description = new JTextField();
        SwingStyle.placeholder(name, "Ej. Dermatología clínica");
        JPanel form = SwingStyle.form();
        int row = SwingStyle.addField(form, 0, "Nombre", name);
        SwingStyle.addField(form, row, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Crear especialidad", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.crearEspecialidad(usuario, name.getText(), description.getText());
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void crearServicio() {
        JComboBox<SpecialtyChoice> specialty = new JComboBox<>();
        if (!cargarEspecialidadesActivas(specialty)) {
            return;
        }
        JTextField name = new JTextField();
        JTextField duration = new JTextField();
        JTextField price = new JTextField();
        JTextField description = new JTextField();
        SwingStyle.placeholder(name, "Ej. Consulta de seguimiento");
        SwingStyle.placeholder(duration, "Minutos");
        SwingStyle.placeholder(price, "Precio en COP");
        JPanel form = SwingStyle.form();
        int row = 0;
        row = SwingStyle.addField(form, row, "Especialidad", specialty);
        row = SwingStyle.addField(form, row, "Nombre", name);
        row = SwingStyle.addField(form, row, "Duración (min)", duration);
        row = SwingStyle.addField(form, row, "Precio", price);
        SwingStyle.addField(form, row, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Crear servicio", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            SpecialtyChoice selected = (SpecialtyChoice) specialty.getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("No hay especialidades activas");
            }
            controller.crearServicio(usuario, selected.id(),
                    name.getText(),
                    Integer.parseInt(duration.getText().trim()),
                    new BigDecimal(price.getText().trim()),
                    description.getText());
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void editarEspecialidad() {
        int selected = specialtyTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una especialidad.");
            return;
        }
        int row = specialtyTable.convertRowIndexToModel(selected);
        int id = (Integer) specialtyModel.getValueAt(row, 0);
        JTextField name = new JTextField((String) specialtyModel.getValueAt(row, 1));
        Object descriptionValue = specialtyModel.getValueAt(row, 2);
        JTextField description = new JTextField(
                descriptionValue == null ? "" : descriptionValue.toString());
        JPanel form = SwingStyle.form();
        int field = SwingStyle.addField(form, 0, "Nombre", name);
        SwingStyle.addField(form, field, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar especialidad", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.actualizarEspecialidad(
                    usuario, id, name.getText(), description.getText());
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void cambiarEstadoEspecialidad() {
        int selected = specialtyTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una especialidad.");
            return;
        }
        int row = specialtyTable.convertRowIndexToModel(selected);
        int id = (Integer) specialtyModel.getValueAt(row, 0);
        String current = (String) specialtyModel.getValueAt(row, 3);
        String next = "ACTIVO".equals(current) ? "INACTIVO" : "ACTIVO";
        try {
            controller.cambiarEstadoEspecialidad(usuario, id, next);
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void editarServicio() {
        int selected = serviceTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un servicio.");
            return;
        }
        int row = serviceTable.convertRowIndexToModel(selected);
        int id = (Integer) serviceModel.getValueAt(row, 0);
        JComboBox<SpecialtyChoice> specialty = new JComboBox<>();
        if (!cargarEspecialidadesActivas(specialty)) {
            return;
        }
        selectSpecialty(specialty, (String) serviceModel.getValueAt(row, 1));
        JTextField name = new JTextField((String) serviceModel.getValueAt(row, 2));
        JTextField duration = new JTextField(
                serviceModel.getValueAt(row, 3).toString());
        JTextField price = new JTextField(
                serviceModel.getValueAt(row, 4).toString());
        Object descriptionValue = serviceModel.getValueAt(row, 6);
        JTextField description = new JTextField(
                descriptionValue == null ? "" : descriptionValue.toString());
        JPanel form = SwingStyle.form();
        int field = 0;
        field = SwingStyle.addField(form, field, "Especialidad", specialty);
        field = SwingStyle.addField(form, field, "Nombre", name);
        field = SwingStyle.addField(form, field, "Duración (min)", duration);
        field = SwingStyle.addField(form, field, "Precio", price);
        SwingStyle.addField(form, field, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar servicio", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            SpecialtyChoice selectedSpecialty = (SpecialtyChoice) specialty.getSelectedItem();
            if (selectedSpecialty == null) {
                throw new IllegalArgumentException("Seleccione una especialidad activa");
            }
            controller.actualizarServicio(usuario, id, selectedSpecialty.id(),
                    name.getText(), Integer.parseInt(duration.getText().trim()),
                    new BigDecimal(price.getText().trim()), description.getText());
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void cambiarEstado() {
        int selected = serviceTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un servicio.");
            return;
        }
        int row = serviceTable.convertRowIndexToModel(selected);
        int id = (Integer) serviceModel.getValueAt(row, 0);
        String current = (String) serviceModel.getValueAt(row, 5);
        String next = "ACTIVO".equals(current) ? "INACTIVO" : "ACTIVO";
        try {
            controller.cambiarEstadoServicio(usuario, id, next);
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void cargar() {
        try {
            specialtyModel.setRowCount(0);
            for (Object[] row : controller.especialidades(usuario)) {
                specialtyModel.addRow(row);
            }
            serviceModel.setRowCount(0);
            for (Object[] row : controller.servicios(usuario)) {
                serviceModel.addRow(row);
            }
        } catch (SQLException | SecurityException exception) {
            showError(exception);
        }
    }

    private boolean cargarEspecialidadesActivas(
            JComboBox<SpecialtyChoice> combo) {
        try {
            combo.removeAllItems();
            for (Object[] row : controller.especialidades(usuario)) {
                if ("ACTIVO".equals(row[3])) {
                    combo.addItem(new SpecialtyChoice(
                            (Integer) row[0], (String) row[1]));
                }
            }
            return true;
        } catch (SQLException | SecurityException exception) {
            showError(exception);
            return false;
        }
    }

    private void selectSpecialty(JComboBox<SpecialtyChoice> combo, String name) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).name().equals(name)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void showError(Exception exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(),
                "DermaCitas", JOptionPane.WARNING_MESSAGE);
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private record SpecialtyChoice(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
