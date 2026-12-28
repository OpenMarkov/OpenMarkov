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

	/** Whether a criterion whose role is the cost would add to the others, because no scale is negative. */
	public static boolean costIsAdded(List<Criterion> criteria) {
		return criteria.stream().anyMatch(criterion -> criterion.getCECriterion() == Criterion.CECriterion.Cost)
				&& criteria.stream().noneMatch(criterion -> criterion.getUnicriterizationScale() < 0);
	}

	/**
	 * Transform a multicriteria net into an unicriterion net. The potentials of each utility node that has a
	 * criterion, and whose factor is not applied below it ({@link #getsItsFactorBelow}), are replaced by copies
	 * multiplied by the unicriterion scale of the criterion; such a node without potentials is removed.
	 *
	 * @param probNet Network, which is modified
	 */
	public static void transformToUnicriterion(ProbNet probNet) {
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
	 * first potential multiplied by that scale as its only potential; if the scale is 0, the node is removed.
	 *
	 * @param probNet transformed probNet
	 */
	public static void applyCEUtilityScaling(ProbNet probNet) {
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
	 * Left Riemann sum defined in Elbasha 2016: the transitions at the end of the cycle.
	 *
	 * @param values        Array of values where each value represents the value of the subinterval defined by the index in the array
	 * @param lenghtOfCycle Number of subintervals in a cycle (For example, with a yearly cycle and monthly values, n = 12)
	 * @return result of applying the Left Riemann sum, in cycles
	 */
	public static double applyLeftRiemannSum(double[] values, int lenghtOfCycle) {
		return CycleSum.LEFT_RIEMANN_SUM.total(values) / lenghtOfCycle;
	}

	/**
	 * Right Riemann sum defined in Elbasha 2016: the transitions at the beginning of the cycle.
	 *
	 * @param values        Array of values where each value represents the value of the subinterval defined by the index in the array
	 * @param lenghtOfCycle Number of subintervals in a cycle (For example, with a yearly cycle and monthly values, n = 12)
	 * @return result of applying the Right Riemann sum, in cycles
	 */
	public static double applyRightRiemannSum(double[] values, int lenghtOfCycle) {
		return CycleSum.RIGHT_RIEMANN_SUM.total(values) / lenghtOfCycle;
	}

	/**
	 * Half-cycle correction: Trapezoidal rule defined in Elbasha 2016 (is the same than the life-table method)
	 *
	 * @param values        Array of values where each value represents the value of the subinterval defined by the index in the array
	 * @param lenghtOfCycle Number of subintervals in a cycle (For example, with a yearly cycle and monthly values, n = 12)
	 * @return result of applying the trapezoidal rule, in cycles
	 */
	public static double applyTrapezoidalRule(double[] values, int lenghtOfCycle) {
		return CycleSum.TRAPEZOIDAL_RULE.total(values) / lenghtOfCycle;
	}

	/**
	 * Half-cycle correction: Composite Simpson’s 1/3rd Rule defined in Elbasha 2016
	 * This correction requires that the total number of subintervals or time horizon to be even.
	 *
	 * @param values        Array of values where each value represents the value of the subinterval defined by the index in the array
	 * @param lenghtOfCycle Number of subintervals in a cycle (For example, with a yearly cycle and monthly values, n = 12)
	 * @return result of applying the Composite Simpson’s 1/3rd Rule, in cycles
	 * @throws IntervalsAreNotEvenException if the intervals are not even
	 */
	public static double applyCompositeSimpsonsOneThirdRule(double[] values, int lenghtOfCycle) throws IntervalsAreNotEvenException {
		if (!CycleSum.SIMPSONS_ONE_THIRD_RULE.admits(values.length - 1)) {
			throw new IntervalsAreNotEvenException(values, lenghtOfCycle);
		}
		return CycleSum.SIMPSONS_ONE_THIRD_RULE.total(values) / lenghtOfCycle;
	}

	/**
	 * Half-cycle correction: Composite Simpson’s 3/8th Rule defined in Elbasha 2016
	 * This correction requires that the total number of subintervals is multiple of three.
	 *
	 * @param values        Array of values where each value represents the value of the subinterval defined by the index in the array
	 * @param lenghtOfCycle Number of subintervals in a cycle (For example, with a yearly cycle and monthly values, n = 12)
	 * @return result of applying the Composite Simpson’s 3/8th Rule, in cycles
	 * @throws IntervalsAreNotMultipleOf3Exception if the intervals are not a multiple of 3
	 */
	public static double applyCompositeSimpsonsThreeEighthsRule(double[] values, int lenghtOfCycle) throws IntervalsAreNotMultipleOf3Exception {
		if (!CycleSum.SIMPSONS_THREE_EIGHTHS_RULE.admits(values.length - 1)) {
			throw new IntervalsAreNotMultipleOf3Exception(values, lenghtOfCycle);
		}
		return CycleSum.SIMPSONS_THREE_EIGHTHS_RULE.total(values) / lenghtOfCycle;
	}

}
