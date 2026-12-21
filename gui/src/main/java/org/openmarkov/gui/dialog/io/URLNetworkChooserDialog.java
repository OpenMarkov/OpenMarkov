/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.io;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.gui.dialog.common.OkCancelDialog;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.TitledBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;

/**
 * Dialog box used to open a network from a URL.
 *
 * @author artasom
 * @version 1.0
 */
public class URLNetworkChooserDialog extends OkCancelDialog {
    
    private static final long serialVersionUID = -5995268997231553014L;
    /**
     * Text field for the url.
     */
    private JTextField urlTextField = null;
    
    /**
     * Contents panel.
     */
    private JPanel contentsPanel = null;
    
    private @Nullable URL networkURL;
    
    /**
     * initialises and configures the dialog box.
     *
     * @param owner window that owns the dialog box.
     */
    public URLNetworkChooserDialog(Window owner) {
        super(owner);
        initialize();
        setLocationRelativeTo(owner);
    }
    
    /**
     * Returns the address that {@code url} leads to after following the redirections of type 301 and 302 that the
     * servers answer.
     *
     * @param url a URL
     *
     * @return the final URL in case of redirection
     *
     * @throws IOException if the connection fails or a server answers with an error
     */
    public static String getFinalURL(String url) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setInstanceFollowRedirects(false);
        con.connect();
        con.getInputStream();
        
        if (con.getResponseCode() == HttpURLConnection.HTTP_MOVED_PERM
                || con.getResponseCode() == HttpURLConnection.HTTP_MOVED_TEMP) {
            String redirectUrl = con.getHeaderField("Location");
            return getFinalURL(redirectUrl);
        }
        return url;
    }
    
    /**
     * This method initialises this instance.
     */
    private void initialize() {
        setTitle(stringDatabase.getString("SelectNetworkURL.Title"));
        configureComponentsPanel();
        pack();
        setResizable(true);
        Dimension size = getSize();
        setMinimumSize(new Dimension(Math.max(size.width, 400), Math.max(size.height, 0)));
    }
    
    /**
     * Sets up the panel where all components, except the buttons of the buttons
     * panel, will be appear.
     */
    private void configureComponentsPanel() {
        getComponentsPanel().setLayout(new BorderLayout());
        getComponentsPanel().add(getContentsPanel(), BorderLayout.CENTER);
    }
    
    /**
     * Returns the panel with the field of the URL, creating it the first time.
     */
    private JPanel getContentsPanel() {
        if (contentsPanel == null) {
            contentsPanel = new JPanel();
            contentsPanel.setLayout(new GridLayout(0, 1, 0, 0));
            contentsPanel.setBorder(BorderFactory
                                            .createTitledBorder(null, stringDatabase.getString("NetworkURLValues.Title"),
                                                                TitledBorder.DEFAULT_JUSTIFICATION, TitledBorder.DEFAULT_POSITION, null));
            JPanel wrapperPanel = new JPanel(new BorderLayout());
            wrapperPanel.add(getURLTextField(), BorderLayout.NORTH);
            contentsPanel.add(wrapperPanel);
        }
        return contentsPanel;
    }
    
    /**
     * Returns the text field where the user types the URL of the network, creating it the first time.
     */
    private JTextField getURLTextField() {
        if (urlTextField == null) {
            urlTextField = new JTextField();
        }
        return urlTextField;
    }
    
    /**
     * Keeps the URL typed by the user, which {@link #getNetworkURL()} returns afterwards; null if the field is empty.
     *
     * @return always true, so the dialog closes
     * @throws UnrecoverableException if what was typed is not a complete address; the dialog stays open
     */
    @Override protected boolean doOkClickBeforeHide() {
        networkURL = null;
        networkURL = urlWritten(urlTextField.getText());
        return true;
    }
    
    /**
     * Returns the URL that {@code text} is, or null if it is blank.
     *
     * @throws UnrecoverableException if it is not a complete address; its cause says it to the user
     */
    @SuppressWarnings("ThrowInsideCatchBlockWhichIgnoresCaughtException")
    static @Nullable URL urlWritten(String text) {
        String written = text.strip();
        if (written.isEmpty()) {
            return null;
        }
        try {
            URL url = URI.create(written).toURL();
            if (url.getProtocol().startsWith("http") && url.getHost().isEmpty()) {
                throw new MalformedURLException("no host: " + written);
            }
            return url;
        } catch (IllegalArgumentException | MalformedURLException e) {
            throw new UnrecoverableException(new InvalidArgumentException(
                    written, "Network URL",
                    "it must be a complete address, with https:// or http:// at the beginning and without spaces"));
        }
    }
    
    /**
     * Clears the URL, so {@link #getNetworkURL()} returns null.
     */
    @Override protected void doCancelClickBeforeHide() {
        networkURL = null;
    }
    
    /**
     * Returns the URL accepted by the user, or null if they cancelled or left the field empty.
     */
    public URL getNetworkURL() {
        return networkURL;
    }
    
    /**
     * Shows the dialog and returns the button the user pressed; {@link #getNetworkURL()} then gives the URL.
     */
    public ChosenOption requestNetworkURL() {
        setVisible(true);
        return getSelectedOption();
    }
    
}
