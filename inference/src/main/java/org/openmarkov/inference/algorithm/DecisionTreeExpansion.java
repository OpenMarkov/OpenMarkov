/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.model.decisiontree.DecisionModelEvaluation;
import org.openmarkov.core.model.decisiontree.DecisionTreeBranch;
import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndCEP;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.AbstractIndexedPotential;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.StrategyCarrier;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANConditionalSymmetricInference;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANDecisionTreeInference;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANDecompositionIntoSymmetricDANsInference;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANOperations;
import org.openmarkov.inference.algorithm.variableElimination.ChanceVariableElimination;
import org.openmarkov.inference.algorithm.variableElimination.DecisionVariableElimination;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Expansion and evaluation of the decision tree of a decision model — an
 * influence diagram or a DAN.
 * <p>
 * The code follows the pseudocode written by F. J. Díez in
 * {@code DANs-expansion-and-evaluation.txt}:
 *
 * <pre>
 * evaluate(probNet, evidence) -&gt; decisionModelEvaluation
 *     if isSymmetric(probNet, evidence)
 *         variableElimination
 *     else
 *         return expandTree(probNet, evidence, depth = 1).getEvaluation()
 *
 * expandTree(probNet, evidence, depth) -&gt; decisionTreeNode  // always invoked with depth &gt;= 1
 *     nodeList = getNextNode(probNet, evidence)
 *     switch nodeList.size()
 *       case 0   // only utility nodes (and observed chance nodes) remain
 *         create the node
 *       case 1
 *         branches = expandForNode(probNet, evidence, nodeList.get(0), depth - 1)
 *         merge branches [average or optimize]  // a decision with an imposed policy is averaged
 *       otherwise  // several decisions can be the first one
 *         branches = prioritizeDecisions(depth - 1)
 *         merge branches [optimize]
 * </pre>
 *
 * {@link #expandTree(ProbNet, EvidenceCase, int)} builds a tree down to a
 * requested depth (a full tree may not fit in memory), whereas
 * {@link #evaluate(ProbNet, EvidenceCase)} evaluates. Symmetry is irrelevant
 * while expanding and decisive while evaluating, so it is tested only where a
 * model is evaluated: in {@code evaluate} and at the leaves of an expansion.
 * <p>
 * The two conditions that stop the recursion are the ones the
 * pseudocode states, and both live where the branches are built: a branch whose
 * remaining depth is zero gets a leaf — evaluated in one go, its inner tree
 * discarded — and a model with nothing left to expand gets a leaf as well. The
 * first kind of leaf is the node of the variable the tree would branch on next,
 * so that it can be expanded later; the second is the utility node of the model.
 * <p>
 * The code departs from the pseudocode in how an asymmetric model is evaluated
 * in one go: instead of expanding one level and evaluating each of its leaves,
 * it decomposes the model into symmetric ones
 * ({@link DANDecompositionIntoSymmetricDANsInference}), as
 * {@link DANDecisionTreeInference} does with its leaves.
 * <p>
 * The numerical work is delegated to the primitives also used by
 * {@link DANDecisionTreeInference}: {@link DANOperations#instantiate},
 * {@link ChanceVariableElimination}, {@link DecisionVariableElimination} and the
 * decomposition into symmetric models.
 */
public class DecisionTreeExpansion {

	/** Whether the model is evaluated as cost-effectiveness rather than unicriterion. */
	private final boolean isCEA;

	/**
	 * @param evaluationType {@link EvaluationType#UNICRITERION} or {@link EvaluationType#CE}.
	 */
	public DecisionTreeExpansion(EvaluationType evaluationType) {
		this.isCEA = evaluationType == EvaluationType.CE;
	}

	/**
	 * The probability and the utility of a subproblem, together with the tree
	 * node that represents it. The potentials — rather than the plain numbers
	 * carried by {@link DecisionModelEvaluation} — travel through the
	 * recursion because merging branches is a variable-elimination step, and in
	 * cost-effectiveness analysis the utility potential holds CEPs.
	 */
	private record Expansion(DecisionTreeNode node, TablePotential probability, Potential utility) {
	}

	/**
	 * The branches hanging from a node, each with its child already expanded or
	 * evaluated, together with the probability and the utility of every child in
	 * the same order. Merging the branches consumes the latter two.
	 */
	private record Branches(List<DecisionTreeBranch> branches, List<TablePotential> probabilities,
			List<Potential> utilities) {
	}

	// ---------------------------------------------------------------------
	// evaluate
	// ---------------------------------------------------------------------

	/**
	 * Evaluates a decision model. A symmetric model is evaluated by variable
	 * elimination; an asymmetric one, by decomposing it into symmetric models,
	 * which gives what {@code evaluate → expandTree(probNet, evidence, depth = 1)}
	 * gives without building the trees of its leaves (see the description of the
	 * class).
	 *
	 * @param probNet  the decision model.
	 * @param evidence the evidence of the branch this model belongs to; may be {@code null}.
	 * @return the evaluation of the model.
	 */
	public DecisionModelEvaluation evaluate(ProbNet probNet, EvidenceCase evidence)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		return evaluateAsLeaf(probNet, evidence).node().getEvaluation();
	}

	/**
	 * Evaluates a model and represents the result as a leaf of the tree, which is
	 * what a branch needs when its remaining depth is zero. The leaf is the node of
	 * the variable the tree would branch on next, or the utility node of the model
	 * if nothing is left to branch on.
	 */
	private Expansion evaluateAsLeaf(ProbNet probNet, EvidenceCase evidence)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		Node leafNode = nextNodeOrUtility(probNet, evidence);
		EvidenceCase leafEvidence = evidence != null ? evidence : new EvidenceCase();
		if (DANOperations.isSymmetric(probNet, leafEvidence)) {
			return variableElimination(probNet, evidence, leafNode);
		}
		DANDecompositionIntoSymmetricDANsInference decomposition =
				new DANDecompositionIntoSymmetricDANsInference(probNet, null, leafEvidence, isCEA);
		return leaf(leafNode, probNet, evidence, decomposition.getProbability(), decomposition.getUtility());
	}

	/** The node the tree would branch on next, or the utility node of the model if there is none. */
	private Node nextNodeOrUtility(ProbNet probNet, EvidenceCase evidence) {
		List<Node> nodeList = getNextNode(probNet, evidence);
		return switch (nodeList.size()) {
			case 0 -> DANDecisionTreeInference.getSuperValueNode(probNet, isCEA);
			case 1 -> nodeList.get(0);
			default -> orderNode(probNet, nodeList);
		};
	}

	// ---------------------------------------------------------------------
	// expandTree
	// ---------------------------------------------------------------------

	/**
	 * Expands the whole decision tree, with no depth limit.
	 *
	 * @param probNet  the decision model.
	 * @param evidence the evidence of the branch; may be {@code null}.
	 * @return the root of the decision tree.
	 */
	public DecisionTreeNode expandTree(ProbNet probNet, EvidenceCase evidence)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		return expandTree(probNet, evidence, Integer.MAX_VALUE);
	}

	/**
	 * Expands the decision tree down to the requested depth. Expansion stops
	 * when either the depth is exhausted or the model can no longer be expanded
	 * — the latter may happen first.
	 *
	 * @param probNet  the decision model.
	 * @param evidence the evidence of the branch; may be {@code null}.
	 * @param depth    how many further levels to expand; must not be negative.
	 * @return the root of the decision tree.
	 */
	public DecisionTreeNode expandTree(ProbNet probNet, EvidenceCase evidence, int depth)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		if (depth < 0) {
			throw new IllegalArgumentException("The depth of the expansion cannot be negative: " + depth);
		}
		return subtree(probNet, evidence, depth).node();
	}

	/**
	 * A subtree of the requested depth: a leaf when there is no depth left to
	 * spend, an expansion otherwise. The stopping condition is checked here, on
	 * the branch about to be built, so that it governs the several-decisions case
	 * as well and {@code expand} is never entered with an exhausted depth.
	 */
	private Expansion subtree(ProbNet probNet, EvidenceCase evidence, int depth)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		return depth == 0 ? evaluateAsLeaf(probNet, evidence) : expand(probNet, evidence, depth);
	}

	/** The body of {@code expandTree}; always invoked with {@code depth >= 1}. */
	private Expansion expand(ProbNet probNet, EvidenceCase evidence, int depth)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		List<Node> nodeList = getNextNode(probNet, evidence);
		if (nodeList.isEmpty()) {
			// Only utility nodes (and observed chance nodes) remain in the model, so it
			// cannot be expanded any further and is symmetric by construction.
			return variableElimination(probNet, evidence, DANDecisionTreeInference.getSuperValueNode(probNet, isCEA));
		}
		if (nodeList.size() == 1) {
			Node node = nodeList.get(0);
			if (node.hasPolicy()) {
				return average(probNet, evidence, node, expandForPolicy(probNet, evidence, node, childDepth(depth)));
			}
			Branches branches = expandForNode(probNet, evidence, node, childDepth(depth));
			return node.getNodeType() == NodeType.CHANCE ?
					average(probNet, evidence, node, branches) :
					optimize(probNet, evidence, node, branches);
		}
		// Several decisions can be the first one: the tree branches on which one is
		// made first, which is itself a decision and is therefore optimized over.
		Node orderNode = orderNode(probNet, nodeList);
		Branches branches = prioritizeDecisions(probNet, evidence, nodeList, orderNode.getVariable(),
				childDepth(depth));
		return optimize(probNet, evidence, orderNode, branches);
	}

	/**
	 * The node of the decision about which of several decisions is made first. Its
	 * variable is a dummy one, with no node of its own in the model.
	 */
	private static Node orderNode(ProbNet probNet, List<Node> nextDecisions) {
		return new Node(probNet, DANOperations.createDummyVariableOfOrder(nextDecisions), NodeType.DECISION);
	}

	/** Guards against {@link Integer#MAX_VALUE} — the unbounded case — decaying into a finite depth. */
	private static int childDepth(int depth) {
		return depth == Integer.MAX_VALUE ? Integer.MAX_VALUE : depth - 1;
	}

	// ---------------------------------------------------------------------
	// getNextNode
	// ---------------------------------------------------------------------

	/**
	 * Returns the nodes the tree could branch on next. The size of the result
	 * drives the algorithm:
	 * <ul>
	 * <li>empty — nothing left to branch on, only utility nodes remain;</li>
	 * <li>one — branch on it, be it an observed chance variable or the single
	 * decision that can be made first;</li>
	 * <li>several — several decisions can be made first, so the order itself has
	 * to be decided.</li>
	 * </ul>
	 *
	 * @param probNet  the decision model.
	 * @param evidence the evidence of the branch; may be {@code null}.
	 * @return the candidate nodes, never {@code null}.
	 */
	List<Node> getNextNode(ProbNet probNet, EvidenceCase evidence) {
		boolean thereAreDecisions = !probNet.getNodes(NodeType.DECISION).isEmpty();
		List<Variable> observedVariables = thereAreDecisions ?
				DANOperations.getVariablesObservedFromTheBegginning(probNet, null, evidence,
						!isInfluenceDiagram(probNet)) :
				DANOperations.getChanceVariablesNotInEvidence(probNet, evidence);
		if (!observedVariables.isEmpty()) {
			Variable variable = DANOperations.selectVariableWithoutAncestorsInVariables(observedVariables, probNet);
			return List.of(probNet.getNode(variable));
		}
		if (thereAreDecisions) {
			return DANOperations.getNextDecisions(probNet, evidence);
		}
		return List.of();
	}

	private static boolean isInfluenceDiagram(ProbNet probNet) {
		return probNet.getNetworkType() instanceof InfluenceDiagramType;
	}

	// ---------------------------------------------------------------------
	// expandForNode / prioritizeDecisions
	// ---------------------------------------------------------------------

	/**
	 * Creates one branch per state of the variable of the given node, each with
	 * its child: the model instantiated to that state, expanded if there is depth
	 * left and evaluated as a leaf otherwise.
	 *
	 * @param probNet    the decision model.
	 * @param evidence   the evidence of the branch; may be {@code null}.
	 * @param node       the node to branch on.
	 * @param childDepth how many levels the children may still be expanded.
	 * @return one branch per state, with the probability and the utility of each child.
	 */
	private Branches expandForNode(ProbNet probNet, EvidenceCase evidence, Node node, int childDepth)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		Variable variable = node.getVariable();
		boolean isChance = node.getNodeType() == NodeType.CHANCE;
		Branches branches = emptyBranches();

		for (State state : variable.getStates()) {
			ProbNet instantiatedNet = DANOperations.instantiate(probNet, variable, state);
			// Only an observation extends the evidence, and names the subnetwork after it; taking a decision does not.
			EvidenceCase childEvidence = evidence;
			if (isChance) {
				childEvidence = extendEvidence(evidence, variable, state);
				instantiatedNet.setName(DANDecisionTreeInference.nameAfterFinding(probNet.getName(), variable,
						state.getName()));
			}
			Expansion child = subtree(instantiatedNet, childEvidence, childDepth);
			addBranch(branches, new DecisionTreeBranch(state), child);
		}
		return branches;
	}

	/**
	 * Creates one branch per option of a decision with an imposed policy, each
	 * with its child and the probability that the policy gives it. An option that
	 * is never taken shows the child it would have without the policy.
	 */
	private Branches expandForPolicy(ProbNet probNet, EvidenceCase evidence, Node decision, int childDepth)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		Variable variable = decision.getVariable();
		Branches branches = emptyBranches();

		for (State state : variable.getStates()) {
			Expansion child = subtree(DANOperations.instantiateWithPolicy(probNet, decision, state),
					extendEvidence(evidence, variable, state), childDepth);
			if (child.node().isImpossible()) {
				Expansion notTaken = subtree(DANOperations.instantiate(probNet, variable, state), evidence, childDepth);
				child = new Expansion(notTaken.node(), child.probability(), child.utility());
			}
			addBranch(branches, new DecisionTreeBranch(state), child);
		}
		return branches;
	}

	/**
	 * Creates one branch per decision that could be made first, each with its
	 * child: the model with that decision prioritized over the others, expanded
	 * if there is depth left and evaluated as a leaf otherwise. The branching
	 * variable is a dummy one whose states are the names of the candidate
	 * decisions.
	 */
	private Branches prioritizeDecisions(ProbNet probNet, EvidenceCase evidence, List<Node> nextDecisions,
			Variable orderVariable, int childDepth)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		Branches branches = emptyBranches();

		for (Node decision : nextDecisions) {
			State state = orderVariable.getState(decision.getName());
			ProbNet prioritizedNet = DANOperations.prioritize(probNet, decision);
			// Deciding the order is a decision, so it does not extend the evidence either.
			Expansion child = subtree(prioritizedNet, evidence, childDepth);
			addBranch(branches, new DecisionTreeBranch(state), child);
		}
		return branches;
	}

	private static Branches emptyBranches() {
		return new Branches(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
	}

	/**
	 * Hangs an already expanded child from a branch and records what merging the
	 * branches will need. The probability of the branch is set later, once the
	 * node it hangs from has its own evaluation.
	 */
	private static void addBranch(Branches branches, DecisionTreeBranch branch, Expansion child) {
		branch.setChild(child.node());
		branches.branches().add(branch);
		branches.probabilities().add(child.probability());
		branches.utilities().add(child.utility());
	}

	// ---------------------------------------------------------------------
	// merge branches: average / optimize
	// ---------------------------------------------------------------------

	/**
	 * Merges the branches of a chance node, or of a decision with an imposed
	 * policy, by averaging them, weighted by their probability — the {@code average} half of {@code merge branches}.
	 */
	private Expansion average(ProbNet probNet, EvidenceCase evidence, Node node, Branches branches)
			throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		Variable variable = node.getVariable();
		TablePotential conditionedProbability = (TablePotential) condition(variable, branches.probabilities());
		ChanceVariableElimination elimination = new ChanceVariableElimination(variable,
				Arrays.asList(conditionedProbability), Arrays.asList(condition(variable, branches.utilities())));
		return node(probNet, evidence, node, branches, elimination.getMarginalProbability(),
				sumOfUtilities(elimination.getUtilityPotentials()));
	}

	/**
	 * Merges the branches of a decision node by keeping the one that maximizes
	 * the utility — the {@code optimize} half of {@code merge branches}.
	 */
	@SuppressWarnings("unchecked")
	private Expansion optimize(ProbNet probNet, EvidenceCase evidence, Node node, Branches branches)
			throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException,
			PotentialOperationException.DifferentSizesInPotentialsAndStates {
		Variable variable = node.getVariable();
		// The children of a decision all share the same probability, so any of them will do.
		DecisionVariableElimination elimination = new DecisionVariableElimination(variable,
				Arrays.asList(branches.probabilities().get(0)),
				Arrays.asList(condition(variable, branches.utilities())));
		Potential maximizedUtility = elimination.getUtility();
		Potential utility = maximizedUtility != null ?
				maximizedUtility :
				(Potential) DiscretePotentialOperations.createZeroUtilityPotential(probNet);
		return node(probNet, evidence, node, branches, elimination.getProjectedProbability(), utility);
	}

	/** Gathers the potentials of the branches into a single one conditioned on the branching variable. */
	@SuppressWarnings("unchecked")
	private static Potential condition(Variable variable, List<? extends Potential> branchPotentials)
			throws PotentialOperationException.DifferentSizesInPotentialsAndStates {
		return (Potential) DiscretePotentialOperations.merge(variable,
				(List<? extends AbstractIndexedPotential>) (List<?>) branchPotentials);
	}

	@SuppressWarnings("unchecked")
	private static Potential sumOfUtilities(List<Potential> utilityPotentials) {
		if (utilityPotentials.size() == 1 && utilityPotentials.get(0) instanceof GTablePotential) {
			return utilityPotentials.get(0);
		}
		return DiscretePotentialOperations.sum((List<TablePotential>) (List<?>) utilityPotentials);
	}

	// ---------------------------------------------------------------------
	// variableElimination — the leaves
	// ---------------------------------------------------------------------

	/**
	 * Evaluates a symmetric model by variable elimination and represents it as a
	 * leaf of the tree, the given node.
	 */
	private Expansion variableElimination(ProbNet probNet, EvidenceCase evidence, Node leafNode)
			throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException {
		DANConditionalSymmetricInference inference = new DANConditionalSymmetricInference(probNet, null,
				evidence != null ? evidence : new EvidenceCase(), isCEA);
		return leaf(leafNode, probNet, evidence, inference.getProbability(), inference.getUtility());
	}

	/** Builds a leaf of the tree, the given node, carrying an already computed probability and utility. */
	private Expansion leaf(Node leafNode, ProbNet probNet, EvidenceCase evidence, TablePotential probability,
			Potential utility) {
		DecisionTreeNode treeNode = new DecisionTreeNode(leafNode, probNet, evidence);
		return attachEvaluation(treeNode, probability, utility);
	}

	// ---------------------------------------------------------------------
	// Plumbing
	// ---------------------------------------------------------------------

	/**
	 * Builds the node the branches hang from, once they have been merged. The
	 * node is created last, as the pseudocode has it: it is the merged
	 * evaluation, and not the other way round, that the recursion is after. A
	 * node whose scenario cannot happen gets no branches.
	 */
	private Expansion node(ProbNet probNet, EvidenceCase evidence, Node node, Branches branches,
			TablePotential probability, Potential utility) {
		DecisionTreeNode treeNode = new DecisionTreeNode(node, probNet, evidence);
		Expansion expansion = attachEvaluation(treeNode, probability, utility);
		if (treeNode.isImpossible()) {
			return expansion;
		}
		for (int i = 0; i < branches.branches().size(); i++) {
			DecisionTreeBranch branch = branches.branches().get(i);
			branch.setBranchProbability(DANOperations.getOnlyValuePotential(branches.probabilities().get(i))
					/ treeNode.getScenarioProbability());
			treeNode.addChild(branch);
		}
		return expansion;
	}

	/**
	 * Reads the plain numbers out of the potentials, and in a unicriterion
	 * analysis the optimal strategy, and hangs them on the tree node as its
	 * evaluation.
	 * <p>
	 * In cost-effectiveness analysis the node's CEP is normalized (adjacent
	 * partitions of equal cost and effectiveness are merged, see
	 * {@link #normalizeCEP}). Only what the node stores and shows is normalized;
	 * the {@code utility} potential returned in the {@link Expansion} — the one
	 * that feeds the parent's merge — is left untouched, so the arithmetic of the
	 * recursion is unchanged.
	 */
	private Expansion attachEvaluation(DecisionTreeNode treeNode, TablePotential probability, Potential utility) {
		double probabilityValue = DANOperations.getOnlyValuePotential(probability);
		if (isCEA) {
			CEP cep = DANOperations.getOnlyValuePotentialCEP((GTablePotential) utility);
			treeNode.setEvaluation(new ProbAndCEP(probabilityValue, normalizeCEP(cep)));
		} else {
			treeNode.setEvaluation(new ProbAndUtilityAndStrategy(probabilityValue,
					DANOperations.getOnlyValuePotential((TablePotential) utility), strategy(utility)));
		}
		return new Expansion(treeNode, probability, utility);
	}

	/**
	 * The optimal strategy the elimination of the variables has composed into a
	 * utility potential, or {@code null} if it carries none.
	 */
	private static StrategyTree strategy(Potential utility) {
		StrategyTree[] strategyTrees = utility instanceof StrategyCarrier carrier ? carrier.getStrategyTrees() : null;
		return strategyTrees == null || strategyTrees.length == 0 ? null : strategyTrees[0];
	}

	/**
	 * Returns a CEP equal to the given one but with adjacent partitions of equal
	 * cost and effectiveness merged into a single partition. The piecewise
	 * cost-effectiveness function is unchanged; only its representation is made
	 * minimal, matching the form produced by {@link DANDecisionTreeInference}.
	 * The original is returned unchanged when there is nothing to merge, and so is
	 * the partition of a scenario of probability zero, which has no intervals.
	 * <p>
	 * Package-private rather than private so that {@code NormalizeCEPTest} can
	 * exercise it directly with hand-built CEPs.
	 */
	static CEP normalizeCEP(CEP cep) {
		if (cep.isZero()) {
			return cep;
		}
		double[] costs = cep.getCosts();
		double[] effectiveness = cep.getEffectivities();
		double[] thresholds = cep.getThresholds();
		StrategyTree[] interventions = cep.getStrategyTrees();
		int n = costs.length;
		if (n <= 1) {
			return cep;
		}

		List<Double> keptCost = new ArrayList<>();
		List<Double> keptEffectiveness = new ArrayList<>();
		List<StrategyTree> keptIntervention = new ArrayList<>();
		// The upper threshold of each kept partition; the last one is unbounded.
		List<Double> keptUpper = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			double upper = (i < n - 1) ? thresholds[i] : Double.POSITIVE_INFINITY;
			int last = keptCost.size() - 1;
			if (last >= 0 && costs[i] == keptCost.get(last) && effectiveness[i] == keptEffectiveness.get(last)) {
				// Merge into the previous kept partition by extending its upper boundary,
				// which drops the threshold that separated them.
				keptUpper.set(last, upper);
			} else {
				keptCost.add(costs[i]);
				keptEffectiveness.add(effectiveness[i]);
				keptIntervention.add(interventions[i]);
				keptUpper.add(upper);
			}
		}
		if (keptCost.size() == n) {
			return cep;
		}

		CEP.CEPBuilder builder = new CEP.CEPBuilder().thresholdBounds(cep.getMinThreshold(), cep.getMaxThreshold());
		int m = keptCost.size();
		for (int k = 0; k < m - 1; k++) {
			builder.addRow(keptIntervention.get(k), keptCost.get(k), keptEffectiveness.get(k), keptUpper.get(k));
		}
		return builder.build(keptIntervention.get(m - 1), keptCost.get(m - 1), keptEffectiveness.get(m - 1));
	}

	/**
	 * Returns a copy of the evidence extended with the observation of a state,
	 * leaving the original untouched.
	 */
	private static EvidenceCase extendEvidence(EvidenceCase evidence, Variable variable, State state)
			throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		EvidenceCase extended = evidence != null ? new EvidenceCase(evidence) : new EvidenceCase();
		extended.addFinding(new Finding(variable, state));
		return extended;
	}
}
