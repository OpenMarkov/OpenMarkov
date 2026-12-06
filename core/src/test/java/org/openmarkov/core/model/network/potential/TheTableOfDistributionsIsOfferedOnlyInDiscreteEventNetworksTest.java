/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Table of distributions" is simulated, never turned into a table: the selector offers it in a discrete-event
 * simulation network and not to the utility of an influence diagram.
 *
 * @author Manuel Arias
 */
public class TheTableOfDistributionsIsOfferedOnlyInDiscreteEventNetworksTest {

    @Tag(TestSpeed.FAST)
    @Test public void theUtilityOfAnInfluenceDiagramIsNotOfferedIt() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable disease = new Variable("Disease", 2);
        Variable health = new Variable("Health state");
        net.addNode(disease, NodeType.CHANCE)
           .setPotential(new UniformPotential(List.of(disease), PotentialRole.CONDITIONAL_PROBABILITY));
        Node utility = net.addNode(health, NodeType.UTILITY);
        net.addLink(disease, health, true);
        utility.setPotential(new ExactDistrPotential(List.of(health, disease), PotentialRole.UNSPECIFIED));

        List<Class<? extends Potential>> offered = PotentialUtils.getFilteredPotentialClasses(utility);

        assertFalse(offered.contains(DistributionTablePotential.class), offered.toString());
    }

    @Tag(TestSpeed.FAST)
    @Test public void anEventOfADiscreteEventNetworkIsOfferedIt() throws Exception {
        ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());
        Variable onset = new Variable("Onset", "no", "yes");
        onset.setVariableType(VariableType.EVENT);
        Node event = net.addNode(onset, NodeType.EVENT);
        event.setPotential(new UniformPotential(List.of(onset), PotentialRole.CONDITIONAL_PROBABILITY));

        List<Class<? extends Potential>> offered = PotentialUtils.getFilteredPotentialClasses(event);

        assertTrue(offered.contains(DistributionTablePotential.class), offered.toString());
    }
}
