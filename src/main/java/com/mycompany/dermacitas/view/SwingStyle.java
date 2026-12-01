package com.mycompany.dermacitas.view;

import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.JTableHeader;
import com.toedter.calendar.JDateChooser;

/** Shared presentation settings for Swing screens and reusable controls. */
public final class SwingStyle {
    private static final int PAGE_PADDING = 16;
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font LABEL_FONT = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 22);

    private SwingStyle() {
    }

    /** Configures FlatLaf defaults used by the application. */
    public static void configureDefaults() {
        UIManager.put("defaultFont", BODY_FONT);
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.focusWidth", 2);
        UIManager.put("Button.margin", new java.awt.Insets(8, 14, 8, 14));
        UIManager.put("TabbedPane.showTabSeparators", true);
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 1));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.alternateRowColor", new java.awt.Color(246, 248, 251));
        UIManager.put("Table.selectionBackground", new java.awt.Color(215, 232, 247));
        UIManager.put("Table.selectionForeground", new java.awt.Color(31, 55, 75));
        UIManager.put("Table.gridColor", new java.awt.Color(230, 234, 239));
        UIManager.put("TableHeader.height", 38);
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
    }

    /** Applies consistent spacing, typography, and table behavior to a screen. */
    public static void apply(Component root) {
        if (root instanceof JPanel panel) {
            Border padding = BorderFactory.createEmptyBorder(
                    PAGE_PADDING, PAGE_PADDING, PAGE_PADDING, PAGE_PADDING);
            panel.setBorder(padding);
        }
        applyRecursively(root);
    }

    /** Styles a screen heading with the shared title hierarchy. */
    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE_FONT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        return label;
    }

    /** Styles a table for readable, responsive data presentation. */
    public static void styleTable(JTable table) {
        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new java.awt.Dimension(0, 1));
        table.setAutoCreateRowSorter(true);
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(header.getFont().deriveFont(Font.BOLD));
    }

    /** Sets the placeholder rendered by FlatLaf when a text field is empty. */
    public static void placeholder(JTextField field, String text) {
        field.putClientProperty("JTextField.placeholderText", text);
    }

    /** Creates a date chooser using the screen's ISO date format. */
    public static JDateChooser dateChooser(LocalDate initialDate) {
        JDateChooser chooser = new JDateChooser();
        chooser.setDateFormatString("yyyy-MM-dd");
        chooser.setDate(Date.from(initialDate.atStartOfDay(ZoneId.systemDefault())
                .toInstant()));
        return chooser;
    }

    /** Converts a selected date to a local date, rejecting an empty selection. */
    public static LocalDate selectedDate(JDateChooser chooser) {
        Date selected = chooser.getDate();
        if (selected == null) {
            throw new IllegalArgumentException("Seleccione una fecha.");
        }
        return selected.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static void applyRecursively(Component component) {
        if (component instanceof JButton button) {
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.setFocusPainted(false);
        } else if (component instanceof JTable table) {
            styleTable(table);
        } else if (component instanceof JLabel label
                && label.getFont().getSize() < LABEL_FONT.getSize()) {
            label.setFont(LABEL_FONT);
        } else if (component instanceof JScrollPane scrollPane) {
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                applyRecursively(child);
            }
        }
    }
}
