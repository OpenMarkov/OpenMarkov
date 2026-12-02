package org.openmarkov.gui.commonComponents;

import javax.swing.*;
import java.awt.*;
import java.util.function.Function;

/**
 * A renderer for the entries of a list or a combo box that shows, for each value, the text a function
 * gives for it. A null value is shown as an empty label.
 *
 * @param <T> type of the values shown
 */
public class JComboBoxFunctionRender<T> extends DefaultListCellRenderer {
    
    private final Function<T, String> mapper;
    
    public JComboBoxFunctionRender(Function<T, String> mapper) {
        this.mapper = mapper;
    }


    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value,
                                                  int index, boolean isSelected,
                                                  boolean cellHasFocus) {
        super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
        if(value == null) {
            return new JLabel();
        }
        this.setText(this.mapper.apply((T) value));
        return this;
    }
    
    
}
