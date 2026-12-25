package org.openmarkov.gui.dialog;

import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.gui.dialog.common.BottomPanelButtonDialog;
import org.openmarkov.gui.toolplugin.SaveLogToolPlugin;
import org.openmarkov.gui.window.MainGUI;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.WindowConstants;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;


/**
 * Dialog shown for an unexpected or unreachable error. It shows the throwable and its stack trace, and lets the user
 * copy that text, save the log, or open the page to report a bug to the developers of OpenMarkov.
 */
public final class UnexpectedThrowableDialog extends BottomPanelButtonDialog {
    
    private static final float TITLE_FONT_SIZE = 14.0f;
    
    /**
     * Builds the dialog for {@code e}, titled according to {@code exceptionType}, and places it over the active window
     * or, if there is none, over the main window. The caller shows it.
     */
    public UnexpectedThrowableDialog(Throwable e, OMExceptionHandler.ExceptionType exceptionType) {
        super(null);
        this.setTitle(switch (exceptionType) {
            case UNREACHABLE -> "Unpredicted error";
            case EXPECTED -> "Error";
            case RUNTIME -> "Unexpected error";
        });
        final String defaultLogFileName = SaveLogToolPlugin.generateDefaultLogFileName();
        this.getComponentsPanel().setLayout(new BoxLayout(this.getComponentsPanel(), BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel("An " + this.getTitle().toLowerCase() + " has occurred.");
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLabel.setFont(titleLabel.getFont().deriveFont(UnexpectedThrowableDialog.TITLE_FONT_SIZE));
        this.getComponentsPanel().add(titleLabel);
        JLabel subTitleLabel = new JLabel("Please, send this to the developers of OpenMarkov.");
        subTitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        subTitleLabel.setFont(subTitleLabel.getFont().deriveFont(UnexpectedThrowableDialog.TITLE_FONT_SIZE));
        this.getComponentsPanel().add(subTitleLabel);
        
        JTextArea areaWithThrowableDescription = new JTextArea(UnexpectedThrowableDialog.stringifyThrowable(e));
        areaWithThrowableDescription.setEditable(false);
        this.getComponentsPanel().add(new JScrollPane(areaWithThrowableDescription));
        
        this.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        var closeButton = new JButton("Close");
        closeButton.addActionListener(e1 -> this.dispose());
        this.setCancelButton(closeButton);
        var copyButton = new JButton("Copy stacktrace");
        copyButton.addActionListener(e1 -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                new StringSelection(UnexpectedThrowableDialog.stringifyThrowable(e)), null));
        this.addButtonToButtonsPanel(copyButton);
        
        var saveLog = new JButton("Save log");
        saveLog.addActionListener(_ -> {
            try {
                SaveLogToolPlugin.requestSaveLog(this, defaultLogFileName);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Could not save the log file", JOptionPane.ERROR_MESSAGE);
            }
        });
        this.addButtonToButtonsPanel(saveLog);
        
        
        var reportButton = new JButton("Report bug");
        reportButton.addActionListener(e1 -> {
            try {
                Desktop.getDesktop()
                       .browse(URI.create("https://github.com/OpenMarkov/OpenMarkov/issues/new?template=report-a-bug.yml"));
            } catch (IOException ex) {
                throw new UnrecoverableException(ex);
            }
        });
        this.addButtonToButtonsPanel(reportButton);
        this.pack();
        if (this.getHeight() > 500) {
            this.setSize(new Dimension(this.getWidth(), 500));
        }
        if (this.getWidth() > 800) {
            this.setSize(new Dimension(800, this.getHeight()));
        }
        var usedWindow = KeyboardFocusManager
                .getCurrentKeyboardFocusManager()
                .getActiveWindow();
        if (usedWindow == null) {
            usedWindow = MainGUI.INSTANCE;
        }
        this.setLocationRelativeTo(usedWindow);
    }
    
    /** The throwable and its causes, each with its stack trace. */
    static String stringifyThrowable(Throwable e) {
        StringWriter text = new StringWriter();
        e.printStackTrace(new PrintWriter(text));
        return text.toString().replace(System.lineSeparator(), "\n");
    }
    
}
