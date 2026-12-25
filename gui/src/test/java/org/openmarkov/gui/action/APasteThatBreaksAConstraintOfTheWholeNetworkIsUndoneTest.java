/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.action;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import org.openmarkov.core.model.network.constraint.NoEmptyName;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.gui.window.edition.SelectedContent;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A network has a constraint that only the whole network can be checked against: at most two nodes. Pasting a third
 * node is refused and leaves the network as it was; in a network that already had three, the paste is done.
 *
 * @author Manuel Arias
 */
class APasteThatBreaksAConstraintOfTheWholeNetworkIsUndoneTest {

    /** At most two nodes; it looks at no change of an edit. */
    private static final PNConstraint AT_MOST_TWO_NODES = new NoEmptyName() {
        @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
            if (probNet.getNodes().size() > 2) {
                constraintChecker.addException(new ConstraintViolatedException.NetworkHasNoUtilityNodes(this, (ProbNet) probNet));
            }
        }

        @Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
        }
    };

    private ProbNet probNet;
    private Node a;

    @BeforeEach void twoNodes() {
        probNet = new ProbNet(BayesianNetworkType.getUniqueInstance());
        a = add("A");
        add("B");
        probNet.addConstraint(AT_MOST_TWO_NODES);
    }

    private Node add(String name) {
        Node node = probNet.addNode(new Variable(name, "no", "yes"), NodeType.CHANCE);
        node.setPotentials(List.of(new TablePotential(List.of(node.getVariable()), PotentialRole.CONDITIONAL_PROBABILITY)));
        return node;
    }

    private PasteEdit pasteOfA() {
        return new PasteEdit(probNet, new SelectedContent(List.of(a), List.of()), null);
    }

    @Test void theThirdNodeIsRefusedAndTheNetworkIsLeftAsItWas() {
        var refusal = assertThrows(DoEditException.CannotDoEditException.class, () -> pasteOfA().executeEdit());

        assertInstanceOf(ConstraintViolatedException.class, refusal.originException);
        assertEquals(List.of("A", "B"), probNet.getVariablesNames());
    }

    @Test void aNetworkThatAlreadyHadThreeNodesTakesAFourth() throws Exception {
        probNet.removeConstraint(AT_MOST_TWO_NODES);
        add("C");
        probNet.addConstraint(AT_MOST_TWO_NODES);

        pasteOfA().executeEdit();

        assertEquals(List.of("A", "B", "C", "A'"), probNet.getVariablesNames());
    }
}
