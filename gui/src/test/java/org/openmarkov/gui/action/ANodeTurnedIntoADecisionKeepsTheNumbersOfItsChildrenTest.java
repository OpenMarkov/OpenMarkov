package org.openmarkov.gui.action;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A node turned into a decision takes the states «no» and «yes», and each number of its children stays with the state
 * that means the same.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANodeTurnedIntoADecisionKeepsTheNumbersOfItsChildrenTest {
    
    private static final double[] TABLE_OF_Y = { 0.1, 0.9, 0.3, 0.7 };
    
    private final ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
    private Node nodeX;
    private Node nodeY;
    
    /** X → Y; the first column of the table of Y is that of the first state of X. */
    private void aNetworkWhoseXHas(String... states) {
        Variable x = new Variable("X", states);
        Variable y = new Variable("Y", "y0", "y1");
        nodeX = net.addNode(x, NodeType.CHANCE);
        nodeY = net.addNode(y, NodeType.CHANCE);
        net.addLink(x, y, true);
        nodeX.setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, new double[] { 0.5, 0.5 }));
        nodeY.setPotential(new TablePotential(List.of(y, x), PotentialRole.CONDITIONAL_PROBABILITY, TABLE_OF_Y.clone()));
        net.getPNESupport().setWithUndo(true);
    }
    
    private List<String> statesOfX() {
        return Arrays.stream(nodeX.getVariable().getStates()).map(State::getName).toList();
    }
    
    @ParameterizedTest
    @CsvSource({ "no, yes, no, yes", "yes, no, yes, no",
                 "absent, present, no, yes", "present, absent, yes, no",
                 "negative, positive, no, yes", "positive, negative, yes, no",
                 "c0, c1, no, yes" })
    void eachNumberStaysWithTheStateThatMeansTheSame(String first, String second, String newFirst, String newSecond)
            throws Exception {
        aNetworkWhoseXHas(first, second);
        
        new ChangeNodeTypeEdit(nodeX, NodeType.DECISION).executeEdit();
        
        assertEquals(List.of(newFirst, newSecond), statesOfX());
        assertArrayEquals(TABLE_OF_Y, ((TablePotential) nodeY.getPotential()).getValues());
    }
    
    @Test void undoingGivesBackTheStates() throws Exception {
        aNetworkWhoseXHas("present", "absent");
        
        new ChangeNodeTypeEdit(nodeX, NodeType.DECISION).executeEdit();
        net.getPNESupport().undo();
        
        assertEquals(NodeType.CHANCE, nodeX.getNodeType());
        assertEquals(List.of("present", "absent"), statesOfX());
        assertArrayEquals(TABLE_OF_Y, ((TablePotential) nodeY.getPotential()).getValues());
    }
}
