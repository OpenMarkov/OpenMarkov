/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import org.openmarkov.core.exception.IntervalsAreNotEvenException;
import org.openmarkov.core.exception.IntervalsAreNotMultipleOf3Exception;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.SumPotential;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Static operations on utilities: scaling the potentials of the utility nodes of a network by the scales of their
 * criteria, and the sums over cycles (Riemann sums and half-cycle corrections) defined in Elbasha 2016.
 */
public class UtilityOperations {

	/**
	 * A sum of utilities leaves a scale or a discount to its parents, but a product, a formula or
	 * any other combination receives it once, itself. A utility node below one of those, even
	 * through sums, must not be scaled: its factor is applied there. Returns whether {@code utilityNode} is such a
	 * node.
	 */
	public static boolean getsItsFactorBelow(Node utilityNode) {
		for (Node child : utilityNode.getChildren()) {
			if (child.getNodeType() == NodeType.UTILITY
					&& (!(child.getPotential() instanceof SumPotential) || getsItsFactorBelow(child))) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Gives a copy of its own to the sums that leave their factor to a utility node when another child of the node
	 * applies it ({@link #getsItsFactorBelow}): those sums use the copy, which receives the factor, and the rest
	 * of the children use the node, which does not.
	 *
	 * @param probNet Network, which is modified
	 */
	public static void separateUtilitiesSharedBySumsAndOthers(ProbNet probNet) {
		if (probNet.getNodes(NodeType.UTILITY).stream().allMatch(node -> sumsWithoutItsFactor(node).isEmpty())) {
			return;
		}
		// From the children to the parents: the copy of a sum is one more sum that uses the parents of that sum
		for (Node node : ProbNetOperations.sortTopologically(probNet).reversed()) {
			List<Node> sums = sumsWithoutItsFactor(node);
			if (!sums.isEmpty()) {
				Node copy = copyWithTheSameParents(probNet, node);
				for (Node sum : sums) {
					probNet.removeLink(node, sum, true);
					probNet.addLink(copy, sum, true);
					Potential ofTheSum = sum.getPotential().copy();
					ofTheSum.replaceVariable(node.getVariable(), copy.getVariable());
					sum.setPotential(ofTheSum);
				}
			}
		}
	}

	/** Returns the sums that leave their factor to {@code node} when it is a utility node that does not receive it. */
	private static List<Node> sumsWithoutItsFactor(Node node) {
		if (node.getNodeType() != NodeType.UTILITY || !getsItsFactorBelow(node)) {
			return List.of();
		}
		return node.getChildren().stream().filter(child -> child.getNodeType() == NodeType.UTILITY
				&& child.getPotential() instanceof SumPotential && !getsItsFactorBelow(child)).toList();
	}

	/** Adds to {@code probNet} a utility node like {@code node}, with another name, and returns it. */
	private static Node copyWithTheSameParents(ProbNet probNet, Node node) {
		Variable variable = new Variable(node.getVariable());
		variable.setDecisionCriterion(node.getVariable().getDecisionCriterion());
		variable.setBaseName(variable.getBaseName() + " (in sums)");
		while (probNet.containsVariable(variable.getName())) {
			variable.setBaseName(variable.getBaseName() + "'");
		}
		Node copy = probNet.addNode(variable, NodeType.UTILITY);
		node.getParents().forEach(parent -> probNet.addLink(parent, copy, true));
		List<Potential> potentials = new ArrayList<>();
		for (Potential potential : node.getPotentials()) {
			Potential ofTheCopy = potential.copy();
			ofTheCopy.replaceVariable(node.getVariable(), variable);
			potentials.add(ofTheCopy);
		}
		copy.setPotentials(potentials);
		return copy;
	}

	/**
	 * The names that say a criterion is a cost, in English, Spanish, German, Italian, French, Portuguese and
	 * Dutch, as {@link Criterion#nameKey} gives them.
	 */
	private static final Set<String> NAMES_OF_A_COST = Set.of("cost", "costs", "coste", "costes", "costo", "costos",
			"kosten", "costi", "coût", "coûts", "cout", "couts", "custo", "custos");

	/**
	 * Whether a cost would add to the other criteria, because no scale is negative. A criterion is a cost when
	 * its role is the cost and either its name says so or another criterion has the role of the effectiveness.
	 */
	public static boolean costIsAdded(List<Criterion> criteria) {
		boolean thereIsAnEffectiveness = criteria.stream().anyMatch(
				criterion -> criterion.getCECriterion() == Criterion.CECriterion.Effectiveness);
		return criteria.stream().anyMatch(criterion -> criterion.getCECriterion() == Criterion.CECriterion.Cost
						&& (thereIsAnEffectiveness
						|| NAMES_OF_A_COST.contains(Criterion.nameKey(criterion.getCriterionName()))))
				&& criteria.stream().noneMatch(criterion -> criterion.getUnicriterizationScale() < 0);
	}

	/**
	 * Transform a multicriteria net into an unicriterion net. The potentials of each utility node that has a
	 * criterion, and whose factor is not applied below it ({@link #getsItsFactorBelow}), are replaced by copies
	 * multiplied by the unicriterion scale of the criterion; such a node without potentials is removed. A sum that
	 * leaves its factor to a node that is not scaled first gets a copy of it
	 * ({@link #separateUtilitiesSharedBySumsAndOthers}).
	 *
	 * @param probNet Network, which is modified
	 */
	public static void transformToUnicriterion(ProbNet probNet) {
		separateUtilitiesSharedBySumsAndOthers(probNet);
//		Criterion globalCriterion = new Criterion(Criterion.C_GLOBALCRITERION);

		for (Node utilityNode : probNet.getNodes(NodeType.UTILITY)) {
			Criterion decisionCriterion = utilityNode.getVariable().getDecisionCriterion();
			if (decisionCriterion != null && !getsItsFactorBelow(utilityNode)) {
                double scale = decisionCriterion.getUnicriterizationScale();
				// Get the actual criterion scale
				List<Potential> utilityPotentials = utilityNode.getPotentials();

				if (!utilityPotentials.isEmpty()) {
                    List<Potential> scaledPotentials = new ArrayList<>();
					for (Potential potential : utilityPotentials) {
							Potential scaledPotential = potential.deepCopy(probNet);
                        try {
                            scaledPotential.scalePotential(scale);
                        } catch (NotSupportedOperationException e) {
                            throw new UnreachableException(e);
                        }
                        scaledPotentials.add(scaledPotential);
					}
                    utilityNode.setPotentials(scaledPotentials);

				} else {
					// TODO - Check if we must remove the potential and node
					// Remove the potential and the node
					probNet.removePotentials(utilityPotentials);
					probNet.removeNode(utilityNode);
				}
//				utilityNode.getVariable().setDecisionCriterion(globalCriterion);
			}
		}
	}

	/**
	 * Transform the probNet scaling the utility potentials with the cost-effectiveness scale. Each utility node that
	 * has a criterion, and whose factor is not applied below it ({@link #getsItsFactorBelow}), gets a copy of its
	 * first potential multiplied by that scale as its only potential; if the scale is 0, the node is removed. A sum
	 * that leaves its factor to a node that is not scaled first gets a copy of it
	 * ({@link #separateUtilitiesSharedBySumsAndOthers}).
	 *
	 * @param probNet transformed probNet
	 */
	public static void applyCEUtilityScaling(ProbNet probNet) {
		separateUtilitiesSharedBySumsAndOthers(probNet);
		for (Node utilityNode : probNet.getNodes(NodeType.UTILITY)) {
			if (utilityNode.getVariable().getDecisionCriterion() != null && !getsItsFactorBelow(utilityNode)) {
				// Save the actual criterion scale
				double scale = utilityNode.getVariable().getDecisionCriterion().getCeScale();
				if (scale != 0) {
					// Transform the potential with the scale
					Potential potential = utilityNode.getPotentials().get(0).deepCopy(probNet);
                    try {
                        potential.scalePotential(scale);
                    } catch (NotSupportedOperationException e) {
                        throw new UnreachableException(e);
                    }
                    utilityNode.setPotential(potential);
				} else {
					// Remove the potential and the node
					probNet.removePotentials(utilityNode.getPotentials());
					probNet.removeNode(utilityNode);
				}
			}
		}
	}

	/**
	 * Left Riemann sum defined in Elbasha 2016
	 *
	 * @param values        Array of values where each value represents the value of the cycle defined by the index in the array
	 * @param lenghtOfCycle Number of cycles in a year (For example, with monthly cycles, n = 12)
	 * @return result of applying the Left Riemann sum
	 */
	public static double applyLeftRiemannSum(double[] values, int lenghtOfCycle) {
		double[] newValues = new double[values.length];
		double summatory = 0;
		int numberOfCycles = values.length / lenghtOfCycle;
		for (int k = 1; k < numberOfCycles; k++) {
			newValues[k] = values[k - 1];
			summatory += newValues[k];
		}

		summatory = (1.0 / lenghtOfCycle) * summatory;
		return summatory;
	}

	/**
	 * Right Riemann sum defined in Elbasha 2016
	 *
	 * @param values        Array of values where each value represents the value of the cycle defined by the index in the array
	 * @param lenghtOfCycle Number of cycles in a year (For example, with monthly cycles, n = 12)
	 * @return result of applying the Right Riemann sum
	 */
	public static double applyRightRiemannSum(double[] values, int lenghtOfCycle) {
        //TODO: newValues is just initialized from the values array, but newValues is never used in the function, nor it
        // is returned. Why is it created then?
		double[] newValues = new double[values.length];
		double summatory = 0;
		int numberOfCycles = values.length / lenghtOfCycle;
		for (int k = 1; k < numberOfCycles; k++) {
			newValues[k] = values[k];
			summatory += values[k];
		}

		summatory = (1.0 / lenghtOfCycle) * summatory;
		return summatory;
	}

	/**
	 * Half-cycle correction: Trapezoidal rule defined in Elbasha 2016 (is the same than the life-table method)
	 *
	 * @param values        Array of values where each value represents the value of the cycle defined by the index in the array
	 * @param lenghtOfCycle Number of cycles in a year (For example, with monthly cycles, n = 12)
	 * @return result of applying the trapezoidal rule
	 */
	public static double applyTrapezoidalRule(double[] values, int lenghtOfCycle) {
		double[] newValues = new double[values.length];
		double summatory = 0;
		int numberOfCycles = values.length / lenghtOfCycle;
		for (int k = 1; k < numberOfCycles; k++) {
			newValues[k] = (1.0 / (2 * lenghtOfCycle)) * (values[k - 1] + values[k]);
			summatory += newValues[k];
		}
		return summatory;
	}

	/**
	 * Half-cycle correction: Composite Simpson’s 1/3rd Rule defined in Elbasha 2016
	 * This correction requires that the total number of subintervals or time horizon to be even.
	 *
	 * @param values        Array of values where each value represents the value of the cycle defined by the index in the array
	 * @param lenghtOfCycle Number of cycles in a year (For example, with monthly cycles, n = 12)
	 * @return result of applying the Composite Simpson’s 1/3rd Rule
	 * @throws IntervalsAreNotEvenException if the intervals are not even
	 */
	public static double applyCompositeSimpsonsOneThirdRule(double[] values, int lenghtOfCycle) throws IntervalsAreNotEvenException {
		if ((values.length * lenghtOfCycle) % 2 == 0 || (values.length * lenghtOfCycle) <= 1) {
			throw new IntervalsAreNotEvenException(values, lenghtOfCycle);
		}
		double[] newValues = new double[values.length];
		double summatory = 0;
		int numberOfCycles = values.length / lenghtOfCycle;
		for (int k = 1; k < numberOfCycles; k += 2) {
			newValues[k] = (1.0 / (3 * lenghtOfCycle)) * (values[k - 1] + 4 * values[k] + values[k + 1]);
			summatory += newValues[k];
		}
		return summatory;
	}

	/**
	 * Half-cycle correction: Composite Simpson’s 3/8th Rule defined in Elbasha 2016
	 * This correction requires that the total number of subintervals is multiple of three.
	 *
	 * @param values        Array of values where each value represents the value of the cycle defined by the index in the array
	 * @param lenghtOfCycle Number of cycles in a year (For example, with monthly cycles, n = 12)
	 * @return result of applying the Composite Simpson’s 3/8th Rule
	 * @throws IntervalsAreNotMultipleOf3Exception if the intervals are not a multiple of 3
	 */
	public static double applyCompositeSimpsonsThreeEighthsRule(double[] values, int lenghtOfCycle) throws IntervalsAreNotMultipleOf3Exception {
		if ((values.length * lenghtOfCycle - 1) % 3 != 0) {
			throw new IntervalsAreNotMultipleOf3Exception(values, lenghtOfCycle);
		}
		double[] newValues = new double[values.length];
		double summatory = 0;
		int numberOfCycles = values.length / lenghtOfCycle;
		for (int k = 0; k < numberOfCycles - 3; k += 3) {
			newValues[k] = (3.0 / (8 * lenghtOfCycle)) * (
					values[k] + 3 * values[k + 1] + 3 * values[k + 2] + values[k + 3]
			);
			summatory += newValues[k];
		}
		return summatory;
	}

}
