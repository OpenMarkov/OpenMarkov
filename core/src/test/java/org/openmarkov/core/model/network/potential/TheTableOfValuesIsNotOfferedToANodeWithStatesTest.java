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
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «Table of values» gives one number for each configuration of the parents: with a numeric parent, it is offered to a
 * numeric chance node and not to one with states.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheTableOfValuesIsNotOfferedToANodeWithStatesTest {

    private static boolean offeredWithANumericParent(Variable variable) throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable age = new Variable("Age");
        net.addNode(age, NodeType.CHANCE);
        Node node = net.addNode(variable, NodeType.CHANCE);
        net.addLink(age, variable, true);
        return PotentialUtils.getFilteredPotentialClasses(node).contains(ExactDistrPotential.class);
    }

    @Test void toANodeWithStatesItIsNot() throws Exception {
        assertFalse(offeredWithANumericParent(new Variable("Disease", "no", "yes")));
    }

    @Test void toANumericNodeItIs() throws Exception {
        assertTrue(offeredWithANumericParent(new Variable("Weight")));
    }
}
