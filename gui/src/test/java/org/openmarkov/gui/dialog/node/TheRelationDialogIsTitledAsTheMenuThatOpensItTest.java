/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.gui.configuration.UserPreference;

import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The window of the relation of a node is titled as the menu entry that opens it: «Edit» or «View», and «utility» for
 * a utility node or «probability» for the others, followed by the name of the node.
 *
 * @author Manuel Arias
 */
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class TheRelationDialogIsTitledAsTheMenuThatOpensItTest {

    private static boolean ignoreStorage;

    /** Building the dialog must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void aChanceNodeToEdit() throws Exception {
        assertEquals("Edit probability: Disease", titleOfTheRelationOf("Disease", false));
    }

    @Test void aChanceNodeToView() throws Exception {
        assertEquals("View probability: Disease", titleOfTheRelationOf("Disease", true));
    }

    @Test void aUtilityNodeToEdit() throws Exception {
        assertEquals("Edit utility: Cost", titleOfTheRelationOf("Cost", false));
    }

    @Test void aUtilityNodeToView() throws Exception {
        assertEquals("View utility: Cost", titleOfTheRelationOf("Cost", true));
    }

    /** Builds the relation dialog of {@code node} in a network of its own and returns its title. */
    private static String titleOfTheRelationOf(String node, boolean readOnly) throws Exception {
        ProbNet net = anInfluenceDiagram();
        String[] title = new String[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                PotentialEditDialog dialog = new PotentialEditDialog(null, net.getNode(node), readOnly);
                title[0] = dialog.getTitle();
                dialog.dispose();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        return title[0];
    }

    /** A chance node "Disease" and a utility "Cost" that depends on it. */
    private static ProbNet anInfluenceDiagram() {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.setName("titles");
        Variable disease = new Variable("Disease", "absent", "present");
        Variable cost = new Variable("Cost");
        net.addNode(disease, NodeType.CHANCE);
        net.getNode(disease).setPotential(new UniformPotential(List.of(disease), PotentialRole.CONDITIONAL_PROBABILITY));
        net.addNode(cost, NodeType.UTILITY);
        cost.setDecisionCriterion(new Criterion());
        net.addLink(disease, cost, true);
        net.getNode(cost).setPotential(new ExactDistrPotential(List.of(cost, disease), PotentialRole.UNSPECIFIED,
                                                               new double[]{0.0, -0.25}));
        return net;
    }
}
