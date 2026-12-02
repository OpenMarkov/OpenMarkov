/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.util;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.gui.configuration.CSS;
import org.openmarkov.gui.dialog.common.DialogBase;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.java.initialization.Lazy;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Taskbar;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * This class implements various methods that are used by the rest of classes of
 * the application.
 *
 * @author jmendoza
 * @version 1.3 jrico - Added showDialog.
 * and fix warnings
 */
public final class GUIUtils {
    
    private GUIUtils() {
    }
    
    
    // ── Exception wrapper ─────────────────────────────────────────
    
    /**
     * An action of the user interface that may throw a checked exception.
     */
    @FunctionalInterface public interface UIAction {
        void execute() throws Exception;
    }
    
    /**
     * Runs the action. A checked exception it throws is wrapped in an {@link UnrecoverableException};
     * an unchecked one is thrown as it is.
     */
    public static void executeUIAction(UIAction action) {
        try {
            action.execute();
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnrecoverableException(ex);
        }
    }
    
    // ── Exception wrapper ─────────────────────────────────────────
    
    /**
     * An action of the user interface that returns a value and may throw a checked exception.
     *
     * @param <T> type of the value returned
     */
    @FunctionalInterface public interface UIRetAction<T> {
        T execute() throws Exception;
    }
    
    /**
     * Runs the action and returns its value. A checked exception it throws is wrapped in an
     * {@link UnrecoverableException}; an unchecked one is thrown as it is.
     */
    public static <T> T executeUIAction(UIRetAction<T> action) {
        try {
            return action.execute();
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnrecoverableException(ex);
        }
    }
    
    /**
     * Returns a label that shows an information sign and has {@code toolTipText} as its tooltip.
     */
    public static @NotNull JLabel generateTooltipElement(String toolTipText) {
        return generateIconTooltip("ⓘ", toolTipText);
    }
    
    /**
     * Returns a label that shows the text {@code icon} in the label font, plain, size 20, and has
     * {@code toolTipText} as its tooltip.
     */
    public static JLabel generateIconTooltip(String icon, String toolTipText) {
        var restoreDimensionsVisualTooltip = new JLabel(icon);
        Font defaultFont = UIManager.getFont("Label.font");
        restoreDimensionsVisualTooltip.setFont(defaultFont.deriveFont(Font.PLAIN, 20));
        restoreDimensionsVisualTooltip.setToolTipText(toolTipText);
        return restoreDimensionsVisualTooltip;
    }
    
    /**
     * Makes F1, pressed while {@code component} has the keyboard focus, show the help dialog. When the
     * dialog is not already visible, it is placed over the main window.
     */
    public static void addHelp(Component component, Lazy<JDialog> helpDialog) {
        Consumer<KeyEvent> pressAction = e -> {
            if (e.getKeyCode() == KeyEvent.VK_F1) {
                e.consume();
                JDialog dialog = helpDialog.get();
                boolean wasShown = dialog.isVisible();
                if (!wasShown) {
                    dialog.setLocationRelativeTo(MainGUI.INSTANCE);
                }
                dialog.setVisible(true);
            }
        };
        component.addKeyListener(new KeyListener() {
            @Override public void keyTyped(KeyEvent e) {
                pressAction.accept(e);
            }
            
            @Override public void keyPressed(KeyEvent e) {
                pressAction.accept(e);
            }
            
            @Override public void keyReleased(KeyEvent e) {
            
            }
        });
    }
    
    /**
     * Returns a help dialog that is built the first time it is asked for: a window that does not block
     * the others, titled {@code helpTitle}, that shows the HTML text {@code help} with the style sheet of
     * the help and closes with Escape. Pressing F1 in it asks the system to draw attention to the window.
     */
    public static @NotNull Lazy<JDialog> generateHelpDialog(String helpTitle, final String help) {
        return Lazy.of(() -> {
            var helpDialog = new DialogBase();
            JButton exitHelpButton = new JButton("Exit help");
            helpDialog.setCancelButton(exitHelpButton);
            helpDialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            helpDialog.setTitle(helpTitle);
            helpDialog.setLayout(new BorderLayout());
            helpDialog.setModal(false);
            exitHelpButton.addActionListener(e -> helpDialog.dispose());
            JTextPane content = new JTextPane();
            content.setContentType("text/html");
            content.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(content) {
                @Override public void updateUI() {
                    super.updateUI();
                    var horizontalValue = this.getHorizontalScrollBar().getValue();
                    var verticalValue = this.getVerticalScrollBar().getValue();
                    var caretPositon = content.getCaretPosition();
                    String helpWithCSS = "<html><head><style>" + CSS.F1_CSS.get() + "</style></head><body>" + help + "</body></html>";
                    content.setText(helpWithCSS);
                    this.getHorizontalScrollBar().setValue(horizontalValue);
                    this.getVerticalScrollBar().setValue(verticalValue);
                    content.setCaretPosition(caretPositon);
                }
            };
            helpDialog.add(scrollPane, BorderLayout.CENTER);
            helpDialog.setMinimumSize(new Dimension(400, 300));
            helpDialog.pack();
            helpDialog.setMaximumSize(new Dimension(600, 800));
            SwingUtilities.invokeLater(() -> {
                helpDialog.setMinimumSize(new Dimension(0, 0));
                helpDialog.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            });
            
            Consumer<KeyEvent> onPress = e -> {
                if (e.getKeyCode() != KeyEvent.VK_F1) {
                    return;
                }
                try {
                    Taskbar.getTaskbar().requestWindowUserAttention(helpDialog);
                    e.consume();
                } catch (UnsupportedOperationException _) {
                    //Do not rethrow this exception, it is just making the window to blink.
                }
            };
            KeyListener onPressF1 = new KeyListener() {
                @Override public void keyTyped(KeyEvent e) {
                    onPress.accept(e);
                }
                
                @Override public void keyPressed(KeyEvent e) {
                    onPress.accept(e);
                }
                
                @Override public void keyReleased(KeyEvent e) {
                
                }
            };
            helpDialog.addKeyListener(onPressF1);
            scrollPane.addKeyListener(onPressF1);
            content.addKeyListener(onPressF1);
            return helpDialog;
        });
    }
    
    /**
     * Sends the mouse event, converted to its coordinates, to the nearest ancestor of {@code component}
     * that has mouse or mouse motion listeners. Does nothing if {@code component} is null or no ancestor
     * has such listeners.
     */
    public static void redispatchMouseEventToParent(MouseEvent e, Component component) {
        if (component == null) {
            return;
        }
        Component current = component.getParent();
        while (current != null) {
            // Find the first parent ancestor that actually listens for mouse events
            if (current.getMouseListeners().length > 0 || current.getMouseMotionListeners().length > 0) {
                MouseEvent parentEvent = SwingUtilities.convertMouseEvent(component, e, current);
                current.dispatchEvent(parentEvent);
                break;
            }
            current = current.getParent();
        }
    }
}
