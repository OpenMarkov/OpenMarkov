/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.FunctionPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.DES.exception.LeafOfATreeCannotBeSimulated;
import org.openmarkov.inference.DES.exception.RelationFailedInTheSimulation;
import org.openmarkov.inference.DES.exception.TheClockDoesNotAdvance;

import javax.swing.ProgressMonitor;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A simulation that cannot go on, because a relation fails or because the clock does not advance, stops with a message
 * that names the node, and the user can cancel it before the end of an individual. In the network «Sex» is a parent of
 * «Onset», and the effectiveness is the time until the horizon.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ASimulationThatCannotGoOnNamesTheNodeTest {

    private static final PotentialRole ROLE = PotentialRole.CONDITIONAL_PROBABILITY;

    private final ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
    private final Criterion effectiveness = new Criterion("Effectiveness");
    private final Variable sex = new Variable("Sex", "male", "female");
    private final Variable onset = event("Onset");
    private final Variable relapse = event("Relapse");

    ASimulationThatCannotGoOnNamesTheNodeTest() {
        network.setDecisionCriteria(List.of(new Criterion("Cost"), effectiveness));
        network.getInferenceOptions().getTemporalOptions().setHorizon(10);
        network.addNode(sex, NodeType.CHANCE)
               .setPotential(new TablePotential(List.of(sex), ROLE, new double[]{0.5, 0.5}));
        Variable life = new Variable("Life");
        life.setDecisionCriterion(effectiveness);
        network.addNode(life, NodeType.UTILITY)
               .setPotential(new ExactDistrPotential(List.of(life), PotentialRole.UNSPECIFIED, new double[]{1}));
        happensAfter(3, onset);
        happensAfter(1, relapse);
    }

    @Test void aRelationThatFailsStopsTheSimulation() throws Exception {
        network.getNode(onset).setPotential(new FunctionPotential(new ArrayList<>(List.of(onset)), ROLE,
                                                                  new VariableExpression(List.of(), "{Rate} + 1")));

        RelationFailedInTheSimulation stop = assertThrows(RelationFailedInTheSimulation.class, this::simulate);

        assertTrue(stop.toString().startsWith("The simulation has stopped because the relation of Onset cannot give a "
                                              + "value: "), stop.toString());
    }

    @Test void theLeavesOfATreeAreCheckedBeforeSimulating() throws Exception {
        link(sex, onset);
        TreeADDPotential tree = new TreeADDPotential(new ArrayList<>(List.of(onset, sex)), ROLE);
        network.getNode(onset).setPotential(tree);
        simulate();
        tree.getBranches().getFirst().setLeaf(new TablePotential(List.of(onset), ROLE));

        LeafOfATreeCannotBeSimulated refusal = assertThrows(LeafOfATreeCannotBeSimulated.class,
                                                            () -> new DESInference(network));

        assertTrue(refusal.toString().startsWith("In the tree of Onset there is a branch whose relation is «Table"),
                   refusal.toString());
    }

    @Test void anEventThatRepeatsAtTheSameInstantStopsTheSimulation() {
        link(onset, relapse);
        link(relapse, relapse);
        happensAfter(0, relapse, onset, relapse);

        TheClockDoesNotAdvance stop = assertThrows(TheClockDoesNotAdvance.class, this::simulate);

        assertTrue(stop.toString().startsWith("The simulation has stopped because Relapse happens again and again at "
                                              + "time 3.0"), stop.toString());
    }

    @Test void twoEventsThatCauseEachOtherAtTheSameInstantStopTheSimulation() {
        Variable treatment = event("Treatment");
        link(onset, relapse);
        link(relapse, treatment);
        link(treatment, relapse);
        happensAfter(0, relapse, onset, treatment);
        happensAfter(0, treatment, relapse);

        assertThrows(TheClockDoesNotAdvance.class, this::simulate);
    }

    @Test void anEventThatRepeatsLaterDoesNot() throws Exception {
        link(onset, relapse);
        link(relapse, relapse);
        happensAfter(0.001, relapse, onset, relapse);

        assertEquals(10, simulate(), 1e-9);
    }

    @Test
    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The progress window needs a screen")
    void theUserCanCancelBeforeTheEndOfAnIndividual() throws Exception {
        network.getInferenceOptions().getTemporalOptions().setHorizon(Integer.MAX_VALUE);
        link(onset, relapse);
        link(relapse, relapse);
        happensAfter(0.001, relapse, onset, relapse);
        int[] questions = new int[1];
        ProgressMonitor cancelledSoon = new ProgressMonitor(null, "", null, 0, 1) {
            @Override public boolean isCanceled() {
                return ++questions[0] > 100;
            }
        };

        assertFalse(new DESInference(network).simulateEverySeries(cancelledSoon));
    }

    /** Simulates one individual and returns the effectiveness. */
    private double simulate() throws Exception {
        DESInference inference = new DESInference(network);
        return inference.simulateOneIndividual(inference.decisionVariable.getStates()[0])
                        .getValue(new EqualCriterion(effectiveness));
    }

    private Variable event(String name) {
        Variable variable = new Variable(name, "no", "yes");
        variable.setVariableType(VariableType.EVENT);
        network.addNode(variable, NodeType.EVENT);
        return variable;
    }

    private void link(Variable parent, Variable child) {
        network.addLink(network.getNode(parent), network.getNode(child), true);
    }

    private void happensAfter(double years, Variable event, Variable... parents) {
        List<Variable> variables = new ArrayList<>(List.of(event));
        variables.addAll(List.of(parents));
        network.getNode(event).setPotential(new DeltaPotential(variables, ROLE, years));
    }
}
