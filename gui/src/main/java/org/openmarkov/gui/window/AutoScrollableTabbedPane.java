package org.openmarkov.gui.window;

import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import java.awt.Component;
import java.awt.Dimension;

/**
 * A wrapper of an {@link OMTabbedPane} that puts the component of each tab inside a scroll pane, unless it is one
 * already. The methods that return or look for the component of a tab work with the component inside the scroll pane.
 */
public class AutoScrollableTabbedPane {
    
    private final OMTabbedPane jTabbedPane;
    
    public AutoScrollableTabbedPane(OMTabbedPane jTabbedPane) {
        this.jTabbedPane = jTabbedPane;
    }
    
    public JTabbedPane getjTabbedPane() {
        return this.jTabbedPane;
    }
    
    public Dimension getSize() {
        return this.jTabbedPane.getSize();
    }
    
    /**
     * Returns the component of the selected tab, without its scroll pane, or {@code null} if no tab is selected.
     */
    public Component getSelectedComponent() {
        return AutoScrollableTabbedPane.unwrapIfNeccesary(jTabbedPane.getSelectedComponent());
    }

    /**
     * Adds a tab titled {@code uniqueTitle} that shows {@code component} inside a scroll pane, or {@code component}
     * itself if it is a scroll pane.
     */
    public void addTab(String uniqueTitle, Component component) {
        this.jTabbedPane.addTab(uniqueTitle, AutoScrollableTabbedPane.wrapIfNeccesary(component));
    }
    
    public int getTabCount() {
        return this.jTabbedPane.getTabCount();
    }
    
    public void setTabComponentAt(int i, Component component) {
        this.jTabbedPane.setTabComponentAt(i, component);
    }
    
    public Component getTabComponentAt(int i) {
        return this.jTabbedPane.getTabComponentAt(i);
    }
    
    public int indexOfTabComponent(Component tabComponent) {
        return this.jTabbedPane.indexOfTabComponent(tabComponent);
    }
    
    public void setSelectedIndex(int tabIndex) {
        this.jTabbedPane.setSelectedIndex(tabIndex);
    }
    
    public int getSelectedIndex() {
        return this.jTabbedPane.getSelectedIndex();
    }
    
    /**
     * Selects the tab that shows {@code component}; if no tab shows it, no tab is left selected.
     */
    public void setSelectedComponent(Component component) {
        this.jTabbedPane.setSelectedIndex(this.indexOfComponent(component));
    }

    /**
     * Returns the index of the tab that shows {@code component}, directly or inside the scroll pane of the tab, or -1
     * if no tab shows it.
     */
    public int indexOfComponent(Component component) {
        for (int tabIndex = 0; tabIndex < this.jTabbedPane.getTabCount(); tabIndex++) {
            Component componentAt = this.jTabbedPane.getComponentAt(tabIndex);
            if(componentAt==component || AutoScrollableTabbedPane.unwrapIfNeccesary(componentAt) == component) {
                return tabIndex;
            }
        }
        return -1;
    }
    
    /**
     * Returns the component of the tab at {@code tabIndex}, without its scroll pane.
     */
    public Component getComponentAt(int tabIndex) {
        return AutoScrollableTabbedPane.unwrapIfNeccesary(this.jTabbedPane.getComponentAt(tabIndex));
    }

    /**
     * Removes the tab that shows {@code component}; does nothing if no tab shows it.
     */
    public void remove(Component component) {
        int index = this.indexOfComponent(component);
        if(index==-1){
            return;
        }
        this.jTabbedPane.remove(this.jTabbedPane.getComponentAt(index));
    }
    
    /**
     * Returns the view of {@code component} if it is a scroll pane, and {@code component} otherwise.
     */
    public static Component unwrapIfNeccesary(Component component) {
        if (component instanceof JScrollPane scrollPane) {
            return scrollPane.getViewport().getView();
        }
        return component;
    }
    
    /**
     * Returns {@code component} if it is a scroll pane, and a new scroll pane that shows it otherwise.
     */
    public static Component wrapIfNeccesary(Component component) {
        if (component instanceof JScrollPane scrollPane) {
            return scrollPane;
        }
        return new JScrollPane(component);
    }

}