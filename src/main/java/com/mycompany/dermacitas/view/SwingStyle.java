package com.mycompany.dermacitas.view;

import com.toedter.calendar.JDateChooser;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

/**
 * Single source of truth for the DermaCitas visual language: palette,
 * typography, spacing, FlatLaf defaults and reusable styled controls.
 *
 * <p>
 * Every screen composes these helpers so the application keeps a
 * consistent modern look (RF-02, RNF-08, RNF-10) without duplicating
 * presentation code.
 * </p>
 */
public final class SwingStyle {

    /* ------------------------------------------------------------------ */
    /* Palette */
    /* ------------------------------------------------------------------ */

    /** Primary brand color used for headers, primary actions and charts. */
    public static final Color BRAND = new Color(15, 118, 110);
    /** Darker brand tone for pressed states and strong headings. */
    public static final Color BRAND_DARK = new Color(13, 94, 88);
    /** Very light brand tint for selected navigation items and chips. */
    public static final Color BRAND_SOFT = new Color(224, 244, 241);
    /** Secondary accent used in highlights and data series. */
    public static final Color ACCENT = new Color(14, 165, 233);

    /** Card / dialog surface. */
    public static final Color SURFACE = Color.WHITE;
    /** Application background behind cards. */
    public static final Color BACKGROUND = new Color(244, 247, 249);
    /** Hairline separators and control borders. */
    public static final Color BORDER = new Color(226, 232, 240);
    /** Primary text color. */
    public static final Color TEXT = new Color(30, 41, 59);
    /** Secondary text color for captions and hints. */
    public static final Color TEXT_MUTED = new Color(100, 116, 139);
    /** Sidebar / header neutral surface. */
    public static final Color NEUTRAL_SURFACE = new Color(250, 252, 253);

    /** Semantic colors for positive states (activo, atendida, entrada). */
    public static final Color SUCCESS = new Color(21, 128, 61);
    public static final Color SUCCESS_BG = new Color(220, 252, 231);
    /** Semantic colors for warnings and pending states. */
    public static final Color WARNING = new Color(180, 83, 9);
    public static final Color WARNING_BG = new Color(254, 243, 199);
    /** Semantic colors for cancellations, errors and stock alerts. */
    public static final Color DANGER = new Color(185, 28, 28);
    public static final Color DANGER_BG = new Color(254, 226, 226);
    /** Semantic colors for informational states (programada). */
    public static final Color INFO = new Color(29, 78, 216);
    public static final Color INFO_BG = new Color(219, 234, 254);
    /** Neutral pill for inactive records. */
    public static final Color NEUTRAL_PILL_BG = new Color(241, 245, 249);

    /** Chart series palette, aligned with the application palette. */
    public static final Color[] CHART_PALETTE = {
            BRAND,
            new Color(14, 165, 233),
            new Color(245, 158, 11),
            new Color(139, 92, 246),
            new Color(16, 185, 129),
            new Color(239, 68, 68),
            new Color(100, 116, 139),
            new Color(236, 72, 153)
    };

    /* ------------------------------------------------------------------ */
    /* Spacing and typography */
    /* ------------------------------------------------------------------ */

    /** Minimum page padding enforced across all screens. */
    public static final int PAGE_PADDING = 20;
    /** Vertical rhythm unit used between stacked sections. */
    public static final int GAP = 16;

    private static final String FONT_FAMILY = resolveFontFamily();

