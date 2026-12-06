/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.plugin;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.CycleLengthShift;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The registry of potentials creates each kind from its variables and role, including the subclasses that are never
 * offered but that a node may already have, and refuses clearly the kinds it cannot create.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheRegistryCreatesEachKindOfPotentialTest {

    private final List<Variable> variables = List.of(new Variable("A", "no", "yes"), new Variable("B", "no", "yes"));

    /** A node with an uncertain table, whose user picks another kind and then the first one again. */
    @Test void anUncertainTableCanBeChosenAgain() {
        Potential potential = PotentialUtils.instanciateSafely(UncertainTablePotential.class, this.variables,
                                                               PotentialRole.CONDITIONAL_PROBABILITY);

        assertInstanceOf(UncertainTablePotential.class, potential);
        assertEquals(PotentialRole.CONDITIONAL_PROBABILITY, potential.getPotentialRole());
        assertEquals("ProbTable", PotentialUtils.getPotentialName(UncertainTablePotential.class));
        assertTrue(PotentialUtils.getNames(UncertainTablePotential.class).isEmpty());
    }

    @Test void aCycleLengthShiftIsCreatedWithTheCycleLength() {
        Potential potential = PotentialUtils.instanciateSafely(CycleLengthShift.class, this.variables,
                                                               PotentialRole.CONDITIONAL_PROBABILITY,
                                                               new CycleLength(CycleLength.Unit.MONTH));

        assertInstanceOf(CycleLengthShift.class, potential);
    }

    @Test void aKindThatCannotBeCreatedFromItsVariablesIsRefused() {
        assertThrows(IllegalArgumentException.class,
                     () -> PotentialUtils.instanciateSafely(ICIPotential.class, this.variables,
                                                            PotentialRole.CONDITIONAL_PROBABILITY));
        assertThrows(IllegalArgumentException.class,
                     () -> PotentialUtils.instanciateSafely(StrategyTree.class, this.variables,
                                                            PotentialRole.CONDITIONAL_PROBABILITY));
    }
}
