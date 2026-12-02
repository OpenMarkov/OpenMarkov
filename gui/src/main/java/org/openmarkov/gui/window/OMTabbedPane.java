package org.openmarkov.gui.window;

import org.openmarkov.java.staticAnalysis.SubstitutesClass;

import javax.swing.JTabbedPane;

/**
 * A tabbed pane that shows its tabs in a single row, which scrolls when they do not fit. OpenMarkov creates it in
 * place of {@link JTabbedPane}.
 */
@SubstitutesClass(value = JTabbedPane.class, includesInheritance = true)
public class OMTabbedPane extends JTabbedPane {
    
    public OMTabbedPane() {
        super();
        setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
    }
    
}