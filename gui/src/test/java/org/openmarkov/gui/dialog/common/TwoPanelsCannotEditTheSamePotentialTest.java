/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The registry of panels refuses two panels that edit the same potential, instead of keeping one of them in silence.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TwoPanelsCannotEditTheSamePotentialTest {

    private static final PotentialPanelManager.PanelKind TABLE = new PotentialPanelManager.PanelKind(
            TablePotentialPanel.class, TablePotentialPanel::new, List.of(TablePotential.class));

    @Test void twoPanelsForTheSamePotentialAreRefused() {
        PotentialPanelManager.PanelKind otherTable = new PotentialPanelManager.PanelKind(
                DeltaPotentialPanel.class, (node, owner) -> new DeltaPotentialPanel(node), List.of(TablePotential.class));

        assertThrows(IllegalStateException.class, () -> new PotentialPanelManager(List.of(TABLE, otherTable)));
    }

    @Test void aPotentialGetsThePanelThatEditsIt() {
        PotentialPanelManager manager = new PotentialPanelManager(List.of(TABLE));

        assertEquals(TablePotentialPanel.class, manager.getPotentialPanelClassOf(TablePotential.class));
        assertEquals(null, manager.getPotentialPanelClassOf(DeltaPotential.class));
    }
}
