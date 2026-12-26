/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.IndicatorPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * An event with «Always append», scheduled again before it happens, happens at each of its times. In the network,
 * simulated for 10 years, «Relapse» makes «Ill» pass to «yes» and costs 100 each time; the quality of life is 1.0 if
 * «Ill» is «no» and 0.6 if it is «yes».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnEventAlwaysAppendedHappensAtEachOfItsTimesTest {

    private static final PotentialRole ROLE = PotentialRole.CONDITIONAL_PROBABILITY;

    private final ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
    private final Criterion cost = new Criterion("Cost");
    private final Criterion effectiveness = new Criterion("Effectiveness");
    private final Variable first = event("First visit");
    private final Variable second = event("Second visit");
    private final Variable relapse = event("Relapse");

    AnEventAlwaysAppendedHappensAtEachOfItsTimesTest() {
        network.setDecisionCriteria(List.of(cost, effectiveness));
        network.getInferenceOptions().getTemporalOptions().setHorizon(10);
        network.getNode(relapse).setAlwaysAppend(true);
        Variable ill = new Variable("Ill", "no", "yes");
        Variable quality = new Variable("Quality of life");
        quality.setDecisionCriterion(effectiveness);
        Variable treatment = new Variable("Treatment");
        treatment.setDecisionCriterion(cost);
        network.addNode(ill, NodeType.CHANCE);
        network.addNode(quality, NodeType.UTILITY);
        network.addNode(treatment, NodeType.UTILITY);
        link(relapse, ill);
        link(ill, quality);
        link(relapse, treatment);
        TransitionTablePotential becomesIll = new TransitionTablePotential(new ArrayList<>(List.of(ill, relapse)), ROLE);
        becomesIll.setValues(new double[]{0, 1});
        network.getNode(ill).setPotential(becomesIll);
        network.getNode(quality).setPotential(new ExactDistrPotential(List.of(quality, ill), PotentialRole.UNSPECIFIED,
                                                                      new double[]{1.0, 0.6}));
        DeltaPotential costOfARelapse = new DeltaPotential(List.of(treatment, relapse), PotentialRole.UNSPECIFIED, 100);
        network.getNode(treatment).setPotential(costOfARelapse);
    }

    /** At years 1 and 2, two visits schedule «Relapse» for 5 years later. */
    @Test void scheduledByTwoEvents() throws Exception {
        happensAfter(first, 1);
        happensAfter(second, 2);
        link(first, relapse);
        link(second, relapse);
        happensAfter(relapse, 5);

        assertRelapsesFromYear(6, 2);
    }

    /** There is a visit each year from the first on, and each one schedules «Relapse» for 5 years later. */
    @Test void scheduledByAnEventThatRepeats() throws Exception {
        happensAfter(first, 0);
        link(first, second);
        link(second, second);
        link(second, relapse);
        happensAfter(second, 1);
        happensAfter(relapse, 5);

        assertRelapsesFromYear(6, 5);
    }

    /** The second visit does not schedule «Relapse», and leaves the one scheduled by the first. */
    @Test void notScheduledAgain() throws Exception {
        happensAfter(first, 1);
        happensAfter(second, 2);
        link(first, relapse);
        link(second, relapse);
        List<Variable> variables = List.of(relapse, first, second);
        TreeWithEventsPotential afterEachVisit = new TreeWithEventsPotential(new ArrayList<>(variables), ROLE);
        afterEachVisit.getTree(first).getBranches().getFirst()
                      .setLeaf(new DeltaPotential(List.of(relapse), ROLE, 5));
        afterEachVisit.getTree(second).getBranches().getFirst()
                      .setLeaf(new IndicatorPotential(List.of(relapse), ROLE, 5, 0));
        network.getNode(relapse).setPotential(afterEachVisit);

        assertRelapsesFromYear(6, 1);
    }

    private void assertRelapsesFromYear(double firstRelapse, int relapses) throws Exception {
        DESInference inference = new DESInference(network);
        CriteriaValues results = inference.simulateOneIndividual(inference.decisionVariable.getStates()[0]);

        assertEquals(firstRelapse + 0.6 * (10 - firstRelapse), results.getValue(new EqualCriterion(effectiveness)), 1e-9);
        assertEquals(100.0 * relapses, results.getValue(new EqualCriterion(cost)), 1e-9);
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

    /** The event happens {@code years} after each of its parents, or after the start if it has none. */
    private void happensAfter(Variable event, double years) {
        Node node = network.getNode(event);
        List<Variable> variables = new ArrayList<>(List.of(event));
        node.getParents().forEach(parent -> variables.add(parent.getVariable()));
        Potential time = new DeltaPotential(variables, ROLE, years);
        node.setPotential(time);
    }
}
