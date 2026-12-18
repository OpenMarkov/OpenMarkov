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
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.MainPanel;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.AbstractButton;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.io.File;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Checks, against a recorded table, which options of the main menu and of the toolbars are enabled in each situation
 * of the main window, the texts of the options whose text changes and the toggle buttons that are pressed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheOptionsOfTheMenusInEachSituationTest {

    private static final String RECORDED = "/gui/options-by-situation.txt";

    /** The options whose text depends on the situation. */
    private static final List<ActionCommands> WITH_TEXT = List.of(ActionCommands.CHANGE_TO_EDITION_MODE,
                                                                  ActionCommands.EDIT_POTENTIAL);

    private static boolean ignoreStorage;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @TempDir Path folder;

    /** The situations, in order, with what the window shows in each: the cell of each option, texts and toggles. */
    private final Map<String, Map<ActionCommands, String>> cells = new LinkedHashMap<>();
    private final Map<String, Map<ActionCommands, String>> texts = new LinkedHashMap<>();
    private final Map<String, List<String>> pressed = new LinkedHashMap<>();
    /** The buttons of the toolbars that have a name and no command, such as the edition tools. */
    private final Map<String, Map<String, Boolean>> named = new LinkedHashMap<>();

    @Test @Timeout(value = 3, unit = TimeUnit.MINUTES)
    void theOptionsOfEachSituationAreTheRecordedOnes() throws Exception {
        closeEverything();
        NetworkEditorPanel bn = open("bn/BN-two-diseases.pgmx");
        onTheWindow(() -> bn.getClipboardAssistant().copyToClipboard(null));
        closeEverything();
        record("no network open");

        NetworkEditorPanel bayesian = open("bn/BN-two-diseases.pgmx");
        record("Bayesian network, edition mode, nothing selected");
        select(bayesian, "Disease 1");
        record("Bayesian network, one node selected");
        select(bayesian, "Disease 2");
        record("Bayesian network, two nodes selected");
        deselect(bayesian);
        onTheWindow(() -> bayesian.getVisualNetwork().setSelectedLink(bayesian.getProbNet().getLinks().getFirst(), true));
        record("Bayesian network, one link selected");
        deselect(bayesian);
        onTheWindow(() -> new AddNodeEdit(bayesian.getProbNet(), new Variable("Extra", "no", "yes"), NodeType.CHANCE,
                                          new Point2D.Double(60, 60)).executeEdit());
        record("Bayesian network, after adding a node");
        act(ActionCommands.UNDO);
        record("Bayesian network, after undoing it");
        act(ActionCommands.CHANGE_WORKING_MODE);
        record("Bayesian network, inference mode, nothing selected");
        select(bayesian, "Disease 1");
        record("Bayesian network, inference mode, one node selected");
        deselect(bayesian);
        act(ActionCommands.CREATE_NEW_EVIDENCE_CASE);
        record("Bayesian network, inference mode, two evidence cases");
        act(ActionCommands.CHANGE_WORKING_MODE);
        record("Bayesian network, back in edition mode");

        NetworkEditorPanel diagram = open("id/ID-decide-test.pgmx");
        record("influence diagram, edition mode, nothing selected");
        select(diagram, "Therapy");
        record("influence diagram, a decision selected");
        deselect(diagram);
        select(diagram, "Health state");
        record("influence diagram, a utility selected");
        deselect(diagram);
        act(ActionCommands.DECISION_TREE);
        record("the decision tree of the influence diagram in front");
        bringToFront(diagram);
        record("influence diagram, back from its decision tree");
        bringToFront(bayesian);
        record("Bayesian network in front again, the influence diagram in another tab");

        select(bayesian, "Disease 1");
        act(ActionCommands.CLIPBOARD_COPY);
        record("Bayesian network, one node selected, after copying it");
        act(ActionCommands.CHANGE_WORKING_MODE);
        record("Bayesian network, inference mode, after copying");
        act(ActionCommands.CHANGE_WORKING_MODE);
        record("Bayesian network, back in edition mode, after copying");
        closeEverything();

        NetworkEditorPanel markov = open("mid/MID-dmhee-2.5.pgmx");
        select(markov, markov.getProbNet().getNodes().stream().map(Node::getName)
                             .filter(name -> name.startsWith("State")).sorted().toList().getLast());
        record("Markov influence diagram, a temporal node selected");
        closeEverything();

        NetworkEditorPanel dan = open("dan/DAN-one-decision.pgmx");
        select(dan, "D");
        record("decision analysis network, a decision selected");
        closeEverything();
        onTheWindow(() -> bn.getClipboardAssistant().copyToClipboard(null));
        record("no network open, after closing the last tab");

        String actual = table();
        URL recorded = getClass().getResource(RECORDED);
        String expected = recorded == null ? "" : Files.readString(Path.of(recorded.toURI()), StandardCharsets.UTF_8)
                                                       .replace("\r\n", "\n");
        if (!expected.equals(actual)) {
            Path written = Files.writeString(Files.createTempFile("options-by-situation", ".txt"), actual,
                                             StandardCharsets.UTF_8);
            fail("The options of the window are not the recorded ones (" + RECORDED + "). What the window shows now "
                 + "is in " + written + "\n" + differences(expected, actual));
        }
    }

    // ── the table ──

    /** Notes what the window shows now, under the name of a situation. */
    private void record(String situation) throws Exception {
        onTheWindow(() -> {
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            List<AbstractButton> inToolbars = new ArrayList<>();
            collect(mainPanel.getToolBarPanel(), inToolbars);
            Map<ActionCommands, String> row = new EnumMap<>(ActionCommands.class);
            Map<ActionCommands, String> rowTexts = new EnumMap<>(ActionCommands.class);
            for (ActionCommands command : ActionCommands.values()) {
                JMenuItem item = inMenus(command);
                AbstractButton button = inToolbars.stream()
                                                  .filter(b -> command.getCommandName().equals(b.getActionCommand()))
                                                  .findFirst().orElse(null);
                row.put(command, (item == null ? "-" : item.isEnabled() ? "M" : "m")
                                 + (button == null ? "-" : button.isEnabled() ? "T" : "t"));
                if (WITH_TEXT.contains(command) && item != null) {
                    rowTexts.put(command, item.getText());
                }
            }
            cells.put(situation, row);
            texts.put(situation, rowTexts);
            pressed.put(situation, inToolbars.stream().filter(b -> b instanceof JToggleButton && b.isSelected())
                                             .map(TheOptionsOfTheMenusInEachSituationTest::nameOf).sorted().toList());
            Map<String, Boolean> rowNamed = new TreeMap<>();
            inToolbars.stream().filter(b -> !hasACommand(b) && b.getName() != null)
                      .forEach(b -> rowNamed.put(b.getName(), b.isEnabled()));
            named.put(situation, rowNamed);
        });
    }

    private String table() {
        List<String> situations = new ArrayList<>(cells.keySet());
        StringBuilder text = new StringBuilder();
        text.append("Each cell says whether the option is in the main menu (M enabled, m disabled, - absent) and in the\n")
            .append("toolbars shown (T enabled, t disabled, - absent). The columns are the situations, in this order:\n\n");
        for (int i = 0; i < situations.size(); i++) {
            text.append(String.format("%02d  %s%n", i + 1, situations.get(i)));
        }
        text.append(String.format("%n%-34s", ""));
        for (int i = 0; i < situations.size(); i++) {
            text.append(String.format(" %02d", i + 1));
        }
        text.append('\n');
        for (ActionCommands command : ActionCommands.values()) {
            if (situations.stream().allMatch(situation -> cells.get(situation).get(command).equals("--"))) {
                continue;
            }
            text.append(String.format("%-34s", command.getCommandName()));
            for (String situation : situations) {
                text.append(' ').append(cells.get(situation).get(command));
            }
            text.append('\n');
        }
        text.append("\nButtons of the toolbars without a command, by their name\n\n");
        TreeSet<String> names = new TreeSet<>();
        named.values().forEach(row -> names.addAll(row.keySet()));
        for (String name : names) {
            text.append(String.format("%-34s", name));
            for (String situation : situations) {
                Boolean enabled = named.get(situation).get(name);
                text.append(' ').append(enabled == null ? "--" : enabled ? "-T" : "-t");
            }
            text.append('\n');
        }
        text.append("\nTexts of the options whose text changes\n\n");
        for (int i = 0; i < situations.size(); i++) {
            for (Map.Entry<ActionCommands, String> entry : texts.get(situations.get(i)).entrySet()) {
                text.append(String.format("%02d  %-22s %s%n", i + 1, entry.getKey().getCommandName(), entry.getValue()));
            }
        }
        text.append("\nToggle buttons pressed\n\n");
        for (int i = 0; i < situations.size(); i++) {
            text.append(String.format("%02d  %s%n", i + 1, String.join(" ", pressed.get(situations.get(i)))));
        }
        return text.toString().replace("\r\n", "\n");
    }

    /** The lines that differ, the recorded one and the one of now, 40 at most. */
    private static String differences(String expected, String actual) {
        List<String> recorded = expected.lines().toList();
        List<String> now = actual.lines().toList();
        StringBuilder text = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < Math.max(recorded.size(), now.size()) && shown < 40; i++) {
            String before = i < recorded.size() ? recorded.get(i) : "";
            String after = i < now.size() ? now.get(i) : "";
            if (!before.equals(after)) {
                text.append("recorded: ").append(before).append('\n').append("     now: ").append(after).append('\n');
                shown++;
            }
        }
        return text.toString();
    }

    private static boolean hasACommand(AbstractButton button) {
        return Arrays.stream(ActionCommands.values())
                     .anyMatch(command -> command.getCommandName().equals(button.getActionCommand()));
    }

    private static String nameOf(AbstractButton button) {
        return hasACommand(button) ? button.getActionCommand() : String.valueOf(button.getName());
    }

    private static JMenuItem inMenus(ActionCommands command) {
        JMenuBar bar = MainGUI.INSTANCE.mainPanel.getMainMenu();
        for (int i = 0; i < bar.getMenuCount(); i++) {
            JMenuItem found = inMenu(bar.getMenu(i), command.getCommandName());
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static JMenuItem inMenu(JMenu menu, String command) {
        if (menu == null) {
            return null;
        }
        for (Component component : menu.getMenuComponents()) {
            if (component instanceof JMenu inner) {
                JMenuItem found = inMenu(inner, command);
                if (found != null) {
                    return found;
                }
            } else if (component instanceof JMenuItem item && command.equals(item.getActionCommand())) {
                return item;
            }
        }
        return null;
    }

    private static void collect(Container container, List<AbstractButton> found) {
        for (Component component : container.getComponents()) {
            if (component instanceof AbstractButton button) {
                found.add(button);
            }
            if (component instanceof Container inner) {
                collect(inner, found);
            }
        }
    }

    // ── what the user does ──

    private interface Step {
        void run() throws Exception;
    }

    private static void onTheWindow(Step step) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                step.run();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /**
     * Opens a copy of a network of the repository as File > Open does, and returns its editor. The copy does not ask
     * for its comment to be shown when it opens, which would stop the test at a dialog.
     */
    private NetworkEditorPanel open(String network) throws Exception {
        Path file = folder.resolve(Path.of(network).getFileName().toString());
        if (!Files.exists(file)) {
            String text = Files.readString(Path.of(getClass().getResource("/networks/" + network).toURI()),
                                           StandardCharsets.UTF_8);
            Files.writeString(file, text.replace("showWhenOpeningNetwork=\"true\"", "showWhenOpeningNetwork=\"false\""),
                              StandardCharsets.UTF_8);
        }
        File toOpen = file.toFile();
        MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
        onTheWindow(() -> mainPanel.getMainPanelListenerAssistant().getNetworkFileHandler().openNetworkSource(
                new NetworkEditorPanel.NetworkSource.SourceFile(toOpen)));
        return mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel();
    }

    private static void closeEverything() throws Exception {
        onTheWindow(() -> {
            MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
            mainPanel.getNetworkEditors().forEach(mainPanel::forceClose);
        });
    }

    private static void select(NetworkEditorPanel network, String node) throws Exception {
        onTheWindow(() -> network.getVisualNetwork().setSelectedNode(node, true));
    }

    private static void deselect(NetworkEditorPanel network) throws Exception {
        onTheWindow(() -> network.setSelectedAllObjects(false));
    }

    private static void bringToFront(NetworkEditorPanel network) throws Exception {
        onTheWindow(() -> MainGUI.INSTANCE.mainPanel.getTabPanels().setSelectedComponent(network));
    }

    private static void act(ActionCommands command) throws Exception {
        onTheWindow(() -> MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().actionPerformed(
                new ActionEvent(MainGUI.INSTANCE, ActionEvent.ACTION_PERFORMED, command.getCommandName())));
    }
}
