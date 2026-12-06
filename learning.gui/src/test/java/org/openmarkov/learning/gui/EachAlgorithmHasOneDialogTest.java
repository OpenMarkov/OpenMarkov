/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.gui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.em.EMAlgorithm;
import org.openmarkov.learning.algorithm.em.gui.EMParametersDialog;
import org.openmarkov.learning.algorithm.naivebayes.gui.NaiveBayesParametersDialog;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Each registered learning algorithm has one dialog, which edits the parameters of that algorithm, and the registry of
 * the dialogs refuses two dialogs for the same algorithm.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EachAlgorithmHasOneDialogTest {

    @Test void twoDialogsForTheSameAlgorithmAreRefused() {
        List<AlgorithmConfigurationManager.DialogKind> dialogs = List.of(
                new AlgorithmConfigurationManager.DialogKind(EMAlgorithm.class, EMParametersDialog.class,
                                                             owner -> new EMParametersDialog(owner, true)),
                new AlgorithmConfigurationManager.DialogKind(EMAlgorithm.class, NaiveBayesParametersDialog.class,
                                                             owner -> new NaiveBayesParametersDialog(owner, true)));

        assertThrows(IllegalStateException.class, () -> AlgorithmConfigurationManager.byAlgorithm(dialogs));
    }

    @Test void everyAlgorithmHasADialog() {
        assertEquals(LearningAlgorithmManager.INSTANCE.getLearningAlgorithms().sorted(
                             Comparator.comparing(Class::getName)).toList(),
                     AlgorithmConfigurationManager.DIALOGS.stream().map(AlgorithmConfigurationManager.DialogKind::algorithm)
                                                         .sorted(Comparator.comparing(Class::getName)).toList());
    }

    @Test
    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialogs need a screen")
    void eachDialogEditsTheParametersOfItsAlgorithm() throws Exception {
        List<String> mismatches = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            for (AlgorithmConfigurationManager.DialogKind kind : AlgorithmConfigurationManager.DIALOGS) {
                AlgorithmParametersDialog<?> dialog = kind.creator().apply(owner);
                if (!dialog.getClass().equals(kind.type())
                    || !dialog.configured().description().algorithm().equals(kind.algorithm())) {
                    mismatches.add(kind.type().getSimpleName());
                }
                dialog.dispose();
            }
            owner.dispose();
        });
        assertEquals(List.of(), mismatches);
    }
}
