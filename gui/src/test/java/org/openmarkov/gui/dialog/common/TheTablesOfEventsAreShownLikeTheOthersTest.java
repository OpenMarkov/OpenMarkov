/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the relation of an event, the table names each parent, paints every column of parameters alike and finds the cell
 * clicked, and the lists of distributions and parametrizations are in the order of their texts.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The tables need a screen")
class TheTablesOfEventsAreShownLikeTheOthersTest {

    private DistributionTablePotentialPanel panel;
    private JTable names;
    private JTable values;

    private void openTheRelation() throws Exception {
        Variable sex = new Variable("Sex", "woman", "man");
        Variable onset = new Variable("Onset", "no", "yes");
        onset.setVariableType(VariableType.EVENT);
        ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());
        net.addNode(sex, NodeType.CHANCE);
        Node onsetNode = net.addNode(onset, NodeType.EVENT);
        net.addLink(net.getNode(sex), onsetNode, true);
        onsetNode.setPotential(new DistributionTablePotential(new ArrayList<>(List.of(onset, sex)),
                                                              PotentialRole.CONDITIONAL_PROBABILITY, "Exact", "Nu"));
        SwingUtilities.invokeAndWait(() -> {
            panel = new DistributionTablePotentialPanel(onsetNode);
            panel.getTableWithEventsPanel().getEventValuesTable().onStickyTable(table -> names = table);
            panel.getTableWithEventsPanel().getEventValuesTable().onScrollableTable(table -> values = table);
        });
    }

    @Test void theFirstColumnNamesTheParents() throws Exception {
        openTheRelation();

        assertEquals("Sex", names.getValueAt(0, 0));
    }

    @Test void everyColumnOfParametersIsPaintedAsOneThatCanBeWritten() throws Exception {
        openTheRelation();

        List<Color> backgrounds = IntStream.range(0, values.getColumnCount())
                                           .mapToObj(column -> background(values, 1, column)).toList();

        assertEquals(2, backgrounds.size());
        assertEquals(1, backgrounds.stream().distinct().count(), backgrounds.toString());
        assertFalse(backgrounds.contains(background(names, 1, 0)));
        assertEquals(background(names, 0, 0), background(values, 0, 0));
    }

    @Test void aClickFindsItsCell() throws Exception {
        openTheRelation();

        SwingUtilities.invokeAndWait(() -> {
            values.setSize(values.getPreferredSize());
            Rectangle cell = values.getCellRect(1, 1, false);
            MouseEvent click = new MouseEvent(values, MouseEvent.MOUSE_CLICKED, 0, 0, (int) cell.getCenterX(),
                                              (int) cell.getCenterY(), 1, false, MouseEvent.BUTTON1);
            values.dispatchEvent(click);
        });

        TableWithEventsPanel table = panel.getTableWithEventsPanel();
        assertEquals(List.of(1, 2), List.of(table.selectedRow, table.selectedColumn));
        assertTrue(values.isEditing());
        assertEquals(List.of(1, 1), List.of(values.getEditingRow(), values.getEditingColumn()));
    }

    @Test void theListsAreInTheOrderOfTheirTexts() throws Exception {
        openTheRelation();
        List<JComboBox<?>> lists = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> addTheListsOf(panel, lists));
        JComboBox<?> distributions = lists.getFirst();

        List<String> texts = items(distributions).stream().map(DistributionTexts::ofTableDistribution).toList();
        assertEquals(texts.stream().sorted().toList(), texts);

        for (String distribution : items(distributions)) {
            SwingUtilities.invokeAndWait(() -> distributions.setSelectedItem(distribution));
            List<String> parametrizations = items(lists.getLast()).stream().map(
                    parametrization -> DistributionTexts.ofTableParametrization(distribution, parametrization)).toList();
            assertEquals(parametrizations.stream().sorted().toList(), parametrizations);
        }
    }

    private static Color background(JTable table, int row, int column) {
        Color[] background = new Color[1];
        try {
            SwingUtilities.invokeAndWait(() -> background[0] =
                    table.prepareRenderer(table.getCellRenderer(row, column), row, column).getBackground());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return background[0];
    }

    private static List<String> items(JComboBox<?> list) {
        return IntStream.range(0, list.getItemCount()).mapToObj(i -> (String) list.getItemAt(i)).toList();
    }

    private static void addTheListsOf(Container container, List<JComboBox<?>> lists) {
        for (Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> list) {
                lists.add(list);
            } else if (component instanceof Container inner) {
                addTheListsOf(inner, lists);
            }
        }
    }
}
