package org.openmarkov.gui.validator;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DynamicBayesianNetwork;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link LinkInversionWithPotentialsUpdateValidator}: the menu offers "Invert link" only when the edit it
 * runs would be accepted.
 */
class LinkInversionWithPotentialsUpdateValidatorTest {

    private static Node chance(ProbNet network, Variable variable, Variable... parents) {
        Node node = network.addNode(variable, NodeType.CHANCE);
        List<Variable> variables = new java.util.ArrayList<>(List.of(variable));
        variables.addAll(List.of(parents));
        node.setPotential(new UniformPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY));
        return node;
    }

    @Test
    void anOrdinaryLinkIsAccepted() throws Exception {
        ProbNet network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable x = new Variable("X", 2);
        Variable y = new Variable("Y", 2);
        Node nodeX = chance(network, x);
        Node nodeY = chance(network, y, x);
        network.addLink(nodeX, nodeY, true);

        LinkInversionWithPotentialsUpdateValidator.validate(network.getLink(nodeX, nodeY, true));
    }

    @Test
    void aLinkWithRestrictionsIsRefused() {
        ProbNet network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable x = new Variable("X", 2);
        Variable y = new Variable("Y", 2);
        Node nodeX = chance(network, x);
        Node nodeY = chance(network, y, x);
        network.addLink(nodeX, nodeY, true);
        LinkOperations.initializesRestrictionsPotential(network.getLink(nodeX, nodeY, true));

        assertThrows(DoEditException.LinkWithRestrictionsCannotBeInverted.class,
                     () -> LinkInversionWithPotentialsUpdateValidator.validate(network.getLink(nodeX, nodeY, true)));
    }

    @Test
    void aLinkWhoseInversionPointsToAnEarlierTimeSliceIsRefused() {
        ProbNet network = new ProbNet(DynamicBayesianNetwork.getUniqueInstance());
        Variable x0 = new Variable("X", 2);
        x0.setTimeSlice(0);
        Variable y1 = new Variable("Y", 2);
        y1.setTimeSlice(1);
        Node nodeX = chance(network, x0);
        Node nodeY = chance(network, y1, x0);
        network.addLink(nodeX, nodeY, true);

        assertThrows(ConstraintViolatedException.class,
                     () -> LinkInversionWithPotentialsUpdateValidator.validate(network.getLink(nodeX, nodeY, true)));
    }

    /** D → C → Y and X → Y, with X always observed: the new link C → X would make X a descendant of D. */
    @Test
    void aNewSharedParentLinkThatBreaksAConstraintIsRefused() {
        ProbNet network = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable d = new Variable("D", 2);
        Variable c = new Variable("C", 2);
        Variable x = new Variable("X", 2);
        Variable y = new Variable("Y", 2);
        Node nodeD = network.addNode(d, NodeType.DECISION);
        nodeD.setPotential(new UniformPotential(List.of(d), PotentialRole.POLICY));
        Node nodeC = chance(network, c, d);
        Node nodeX = chance(network, x);
        Node nodeY = network.addNode(y, NodeType.CHANCE);
        nodeY.setPotential(new TablePotential(List.of(y, x, c), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.9, 0.1, 0.3, 0.7, 0.5, 0.5, 0.4, 0.6}));
        network.addLink(nodeD, nodeC, true);
        network.addLink(nodeC, nodeY, true);
        network.addLink(nodeX, nodeY, true);
        nodeX.setAlwaysObserved(true);

        assertThrows(ConstraintViolatedException.class,
                     () -> LinkInversionWithPotentialsUpdateValidator.validate(network.getLink(nodeX, nodeY, true)));
    }
}
