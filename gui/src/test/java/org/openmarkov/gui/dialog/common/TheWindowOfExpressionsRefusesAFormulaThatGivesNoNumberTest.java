/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.gui.configuration.UserPreference;

import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The window of expressions enables «OK» for a formula without variables only if it gives a finite number, as a cell
 * of a table with formulas does.
 *
 * @author Manuel Arias
 */
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The window needs a screen")
class TheWindowOfExpressionsRefusesAFormulaThatGivesNoNumberTest {

    @ParameterizedTest(name = "«{0}»")
    @CsvSource({ "1/0, false", "log(0), false", "sqrt(-1), false", "2*3, true", "{Age}*2, true" })
    void okIsEnabledOnlyForAFormulaThatCanBeUsed(String formula, boolean enabled) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        boolean[] okEnabled = new boolean[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                ArithmeticExpressionDialog dialog =
                        new ArithmeticExpressionDialog(null, List.of(new Variable("Age")), formula);
                okEnabled[0] = dialog.getOKButton().isEnabled();
                dialog.dispose();
            });
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
        assertEquals(enabled, okEnabled[0]);
    }
}
