/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.integrationTests.gui;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.graphic.VisualLink;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that, with several links selected, "Remove restrictions" in the contextual menu of one of them removes the
 * restrictions of that link and of no other.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheMenuOfALinkActsOnThatLinkTest {
    
    @TempDir static Path folder;
    
    private static boolean ignoredStorage;
    
    @BeforeAll static void doNotTouchTheUserPreferences() {
        ignoredStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }
    
    @AfterAll static void closeTheNetworks() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            mainPanel.getNetworkEditors().forEach(mainPanel::forceClose);
        });
        UserPreference.IGNORE_STORAGE = ignoredStorage;
    }
    
    @Test @Timeout(value = 1, unit = TimeUnit.MINUTES)
    void removeRestrictionsActsOnTheLinkOfTheMenu() throws Exception {
        NetworkEditorPanel network = open("dan/DAN-dating.pgmx");
        List<VisualLink> restricted = network.getVisualNetwork().getVisualLinks().stream()
                                             .filter(link -> link.getLink().hasRestrictions()).toList();
        VisualLink selectedFirst = restricted.get(0);
        VisualLink clicked = restricted.get(1);
        
        SwingUtilities.invokeAndWait(() -> {
            network.getVisualNetwork().setSelectionOfElement(selectedFirst, true);
            network.getVisualNetwork().setSelectionOfElement(clicked, true);
            removeRestrictions(network.editorInputHandler().contextualMenuOf(clicked).getComponents()).doClick();
        });
        
        assertThat(clicked.getLink().hasRestrictions()).as("restrictions of the link of the menu").isFalse();
        assertThat(selectedFirst.getLink().hasRestrictions()).as("restrictions of the other selected link").isTrue();
    }
    
    private static JMenuItem removeRestrictions(Component[] options) {
        for (Component option : options) {
            if (option instanceof JMenuItem item && ActionCommands.LINK_RESTRICTION_DISABLE_PROPERTIES
                    .getCommandName().equals(item.getActionCommand())) {
                return item;
            }
        }
        throw new IllegalStateException("The menu of the link has no option to remove its restrictions");
    }
    
    /**
     * Opens a copy of a network of the repository as File > Open does and returns its editor. The copy does not ask
     * for its comment to be shown when it opens, which would stop the test at a dialog.
     */
    private static NetworkEditorPanel open(String network) throws Exception {
        Path file = folder.resolve(Path.of(network).getFileName().toString());
        String text = Files.readString(Path.of(TheMenuOfALinkActsOnThatLinkTest.class.getResource(
                "/networks/" + network).toURI()), StandardCharsets.UTF_8);
        Files.writeString(file, text.replace("showWhenOpeningNetwork=\"true\"", "showWhenOpeningNetwork=\"false\""),
                          StandardCharsets.UTF_8);
        File toOpen = file.toFile();
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        AtomicReference<NetworkEditorPanel> opened = new AtomicReference<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                mainPanel.getMainPanelListenerAssistant().getNetworkFileHandler().openNetworkSource(
                        new NetworkEditorPanel.NetworkSource.SourceFile(toOpen));
                opened.set(MainPanel.getCurrentNetworkEditorPanel());
            } catch (Exception e) {
                failure.set(e);
            }
        });
        if (failure.get() != null) {
            throw failure.get();
        }
        return opened.get();
    }
}
