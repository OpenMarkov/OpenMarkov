/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.sensitivityanalysis.dialog;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.action.core.UncertainValuesRemoveEdit;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.sensitivityanalysis.model.AnalysisType;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «OK» of the sensitivity analysis uses the uncertain parameters that the network has then, not those it had when the
 * dialog opened, and refuses a number of points or of simulations that is not a whole number greater than 0.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class OkUsesTheParametersAndNumbersThereAreThenTest {

    private static final StringDatabase STRINGS = StringDatabase.getUniqueInstance();

    private boolean ignoreStorage;
    private NetworkEditorPanel tab;
    private SensitivityAnalysisController controller;
    private SensitivityAnalysisDialog dialog;

    /** The labels of the parameters of the last analysis, null if there has been none. */
    private List<String> analysed;

    @BeforeEach void openTheNetwork() throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        ProbNet network = new PGMXReader().read(Objects.requireNonNull(
                getClass().getResource("/ID-decide-test-sensan.pgmx"))).probNet();
        SwingUtilities.invokeAndWait(
                () -> tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(network));
    }

    @AfterEach void closeTheNetwork() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            dialog.dispose();
            MainGUI.INSTANCE.mainPanel.forceClose(tab);
        });
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void aParameterWithoutUncertaintyIsLeftOutOfTheAnalysis() throws Exception {
        open(AnalysisType.TORNADO_SPIDER, true);
        removeTheUncertaintyOfTheCostOfTheTest();

        assertEquals(List.of(), pressOk());

        assertEquals(List.of("prevalence", "specificity", "sensitivity", "utility non-treated disease",
                             "utility not treated", "utility treated disease", "cost of therapy"), analysed);
        assertNull(button("cost of test"));
    }

    @Test void theParametersNotSelectedStaySo() throws Exception {
        open(AnalysisType.TORNADO_SPIDER, false);
        SwingUtilities.invokeAndWait(() -> button("prevalence").doClick());
        removeTheUncertaintyOfTheCostOfTheTest();

        assertEquals(List.of(), pressOk());

        assertEquals(List.of("specificity", "sensitivity", "utility non-treated disease", "utility not treated",
                             "utility treated disease", "cost of therapy"), analysed);
    }

    @Test void anotherParameterIsNotTakenWithoutTellingTheUser() throws Exception {
        open(AnalysisType.PLOT, false);
        SwingUtilities.invokeAndWait(() -> button("cost of test").doClick());
        removeTheUncertaintyOfTheCostOfTheTest();

        assertEquals(List.of(STRINGS.getString("SensitivityAnalysis.General.ParametersChanged")), pressOk());
        assertNull(analysed);

        SwingUtilities.invokeAndWait(() -> button("cost of therapy").doClick());
        assertEquals(List.of(), pressOk());
        assertEquals(List.of("cost of therapy"), analysed);
    }

    @Test void theParametersOfBothAxesOfAMapAreKept() throws Exception {
        open(AnalysisType.MAP, false);
        SwingUtilities.invokeAndWait(() -> {
            button("sensitivity").doClick();
            lastButton("specificity").doClick();
        });
        removeTheUncertaintyOfTheCostOfTheTest();

        assertEquals(List.of(), pressOk());

        assertEquals(List.of("sensitivity", "specificity"), analysed);
    }

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"abc", "0", "", "-5", "2.5", "99999999999"})
    void aWrongNumberOfPointsOrOfSimulationsIsRefused(String written) throws Exception {
        for (AnalysisType type : List.of(AnalysisType.PLOT, AnalysisType.CEPLANE)) {
            open(type, false);
            write(written);

            UnrecoverableException refusal = assertInstanceOf(UnrecoverableException.class, failureOfOk(), type.toString());

            String field = STRINGS.getString("SensitivityAnalysis.General."
                                             + (type == AnalysisType.PLOT ? "PointsPerParameter" : "Simulations"));
            InvalidArgumentException reason = assertInstanceOf(InvalidArgumentException.class, refusal.getCause());
            assertTrue(reason.getMessage().contains(field) && reason.getMessage().contains("whole number"),
                       reason.getMessage());
            assertNull(analysed);
            SwingUtilities.invokeAndWait(dialog::dispose);
        }
    }

    @Test void aNumberOfPointsThatIsNotInTheListIsUsed() throws Exception {
        open(AnalysisType.PLOT, false);
        write("7");

        assertEquals(List.of(), pressOk());

        assertEquals(1, analysed.size());
        assertEquals(7, controller.getSensitivityAnalysisModel().getNumberOfIterationsSimulations());
    }

    /** Opens the dialog; the analysis itself is computed only if {@code isComputed}. */
    private void open(AnalysisType type, boolean isComputed) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            controller = new SensitivityAnalysisController(MainGUI.INSTANCE, tab) {
                @Override public void runAnalysis(EvidenceCase evidence) {
                    analysed = new ArrayList<>();
                    for (List<UncertainParameter> axis : axesOf(this)) {
                        axis.forEach(parameter -> analysed.add(parameter.getLabel()));
                    }
                    if (isComputed) {
                        try {
                            super.runAnalysis(evidence);
                        } catch (Exception failure) {
                            throw new IllegalStateException(failure);
                        }
                    }
                }
            };
            controller.getConfiguration().setIsUnicriterion(type != AnalysisType.CEPLANE);
            dialog = new SensitivityAnalysisDialog(MainGUI.INSTANCE, controller);
            component(dialog, JComboBox.class).setSelectedItem(STRINGS.getString(type.toString()));
        });
    }

    private static List<List<UncertainParameter>> axesOf(SensitivityAnalysisController controller) {
        List<List<UncertainParameter>> axes = new ArrayList<>();
        axes.add(controller.getSensitivityAnalysisModel().getSelectedUncertainParametersXAxis());
        if (controller.getSensitivityAnalysisModel().getSelectedUncertainParametersYAxis() != null) {
            axes.add(controller.getSensitivityAnalysisModel().getSelectedUncertainParametersYAxis());
        }
        return axes;
    }

    private void removeTheUncertaintyOfTheCostOfTheTest() throws Exception {
        ProbNet network = tab.getProbNet();
        Variable doTest = network.getVariable("Do test?");
        EvidenceCase configuration = new EvidenceCase(List.of(new Finding(doTest, 1)));
        SwingUtilities.invokeAndWait(() -> {
            try {
                new UncertainValuesRemoveEdit(network.getNode("Cost of test"), configuration).executeEdit();
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            }
        });
    }

    /** Writes in the field of the points per parameter of a deterministic analysis, or in that of the simulations. */
    private void write(String text) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTextField field = controller.getConfiguration().isDeterministic()
                    ? (JTextField) components(dialog, JComboBox.class).stream().filter(JComboBox::isEditable)
                                                                     .findFirst().orElseThrow().getEditor().getEditorComponent()
                    : components(dialog, JTextField.class).stream().filter(shown -> "1000".equals(shown.getText()))
                                                          .findFirst().orElseThrow();
            field.setText(text);
        });
    }

    private Throwable failureOfOk() throws Exception {
        Throwable[] failure = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                dialog.getOKButton().doClick();
            } catch (RuntimeException e) {
                failure[0] = e;
            }
        });
        return failure[0];
    }

    /** Presses «OK», closes whatever it opens and returns the text of each message. */
    private List<String> pressOk() throws Exception {
        List<String> messages = new ArrayList<>();
        FutureTask<Void> ok = new FutureTask<>(() -> dialog.getOKButton().doClick(), null);
        SwingUtilities.invokeLater(ok);
        for (long end = System.currentTimeMillis() + 30_000; !ok.isDone() && System.currentTimeMillis() < end; ) {
            Thread.sleep(20);
            SwingUtilities.invokeAndWait(() -> closeTheMessages(messages));
        }
        ok.get(1, TimeUnit.SECONDS);
        SwingUtilities.invokeAndWait(controller::closeAllPlots);
        return messages;
    }

    private static void closeTheMessages(List<String> messages) {
        for (Window window : Window.getWindows()) {
            JOptionPane message = window instanceof JDialog && window.isShowing()
                    ? component(window, JOptionPane.class) : null;
            if (message != null) {
                messages.add(String.valueOf(message.getMessage()));
                window.dispose();
            }
        }
    }

    private AbstractButton button(String text) {
        return buttons(text).stream().findFirst().orElse(null);
    }

    private AbstractButton lastButton(String text) {
        return buttons(text).getLast();
    }

    private List<AbstractButton> buttons(String text) {
        return components(dialog, AbstractButton.class).stream().filter(button -> text.equals(button.getText())).toList();
    }

    private static <T> T component(Container container, Class<T> type) {
        return components(container, type).stream().findFirst().orElse(null);
    }

    private static <T> List<T> components(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            }
            if (component instanceof Container inner) {
                found.addAll(components(inner, type));
            }
        }
        return found;
    }
}
