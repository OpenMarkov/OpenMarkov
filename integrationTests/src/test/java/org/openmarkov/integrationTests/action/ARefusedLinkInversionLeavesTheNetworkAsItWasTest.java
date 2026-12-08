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
import org.openmarkov.core.action.base.linkEdits.InvertLinkEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In ID-Monty-Hall-spanish-1-0.pgmx the link from «Puerta escogida 2», whose relation is a tree, to the utility
 * «Premio» cannot be inverted, because a utility node cannot be a parent. In a network without history, the refusal
 * leaves the network as it was, and the tree without «Premio».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ARefusedLinkInversionLeavesTheNetworkAsItWasTest {

    @Test void inANetworkWithoutHistory() throws Exception {
        URL file = Networks.getNetworks()
                           .filter(network -> network.getPath().endsWith("/id/1-0/ID-Monty-Hall-spanish-1-0.pgmx"))
                           .findFirst().orElseThrow();
        ProbNet network = new PGMXReader().read(file).probNet();
        Node door = network.getNode("Puerta escogida 2");
        Node prize = network.getNode("Premio");
        List<Variable> variablesOfTheTree = List.copyOf(door.getPotential().getVariables());
        NetworkSnapshot before = NetworkSnapshot.of(network);

        assertThrows(DoEditException.class,
                () -> new InvertLinkEdit(network, door.getVariable(), prize.getVariable(), true).executeEdit());

        assertEquals(variablesOfTheTree, door.getPotential().getVariables());
        assertTrue(before.takeAgain().changeSince(before).isEmpty());
    }
}
