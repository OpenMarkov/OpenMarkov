/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;
import org.openmarkov.gui.exception.MismatchedValueException;

import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Dialog to edit a parameter of a relation, such as the mean of a «Conditional Gaussian»: a table with a number for
 * each configuration of the parents of the node. The table belongs to a node that stands for the parameter, in a
 * network of its own.
 *
 * @author Manuel Arias
 */
@SuppressWarnings("serial") public class RelationParameterDialog extends PotentialEditDialog {

    /** What the parameter is, such as «a variance», if OK must refuse a number not greater than 0; otherwise null. */
    private final @Nullable String positiveNumber;

    private RelationParameterDialog(Window owner, Node parameter, @Nullable String positiveNumber, boolean readOnly)
            throws ThereIsNoPotentialInNodeException {
        super(owner, parameter, readOnly);
        this.positiveNumber = positiveNumber;
        this.potentialEditPanel.hidePotentialType();
        String name = parameter.getName();
        this.setTitle((readOnly ? "View " : "Edit ") + name.substring(0, 1).toLowerCase() + name.substring(1));
    }

    /**
     * Shows a parameter of {@code relation} and waits until the user closes the dialog.
     *
     * @param name      the name of the parameter, such as «Mean»
     * @param parameter the parameter, which is not changed
     * @param positive  whether OK must refuse a number that is not greater than 0
     * @return the parameter as the user leaves it; {@code null} if the user cancels or {@code readOnly}
     */
    public static @Nullable Potential edit(Window owner, Potential relation, String name, Potential parameter,
                                           boolean positive, boolean readOnly) {
        List<Variable> parents = relation.getVariables().subList(1, relation.getNumVariables());
        try {
            if (!(parameter instanceof TablePotential table) || !parents.containsAll(table.getVariables())) {
                return editAsItIs(owner, parameter, readOnly);
            }
            Node node = nodeOf(name + " of " + relation.getVariable(0).getName(), table, parents);
            String positiveNumber = positive && !readOnly ? "a " + name.toLowerCase() : null;
            var dialog = new RelationParameterDialog(owner, node, positiveNumber, readOnly);
            return dialog.requestValues() == ChosenOption.Ok && !readOnly ? parameterOf(node, parents) : null;
        } catch (ThereIsNoPotentialInNodeException e) {
            throw new UnrecoverableException(e);
        }
    }

    /** Shows a parameter that is not a table over the parents, such as a tree, in the dialog of its type of relation. */
    private static @Nullable Potential editAsItIs(Window owner, Potential parameter, boolean readOnly)
            throws ThereIsNoPotentialInNodeException {
        Node node = new ProbNet(MIDType.getUniqueInstance()).addPotential(parameter.copy());
        var dialog = new PotentialEditDialog(owner, node, readOnly);
        return dialog.requestValues() == ChosenOption.Ok && !readOnly ? node.getPotential() : null;
    }

    /** A node, in a network of its own, whose table of values over {@code parents} is {@code parameter}. */
    static Node nodeOf(String name, TablePotential parameter, List<Variable> parents) {
        TablePotential table = over(parents, parameter);
        List<Variable> variables = new ArrayList<>(parents);
        variables.addFirst(new Variable(name));
        ExactDistrPotential values = new ExactDistrPotential(variables, PotentialRole.UNSPECIFIED, table.getValues());
        values.setUncertainValues(table.getUncertainValues());
        values.setComment(parameter.getComment());
        ProbNet network = new ProbNet(MIDType.getUniqueInstance());
        network.addNode(variables.getFirst(), NodeType.UTILITY);
        return network.addPotential(values);
    }

    /** The table of {@code node}, made by {@link #nodeOf}, as a parameter over {@code parents}. */
    static TablePotential parameterOf(Node node, List<Variable> parents) throws ThereIsNoPotentialInNodeException {
        Potential values = node.getPotential();
        TablePotential parameter = over(parents, ((ExactDistrPotential) values).getTablePotential());
        parameter.setComment(values.getComment());
        return parameter;
    }

    /** The numbers of {@code table}, with their uncertainty, over {@code variables}, which include those of the table. */
    private static TablePotential over(List<Variable> variables, TablePotential table) {
        UncertainValue[] uncertainValues = table.getUncertainValues();
        TablePotential whole = uncertainValues == null
                ? new TablePotential(variables, PotentialRole.CONDITIONAL_PROBABILITY)
                : new UncertainTablePotential(variables, PotentialRole.CONDITIONAL_PROBABILITY);
        double[] values = new double[whole.getValues().length];
        UncertainValue[] newUncertainValues = new UncertainValue[values.length];
        for (int i = 0; i < values.length; i++) {
            int[] states = whole.getConfiguration(i);
            int position = 0;
            for (int j = 0; j < table.getNumVariables(); j++) {
                position += table.getOffsets()[j] * states[variables.indexOf(table.getVariable(j))];
            }
            values[i] = table.getValues()[position];
            newUncertainValues[i] = uncertainValues == null ? null : uncertainValues[position];
        }
        whole.setValues(values);
        whole.setUncertainValues(uncertainValues == null ? null : newUncertainValues);
        return whole;
    }

    /** Refuses a number that is not positive when the parameter must be. */
    @Override protected boolean doOkClickBeforeHide() throws BinomialPotentialWrongValueException.ThetaValueIsWrong,
            BinomialPotentialWrongValueException.NValuesIsWrong, DoEditException, ThereIsNoPotentialInNodeException {
        this.potentialEditPanel.stopCellEditing();
        if (positiveNumber != null) {
            for (double value : ((ExactDistrPotential) this.node.getPotential()).getValues()) {
                if (!(value > 0)) {
                    throw new UnrecoverableException(new MismatchedValueException(positiveNumber + " greater than 0", value));
                }
            }
        }
        return super.doOkClickBeforeHide();
    }
}
