package org.openmarkov.gui.dialog;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.IOpenMarkovException;
import org.openmarkov.core.localize.StringDatabase;

import javax.swing.*;
import java.awt.*;

/**
 * Allows to display exception details in a dialog box with a method called {@link ExceptionDialog#show(Throwable)}.
 *
 * @author jrico
 */
public class ExceptionDialog {
    
    /**
     * Gets the title and message of an exception and then shows them with a dialog.
     *
     * @param throwable the exception to show.
     */
    public static void show(Throwable throwable) {
        ExceptionDialog.show(null, throwable, null);
    }
    
    /**
     * Gets the title and message of an exception and then shows them with a dialog.
     *
     * @param throwable the exception to show.
     */
    public static void show(Throwable throwable, @Nullable Component frame) {
        ExceptionDialog.show(null, throwable, frame);
    }
    
    /**
     * Gets the title and message of an exception and then shows them with a dialog.
     *
     * @param messagePrexif text put before the message, followed by a space; {@code null} for none.
     * @param throwable     the exception to show.
     */
    public static void show(@Nullable String messagePrexif, Throwable throwable) {
        ExceptionDialog.show(messagePrexif, throwable, null);
    }
    
    /**
     * Gets the title and message of an exception and then shows them with a dialog.
     *
     * @param messagePrexif text put before the message, followed by a space; {@code null} for none.
     * @param throwable     the exception to show.
     * @param frame         the parent component from which the dialog should pop.
     */
    public static void show(@Nullable String messagePrexif, Throwable throwable, @Nullable Component frame) {
        TitleAndMessage titleAndMessage = getTitleAndMessage(throwable);
        String title = titleAndMessage.title;
        String message = titleAndMessage.message;
        if (messagePrexif != null) {
            if (!messagePrexif.endsWith(" ")) {
                messagePrexif += " ";
            }
            message = messagePrexif + message;
        }
        if (title != null) {
            title = title.replace("\\n", "\n");
        }
        if (message != null) {
            message = message.replace("\\n", "\n");
        }
        JOptionPane pane = paneThatFitsInTheScreen(message);
        JDialog dialog = pane.createDialog(frame, title);
        dialog.setVisible(true);
        dialog.dispose();
    }
    
    /**
     * Returns an error pane that breaks, between words, the lines wider than half the screen, and that scrolls the
     * message when it is higher than half the screen.
     */
    static JOptionPane paneThatFitsInTheScreen(@Nullable String message) {
        Font font = UIManager.getFont("OptionPane.messageFont");
        FontMetrics metrics = new JLabel().getFontMetrics(font != null ? font : UIManager.getFont("Label.font"));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int charactersPerLine = screen.width / 2 / metrics.charWidth('n');
        JOptionPane pane = new JOptionPane(message, JOptionPane.ERROR_MESSAGE) {
            @Override public int getMaxCharactersPerLineCount() {
                return charactersPerLine;
            }
        };
        if (pane.getPreferredSize().height > screen.height / 2) {
            JTextArea text = new JTextArea(message);
            text.setEditable(false);
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            JScrollPane scroll = new JScrollPane(text);
            scroll.setPreferredSize(new Dimension(screen.width / 2, screen.height / 2));
            pane.setMessage(scroll);
        }
        return pane;
    }
    
    /**
     * Gets a title and a message for an {@link Exception}. This is different for different exception classes:
     * <ul>
     *   <li>If the class implements {@link IOpenMarkovException}, the title and message will come from
     *   {@code IOpenMarkovException#getExceptionTitle()} and {@code IOpenMarkovException#getExceptionMessage()}.</li>
     *   <li>Otherwise, they are the strings of {@link StringDatabase#getUniqueInstance()} under the keys
     *   {@code Name.title} and {@code Name.message}, where {@code Name} is the name without package of the class of the
     *   exception or, if it has neither key, of its nearest superclass that has one, up to {@link Exception}.</li>
     *   <li>In any other case, the title is the localization of the key {@code "UnlocalizedJavaException.title"} and the
     *   message is the localization of the key {@code "UnlocalizedJavaException.message"} followed by the
     *   exception.
     *   </li>
     * </ul>
     *
     * @param throwable the exception to extract a title and message to represent it.
     * @return a title and a message representing the exception.
     */
    private static TitleAndMessage getTitleAndMessage(Throwable throwable) {
        if (throwable instanceof IOpenMarkovException openMarkovException) {
            /*
            try {
                var getExceptionTitle = IOpenMarkovException.class.getDeclaredMethod("getExceptionTitle");
                getExceptionTitle.setAccessible(true);
                String title = (String) getExceptionTitle.invoke(openMarkovException);
                var getExceptionMessage = IOpenMarkovException.class.getDeclaredMethod("getExceptionMessage");
                getExceptionMessage.setAccessible(true);
                String message = (String) getExceptionMessage.invoke(openMarkovException);
                return new TitleAndMessage(title, message);
            } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException ex) {
                throw new UnreachableException(ex);
            }
             */
            return new TitleAndMessage(openMarkovException.getExceptionTitle(), openMarkovException.getExceptionMessage());
        }
        @Nullable Class<Exception> exceptionClass = (Class<Exception>) throwable.getClass();
        while (exceptionClass != null) {
            String exceptionClassName = exceptionClass.getName();
            if (exceptionClassName.contains(".")) {
                exceptionClassName = exceptionClassName.substring(exceptionClassName.lastIndexOf('.') + 1);
            }
            String title = StringDatabase.getUniqueInstance()
                                         .getNullableString(exceptionClassName + ".title");
            String message = StringDatabase.getUniqueInstance()
                                           .getNullableString(exceptionClassName + ".message");
            if (title != null || message != null) {
                return new TitleAndMessage(title, message);
            }
            try {
                exceptionClass = (Class<Exception>) exceptionClass.getSuperclass();
                if (exceptionClass.isAssignableFrom(Exception.class) && exceptionClass != Exception.class) {
                    exceptionClass = null;
                }
            } catch (ClassCastException ignored) {
                exceptionClass = null;
            }
        }
        String title = StringDatabase.getUniqueInstance().getString("UnlocalizedJavaException.title");
        String message = StringDatabase.getUniqueInstance()
                                       .getString("UnlocalizedJavaException.message") + "\n" + throwable;
        return new TitleAndMessage(title, message);
    }
    
    /**
     * A title and a message that describe a throwable; either may be {@code null}.
     */
    private record TitleAndMessage(@Nullable String title, @Nullable String message) {
    }
    
}