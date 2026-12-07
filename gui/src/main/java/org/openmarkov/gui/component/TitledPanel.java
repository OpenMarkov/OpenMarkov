package org.openmarkov.gui.component;

import javax.swing.JPanel;
import javax.swing.border.TitledBorder;
import java.awt.Dimension;
import java.io.Serial;

/**
 * A panel framed by a titled border, never preferring to be narrower than its title.
 *
 * @author Manuel Arias
 */
public class TitledPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    /** Space the border leaves at each side of the title, which its minimum size does not count. */
    private static final int TITLE_MARGIN = 5;

    public TitledPanel(String title) {
        this.setBorder(new TitledBorder(title));
    }

    @Override public Dimension getPreferredSize() {
        Dimension preferred = super.getPreferredSize();
        if (!this.isPreferredSizeSet() && this.getBorder() instanceof TitledBorder titled) {
            preferred.width = Math.max(preferred.width, titled.getMinimumSize(this).width + 2 * TITLE_MARGIN);
        }
        return preferred;
    }
}
