/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.sdag;

import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyBranch;
import org.openmarkov.core.model.network.potential.StrategyTree;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * A strategy tree whose sub-trees may be shared by several branches, so that the strategy forms a
 * directed acyclic graph rather than a tree. Each sub-tree records the branches that lead to it; the
 * sub-trees given to its constructors must also be {@code SDAGStrategyTree}s.
 */
public class SDAGStrategyTree extends StrategyTree {

	/**
	 * The branches whose potential is this tree.
	 */
	protected Set<StrategyBranch> parents;

	public SDAGStrategyTree(Variable topVariable) {
		super(topVariable);
		initializeParents();
	}

	public SDAGStrategyTree(Variable decisionVariable, List<State> optimalStates,
			List<StrategyTree> optimalStrategyTrees) {
		super(decisionVariable, optimalStates, optimalStrategyTrees);
		initializeParents();
		updateParentsBranches();
	}

	public SDAGStrategyTree(Variable decisionVariable, List<State> optimalStates, StrategyTree strategyTree) {
		super(decisionVariable, optimalStates, strategyTree);
		initializeParents();
		updateParentsBranches();
	}

	public SDAGStrategyTree(Variable decisionVariable, List<State> optimalStates) {
		super(decisionVariable, optimalStates);
		initializeParents();
		updateParentsBranches();
	}

	/**
	 * Returns a new tree for {@code decisionVariable} that leads each state of {@code optimalStates} to
	 * the tree at the same position of {@code optimalStrategyTrees}, giving one branch to the states whose
	 * trees are equal and none to those whose tree is {@code null}; with a single tree, all the states
	 * share one branch.
	 */
	public static StrategyTree buildIntervention(List<StrategyTree> optimalStrategyTrees, Variable decisionVariable,
			List<State> optimalStates) {
		StrategyTree strategyTree = (optimalStrategyTrees.size() > 1) ?
				new SDAGStrategyTree(decisionVariable, optimalStates, optimalStrategyTrees) :
				new SDAGStrategyTree(decisionVariable, optimalStates, optimalStrategyTrees.get(0));

		return strategyTree;
	}

	private void updateParentsBranches() {
		if (branches != null) {
			for (StrategyBranch branch : branches) {
				SDAGStrategyTree branchInterv = (SDAGStrategyTree) branch.getNext();
				if (branchInterv != null) {
					branchInterv.addParent(branch);
				}
			}
		}
	}

	private void initializeParents() {
		parents = new HashSet<>();

	}

	/**
	 * Returns a copy of this tree with {@code strategyTree}, which must be an {@code SDAGStrategyTree},
	 * attached to every branch that has no sub-tree, at any depth. This tree is not changed.
	 *
	 * @param strategyTree Strategy tree
	 */
	@Override public StrategyTree concatenate(StrategyTree strategyTree) {

		return concatenate(null, (SDAGStrategyTree) strategyTree);

	}

	/**
	 * Returns a copy of this tree with {@code intervention} attached to every branch that has no
	 * sub-tree, at any depth. This tree is not changed, and {@code branchParent} has no effect.
	 *
	 * @param branchParent Parent branch
	 * @param intervention Intervention
	 */
	public StrategyTree concatenate(StrategyBranch branchParent, SDAGStrategyTree intervention) {

		SDAGStrategyTree result;
        
        Set<StrategyBranch> auxParents = new HashSet<>(parents);
		auxParents.remove(branchParent);

		//TODO Analize what happens if next line is uncommented, replacing its next line
		//The line "boolean hasOtherParents = true;" is correct, but it could be inefficient in huge networks
		//boolean hasOtherParents = auxParents.size() > 0;
		boolean hasOtherParents = true;

		if (hasOtherParents) {
			result = copy().carefreeConcatenate(intervention);
		} else {
			for (StrategyBranch branch : branches) {
				SDAGStrategyTree branchIntervention = getCoalescedInterventionBranch(branch);
				if (branchIntervention == null) {
					branch.setNext(intervention);
					intervention.parents.add(branch);
				} else {
					branchIntervention.concatenate(branch, intervention);
				}
			}
			result = this;
		}
		return result;
	}

	/**
	 * @param intervention Intervention
	 * @return It concatenates not taking care of the coalescence, because the receiving object is a copy
	 */
	private SDAGStrategyTree carefreeConcatenate(SDAGStrategyTree intervention) {

		for (StrategyBranch branch : branches) {
			SDAGStrategyTree branchIntervention = getCoalescedInterventionBranch(branch);
			if (branchIntervention == null) {
				branch.setNext(intervention);
				intervention.parents.add(branch);
			} else {
				branchIntervention.carefreeConcatenate(intervention);
			}
		}
		return this;
	}

	@Override public SDAGStrategyTree copy() {
		return (SDAGStrategyTree) copyOver(UnaryOperator.identity());
	}

	/** Copies as {@link StrategyTree#copyOver} does, into a coalesced tree whose sub-trees know the branches that lead to them. */
	@Override protected StrategyTree copyOver(UnaryOperator<Variable> variableOf) {
		SDAGStrategyTree newInt = new SDAGStrategyTree(variableOf.apply(getRootVariable()));
		for (StrategyBranch branch : getBranches()) {
			SDAGStrategyTree interv = getCoalescedInterventionBranch(branch);
			SDAGStrategyTree intervCopy = interv != null ? (SDAGStrategyTree) interv.copyOver(variableOf) : null;
			StrategyBranch newBranch = branch.copyOver(variableOf, intervCopy);
			newInt.addBranch(newBranch);
			if (intervCopy != null) {
				intervCopy.addParent(newBranch);
			}
		}
		return newInt;
	}

    /**
     * Returns the sub-tree of {@code branch}, or {@code null} if it has none.
     */
    public static SDAGStrategyTree getCoalescedInterventionBranch(StrategyBranch branch) {
		return (SDAGStrategyTree) getInterventionBranch(branch);
	}

	private void addParent(StrategyBranch newBranch) {
		parents.add(newBranch);

	}

}
