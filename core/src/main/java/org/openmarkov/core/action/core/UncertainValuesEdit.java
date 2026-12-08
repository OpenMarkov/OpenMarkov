/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;

import java.util.List;

/**
 * Edit that modifies the uncertain values and numeric values of a single column in a
 * node's potential table. Used for sensitivity analysis parameters. If the potential of the node is a plain
 * {@link TablePotential}, it is replaced with an {@link UncertainTablePotential} with the same values.
 *
 * @author mluque
 * @version 1
 */
@SuppressWarnings("serial") public class UncertainValuesEdit extends PNEdit {
    private final List<Double> newValuesColumn;
    private final List<UncertainValue> newUncertainColumn;
    private final int basePosition;
    private final Node node;
    private final boolean isChanceVariable;
    /**
     * Selected column in the values table
     */
    private final int selectedColumn;
    
    /**
     * @param basePosition     the position in the table of the first cell of the column
     * @param selectedColumn   the selected column in the values table
     * @param isChanceVariable whether the column has a cell for each state of the node's variable; otherwise it has
     *                         a single cell
     */
    public UncertainValuesEdit(Node node, List<UncertainValue> uncertainColumn, List<Double> valuesColumn,
                               int basePosition, int selectedColumn, boolean isChanceVariable) {
        super(node.getProbNet());
        this.node = node;
        this.isChanceVariable = isChanceVariable;
        newUncertainColumn = uncertainColumn;
        newValuesColumn = valuesColumn;
        this.basePosition = basePosition;
        this.selectedColumn = selectedColumn;
    }
    
    public int getBasePosition() {
        return basePosition;
    }
    
    public boolean isChanceVariable() {
        return isChanceVariable;
    }
    
    public Node getNode() {
        return node;
    }
    
    public int getSelectedColumn() {
        return selectedColumn;
    }
    
    private TablePotential getPotential() {
        if (node.getPotentials().get(0) instanceof TablePotential) {
            return (TablePotential) (node.getPotentials().get(0));
        }
        // 19/05/2024 - first attempt to DESnets PSA; currently only working with DistributionTablePotential and TransitionTablePotential
        if (node.getPotentials().get(0) instanceof TransitionTablePotential) {
            return ((TransitionTablePotential) (node.getPotentials().get(0))).getTablePotential();
        }
        if (node.getPotentials().get(0) instanceof DistributionTablePotential) {
            return ((DistributionTablePotential) node.getPotentials().get(0)).getTableWithEvents().getTablePotential();
        }
        if (node.getPotentials().get(0) instanceof ExactDistrPotential) {
            return ((ExactDistrPotential) (node.getPotentials().get(0))).getTablePotential();
        }
        return null;
    }
    
    public Variable getVariable() {
        return node.getVariable();
    }
    
    @Override protected void doEdit() {
        TablePotential potential = prepareUncertainPotential();
        potential.setUncertainValuesConsistently(newUncertainColumn, newValuesColumn, basePosition);
    }

    /**
     * Returns the {@link TablePotential} that will store the uncertain values, upgrading the node's
     * plain {@link TablePotential} to an {@link UncertainTablePotential} when needed.
     *
     * <p>A plain {@code TablePotential} rejects uncertain values. A node
     * normally starts without uncertainty, so the first edit must replace its potential with an
     * {@code UncertainTablePotential} that keeps the same values, role and metadata.
     *
     * @return a potential able to carry uncertain values
     * @throws UnsupportedOperationException if the potential of the node has no table, or if its table is a plain
     *                                       {@code TablePotential} inside another potential
     */
    private TablePotential prepareUncertainPotential() {
        TablePotential working = getPotential();
        if (working == null) {
            throw new UnsupportedOperationException(
                    "Uncertain values are not supported for the potential of node " + node.getName() + ".");
        }
        if (working instanceof UncertainTablePotential) {
            return working;   // already uncertainty-capable (includes ExactDistrPotential's inner table)
        }
        Potential raw = node.getPotentials().get(0);
        if (raw != working) {
            // 'working' is a plain TablePotential wrapped inside another potential (e.g. a Transition or
            // Distribution table). Upgrading it would require replacing it inside its wrapper, which is
            // not supported here; fail with a clear message instead of an opaque one further down.
            throw new UnsupportedOperationException(
                    "Editing uncertain values is not supported for potentials of type "
                    + raw.getClass().getSimpleName() + " whose inner table carries no uncertainty.");
        }
        UncertainTablePotential upgraded = upgradeToUncertain(working);
        node.setPotential(upgraded);
        return upgraded;
    }

    /**
     * Builds an {@link UncertainTablePotential} equivalent to {@code source}: same variables, role,
     * numeric values (cloned) and metadata.
     */
    private static UncertainTablePotential upgradeToUncertain(TablePotential source) {
        UncertainTablePotential upgraded = new UncertainTablePotential(
                source.getVariables(), source.getPotentialRole(), source.getValues().clone());
        upgraded.properties = source.properties;
        if (source.isAdditive()) {
            upgraded.setCriterion(source.getCriterion());
        }
        return upgraded;
    }
}