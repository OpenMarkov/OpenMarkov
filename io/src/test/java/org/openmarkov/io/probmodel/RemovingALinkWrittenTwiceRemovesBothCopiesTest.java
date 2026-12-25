/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.InvertLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.constraint.DistinctLinks;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * In {@code ImposedPolicy.pgmx}, every link is written twice. Removing the link from A to B removes both copies, so
 * that what is drawn, the parents of B and its table agree; undoing gives both back.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class RemovingALinkWrittenTwiceRemovesBothCopiesTest {

    private ProbNet network;
    private Variable a;
    private Variable b;

    @BeforeEach void setUp() throws Exception {
        network = new PGMXReader().read(getClass().getClassLoader().getResource("ImposedPolicy.pgmx")).probNet();
        network.getPNESupport().setWithUndo(true);
        a = network.getVariable("A");
        b = network.getVariable("B");
    }

    private long links(String from, String to) {
        return network.getLinks().stream()
                      .filter(link -> link.getFrom().getName().equals(from) && link.getTo().getName().equals(to))
                      .count();
    }

    private List<String> parentsOfB() {
        return network.getNode(b).getParents().stream().map(Node::getName).toList();
    }

    private List<String> variablesOfTheTableOfB() {
        return network.getNode(b).getPotentials().getFirst().getVariables().stream().map(Variable::getName).toList();
    }

    private List<String> nodesWithRepeatedLinks() {
        ConstraintChecker checker = new ConstraintChecker(network);
        network.getConstraintOfClass(DistinctLinks.class).checkProbNet(network, checker);
        return checker.getViolations().stream()
                      .filter(violation -> violation instanceof ConstraintViolatedException.NodeHasRepeatedLinks)
                      .map(violation -> ((ConstraintViolatedException.NodeHasRepeatedLinks) violation).node.getName())
                      .toList();
    }

    @Test void theNetworkHasTheLinkTwice() {
        assertThat(links("A", "B")).isEqualTo(2);
        assertThat(parentsOfB()).containsExactly("A");
        assertThat(variablesOfTheTableOfB()).contains("A");
        assertThat(nodesWithRepeatedLinks()).contains("A");
    }

    @Test void removingTheLinkRemovesBothCopies() throws Exception {
        new RemoveLinkEdit(network, a, b, true).executeEdit();

        assertThat(links("A", "B")).isZero();
        assertThat(parentsOfB()).doesNotContain("A");
        assertThat(variablesOfTheTableOfB()).doesNotContain("A");
        assertThat(nodesWithRepeatedLinks()).doesNotContain("A");
    }

    @Test void undoingGivesBackBothCopies() throws Exception {
        new RemoveLinkEdit(network, a, b, true).executeEdit();
        network.getPNESupport().undo();

        assertThat(links("A", "B")).isEqualTo(2);
        assertThat(parentsOfB()).containsExactly("A");
        assertThat(variablesOfTheTableOfB()).contains("A");
    }

    @Test void invertingTheLinkLeavesOneLinkTheOtherWay() throws Exception {
        new InvertLinkEdit(network, a, b, true).executeEdit();

        assertThat(links("A", "B")).isZero();
        assertThat(links("B", "A")).isEqualTo(1);
        assertThat(parentsOfB()).doesNotContain("A");
    }
}
