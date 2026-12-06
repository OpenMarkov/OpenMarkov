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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Sum" and "Product" combine the utilities of the parents of a super-value node: the selector offers them there
 * and not to a numeric chance node.
 *
 * @author Manuel Arias
 */
public class SumAndProductAreOfferedOnlyToSuperValueNodesTest {

    private static Node numericChance(ProbNet net, String name, Variable... parents) {
        Variable variable = new Variable(name);
        Node node = net.addNode(variable, NodeType.CHANCE);
        List<Variable> variables = new java.util.ArrayList<>(List.of(variable));
        variables.addAll(List.of(parents));
        for (Variable parent : parents) {
            net.addLink(parent, variable, true);
        }
        node.setPotential(new ExactDistrPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY));
        return node;
    }

    private static void assertNotOffered(Node node) throws Exception {
        List<Class<? extends Potential>> offered = PotentialUtils.getFilteredPotentialClasses(node);
        assertFalse(offered.contains(SumPotential.class), offered.toString());
        assertFalse(offered.contains(ProductPotential.class), offered.toString());
    }

    @Tag(TestSpeed.FAST)
    @Test public void aNumericChanceNodeWithoutParentsIsNotOfferedThem() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());

        assertNotOffered(numericChance(net, "N"));
    }

    @Tag(TestSpeed.FAST)
    @Test public void aNumericChanceNodeWithANumericParentIsNotOfferedThem() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Node parent = numericChance(net, "M");

        assertNotOffered(numericChance(net, "N", parent.getVariable()));
    }

    @Tag(TestSpeed.FAST)
    @Test public void aNumericChanceNodeWithAFiniteParentIsNotOfferedThem() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable a = new Variable("A", 2);
        net.addNode(a, NodeType.CHANCE).setPotential(new UniformPotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));

        assertNotOffered(numericChance(net, "N", a));
    }

    @Tag(TestSpeed.FAST)
    @Test public void aSuperValueNodeIsOfferedThem() throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable u1 = new Variable("U1");
        Variable u2 = new Variable("U2");
        Variable total = new Variable("Total");
        net.addNode(u1, NodeType.UTILITY).setPotential(new ExactDistrPotential(List.of(u1)));
        net.addNode(u2, NodeType.UTILITY).setPotential(new ExactDistrPotential(List.of(u2)));
        Node node = net.addNode(total, NodeType.UTILITY);
        net.addLink(u1, total, true);
        net.addLink(u2, total, true);
        node.setPotential(new SumPotential(List.of(total, u1, u2), PotentialRole.UNSPECIFIED));

        List<Class<? extends Potential>> offered = PotentialUtils.getFilteredPotentialClasses(node);

        assertTrue(offered.contains(SumPotential.class), offered.toString());
        assertTrue(offered.contains(ProductPotential.class), offered.toString());
    }
}
