package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.InventarioController;
import com.mycompany.dermacitas.dao.InventarioDAO;
import com.mycompany.dermacitas.model.Producto;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Inventory view for CU-16 to CU-20. */
public class InventarioView extends JPanel {
    private final Usuario usuario;
    private final InventarioDAO dao = new InventarioDAO();
    private final InventarioController controller = new InventarioController();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Código", "Producto", "Categoría", "Stock", "Mínimo", "Precio", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JComboBox<ProductChoice> productChoice = new JComboBox<>();
    private final Map<Integer, Producto> productsById = new HashMap<>();

    public InventarioView(Usuario usuario) {
        super(new BorderLayout(8, 8));
        this.usuario = usuario;
        add(SwingStyle.title("Inventario actual y movimientos"), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildMovementForm(), BorderLayout.SOUTH);
        cargar();
        SwingStyle.apply(this);
    }

    private JPanel buildMovementForm() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEADING));
        if (usuario.getRole() == Role.ADMINISTRADOR) {
            JButton newProduct = new JButton("Nuevo producto");
            newProduct.addActionListener(event -> crearProducto());
            panel.add(newProduct);
            JButton newCategory = new JButton("Nueva categoría");
            newCategory.addActionListener(event -> crearCategoria());
            panel.add(newCategory);
            JButton editProduct = new JButton("Editar producto");
            editProduct.addActionListener(event -> editarProducto());
            panel.add(editProduct);
            JButton toggleProduct = new JButton("Activar / dar de baja");
            toggleProduct.addActionListener(event -> cambiarEstadoProducto());
            panel.add(toggleProduct);
        }
        panel.add(new JLabel("Producto"));
        panel.add(productChoice);
        JComboBox<String> type = new JComboBox<>(new String[]{"ENTRADA", "SALIDA"});
        panel.add(type);
        JTextField quantity = new JTextField(5);
        panel.add(new JLabel("Cantidad"));
        panel.add(quantity);
        JTextField reason = new JTextField(14);
        panel.add(new JLabel("Motivo"));
        panel.add(reason);
        JButton history = new JButton("Historial del producto");
        history.addActionListener(event -> mostrarMovimientos());
        panel.add(history);
        JButton alerts = new JButton("Alertas de stock");
        alerts.addActionListener(event -> mostrarAlertas());
        panel.add(alerts);
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        panel.add(refresh);
        if (usuario.getRole() != Role.AUDITOR) {
            JButton submit = new JButton("Registrar movimiento");
            submit.addActionListener(event -> {
                try {
                    int stock = controller.registrarMovimiento(
                            usuario,
                            selectedProductId(),
                            (String) type.getSelectedItem(),
                            Integer.parseInt(quantity.getText().trim()),
                            reason.getText());
                    JOptionPane.showMessageDialog(this,
                            "Movimiento registrado. Nuevo stock: " + stock);
                    cargar();
                } catch (NumberFormatException exception) {
                    JOptionPane.showMessageDialog(this,
                            "Seleccione un producto y escriba una cantidad entera.",
                            "Validación", JOptionPane.WARNING_MESSAGE);
                } catch (IllegalArgumentException | SecurityException exception) {
                    JOptionPane.showMessageDialog(this, exception.getMessage(),
                            "Validación", JOptionPane.WARNING_MESSAGE);
                } catch (SQLException exception) {
                    mostrarErrorConexion();
                }
            });
            panel.add(submit);
        }
        return panel;
    }

    private void crearProducto() {
        JComboBox<CategoryOption> category = new JComboBox<>();
        if (!cargarCategorias(category)) {
            return;
        }
        JTextField code = new JTextField();
        JTextField name = new JTextField();
        JTextField unit = new JTextField();
        JTextField minimum = new JTextField();
        JTextField price = new JTextField();
        JTextField description = new JTextField();
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Categoría"));
        form.add(category);
        addField(form, "Código", code);
        addField(form, "Nombre", name);
        addField(form, "Unidad", unit);
        addField(form, "Stock mínimo", minimum);
        addField(form, "Precio unitario", price);
        addField(form, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Nuevo producto", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            CategoryOption selected = (CategoryOption) category.getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Cree una categoría antes del producto");
            }
            controller.crearProducto(usuario,
                    selected.id(),
                    code.getText(), name.getText(), description.getText(),
                    unit.getText(), Integer.parseInt(minimum.getText().trim()),
                    new BigDecimal(price.getText().trim()));
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Producto", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void editarProducto() {
        int productId = selectedProductIdFromTable();
        if (productId < 0) {
            return;
        }
        Producto product = productsById.get(productId);
        if (product == null) {
            return;
        }
        JComboBox<CategoryOption> category = new JComboBox<>();
        if (!cargarCategorias(category)) {
            return;
        }
        selectCategory(category, product.categoria());
        JTextField code = new JTextField(product.codigo());
        JTextField name = new JTextField(product.nombre());
        JTextField unit = new JTextField(product.unidadMedida());
        JTextField minimum = new JTextField(Integer.toString(product.stockMinimo()));
        JTextField price = new JTextField(product.precio().toPlainString());
        JTextField description = new JTextField(
                product.descripcion() == null ? "" : product.descripcion());
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Categoría"));
        form.add(category);
        addField(form, "Código", code);
        addField(form, "Nombre", name);
        addField(form, "Unidad", unit);
        addField(form, "Stock mínimo", minimum);
        addField(form, "Precio unitario", price);
        addField(form, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar producto", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            CategoryOption selected = (CategoryOption) category.getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Seleccione una categoría activa");
            }
            controller.actualizarProducto(usuario, productId, selected.id(),
                    code.getText(), name.getText(), description.getText(),
                    unit.getText(), Integer.parseInt(minimum.getText().trim()),
                    new BigDecimal(price.getText().trim()));
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Producto", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cambiarEstadoProducto() {
        int productId = selectedProductIdFromTable();
        if (productId < 0) {
            return;
        }
        Producto product = productsById.get(productId);
        if (product == null) {
            return;
        }
        String next = "ACTIVO".equals(product.estado()) ? "INACTIVO" : "ACTIVO";
        if (JOptionPane.showConfirmDialog(this,
                "Cambiar el estado del producto a " + next + "?",
                "Confirmar", JOptionPane.YES_NO_OPTION)
                != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.cambiarEstadoProducto(usuario, productId, next);
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Producto", JOptionPane.WARNING_MESSAGE);
        }
    }

    private int selectedProductIdFromTable() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un producto.");
            return -1;
        }
        int row = table.convertRowIndexToModel(selected);
        return (Integer) tableModel.getValueAt(row, 0);
    }

    private boolean cargarCategorias(JComboBox<CategoryOption> category) {
        try {
            for (Object[] row : controller.categorias(usuario)) {
                category.addItem(new CategoryOption((Integer) row[0],
                        (String) row[1]));
            }
            return true;
        } catch (SQLException exception) {
            mostrarErrorConexion();
            return false;
        }
    }

    private void selectCategory(JComboBox<CategoryOption> category, String name) {
        for (int i = 0; i < category.getItemCount(); i++) {
            if (category.getItemAt(i).name().equals(name)) {
                category.setSelectedIndex(i);
                return;
            }
        }
    }

    private void crearCategoria() {
        JTextField name = new JTextField();
        JTextField description = new JTextField();
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "Nombre", name);
        addField(form, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Nueva categoría", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.crearCategoria(usuario, name.getText(), description.getText());
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Categoría", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void addField(JPanel form, String label, JTextField input) {
        form.add(new JLabel(label));
        form.add(input);
    }

    private int selectedProductId() {
        ProductChoice selected = (ProductChoice) productChoice.getSelectedItem();
        if (selected == null) {
            throw new IllegalArgumentException("Seleccione un producto activo");
        }
        return selected.id();
    }

    private void mostrarMovimientos() {
        try {
            int productId = selectedProductId();
            List<Object[]> rows = controller.movimientos(usuario, productId);
            mostrarTabla("Movimientos del producto", new String[]{
                "Fecha/hora", "Código", "Producto", "Tipo", "Cantidad",
                "Usuario", "Motivo"
            }, rows);
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Historial", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void mostrarAlertas() {
        try {
            List<Object[]> rows = controller.alertasActivas(usuario);
            mostrarTabla("Alertas activas de stock", new String[]{
                "Código", "Producto", "Stock registrado", "Stock mínimo",
                "Fecha de generación"
            }, rows);
        } catch (SQLException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Alertas", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void mostrarTabla(String title, String[] columns, List<Object[]> rows) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Object[] row : rows) {
            model.addRow(row);
        }
        JTable results = new JTable(model);
        JOptionPane.showMessageDialog(this, new JScrollPane(results),
                title, JOptionPane.INFORMATION_MESSAGE);
    }

    private record ProductChoice(int id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record CategoryOption(int id, String name) {
        @Override
        public String toString() {
            return name + " (ID " + id + ")";
        }
    }

    private void cargar() {
        try {
            tableModel.setRowCount(0);
            productChoice.removeAllItems();
            productsById.clear();
            for (Producto product : dao.listarProductos()) {
                productsById.put(product.id(), product);
                tableModel.addRow(new Object[]{
                    product.id(), product.codigo(), product.nombre(), product.categoria(),
                    product.stockActual(), product.stockMinimo(), product.precio(), product.estado()
                });
                if ("ACTIVO".equals(product.estado())) {
                    productChoice.addItem(new ProductChoice(product.id(),
                            product.codigo() + " - " + product.nombre()));
                }
            }
        } catch (SQLException exception) {
            mostrarErrorConexion();
        }
    }

    private void mostrarErrorConexion() {
        JOptionPane.showMessageDialog(this,
                "No fue posible consultar MySQL. Revise la conexión e intente nuevamente.",
                "Error de conexión", JOptionPane.ERROR_MESSAGE);
    }
}
