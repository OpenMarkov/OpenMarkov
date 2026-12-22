/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.inference.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.component.NumericSpinner;

import javax.swing.JCheckBox;
import java.awt.Component;
import java.awt.Container;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Monte Carlo options offer the probabilistic sensitivity analysis and a seed, which can be written only when
 * «Reproducible» is ticked.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheMonteCarloOptionsOfferTheAnalysisAndASeedTest {

    private static Component named(Container container, String name) {
        for (Component component : container.getComponents()) {
            if (name.equals(component.getName())) {
                return component;
            }
            if (component instanceof Container inner) {
                Component found = named(inner, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Test void whatIsTickedAndWrittenIsWhatTheOptionsSay() {
        MonteCarloOptionsPanel panel = new MonteCarloOptionsPanel(new ProbNet(DESNetworkType.getUniqueInstance()));
        Component seed = named(panel, "seedSpinner");
        assertFalse(seed.isEnabled());
        assertFalse(panel.getMonteCarloOptions().isPsa());
        assertNull(panel.getMonteCarloOptions().getSeed());

        ((JCheckBox) named(panel, "psaCheckBox")).doClick();
        ((JCheckBox) named(panel, "reproducibleCheckBox")).doClick();
        assertTrue(seed.isEnabled());
        ((NumericSpinner<?>) seed).setValue(42L);

        assertTrue(panel.getMonteCarloOptions().isPsa());
        assertEquals(42L, panel.getMonteCarloOptions().getSeed());
    }

    @Test void thePanelShowsTheOptionsOfTheNetwork() {
        ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
        MonteCarloOptions options = network.getInferenceOptions().getMonteCarloOptions();
        options.setPsa(true);
        options.setSeed(5L);

        MonteCarloOptions shown = new MonteCarloOptionsPanel(network).getMonteCarloOptions();

        assertTrue(shown.isPsa());
        assertEquals(5L, shown.getSeed());
    }
}
