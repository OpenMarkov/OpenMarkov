package org.openmarkov.gui.dialog.common;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import java.awt.Window;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Modal dialog that shows a message and one button per option. Pressing a button closes the dialog and makes
 * {@link #request()} return its option; pressing ESC or closing the window closes it without an option.
 *
 * @param <Option> the type of the options
 */
public final class OptionDialog<Option extends OptionDialog.ToOptionsDialog> extends BottomPanelButtonDialog {
    
    /**
     * An option of an {@link OptionDialog}; {@link #buttonText()} is the text of its button.
     */
    interface ToOptionsDialog {
        public default String buttonText() {
            return this.toString();
        }
    }
    
    Optional<Option> selectedOption = Optional.empty();
    
    /**
     * Creates a dialog with one button for each constant of {@code enumClass}, in declaration order.
     */
    public <T extends Enum<T> & ToOptionsDialog> OptionDialog(Window parent, String title, String message, @NotNull Class<? extends T> enumClass) {
        T[] values;
        try {
            values = (T[]) enumClass.getMethod("values").invoke(null);
        } catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            throw new UnreachableException(e);
        }
        this(parent, title, message, (Option[]) values);
    }
    
    public OptionDialog(Window parent, String title, String message, @NotNull Option @NotNull [] items) {
        this(parent, title, message, List.of(items));
    }
    
    public OptionDialog(Window parent, String title, String message, @NotNull Stream<@NotNull Option> items) {
        this(parent, title, message, items::iterator);
    }
    
    /**
     * Creates a dialog titled {@code title} that shows {@code message} and one button per item, in order. Each
     * button can also be pressed with the key of the first letter of its text, unless a later button starts with
     * the same letter.
     */
    public OptionDialog(Window parent, String title, String message, @NotNull Iterable<@NotNull Option> items) {
        super(parent);
        this.setModal(true);
        this.setTitle(title);
        this.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        for (var item : items) {
            JButton itemButton = new JButton(item.buttonText());
            itemButton.addActionListener(_ -> {
                this.selectedOption = Optional.of(item);
                this.dispose();
            });
            this.addButtonToButtonsPanel(itemButton);
        }
        var buttons = new ArrayList<>(
                ComponentUtilities.findComponents(OptionDialog.this, JButton.class, _ -> true).toList());
        Collections.reverse(buttons);
        ComponentUtilities.assignButtonsToKeys((JComponent) this.getContentPane(), buttons, _ -> {
            this.selectedOption = Optional.empty();
            this.dispose();
        });
        this.getComponentsPanel().add(new JLabel(message));
        this.pack();
    }
    
    /**
     * Shows the dialog and waits until it closes.
     *
     * @return the option chosen, or {@code null} if the dialog was closed without choosing one
     */
    public @Nullable Option request() {
        this.selectedOption = Optional.empty();
        ComponentUtilities.showDialog(this);
        return this.selectedOption.orElse(null);
    }
    
    /**
     * Shows the dialog and waits until it closes.
     *
     * @return the option chosen, or {@code defaultOnClose} if the dialog was closed without choosing one
     */
    public @NotNull Option request(@NotNull Option defaultOnClose) {
        this.selectedOption = Optional.empty();
        ComponentUtilities.showDialog(this);
        return this.selectedOption.orElse(defaultOnClose);
    }
    
}