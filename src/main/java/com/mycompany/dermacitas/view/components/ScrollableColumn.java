package com.mycompany.dermacitas.view.components;

import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import javax.swing.JPanel;
import javax.swing.Scrollable;

/**
 * Vertical stack that always fits the width of its scroll viewport.
 *
 * <p>
 * Plain panels are not {@link Scrollable}, so a {@code JScrollPane} sizes
 * them to their preferred width. When that width exceeds the viewport (for
 * example because a caption or a combo box is wide) the content is clipped and
 * the scrollbar overlaps it. Reporting {@code tracksViewportWidth} keeps the
 * column exactly as wide as the viewport and lets rows wrap or stretch.
 * </p>
 */
public class ScrollableColumn extends JPanel implements Scrollable {

    /** Creates the column with the given layout manager. */
    public ScrollableColumn(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation,
            int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation,
            int direction) {
        return Math.max(visibleRect.height - 32, 16);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
