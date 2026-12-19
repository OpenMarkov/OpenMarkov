/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.SetPotentialVariablesEdit;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The utility K is normal, with a mean and a deviation for each configuration of its parents A and B. The panel of
 * «Reorder variables» offers its parents and nothing else, and accepting it, with a parent moved or with nothing
 * moved, leaves the relation with K and each configuration with its own parameters.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ReorderingTheParentsOfADistributionOfAUtilityKeepsItsVariableTest {

    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable k = new Variable("K");
    private Node nodeOfK;

    /** (1, 2) for a0 and b0, (10, 20) for a1 and b0, (100, 200) for a0 and b1, (1000, 2000) for a1 and b1. */
    @BeforeEach void aNormalUtilityWithTwoParents() {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        for (Variable parent : List.of(a, b)) {
            net.addNode(parent, NodeType.CHANCE).setPotential(
                    new TablePotential(List.of(parent), PotentialRole.CONDITIONAL_PROBABILITY,
                                       new double[]{ 0.5, 0.5 }));
        }
        nodeOfK = net.addNode(k, NodeType.UTILITY);
        net.addLink(a, k, true);
        net.addLink(b, k, true);
        UnivariateDistrPotential normal =
                new UnivariateDistrPotential(new ArrayList<>(List.of(k, a, b)), PotentialRole.UNSPECIFIED);
        normal.setProbDensFunctionClass(normal.getProbDensFunction("Normal", "mu, sigma"));
        normal.setDistributionTable();
        normal.setParameters(new double[]{ 1, 2, 10, 20, 100, 200, 1000, 2000 });
        nodeOfK.setPotential(normal);
    }

    private static List<Object> rowsOf(ReorderVariablesPanel panel) {
        return Arrays.stream(panel.getData()).map(row -> row[0]).toList();
    }

    private void accept(ReorderVariablesPanel panel) throws Exception {
        new SetPotentialVariablesEdit(nodeOfK, panel.getVariables()).executeEdit();
    }

    private double[] parametersWhen(String stateOfA, String stateOfB) throws Exception {
        EvidenceCase configuration = new EvidenceCase();
        configuration.addFinding(new Finding(a, a.getStateIndex(stateOfA)));
        configuration.addFinding(new Finding(b, b.getStateIndex(stateOfB)));
        return ((UnivariateDistrPotential) nodeOfK.getPotentials().getFirst()).probDensFunction(configuration)
                                                                              .getParameters();
    }

    private void eachConfigurationKeepsItsParameters() throws Exception {
        assertArrayEquals(new double[]{ 1, 2 }, parametersWhen("a0", "b0"));
        assertArrayEquals(new double[]{ 10, 20 }, parametersWhen("a1", "b0"));
        assertArrayEquals(new double[]{ 100, 200 }, parametersWhen("a0", "b1"));
        assertArrayEquals(new double[]{ 1000, 2000 }, parametersWhen("a1", "b1"));
    }

    @Test void thePanelOffersTheParentsAndNothingElse() {
        assertEquals(List.of("A", "B"), rowsOf(new ReorderVariablesPanel(nodeOfK)));
    }

    @Test void acceptingWithNothingMovedLeavesTheRelationAsItWas() throws Exception {
        accept(new ReorderVariablesPanel(nodeOfK));

        assertEquals(List.of(k, a, b), nodeOfK.getPotentials().getFirst().getVariables());
        eachConfigurationKeepsItsParameters();
    }

    @Test void movingAParentKeepsTheVariableOfTheUtilityAndTheParametersOfEachConfiguration() throws Exception {
        ReorderVariablesPanel panel = new ReorderVariablesPanel(nodeOfK);
        panel.getValuesTable().setRowSelectionInterval(0, 0);
        panel.actionPerformedDownValue(null);

        assertEquals(List.of("B", "A"), rowsOf(panel));
        accept(panel);

        assertEquals(List.of(k, b, a), nodeOfK.getPotentials().getFirst().getVariables());
        eachConfigurationKeepsItsParameters();
    }
}
