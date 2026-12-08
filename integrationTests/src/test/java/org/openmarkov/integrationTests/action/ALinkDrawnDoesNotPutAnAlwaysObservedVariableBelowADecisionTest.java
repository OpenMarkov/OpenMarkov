/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.MultiAddLinkEdit;
import org.openmarkov.core.exception.ConstraintViolatedException.AlwaysObservedVariableIsDescendantOfDecisionNode;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In DAN-3-test-problem.pgmx «Symptom» is always observed. Drawing a link from the decision «Therapy» to it, as
 * the network window does, is refused naming the rule, and the network stays as it was.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ALinkDrawnDoesNotPutAnAlwaysObservedVariableBelowADecisionTest {

    @Test void fromADecisionToTheVariable() throws Exception {
        URL file = Networks.getNetworks()
                           .filter(network -> network.getPath().endsWith("/dan/DAN-3-test-problem.pgmx"))
                           .findFirst().orElseThrow();
        ProbNet network = new PGMXReader().read(file).probNet();
        Node therapy = network.getNode("Therapy");
        Node symptom = network.getNode("Symptom");
        assertTrue(symptom.isAlwaysObserved());
        NetworkSnapshot before = NetworkSnapshot.of(network);

        DoEditException refusal = assertThrows(DoEditException.class,
                () -> new MultiAddLinkEdit(network, List.of(therapy), List.of(symptom), true).executeEdit());

        assertInstanceOf(AlwaysObservedVariableIsDescendantOfDecisionNode.class, refusal.getCause());
        assertTrue(before.takeAgain().changeSince(before).isEmpty());
    }
}
