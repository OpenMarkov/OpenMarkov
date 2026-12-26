/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.component;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.gui.configuration.UserPreference;

import javax.swing.JComboBox;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.openmarkov.gui.component.DiscretizeTablePanel.LOWER_BOUND_SYMBOL_COLUMN_INDEX;
import static org.openmarkov.gui.component.DiscretizeTablePanel.UPPER_BOUND_SYMBOL_COLUMN_INDEX;
import static org.openmarkov.gui.component.DiscretizeTablePanel.UPPER_BOUND_VALUE_COLUMN_INDEX;

/**
 * In the table of the intervals that reveal the child of a link, the bracket that the user chooses is the one the link
 * has afterwards; the bracket of a neighbouring interval that starts or ends at the same value changes with it, in the
 * same step.
 *
 * @author Manuel Arias
 */
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The clicks need a screen")
class TheBracketChosenForARevealedIntervalIsThatOfTheLinkTest {

    private static final String[] COLUMNS = {"Id", "Name", "(", "Low", ",", "High", ")"};

    private static boolean ignoreStorage;

    private final ProbNet net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
    private final Node age = net.addNode(new Variable("Age"), NodeType.CHANCE);
    private final Node test = net.addNode(new Variable("Test", "negative", "positive"), NodeType.CHANCE);

    @BeforeAll static void leaveThePreferencesAlone() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    TheBracketChosenForARevealedIntervalIsThatOfTheLinkTest() {
        net.addLink(age, test, true);
    }

    @Test void theBracketOfTheOnlyIntervalChanges() {
        RevelationArcDiscretizeTablePanel panel = panelFor(interval(true, Double.NEGATIVE_INFINITY, 10, false));

        choose(panel, 0, UPPER_BOUND_SYMBOL_COLUMN_INDEX, "]");
        assertEquals("[-Infinity, 10.0]", revealed());
        assertEquals("]", panel.getValuesTable().getValueAt(0, UPPER_BOUND_SYMBOL_COLUMN_INDEX, null));

        choose(panel, 0, UPPER_BOUND_SYMBOL_COLUMN_INDEX, "]");
        assertEquals("[-Infinity, 10.0]", revealed());

        net.getPNESupport().undo();
        assertEquals("[-Infinity, 10.0)", revealed());
        assertFalse(net.getPNESupport().getCanUndo());
    }

    @Test void theNeighbourThatMeetsItChangesInTheSameStep() {
        RevelationArcDiscretizeTablePanel panel = panelFor(interval(true, 0, 10, false), interval(true, 10, 20, true));

        choose(panel, 0, UPPER_BOUND_SYMBOL_COLUMN_INDEX, "]");
        assertEquals("[0.0, 10.0] (10.0, 20.0]", revealed());
        choose(panel, 1, LOWER_BOUND_SYMBOL_COLUMN_INDEX, "[");
        assertEquals("[0.0, 10.0) [10.0, 20.0]", revealed());

        net.getPNESupport().undo();
        assertEquals("[0.0, 10.0] (10.0, 20.0]", revealed());
    }

    @Test void theNeighbourThatDoesNotMeetItStaysAsItIs() {
        RevelationArcDiscretizeTablePanel panel = panelFor(interval(true, 0, 10, false), interval(true, 15, 20, true));

        choose(panel, 0, UPPER_BOUND_SYMBOL_COLUMN_INDEX, "]");

        assertEquals("[0.0, 10.0] [15.0, 20.0]", revealed());
    }

    @Test void aClickOnALimitShowsNoButtonOfInfinity() {
        RevelationArcDiscretizeTablePanel panel = panelFor(interval(true, 0, 10, false));

        TheButtonsOfInfinityAppearOnTheLimitTheyChangeTest.click(panel, 0, UPPER_BOUND_VALUE_COLUMN_INDEX);

        assertFalse(panel.getPositiveInfinityButton().isVisible());
    }

    private RevelationArcDiscretizeTablePanel panelFor(PartitionedInterval... intervals) {
        for (PartitionedInterval interval : intervals) {
            link().addRevealingInterval(interval);
        }
        net.getPNESupport().setWithUndo(true);
        RevelationArcDiscretizeTablePanel panel = new RevelationArcDiscretizeTablePanel(COLUMNS, link());
        panel.setPartitionedInterval();
        return panel;
    }

    private static PartitionedInterval interval(boolean leftClosed, double min, double max, boolean rightClosed) {
        return new PartitionedInterval(leftClosed, min, max, rightClosed);
    }

    /** Chooses the bracket in the list of its cell. */
    private static void choose(DiscretizeTablePanel panel, int row, int column, String bracket) {
        panel.getValuesTable().onScrollableTable(table -> {
            table.editCellAt(row, column - 1);
            ((JComboBox<?>) table.getEditorComponent()).setSelectedItem(bracket);
        });
    }

    private Link<Node> link() {
        return net.getLink(age, test, true);
    }

    private String revealed() {
        return link().getRevealingIntervals().stream()
                     .map(interval -> (interval.isLeftClosed() ? "[" : "(") + interval.getMin() + ", " + interval.getMax()
                             + (interval.getBelongsToLeftSide(1) ? "]" : ")"))
                     .collect(Collectors.joining(" "));
    }
}
