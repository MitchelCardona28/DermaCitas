package com.mycompany.dermacitas.view.components;

import com.mycompany.dermacitas.view.SwingStyle;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Metric tile used on the dashboard (Fig. 21) and audit summaries.
 *
 * <p>
 * Shows a muted caption, a large value and an optional semantic chip. The
 * left accent bar lets each metric carry its own color identity.
 * </p>
 */
public class KpiTile extends Card {

    private final Color accent;
    private final JLabel valueLabel = new JLabel("—");
    private final JLabel hintLabel = new JLabel(" ");

    /**
     * Creates a KPI tile (e.g. {@code "Citas de hoy"}) in the given accent color.
     */
    public KpiTile(String caption, Color accent, String hint) {
        super(SwingStyle.SURFACE, 14, true);
        this.accent = accent;
        // Compact padding: the dashboard shows several tiles above the content,
        // so each one must stay short to leave room for tables and charts. The
        // left padding also reserves the space of the accent stripe.
        setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 26, 14, 18));

        JPanel column = new JPanel(new GridBagLayout());
        column.setOpaque(false);

        JLabel captionLabel = new JLabel(caption.toUpperCase());
        captionLabel.setFont(SwingStyle.SMALL_BOLD);
        captionLabel.setForeground(SwingStyle.TEXT_MUTED);

        valueLabel.setFont(SwingStyle.H1.deriveFont(26f));
        valueLabel.setForeground(SwingStyle.TEXT);

        hintLabel.setFont(SwingStyle.SMALL);
        hintLabel.setForeground(SwingStyle.TEXT_MUTED);
        hintLabel.setText(hint);

        // Top-left alignment with the remaining vertical space below the text,
        // so tiles of different heights keep their labels aligned.
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        column.add(captionLabel, c);
        c.gridy = 1;
        c.insets = new Insets(6, 0, 4, 0);
        column.add(valueLabel, c);
        c.gridy = 2;
        c.weighty = 1;
        c.insets = new Insets(0, 0, 0, 0);
        column.add(hintLabel, c);

        add(column, BorderLayout.CENTER);
    }

    /**
     * Draws the semantic accent stripe. It is painted by the card itself so it
     * always spans the full tile height, even when the layout stretches it.
     */
    @Override
    protected void paintComponent(java.awt.Graphics graphics) {
        super.paintComponent(graphics);
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(accent);
            int inset = 12;
            g2.fillRoundRect(0, inset, 5, getHeight() - inset * 2, 5, 5);
        } finally {
            g2.dispose();
        }
    }

    /** Updates the main metric value. */
    public void setValue(String value) {
        valueLabel.setText(value);
    }

    /** Updates the caption below the metric. */
    public void setHint(String hint) {
        hintLabel.setText(hint);
    }
}
