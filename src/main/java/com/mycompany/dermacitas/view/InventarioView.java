package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.InventarioController;
import com.mycompany.dermacitas.model.Producto;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.view.components.Card;
import com.mycompany.dermacitas.view.components.KpiTile;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Inventory view for CU-16 to CU-20.
 *
 * <p>
 * Dashboard-style screen: KPI tiles for total products, low stock and
 * active alerts; a product table with stock severity pills; and a movement card
 * that keeps the catalog and movement actions grouped (RF-18 to RF-22).
 * </p>
 */
public class InventarioView extends JPanel {
    private final Usuario usuario;
    private final InventarioController controller = new InventarioController();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[] { "ID", "Código", "Producto", "Categoría", "Stock", "Mínimo", "Precio", "Estado" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JComboBox<ProductChoice> productChoice = new JComboBox<>();
    private final JTextField quantity = new JTextField(6);
    private final JTextField reason = new JTextField(16);
    private final JComboBox<String> type = new JComboBox<>(new String[] { "ENTRADA", "SALIDA" });
    private final Map<Integer, Producto> productsById = new HashMap<>();
    private final KpiTile totalTile = new KpiTile("Productos activos",
            SwingStyle.BRAND, "en catálogo");
    private final KpiTile lowStockTile = new KpiTile("Stock bajo",
            SwingStyle.WARNING, "≤ stock mínimo");
    private final KpiTile alertsTile = new KpiTile("Alertas activas",
            SwingStyle.DANGER, "requieren reposición");

    /** Builds the inventory screen. */
    public InventarioView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        add(SwingStyle.pageHeader("Inventario",
                "Existencias, movimientos y alertas de stock."),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, SwingStyle.GAP));
        body.setOpaque(false);
        body.add(kpiRow(), BorderLayout.NORTH);
        body.add(productsCard(), BorderLayout.CENTER);
        if (usuario.getRole() != Role.AUDITOR) {
            // SOUTH keeps the natural height of the movement card.
            body.add(movementCard(), BorderLayout.SOUTH);
        }
        add(body, BorderLayout.CENTER);

