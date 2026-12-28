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
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.IndicatorPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A network of events, simulated for 10 years. The event «E2», at year 3, makes the chance node «Y» pass from «y0» to
 * «y1»; the event «E1» comes at year 6. A node with a tree with events on «E1» and «Y» keeps its value at year 3, when
 * only «Y» changes, and takes a new one at year 6.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ATreeWithEventsKeepsItsValueUntilOneOfItsEventsTest {

    private static final PotentialRole ROLE = PotentialRole.CONDITIONAL_PROBABILITY;

    private final Criterion cost = new Criterion("Cost");
    private final Variable e1 = event("E1");
    private final Variable e2 = event("E2");
    private final Variable y = new Variable("Y", "y0", "y1");
    private ProbNet probNet;

    private static Variable event(String name) {
        Variable variable = new Variable(name, "no", "yes");
        variable.setVariableType(VariableType.EVENT);
        return variable;
    }

    @BeforeEach void theEventsAndY() {
        probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        probNet.setDecisionCriteria(List.of(cost, new Criterion("Effectiveness")));
        probNet.getInferenceOptions().getTemporalOptions().setHorizon(10);
        Node e1Node = probNet.addNode(e1, NodeType.EVENT);
        Node e2Node = probNet.addNode(e2, NodeType.EVENT);
        Node yNode = probNet.addNode(y, NodeType.CHANCE);
        probNet.addLink(e2Node, yNode, true);
        e1Node.setPotential(new IndicatorPotential(List.of(e1), ROLE, 6, 1));
        e2Node.setPotential(new IndicatorPotential(List.of(e2), ROLE, 3, 1));
        TransitionTablePotential yTransition = new TransitionTablePotential(new ArrayList<>(List.of(y, e2)), ROLE);
        yTransition.setValues(new double[]{0, 1});
        yNode.setPotential(yTransition);
    }

    /** «X» is «x0» at the start and, when «E1» happens, takes the state of «Y». «Care» costs 100 or 2000 a year. */
    @Test void aChanceNode() throws Exception {
        Variable x = new Variable("X", "x0", "x1");
        Variable care = utility("Care");
        Node xNode = probNet.addNode(x, NodeType.CHANCE);
        Node careNode = probNet.addNode(care, NodeType.UTILITY);
        probNet.addLink(probNet.getNode(e1), xNode, true);
        probNet.addLink(probNet.getNode(y), xNode, true);
        probNet.addLink(xNode, careNode, true);
        xNode.setPotential(onE1AndY(x, state -> new TablePotential(List.of(x), ROLE,
                                                                   state == 0 ? new double[]{1, 0} : new double[]{0, 1})));
        careNode.setPotential(new ExactDistrPotential(List.of(care, x), PotentialRole.UNSPECIFIED,
                                                      new double[]{100, 2000}));

        assertEquals(6 * 100 + 4 * 2000, costOfOneIndividual(), 1e-9);
    }

    /** «Treatment» costs, when «E1» happens, 300 if «Y» is «y0» and 700 if it is «y1». */
    @Test void aUtilityNode() throws Exception {
        Variable treatment = utility("Treatment");
        Node treatmentNode = probNet.addNode(treatment, NodeType.UTILITY);
        probNet.addLink(probNet.getNode(e1), treatmentNode, true);
        probNet.addLink(probNet.getNode(y), treatmentNode, true);
        treatmentNode.setPotential(onE1AndY(treatment, state -> new ExactDistrPotential(
                List.of(treatment), PotentialRole.UNSPECIFIED, new double[]{state == 0 ? 300 : 700})));

        assertEquals(700, costOfOneIndividual(), 1e-9);
    }

    private Variable utility(String name) {
        Variable variable = new Variable(name);
        variable.setDecisionCriterion(cost);
        return variable;
    }

    /** A tree with events for {@code variable}, whose leaf for each state of «Y» is {@code leafOf} that state. */
    private TreeWithEventsPotential onE1AndY(Variable variable, IntFunction<Potential> leafOf) throws Exception {
        TreeWithEventsPotential trees = new TreeWithEventsPotential(new ArrayList<>(List.of(variable, e1, y)), ROLE);
        for (TreeADDBranch branch : trees.getTree(e1).getBranches()) {
            TreeADDQuestion question = new TreeADDQuestion(y);
            for (int state = 0; state < 2; state++) {
                question.addBranch(new TreeADDBranch(new ArrayList<>(List.of(y.getStates()[state])), leafOf.apply(state)));
            }
            branch.setSubtree(question);
        }
        return trees;
    }

    private double costOfOneIndividual() throws Exception {
        DESInference inference = new DESInference(probNet);
        CriteriaValues results = inference.simulateOneIndividual(inference.decisionVariable.getStates()[0]);
        return results.getValue(new EqualCriterion(cost));
    }
}
