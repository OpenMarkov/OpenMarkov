/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.plugins;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.potential.ExternalPotential;
import org.openmarkov.core.model.network.potential.IncrementPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TableWithEvents;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.common.PotentialPanelManager;
import org.openmarkov.java.classUtils.ClassUtils;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every kind of potential that the program can create has a panel to edit it, except those named here. The dialog of
 * a node does not offer a kind without a panel.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryKindOfPotentialHasAPanelTest {

    /**
     * {@code ExternalPotential} and {@code IncrementPotential} have no panel, so the dialog never offers them;
     * {@code TableWithEvents} is never offered either, because its {@code validate} always says no.
     */
    private static final Set<Class<? extends Potential>> WITHOUT_A_PANEL = Set.of(
            ExternalPotential.class, IncrementPotential.class, TableWithEvents.class);

    @Test void everyKindOfPotentialHasAPanelOrIsNamedHere() {
        Set<Class<? extends Potential>> withoutAPanel = PotentialUtils.POTENTIAL_CLASSES.stream()
                .filter(ClassUtils::isConcrete)
                .filter(kind -> PotentialPanelManager.getInstance().getPotentialPanelClassOf(kind) == null)
                .collect(Collectors.toSet());

        assertEquals(WITHOUT_A_PANEL, withoutAPanel);
    }
}
