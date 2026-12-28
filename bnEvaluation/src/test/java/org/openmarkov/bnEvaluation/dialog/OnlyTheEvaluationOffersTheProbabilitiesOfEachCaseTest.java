/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.bnEvaluation.dialog;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «Show individual probabilities» is offered in «Bayesian network evaluation» and not in «Cross validation», whose
 * results have no probabilities of each case.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialogs need a screen")
class OnlyTheEvaluationOffersTheProbabilitiesOfEachCaseTest {

    private static boolean ignoreStorage;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theEvaluationOffersThem() throws Exception {
        assertTrue(offersThem(BNEvaluationDialog::new));
    }

    @Test void theCrossValidationDoesNot() throws Exception {
        assertFalse(offersThem(CrossValidationDialog::new));
    }

    private static boolean offersThem(Function<JFrame, JDialog> dialogOf) throws Exception {
        boolean[] offered = new boolean[1];
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            JDialog dialog = dialogOf.apply(owner);
            offered[0] = ComponentUtilities.findComponents(dialog, JCheckBox.class,
                                                           box -> "Show individual probabilities".equals(box.getText()))
                                           .anyMatch(JCheckBox::isVisible);
            dialog.dispose();
            owner.dispose();
        });
        return offered[0];
    }
}
