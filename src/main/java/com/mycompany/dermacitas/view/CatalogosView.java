package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CatalogoController;
import com.mycompany.dermacitas.model.Usuario;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Specialty and service catalog screen for CU-06. */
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

    public CatalogosView(Usuario usuario) {
        super(new BorderLayout());
        this.usuario = usuario;
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Especialidades", specialtyPanel());
        tabs.addTab("Servicios", servicePanel());
        add(tabs, BorderLayout.CENTER);
        cargar();
        SwingStyle.apply(this);
    }

    private JPanel specialtyPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(specialtyTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JButton create = new JButton("Nueva especialidad");
        create.addActionListener(event -> crearEspecialidad());
        JButton edit = new JButton("Editar especialidad");
        edit.addActionListener(event -> editarEspecialidad());
        JButton toggle = new JButton("Activar / dar de baja");
        toggle.addActionListener(event -> cambiarEstadoEspecialidad());
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        actions.add(create);
        actions.add(edit);
        actions.add(toggle);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel servicePanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(serviceTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JButton create = new JButton("Nuevo servicio");
        create.addActionListener(event -> crearServicio());
        JButton toggle = new JButton("Activar / dar de baja");
        toggle.addActionListener(event -> cambiarEstado());
        JButton edit = new JButton("Editar servicio");
        edit.addActionListener(event -> editarServicio());
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        actions.add(create);
        actions.add(toggle);
        actions.add(edit);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void crearEspecialidad() {
        JTextField name = new JTextField();
        JTextField description = new JTextField();
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Nombre"));
        form.add(name);
        form.add(new JLabel("Descripción"));
        form.add(description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Crear especialidad", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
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
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Especialidad"));
        form.add(specialty);
        form.add(new JLabel("Nombre"));
        form.add(name);
        form.add(new JLabel("Duración (minutos)"));
        form.add(duration);
        form.add(new JLabel("Precio"));
        form.add(price);
        form.add(new JLabel("Descripción"));
        form.add(description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Crear servicio", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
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
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Nombre"));
        form.add(name);
        form.add(new JLabel("Descripción"));
        form.add(description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar especialidad", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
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
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Especialidad"));
        form.add(specialty);
        form.add(new JLabel("Nombre"));
        form.add(name);
        form.add(new JLabel("Duración (minutos)"));
        form.add(duration);
        form.add(new JLabel("Precio"));
        form.add(price);
        form.add(new JLabel("Descripción"));
        form.add(description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar servicio", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            SpecialtyChoice selectedSpecialty =
                    (SpecialtyChoice) specialty.getSelectedItem();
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