        SwingStyle.placeholder(quantity, "Cantidad");
        SwingStyle.placeholder(reason, "Motivo del movimiento");
        cargar();
        SwingStyle.apply(this);
    }

    private JPanel kpiRow() {
        JPanel row = new JPanel(new GridLayout(1, 3, SwingStyle.GAP, 0));
        row.setOpaque(false);
        row.add(totalTile);
        row.add(lowStockTile);
        row.add(alertsTile);
        return row;
    }

    private Card productsCard() {
        Card card = new Card();
        // Title on its own line and the action row below it: with six actions
        // the combined header would wrap and steal vertical space from the table.
        JPanel head = new JPanel(new BorderLayout(0, 10));
        head.setOpaque(false);
        head.add(SwingStyle.sectionTitle("Existencias"), BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        actions.setOpaque(false);
        if (usuario.getRole() == Role.ADMINISTRADOR) {
            JButton newProduct = SwingStyle.primaryButton("Nuevo producto");
            newProduct.addActionListener(event -> crearProducto());
            actions.add(newProduct);
            JButton newCategory = SwingStyle.secondaryButton("Nueva categoría");
            newCategory.addActionListener(event -> crearCategoria());
            actions.add(newCategory);
            JButton editProduct = SwingStyle.secondaryButton("Editar");
            editProduct.addActionListener(event -> editarProducto());
            actions.add(editProduct);
            JButton toggleProduct = SwingStyle.secondaryButton("Activar / baja");
            toggleProduct.addActionListener(event -> cambiarEstadoProducto());
            actions.add(toggleProduct);
        }
        JButton alerts = SwingStyle.secondaryButton("Ver alertas");
        alerts.addActionListener(event -> mostrarAlertas());
        actions.add(alerts);
        JButton refresh = SwingStyle.secondaryButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        actions.add(refresh);
        head.add(actions, BorderLayout.CENTER);

        card.add(head, BorderLayout.NORTH);
        card.add(SwingStyle.scroll(table), BorderLayout.CENTER);
        table.getColumnModel().getColumn(7).setCellRenderer(SwingStyle.statusRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new StockRenderer());
        // Give the descriptive columns room: names and categories are the
        // primary information, identifiers can stay narrow.
        int[] widths = {40, 92, 190, 150, 60, 66, 92, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        return card;
    }

    private Card movementCard() {
        Card card = new Card();
        card.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

        // Two compact rows laid out with GridBagLayout: the field row uses the
        // full width and the actions sit on their own line, so nothing wraps
        // into a clipped second row.
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 8, 8);

        c.gridx = 0;
        content.add(SwingStyle.sectionTitle("Registrar movimiento"), c);
        c.gridx = 1;
        c.gridwidth = 7;
        c.insets = new Insets(0, 0, 8, 8);
        content.add(SwingStyle.caption(
                "Las salidas validan el stock disponible."), c);

        c.gridy = 1;
        c.gridwidth = 1;
        c.insets = new Insets(0, 0, 10, 8);
        c.gridx = 0;
        content.add(new JLabel("Producto"), c);
        c.gridx = 1;
        productChoice.setPreferredSize(new java.awt.Dimension(230, 34));
        content.add(productChoice, c);
        c.gridx = 2;
        content.add(type, c);
        c.gridx = 3;
        content.add(new JLabel("Cantidad"), c);
        c.gridx = 4;
        quantity.setPreferredSize(new java.awt.Dimension(70, 34));
        content.add(quantity, c);
        c.gridx = 5;
        content.add(new JLabel("Motivo"), c);
        c.gridx = 6;
        reason.setPreferredSize(new java.awt.Dimension(170, 34));
        content.add(reason, c);

        // Actions get their own row so they are never pushed outside the card.
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        actions.setOpaque(false);
        JButton submit = SwingStyle.primaryButton("Registrar");
        submit.addActionListener(event -> registrarMovimiento());
        actions.add(submit);
        JButton history = SwingStyle.secondaryButton("Historial");
        history.addActionListener(event -> mostrarMovimientos());
        actions.add(history);
        c.gridy = 2;
        c.gridx = 0;
        c.gridwidth = 8;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, 0);
        content.add(actions, c);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private void registrarMovimiento() {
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
        JPanel form = SwingStyle.form();
        int row = 0;
        row = SwingStyle.addField(form, row, "Categoría", category);
        row = SwingStyle.addField(form, row, "Código", code);
        row = SwingStyle.addField(form, row, "Nombre", name);
        row = SwingStyle.addField(form, row, "Unidad", unit);
        row = SwingStyle.addField(form, row, "Stock mínimo", minimum);
        row = SwingStyle.addField(form, row, "Precio unitario", price);
        SwingStyle.addField(form, row, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Nuevo producto", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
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
        JPanel form = SwingStyle.form();
        int row = 0;
        row = SwingStyle.addField(form, row, "Categoría", category);
        row = SwingStyle.addField(form, row, "Código", code);
        row = SwingStyle.addField(form, row, "Nombre", name);
        row = SwingStyle.addField(form, row, "Unidad", unit);
        row = SwingStyle.addField(form, row, "Stock mínimo", minimum);
        row = SwingStyle.addField(form, row, "Precio unitario", price);
        SwingStyle.addField(form, row, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar producto", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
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
                "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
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
        JPanel form = SwingStyle.form();
        int row = SwingStyle.addField(form, 0, "Nombre", name);
        SwingStyle.addField(form, row, "Descripción", description);
        if (JOptionPane.showConfirmDialog(this, form,
                "Nueva categoría", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.crearCategoria(usuario, name.getText(), description.getText());
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Categoría", JOptionPane.WARNING_MESSAGE);
        }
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
            mostrarTabla("Movimientos del producto", new String[] {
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
            mostrarTabla("Alertas activas de stock", new String[] {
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
        results.setAutoCreateRowSorter(true);
        JScrollPane pane = new JScrollPane(results);
        pane.setPreferredSize(new java.awt.Dimension(720, 320));
        JPanel container = new JPanel(new BorderLayout(0, 8));
        container.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        container.add(SwingStyle.caption(rows.size() + " registro(s)"), BorderLayout.NORTH);
        container.add(pane, BorderLayout.CENTER);
        SwingStyle.apply(container);
        JOptionPane.showMessageDialog(this, container, title,
                JOptionPane.PLAIN_MESSAGE);
    }

    private void cargar() {
        try {
            tableModel.setRowCount(0);
            productChoice.removeAllItems();
            productsById.clear();
            int active = 0;
            int low = 0;
            for (Producto product : controller.productos(usuario)) {
                productsById.put(product.id(), product);
                tableModel.addRow(new Object[] {
                        product.id(), product.codigo(), product.nombre(), product.categoria(),
                        product.stockActual(), product.stockMinimo(), product.precio(), product.estado()
                });
                if ("ACTIVO".equals(product.estado())) {
                    active++;
                    if (product.stockActual() <= product.stockMinimo()) {
                        low++;
                    }
                    productChoice.addItem(new ProductChoice(product.id(),
                            product.codigo() + " - " + product.nombre()));
                }
            }
            totalTile.setValue(Integer.toString(active));
            lowStockTile.setValue(Integer.toString(low));
            lowStockTile.setHint(low == 0 ? "sin alertas de stock" : "productos por reponer");
            // «Alertas activas» reflects the alerts actually generated by CU-19
            // (RN-10), not the count of products at their minimum: a product may
            // sit at the threshold without an active alert once it was attended.
            alertsTile.setValue(Integer.toString(controller.alertasActivas(usuario).size()));
        } catch (SQLException | SecurityException exception) {
            mostrarErrorConexion();
        }
    }

    private void mostrarErrorConexion() {
        JOptionPane.showMessageDialog(this,
                "No fue posible consultar MySQL. Revise la conexión e intente nuevamente.",
                "Error de conexión", JOptionPane.ERROR_MESSAGE);
    }

    /** Colors the stock cell red when it is at or below the minimum. */
    private static final class StockRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table,
                Object value, boolean selected, boolean focused, int row, int column) {
            java.awt.Component component = super.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            Object minimum = table.getModel().getValueAt(
                    table.convertRowIndexToModel(row), 5);
            int stock = value instanceof Number number ? number.intValue() : 0;
            int min = minimum instanceof Number number ? number.intValue() : 0;
            boolean low = stock <= min;
            // Reset font/foreground on every pass: this renderer instance is
            // reused for every row, so a leftover danger color or bold font from
            // a previous "low" cell would otherwise bleed into later cells.
            setFont(low ? SwingStyle.SMALL_BOLD : SwingStyle.BODY);
            if (!selected) {
                component.setForeground(low ? SwingStyle.DANGER : SwingStyle.TEXT);
            }
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            return component;
        }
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
}
