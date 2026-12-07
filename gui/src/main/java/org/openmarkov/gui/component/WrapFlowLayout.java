package org.openmarkov.gui.component;

import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.io.Serial;

/**
 * A {@link FlowLayout} whose preferred height counts every line its components wrap into at the width of the
 * container, so that a parent that respects the preferred height shows them all.
 *
 * @author Manuel Arias
 */
public class WrapFlowLayout extends FlowLayout {
    @Serial
    private static final long serialVersionUID = 1L;
    /** Preferred height last given to the container, to lay out its parent again only when it changes. */
    private int lastPreferredHeight = -1;

    @Override public Dimension preferredLayoutSize(Container target) {
        return this.layoutSize(target, true);
    }

    @Override public Dimension minimumLayoutSize(Container target) {
        return this.layoutSize(target, false);
    }

    @Override public void layoutContainer(Container target) {
        int preferredHeight = this.preferredLayoutSize(target).height;
        if (target.getWidth() > 0 && preferredHeight != this.lastPreferredHeight) {
            this.lastPreferredHeight = preferredHeight;
            if (preferredHeight != target.getHeight()) {
                SwingUtilities.invokeLater(target::revalidate);
            }
        }
        super.layoutContainer(target);
    }

    /** Size of the lines the visible components of {@code target} take at its current width. */
    private Dimension layoutSize(Container target, boolean preferred) {
        synchronized (target.getTreeLock()) {
            int targetWidth = target.getWidth() > 0 ? target.getWidth() : Integer.MAX_VALUE;
            Insets insets = target.getInsets();
            int horizontalMargins = insets.left + insets.right + 2 * this.getHgap();
            int maxLineWidth = targetWidth == Integer.MAX_VALUE ? Integer.MAX_VALUE : targetWidth - horizontalMargins;
            Dimension size = new Dimension(0, 0);
            int lineWidth = 0;
            int lineHeight = 0;
            for (Component component : target.getComponents()) {
                if (!component.isVisible()) {
                    continue;
                }
                Dimension componentSize = preferred ? component.getPreferredSize() : component.getMinimumSize();
                if (lineWidth > 0 && lineWidth + this.getHgap() + componentSize.width > maxLineWidth) {
                    addLine(size, lineWidth, lineHeight);
                    lineWidth = 0;
                    lineHeight = 0;
                }
                lineWidth += (lineWidth > 0 ? this.getHgap() : 0) + componentSize.width;
                lineHeight = Math.max(lineHeight, componentSize.height);
            }
            addLine(size, lineWidth, lineHeight);
            size.width += horizontalMargins;
            size.height += insets.top + insets.bottom + 2 * this.getVgap();
            return size;
        }
    }

    /** Adds to {@code size} a line of the given width and height, below the lines it already holds. */
    private void addLine(Dimension size, int lineWidth, int lineHeight) {
        if (lineWidth == 0) {
            return;
        }
        size.width = Math.max(size.width, lineWidth);
        if (size.height > 0) {
            size.height += this.getVgap();
        }
        size.height += lineHeight;
    }
}