    /** Large screen heading. */
    public static final Font H1 = new Font(FONT_FAMILY, Font.BOLD, 24);
    /** Section / card heading. */
    public static final Font H2 = new Font(FONT_FAMILY, Font.BOLD, 17);
    /** Field group heading. */
    public static final Font H3 = new Font(FONT_FAMILY, Font.BOLD, 14);
    /** Body text. */
    public static final Font BODY = new Font(FONT_FAMILY, Font.PLAIN, 14);
    /** Field labels and captions. */
    public static final Font SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    /** Bold small text (table headers, badges, field labels). */
    public static final Font SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);

    private SwingStyle() {
    }

    private static String resolveFontFamily() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getAvailableFontFamilyNames()));
        for (String candidate : new String[] {
                "Inter", "Segoe UI", "SF Pro Text", "Roboto", "Noto Sans",
                "Ubuntu", "Cantarell", "DejaVu Sans", "SansSerif" }) {
            if (available.contains(candidate)) {
                return candidate;
            }
        }
        return "SansSerif";
    }

    /* ------------------------------------------------------------------ */
    /* FlatLaf configuration */
    /* ------------------------------------------------------------------ */

    /** Configures FlatLaf defaults used by the application (modern L&F). */
    public static void configureDefaults() {
        UIManager.put("defaultFont", BODY);

        // Global shape and focus.
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", BRAND);
        UIManager.put("Component.accentColor", BRAND);
        UIManager.put("Component.borderColor", BORDER);
        UIManager.put("Component.disabledBorderColor", new Color(232, 236, 241));
        UIManager.put("Component.focusedBorderColor", BRAND);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.arrowType", "chevron");
        UIManager.put("Component.focusInsets", new Insets(0, 0, 0, 0));

        // Buttons.
        UIManager.put("Button.margin", new Insets(8, 16, 8, 16));
        UIManager.put("Button.minimumWidth", 0);
        UIManager.put("Button.default.background", BRAND);
        UIManager.put("Button.default.foreground", Color.WHITE);
        UIManager.put("Button.default.hoverBackground", BRAND_DARK);
        UIManager.put("Button.default.pressedBackground", BRAND_DARK);
        UIManager.put("Button.default.borderColor", BRAND);

        // Text inputs.
        UIManager.put("TextField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("PasswordField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("FormattedTextField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("TextComponent.placeholderForeground", new Color(148, 163, 184));
        UIManager.put("ComboBox.padding", new Insets(4, 8, 4, 8));
        UIManager.put("ComboBox.background", SURFACE);

        // Panels, dialogs and tooltips.
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("ToolTip.background", new Color(30, 41, 59));
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));

        // Tabs.
        UIManager.put("TabbedPane.showTabSeparators", false);
        UIManager.put("TabbedPane.tabHeight", 38);
        UIManager.put("TabbedPane.tabSelectionHeight", 3);
        UIManager.put("TabbedPane.underlineColor", BRAND);
        UIManager.put("TabbedPane.selectedBackground", SURFACE);
        UIManager.put("TabbedPane.hoverColor", BRAND_SOFT);
        UIManager.put("TabbedPane.tabAreaInsets", new Insets(6, 0, 0, 0));
        UIManager.put("TabbedPane.contentSeparatorHeight", 1);

        // Tables.
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.alternateRowColor", new Color(249, 251, 252));
        UIManager.put("Table.selectionBackground", new Color(209, 240, 236));
        UIManager.put("Table.selectionForeground", new Color(15, 60, 56));
        UIManager.put("Table.gridColor", new Color(236, 241, 245));
        UIManager.put("TableHeader.height", 40);
        UIManager.put("TableHeader.background", new Color(248, 250, 252));
        UIManager.put("TableHeader.foreground", TEXT_MUTED);
        UIManager.put("TableHeader.separatorColor", BORDER);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDER);

        // Scrollbars.
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.track", BACKGROUND);
        UIManager.put("ScrollBar.thumb", new Color(203, 213, 225));
        // Never replace ScrollPane.border: an empty border makes the scroll pane
        // non-opaque, which renders the table column header invisible. Screens
        // remove the inset explicitly through SwingStyle.scroll(...).
        UIManager.put("ScrollPane.background", BACKGROUND);
        UIManager.put("Viewport.background", SURFACE);

        // Menus, spinners and calendars.
        UIManager.put("PopupMenu.borderColor", BORDER);
        UIManager.put("Spinner.arrowButtonSize", new Dimension(18, 12));
        UIManager.put("TitlePane.unifiedBackground", true);
    }

    /* ------------------------------------------------------------------ */
    /* Screen scaffolding */
    /* ------------------------------------------------------------------ */

    /** Applies consistent spacing, typography and table behavior to a screen. */
    public static void apply(Component root) {
        if (root instanceof JPanel panel) {
            if (panel.getBorder() == null) {
                panel.setBorder(BorderFactory.createEmptyBorder(
                        PAGE_PADDING, PAGE_PADDING, PAGE_PADDING, PAGE_PADDING));
            }
            panel.setBackground(BACKGROUND);
        }
        applyRecursively(root);
    }

    /** Builds a screen header with a strong title and a muted subtitle. */
    public static JPanel pageHeader(String title, String subtitle) {
        JPanel header = new JPanel(new GridBagLayout());
        header.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        JLabel heading = new JLabel(title);
        heading.setFont(H1);
        heading.setForeground(TEXT);
        header.add(heading, c);
        int height = heading.getPreferredSize().height;
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel caption = new JLabel(subtitle);
            caption.setFont(SMALL);
            caption.setForeground(TEXT_MUTED);
            c.gridy = 1;
            c.insets = new Insets(4, 0, 0, 0);
            header.add(caption, c);
            height += 4 + caption.getPreferredSize().height;
        }
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, GAP, 0));
        // North regions are given the full page width: lock the height so
        // GridBagLayout does not inflate the header to a square block.
        header.setPreferredSize(new Dimension(0, height + GAP));
        return header;
    }

    /** Styles a screen heading with the shared title hierarchy. */
    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(H1);
        label.setForeground(TEXT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        return label;
    }

    /** Styles a section heading used inside cards. */
    public static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(H2);
        label.setForeground(TEXT);
        return label;
    }

    /** Styles muted helper text. */
    public static JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL);
        label.setForeground(TEXT_MUTED);
        return label;
    }

    /**
     * Muted helper text that wraps at the given width.
     *
     * <p>Use it inside narrow columns (side cards): a plain label reports the
     * full text width as its preferred size and would widen the container.</p>
     */
    public static JLabel captionBlock(String text, int width) {
        // Swing's HTML engine ignores CSS widths but honors the div width
        // attribute, which is what forces the line wrap.
        JLabel label = new JLabel("<html><div width='" + width + "'>"
                + text + "</div></html>");
        label.setFont(SMALL);
        label.setForeground(TEXT_MUTED);
        return label;
    }

    /** Wraps content in a rounded surface card with consistent padding. */
    public static com.mycompany.dermacitas.view.components.Card card(JComponent content) {
        com.mycompany.dermacitas.view.components.Card card = new com.mycompany.dermacitas.view.components.Card();
        card.add(content, java.awt.BorderLayout.CENTER);
        return card;
    }

    /** Builds a card with a section title and an optional action row. */
    public static com.mycompany.dermacitas.view.components.Card titledCard(
            String title, JComponent content, JComponent actions) {
        com.mycompany.dermacitas.view.components.Card card = new com.mycompany.dermacitas.view.components.Card();
        JPanel head = new JPanel(new java.awt.BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(sectionTitle(title), java.awt.BorderLayout.WEST);
        if (actions != null) {
            head.add(actions, java.awt.BorderLayout.EAST);
        }
        card.add(head, java.awt.BorderLayout.NORTH);
        card.add(content, java.awt.BorderLayout.CENTER);
        return card;
    }

    /** Builds a transparent toolbar row with left-aligned controls. */
    public static JPanel toolbar() {
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        toolbar.setOpaque(false);
        return toolbar;
    }

    /**
     * Wraps tab content so it lines up with the tab strip.
     *
     * <p>FlatLaf insets the tab strip from the pane edges; without this pad the
     * content card would extend past the tabs on the left and right.</p>
     */
    public static JPanel tabContent(JPanel content) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(true);
        wrapper.setBackground(BACKGROUND);
        wrapper.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        wrapper.add(content, BorderLayout.CENTER);
        return wrapper;
    }

    /** Creates a subtle horizontal divider. */
    public static JComponent divider() {
        JPanel line = new JPanel();
        line.setOpaque(true);
        line.setBackground(BORDER);
        line.setPreferredSize(new Dimension(0, 1));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return line;
    }

    /** Vertical spacer used to align sections. */
    public static Component strut(int height) {
        return Box.createVerticalStrut(height);
    }

    /** Friendly empty-state panel shown when a query returns no rows. */
    public static JPanel emptyState(String heading, String message) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        JLabel title = new JLabel(heading);
        title.setFont(H2);
        title.setForeground(TEXT_MUTED);
        panel.add(title, c);
        c.gridy = 1;
        c.insets = new Insets(6, 0, 0, 0);
        JLabel detail = new JLabel(message);
        detail.setFont(SMALL);
        detail.setForeground(TEXT_MUTED);
        panel.add(detail, c);
        return panel;
    }

    /* ------------------------------------------------------------------ */
    /* Buttons */
    /* ------------------------------------------------------------------ */

    /** Primary call to action. */
    public static JButton primaryButton(String text) {
        JButton button = baseButton(text);
        button.setBackground(BRAND);
        button.setForeground(Color.WHITE);
        button.putClientProperty("JButton.buttonType", "roundRect");
        return button;
    }

    /** Secondary action with a neutral surface. */
    public static JButton secondaryButton(String text) {
        JButton button = baseButton(text);
        button.setBackground(SURFACE);
        button.setForeground(TEXT);
        button.putClientProperty("JButton.buttonType", "roundRect");
        return button;
    }

    /** Destructive action styled with the danger palette. */
    public static JButton dangerButton(String text) {
        JButton button = baseButton(text);
        button.setBackground(DANGER_BG);
        button.setForeground(DANGER);
        button.putClientProperty("JButton.buttonType", "roundRect");
        return button;
    }

    /** Borderless, link-like action for dense toolbars. */
    public static JButton linkButton(String text) {
        JButton button = baseButton(text);
        button.putClientProperty("JButton.buttonType", "borderless");
        button.setForeground(BRAND);
        button.setBackground(SURFACE);
        return button;
    }

    private static JButton baseButton(String text) {
        JButton button = new JButton(text);
        button.setFont(H3);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // FlatLaf draws an outer ring on the focused button; keep keyboard
        // focus discoverable but quiet by relying on the accent border instead.
        button.setFocusPainted(false);
        button.putClientProperty("JButton.focusWidth", 0);
        button.setFocusTraversalKeysEnabled(true);
        return button;
    }

    /* ------------------------------------------------------------------ */
    /* Forms */
    /* ------------------------------------------------------------------ */

    /** Creates a two-column form container with consistent vertical rhythm. */
    public static JPanel form() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        return form;
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL_BOLD);
        label.setForeground(TEXT_MUTED);
        return label;
    }

    /** Adds a labelled field row and returns the next free row index. */
    public static int addField(JPanel form, int row, String label,
            Component field) {
        // Label and field share the row height so the field stretches across
        // the remaining width; stacking them in separate rows would make each
        // field report a full-width preferred size inside scroll containers.
        JLabel text = fieldLabel(label);

        JPanel line = new JPanel(new GridBagLayout());
        line.setOpaque(false);

        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = 0;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(0, 0, 0, 16);
        line.add(text, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = 0;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.anchor = GridBagConstraints.WEST;
        line.add(field, fieldConstraints);

        GridBagConstraints rowConstraints = new GridBagConstraints();
        rowConstraints.gridx = 0;
        rowConstraints.gridy = row;
        rowConstraints.weightx = 1;
        rowConstraints.fill = GridBagConstraints.HORIZONTAL;
        rowConstraints.anchor = GridBagConstraints.WEST;
        rowConstraints.insets = new Insets(0, 0, 14, 0);
        form.add(line, rowConstraints);
        return row + 1;
    }

    /** Adds a full-width component below the last field row. */
    public static void addFullRow(JPanel form, int row, Component component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 6, 0);
        form.add(component, c);
    }

    /** Builds a right-aligned action row for dialogs and forms. */
    public static JPanel actionRow(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        row.setOpaque(false);
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    /** Gives every text field in a container a consistent placeholder style. */
    public static void placeholder(JTextField field, String text) {
        field.putClientProperty("JTextField.placeholderText", text);
    }

    /* ------------------------------------------------------------------ */
    /* Tables */
    /* ------------------------------------------------------------------ */

    /** Styles a table for readable, responsive data presentation. */
    public static void styleTable(JTable table) {
        table.setRowHeight(38);
        table.setFillsViewportHeight(true);
        // A table's preferred size grows with its row count; reporting a small
        // one keeps BorderLayout CENTER cards from being pushed out by data.
        table.setPreferredScrollableViewportSize(new Dimension(320, 220));
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setAutoCreateRowSorter(true);
        table.setBackground(SURFACE);
        table.setSelectionBackground(new Color(209, 240, 236));
        table.setSelectionForeground(new Color(15, 60, 56));
        table.setFont(BODY);
        // Body text left-aligned with the headers: the LAF default renderer
        // centers Object/Number columns, which breaks the header alignment.
        CellRenderer cells = new CellRenderer();
        table.setDefaultRenderer(Object.class, cells);
        table.setDefaultRenderer(String.class, cells);
        table.setDefaultRenderer(Number.class, cells);
        table.setDefaultRenderer(Integer.class, cells);
        table.setDefaultRenderer(Long.class, cells);
        table.setDefaultRenderer(java.math.BigDecimal.class, cells);
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(SMALL_BOLD);
        header.setForeground(TEXT_MUTED);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        HeaderRenderer headerRenderer = new HeaderRenderer();
        header.setDefaultRenderer(headerRenderer);
        // A per-column renderer is authoritative; the default one is bypassed
        // by the LAF when a column defines its own alignment.
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setHeaderRenderer(headerRenderer);
        }
    }

    /** Wraps a table in a borderless, padded scroll pane. */
    public static JScrollPane scroll(JTable table) {
        styleTable(table);
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(SURFACE);
        return pane;
    }

    /** Renders status columns as colored pills (estado, tipo, etc.). */
    public static TableCellRenderer statusRenderer() {
        return new StatusRenderer();
    }

    /** Colors a status value according to its semantic meaning. */
    public static Color statusColor(String value) {
        if (value == null) {
            return TEXT_MUTED;
        }
        return switch (value.toUpperCase()) {
            case "ACTIVO", "ASISTIDA", "ATENDIDA", "ENTRADA", "DISPONIBLE" -> SUCCESS;
            case "PROGRAMADA" -> INFO;
            case "CANCELADA", "NO_ASISTIDA", "NO_ATENDIDA", "SALIDA" -> DANGER;
            case "OCUPADO", "INACTIVO" -> TEXT_MUTED;
            default -> TEXT_MUTED;
        };
    }

    /** Soft background paired with {@link #statusColor(String)}. */
    public static Color statusBackground(String value) {
        if (value == null) {
            return NEUTRAL_PILL_BG;
        }
        return switch (value.toUpperCase()) {
            case "ACTIVO", "ASISTIDA", "ATENDIDA", "ENTRADA", "DISPONIBLE" -> SUCCESS_BG;
            case "PROGRAMADA" -> INFO_BG;
            case "CANCELADA", "NO_ASISTIDA", "NO_ATENDIDA", "SALIDA" -> DANGER_BG;
            default -> NEUTRAL_PILL_BG;
        };
    }

    /** Chart color for the given series index. */
    public static Color chartColor(int index) {
        return CHART_PALETTE[Math.floorMod(index, CHART_PALETTE.length)];
    }

    /* ------------------------------------------------------------------ */
    /* Dates */
    /* ------------------------------------------------------------------ */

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

    /* ------------------------------------------------------------------ */
    /* Recursive styling */
    /* ------------------------------------------------------------------ */

    private static void applyRecursively(Component component) {
        if (component instanceof JButton button) {
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else if (component instanceof JTable table) {
            styleTable(table);
        } else if (component instanceof JLabel label
                && label.getFont().getSize() < SMALL.getSize()) {
            label.setFont(SMALL);
        } else if (component instanceof JScrollPane scrollPane) {
            scrollPane.setOpaque(true);
            scrollPane.putClientProperty("JScrollPane.style", "plain");
        } else if (component instanceof JTextField field
                && field.getFont() != BODY) {
            field.setFont(BODY);
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                applyRecursively(child);
            }
        }
    }

    /** Table header renderer with padded, muted, bold captions. */
    private static final class HeaderRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel();

        private HeaderRenderer() {
            label.setFont(SMALL_BOLD);
            label.setForeground(TEXT_MUTED);
            label.setBackground(new Color(248, 250, 252));
            label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            label.setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            // A plain label (not DefaultTableCellRenderer) keeps the alignment:
            // the default implementation re-applies the column alignment after
            // any setter call, which forced centered headers under FlatLaf.
            label.setText(value == null ? "" : value.toString());
            label.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            return label;
        }
    }

    /** Table body renderer with padded, left-aligned text and zebra rows. */
    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            label.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            if (!selected) {
                label.setBackground(row % 2 == 0 ? SURFACE
                        : new Color(249, 251, 252));
                label.setForeground(TEXT);
            }
            label.setOpaque(true);
            return label;
        }
    }

    /** Renders a status cell as a rounded pill with semantic colors. */
    private static final class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
            cell.setOpaque(true);
            cell.setBackground(selected
                    ? table.getSelectionBackground()
                    : (row % 2 == 0 ? SURFACE : new Color(249, 251, 252)));
            cell.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            String text = value == null ? "" : value.toString();
            cell.add(new com.mycompany.dermacitas.view.components.Badge(
                    text, statusColor(text), statusBackground(text)));
            return cell;
        }
    }
}
