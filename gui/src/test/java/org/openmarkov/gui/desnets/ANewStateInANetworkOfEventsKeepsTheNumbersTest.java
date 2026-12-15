/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.IndicatorPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.DES.exception.RelationCannotBeSimulated;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Adding or removing a state of «Sex», a parent of «Ill», in a network of events: the simulation names «Sex» alone, and
 * once its relation is chosen again the results are those of before, a new state behaving as the first one (error 661
 * of the pending list).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANewStateInANetworkOfEventsKeepsTheNumbersTest {

    private static final PotentialRole ROLE = PotentialRole.CONDITIONAL_PROBABILITY;

    private ProbNet probNet;
    private Variable onset;
    private Variable ill;
    private Variable sex;
    private Criterion cost;
    private Criterion effectiveness;

    /** The onset happens at year 3; men become ill then and women never; every individual is a man. */
    @BeforeEach void aNetworkThatIsSimulated() {
        probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        cost = new Criterion("Cost");
        effectiveness = new Criterion("Effectiveness");
        probNet.setDecisionCriteria(List.of(cost, effectiveness));
        probNet.getInferenceOptions().getTemporalOptions().setHorizon(10);

        onset = new Variable("Onset", "no", "yes");
        onset.setVariableType(VariableType.EVENT);
        ill = new Variable("Ill", "no", "yes");
        sex = new Variable("Sex", "male", "female");
        Variable qaly = new Variable("QALY");
        qaly.setDecisionCriterion(effectiveness);
        Variable monitoring = new Variable("Monitoring");
        monitoring.setDecisionCriterion(cost);
        Node onsetNode = probNet.addNode(onset, NodeType.EVENT);
        Node illNode = probNet.addNode(ill, NodeType.CHANCE);
        Node sexNode = probNet.addNode(sex, NodeType.CHANCE);
        Node qalyNode = probNet.addNode(qaly, NodeType.UTILITY);
        Node monitoringNode = probNet.addNode(monitoring, NodeType.UTILITY);
        probNet.addLink(onsetNode, illNode, true);
        probNet.addLink(sexNode, illNode, true);
        probNet.addLink(illNode, qalyNode, true);
        onsetNode.setPotential(new IndicatorPotential(List.of(onset), ROLE, 3, 1));
        TransitionTablePotential illIfMale = new TransitionTablePotential(new ArrayList<>(List.of(ill, onset, sex)), ROLE);
        illIfMale.setValues(new double[]{ 0, 1, 1, 0 });
        illNode.setPotential(illIfMale);
        everyoneIs(0);
        qalyNode.setPotential(new ExactDistrPotential(List.of(qaly, ill), PotentialRole.UNSPECIFIED, new double[]{ 1.0, 0.6 }));
        monitoringNode.setPotential(new ExactDistrPotential(List.of(monitoring), PotentialRole.UNSPECIFIED, new double[]{ 10 }));
    }

    /** Every individual is in the state {@code state} of «Sex». */
    private void everyoneIs(int state) {
        double[] values = new double[sex.getNumStates()];
        values[state] = 1;
        probNet.getNode(sex).setPotential(new TablePotential(List.of(sex), ROLE, values));
    }

    private void assertTheResultsDoNotChange() throws Exception {
        DESInference inference = new DESInference(probNet);
        CriteriaValues results = inference.simulateOneIndividual(inference.decisionVariable.getStates()[0]);
        assertEquals(3 * 1.0 + 7 * 0.6, results.getValue(new EqualCriterion(effectiveness)), 1e-9);
        assertEquals(10 * 10, results.getValue(new EqualCriterion(cost)), 1e-9);
    }

    /** The simulation refuses «Sex», whose relation is uniform once its states change, and no other node. */
    private void onlySexIsNamed() {
        RelationCannotBeSimulated thrown = assertThrows(RelationCannotBeSimulated.class, () -> new DESInference(probNet));
        assertEquals("The relation of Sex is «Uniform», which the simulation cannot use. Choose another relation in "
                     + "the window of the node.", thrown.toString());
    }

    /** Adds «other» to «Sex» in {@code position}, as the button «Add» of the tab «Domain» does. */
    private void addOther(int position) throws Exception {
        new NodeStateEdit(probNet.getNode(sex), StateAction.ADD, position, "other").executeEdit();
    }

    @Test void aNewStateOfSexBehavesAsTheFirstOneAndRemovingAStateKeepsTheRest() throws Exception {
        assertTheResultsDoNotChange();

        addOther(0);
        onlySexIsNamed();
        everyoneIs(0);
        assertTheResultsDoNotChange();

        new NodeStateEdit(probNet.getNode(sex), StateAction.REMOVE, 0, "").executeEdit();
        assertFalse(sex.containsState("female"));
        onlySexIsNamed();
        everyoneIs(0);
        assertTheResultsDoNotChange();
    }

    /** «Ill» is certainly in {@code state}. */
    private TablePotential illIs(int state) {
        double[] values = new double[2];
        values[state] = 1;
        return new TablePotential(List.of(ill), ROLE, values);
    }

    /** A question for «Sex» with «female» first, as the window orders the branches: «Ill» is «yes» for men only. */
    private TreeADDQuestion illIfMale() {
        TreeADDQuestion question = new TreeADDQuestion(sex);
        question.addBranch(new TreeADDBranch(new ArrayList<>(List.of(sex.getStates()[1])), illIs(0)));
        question.addBranch(new TreeADDBranch(new ArrayList<>(List.of(sex.getStates()[0])), illIs(1)));
        return question;
    }

    @Test void inATreeWithEventsANewStateOfSexTakesTheBranchOfTheFirstOne() throws Exception {
        TreeWithEventsPotential trees = new TreeWithEventsPotential(new ArrayList<>(List.of(ill, onset, sex)), ROLE);
        for (TreeADDBranch branch : trees.getTree(onset).getBranches()) {
            branch.setSubtree(illIfMale());
        }
        probNet.getNode(ill).setPotential(trees);
        assertTheResultsDoNotChange();

        addOther(2);
        onlySexIsNamed();
        everyoneIs(2);
        assertTheResultsDoNotChange();
    }
}
