/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.gui.dialog.CommentListener;

import javax.swing.*;
import javax.swing.text.html.HTMLEditorKit;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.Serial;
import java.util.HashSet;

/**
 * Scroll pane that shows a comment as read-only HTML. Double-clicking it opens an {@link HTMLTextEditor} where the
 * user can edit the comment; when the user accepts the editor, the pane shows the new comment and tells its
 * {@link CommentListener}s.
 *
 * @author jlgozalo
 * @version 1.0 based on definition made by alberto
 */
public class CommentHTMLScrollPane extends JScrollPane implements MouseListener {
    @Serial
    private static final long serialVersionUID = -8678529566501560594L;
    private static final int HTML_COMMENT_HEIGHT = 10;
    private static final int HTML_COMMENT_WIDTH = 30;
    private JTextPane jTextPaneCommentHTML = null;
    private HTMLTextEditor hTMLTextEditor = null;
    /**
     * Listener to the comment changes.
     */
    private final HashSet<CommentListener> commentListeners = new HashSet<CommentListener>();
    private String title = "";
    private boolean isChanged = false;
    private boolean isEmpty = true;
    private boolean isEditable = true;
    
    public CommentHTMLScrollPane() {
        initialize();
    }
    
    /**
     * Creates the pane; {@code title} is the title of the editor dialog.
     */
    public CommentHTMLScrollPane(final String title) {
        this.title = title;
        initialize();
    }
    
    /**
     * Sets the title of the editor dialog.
     */
    public void setTitle(final String title) {
        this.title = title;
        if (hTMLTextEditor != null) {
            hTMLTextEditor.setTitle(title);
        }
    }
    
    /**
     * Puts the text pane in the viewport and creates a hidden editor dialog.
     */
    private void initialize() {
        // No hard-coded border: the border of the theme applies.
        setViewportView(getJTextPaneCommentHTML());
        setSize(HTML_COMMENT_WIDTH, HTML_COMMENT_HEIGHT);
        hTMLTextEditor = new HTMLTextEditor(null, "");
        hTMLTextEditor.setTitle(title);
        hTMLTextEditor.setVisible(false);
    }
    
    /**
     * This method initialises jTextPaneCommentHTML
     *
     * @return the JTextPane with the HTML Comment
     */
    private JTextPane getJTextPaneCommentHTML() {
        if (jTextPaneCommentHTML == null) {
            jTextPaneCommentHTML = new JTextPane();
            jTextPaneCommentHTML.setEditable(false);
            jTextPaneCommentHTML.setSize(new Dimension(HTML_COMMENT_WIDTH, HTML_COMMENT_HEIGHT));
            jTextPaneCommentHTML.setText("");
            jTextPaneCommentHTML.addMouseListener(this);
        }
        return jTextPaneCommentHTML;
    }
    
    /**
     * Shows {@code text}, read as HTML, as the comment. It neither marks the comment as changed nor tells the
     * listeners.
     *
     * @param text the HTML text of the comment
     */
    public void setCommentHTMLTextPaneText(String text) {
        
        // creates the HTML object
        HTMLEditorKit editorKit = new HTMLEditorKit();
        try {
            getJTextPaneCommentHTML().setEditorKit(editorKit);
            getJTextPaneCommentHTML().setContentType("text/html");
            getJTextPaneCommentHTML().setText(text);
            getJTextPaneCommentHTML().setCaretPosition(0);
        } catch (IllegalArgumentException ignored) {
        }
    }
    
    /**
     * Returns the comment shown in the pane, as HTML.
     */
    public String getCommentText() {
        String text = "";
        if (jTextPaneCommentHTML == null) {
            // do nothing
        } else {
            text = jTextPaneCommentHTML.getText();
        }
        return text;
    }
    
    /**
     * Returns the editor dialog, creating and showing it if there is none.
     */
    private HTMLTextEditor getHTMLTextEditor() {
        if (hTMLTextEditor == null) {
            hTMLTextEditor = new HTMLTextEditor(null, jTextPaneCommentHTML.getText());
            hTMLTextEditor.setTitle(title);
            hTMLTextEditor.setVisible(true);
        }
        return hTMLTextEditor;
    }
    
    @Override public void mouseClicked(MouseEvent e) {
        if (e.getClickCount() == 2) {
            openEditor();
        }
    }

    /**
     * Opens the editor on the current comment and waits until the user closes it. If the user accepts, the pane
     * shows the new comment, marks it as changed and tells the listeners. Does nothing if the pane is not editable.
     */
    public void openEditor() {
        if (!isEditable) {
            return;
        }
        String comment = jTextPaneCommentHTML.getText() != null ? jTextPaneCommentHTML.getText() : "";
        hTMLTextEditor = new HTMLTextEditor(null, comment);
        hTMLTextEditor.setTitle(title);
        hTMLTextEditor.setVisible(true);
        if (hTMLTextEditor.getOkButtonStatus()) {
            setCommentHTMLTextPaneText(hTMLTextEditor.getCommentText());
            isChanged = true;
            isEmpty = hTMLTextEditor.getCommentText().trim().replaceAll("[\r\n]", "").isEmpty();
            try {
                notifyCommentChanged();
            } catch (DoEditException ex) {
                throw new UnrecoverableException(ex);
            }
        }
    }

    /**
     * Sets the tooltip of this pane and of the text pane that shows the comment.
     */
    @Override public void setToolTipText(String text) {
        super.setToolTipText(text);
        getJTextPaneCommentHTML().setToolTipText(text);
    }
    
    private void notifyCommentChanged() throws DoEditException {
        for (CommentListener listener : commentListeners) {
            listener.commentHasChanged();
        }
    }
    
    @Override public void mouseEntered(MouseEvent e) {
    }
    
    @Override public void mouseExited(MouseEvent e) {
    }
    
    @Override public void mousePressed(MouseEvent e) {
    }
    
    @Override public void mouseReleased(MouseEvent e) {
    }
    
    /**
     * Registers a listener to be notified when the user accepts a change of the comment in the editor.
     *
     * @param newCommentListener the listener to add
     */
    public void addCommentListener(CommentListener newCommentListener) {
        commentListeners.add(newCommentListener);
    }
    
    /**
     * Returns whether the user has accepted a change of the comment in the editor.
     */
    public boolean isChanged() {
        return isChanged;
    }
    
    /**
     * Returns whether the comment the user last accepted in the editor is blank; {@code true} until the user accepts
     * one, whatever {@link #setCommentHTMLTextPaneText(String)} shows.
     */
    public boolean isEmpty() {
        return isEmpty;
    }
    
    /**
     * Sets whether double-clicking the pane or calling {@link #openEditor()} opens the editor.
     */
    public void setEditable(boolean isEditable) {
        this.isEditable = isEditable;
    }
}
