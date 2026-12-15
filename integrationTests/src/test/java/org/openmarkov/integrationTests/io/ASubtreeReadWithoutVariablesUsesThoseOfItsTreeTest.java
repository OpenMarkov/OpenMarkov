/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.io;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The subtrees of the tree of "Robot has coffee [1]" are written without their variables, and they are read as
 * questions of the tree. After a variable is added to the tree, the tree has it once and keeps its subtrees.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class ASubtreeReadWithoutVariablesUsesThoseOfItsTreeTest {

    @Test void aVariableAddedToTheTreeIsOnceInIt() throws Exception {
        ProbNet probNet = new PGMXReader().read(
                Networks.getNetworks().filter(url -> url.getPath().endsWith("/pomdp/POMDP-coffee-robot.pgmx"))
                        .findFirst().orElseThrow()).probNet();
        TreeADDPotential tree = (TreeADDPotential) probNet.getNode("Robot has coffee [1]").getPotentials().getFirst();
        Variable added = probNet.getVariable("Raining outside [0]");

        TreeADDPotential withAdded = (TreeADDPotential) tree.addVariable(added);

        assertEquals(1, Collections.frequency(withAdded.getVariables(), added));
        long subtrees = withAdded.getBranches().stream()
                                 .filter(branch -> !branch.isReference() && branch.getSubtree() != null).count();
        assertTrue(subtrees > 1, "The tree must have several subtrees");
    }
}
