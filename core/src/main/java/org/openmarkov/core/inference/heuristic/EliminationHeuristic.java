/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference.heuristic;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.base.UsesVariable;
import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class of the heuristics that choose the order in which variable elimination removes the variables of a
 * network. It listens to the edits of the network to forget the variables that are removed.
 *
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({ProbNet.class, List.class}))
public abstract class EliminationHeuristic implements PNEditListener {

	// Attributes
	/**
	 * A pointer to the received {@code ProbNet}.
	 */
	protected final ProbNet probNet;

	/**
	 * The variables still to eliminate, in groups that are eliminated from the last to the first.
	 */
	protected final List<List<Variable>> variablesToEliminate;

	/**
	 * The nodes of {@link #variablesToEliminate}, in the same groups.
	 */
	protected final List<List<Node>> nodesToEliminate;

	// Constructor

	/**
	 * Variables will be eliminated from the last array to the first. The heuristic keeps the network itself, not a
	 * copy, and copies the lists, leaving out the variables that are not in the network and the lists left empty.
	 *
	 * @param probNet              a network, which can contain decisions
	 */
	public EliminationHeuristic(ProbNet probNet, List<List<Variable>> variablesToEliminate) {
		// TODO Revisar todas las heuristicas que suponian que trabajaban con una copia
		this.probNet = probNet;

		// Make a deep copy of variablesToEliminate
		this.variablesToEliminate = new ArrayList<>(variablesToEliminate.size());
		for (List<Variable> list : variablesToEliminate) {
			List<Variable> listOfVariables = new ArrayList<>(list.size());
			for (Variable variable : list) {
				if (probNet.containsVariable(variable)) {
					listOfVariables.add(variable);
				}
			}
			// Solving issue #227
			// https://bitbucket.org/cisiad/org.openmarkov.issues/issue/227/inconsistency-between-the-lists
			// Making consistent the way both lists are created
            if (!listOfVariables.isEmpty()) {
				this.variablesToEliminate.add(listOfVariables);
			}
		}

		this.nodesToEliminate = new ArrayList<>(variablesToEliminate.size());
		for (List<Variable> variables : this.variablesToEliminate) {
			List<Node> nodes = new ArrayList<>(variables.size());
			for (Variable variable : variables) {
				nodes.add(probNet.getNode(variable));
			}
            if (!nodes.isEmpty()) {
				this.nodesToEliminate.add(nodes);
			}
		}
	}

	// Methods

	/**
	 * @return The {@code Variable} the heuristic suggests to
	 * eliminate.
	 */
	public abstract Variable getVariableToDelete();
    
    /**
     * After an edit that removes a node, removes its variable from the last group to eliminate, if it is there, and
     * drops that group when it becomes empty.
     */
    @Override public void afterEditExecutes(PNEdit edit) {
        Variable removedVariable = getEventVariable(edit);
		if (removedVariable != null) {
			int listOfListsIndex = variablesToEliminate.size() - 1;
			if (listOfListsIndex >= 0) {
				int listIndex = variablesToEliminate.get(listOfListsIndex).indexOf(removedVariable);
				if (listIndex >= 0) {
					variablesToEliminate.get(listOfListsIndex).remove(listIndex);
				}
				if (variablesToEliminate.get(listOfListsIndex).isEmpty()) {
					variablesToEliminate.remove(listOfListsIndex);
				}
				if (listIndex >= 0) {
					nodesToEliminate.get(listOfListsIndex).remove(listIndex);
				}
				// Solving issue #227
				// https://bitbucket.org/cisiad/org.openmarkov.issues/issue/227/inconsistency-between-the-lists
				// Making consistent the way the undoableEditHappened is executed in both lists
				if (nodesToEliminate.get(listOfListsIndex).isEmpty()) {
					nodesToEliminate.remove(listOfListsIndex);
				}
			}
		}
	}

	/**
	 * Returns the variable of the edit if it implements {@link UsesVariable}, as the edits that remove a node do, or
	 * null otherwise.
	 */
    protected static @Nullable Variable getEventVariable(PNEdit edit) {
        if (edit instanceof UsesVariable usesVariableEdit) {
            return usesVariableEdit.getVariable();
		}
        return null;
	}

	/**
	 * @return The class name + list of list of variables to eliminate.
	 */
	public String toString() {
        String string = this.getClass().getSimpleName() + " : ";
		int numLists = variablesToEliminate.size();
		for (int i = numLists - 1; i >= 0; i--) {
			List<Variable> variables = variablesToEliminate.get(i);
			boolean decision = false;
			if (variables.size() == 1) {
				decision = probNet.getNode(variables.get(0)).getNodeType() == NodeType.DECISION;
			}
			if (decision) {
				string += "{";
			} else {
				string += "[";
			}
			for (int j = 0; j < variables.size(); j++) {
				string += variables.get(j).getName();
				if (j < variables.size() - 1) {
					string += ",";
				}
			}
			if (decision) {
				string += "}";
			} else {
				string += "]";
			}
		}
		return string;
	}

	/** Returns the number of groups of variables still to eliminate, not the number of variables. */
	public int getNumVariablesToEliminate() {
		return variablesToEliminate.size();
	}

}
