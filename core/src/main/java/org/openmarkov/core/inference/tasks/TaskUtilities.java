/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference.tasks;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.UtilityOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.OnlyChanceNodes;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Steps that the inference tasks apply to a network before evaluating it: expanding a temporal network, imposing
 * policies, applying discounts, scaling utilities, discretizing numeric variables and absorbing numeric nodes.
 *
 * @author artasom
 */
public class TaskUtilities {

	/** Returns the network expanded over its time slices if {@code isTemporal}, or the same network otherwise. */
	public static ProbNet expandNetwork(ProbNet probNet, boolean isTemporal) {
		if (isTemporal) {
			return TemporalNetOperations.expandNetwork(probNet);
		} else {
			return probNet;
		}
	}

	/**
	 * Returns the pre-resolution evidence extended with the findings the network's deterministic
	 * potentials force. The evidence given is NOT modified: callers must keep what comes back.
	 * Returns null if the evidence is null.
	 */
	public static EvidenceCase extendPreResolutionEvidence(ProbNet probNet, EvidenceCase preResolutionEvidence)
			throws IncompatibleEvidenceException.FindingIsNotTheFixedValue {
		return preResolutionEvidence == null ? null : preResolutionEvidence.extendedWith(probNet);
	}

	/** As {@link #extendPreResolutionEvidence}, for the evidence gathered after resolution. */
	public static EvidenceCase extendPostResolutionEvidence(ProbNet probNet, EvidenceCase postResolutionEvidence)
			throws IncompatibleEvidenceException.FindingIsNotTheFixedValue {
		return postResolutionEvidence == null ? null : postResolutionEvidence.extendedWith(probNet);
	}

	// TODO: the imposed policies are already added, aren't they? The nodes must be
	// transformed to chance nodes. And the policies into conditional probabilities?
	/**
	 * Replaces each decision node that has a policy by a chance node whose potential is that policy, unless the network
	 * admits only chance nodes or has no decisions.
	 */
	public static void imposePolicies(ProbNet probNet) {
		if (!hasOnlyChanceNodes(probNet) && hasDecisions(probNet)) {
			replaceDecisionsWithPoliciesByChanceNodes(probNet, null);
		}
	}

	/**
	 * Applies to the network itself, if {@code isTemporal}, the moment of the cycles at which the transitions happen;
	 * returns the same network.
	 */
	public static ProbNet applyTransitionTime(ProbNet probNet, boolean isTemporal) {
		if (isTemporal) {
			TemporalNetOperations.applyTransitionTime(probNet);
		}
		return probNet;
	}

	/**
	 * Applies the discounts to the utility nodes of the network itself, if {@code isTemporal}; returns the same network.
	 */
	public static ProbNet applyDiscounts(ProbNet probNet, boolean isTemporal) {
		if (isTemporal) {
			TemporalNetOperations.applyDiscountToUtilityNodes(probNet);
		}
		return probNet;
	}

	/** Scales the utilities of the network itself for a single-criterion analysis; returns the same network. */
	public static ProbNet scaleUtilitiesUnicriterion(ProbNet probNet) {
		UtilityOperations.transformToUnicriterion(probNet);
		return probNet;
	}

	/** Scales the utilities of the network itself for a cost-effectiveness analysis; returns the same network. */
	public static ProbNet scaleUtilitiesCostEffectiveness(ProbNet probNet) {
		UtilityOperations.applyCEUtilityScaling(probNet);
		return probNet;
	}
    
    public static ProbNet discretizeNonObservedNumericVariables(ProbNet probNet, EvidenceCase preResolutionEvidence) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
		return ProbNetOperations.convertNumericalVariablesToFS(probNet, preResolutionEvidence);
	}

	/** Does what {@link #imposePolicies} does, and returns the same network. */
	public static ProbNet addPoliciesFromResolution(ProbNet probNet) {
		if (!hasOnlyChanceNodes(probNet) && hasDecisions(probNet)) {
			replaceDecisionsWithPoliciesByChanceNodes(probNet, null);
		}
		return probNet;
	}

	//TODO Do not delete next commented code as we are still debugging the transition from super-value nodes' concepts to numeric concepts
	/*
	 * @param probNet the prob net
	 * @param evidenceCase the evidence case
	 * @return Remove super value nodes from probNet
	 *//*
		 * public static ProbNet removeSuperValueNodes(ProbNet probNet, EvidenceCase
		 * evidenceCase) { ProbNet probNetWithoutSV = probNet; if
		 * (!hasOnlyChanceNodes(probNetWithoutSV)) { probNetWithoutSV =
		 * BasicOperations.removeSuperValueNodes(probNet, evidenceCase, false, false,
		 * null); } return probNetWithoutSV; }
		 */

	/**
	 * Returns a copy of the network in which the intermediate numeric nodes have been absorbed by their children, as
	 * {@link BasicOperations#absorbAllIntermediateNumericNodes} does; if the network admits only chance nodes, returns
	 * the same network unchanged.
	 */
	public static ProbNet absorbAllIntermediateNumericNodes(ProbNet probNet, EvidenceCase evidenceCase) {

		return !hasOnlyChanceNodes(probNet) ? BasicOperations.absorbAllIntermediateNumericNodes(probNet, evidenceCase)
				: probNet;
	}

	public static boolean hasDecisions(ProbNet network) {

		return !network.getNodes(NodeType.DECISION).isEmpty();
	}
	
	
	public static boolean hasDecisionsWithoutImposedPolicy(ProbNet network) {

		List<Node> decisionNodes = network.getNodes(NodeType.DECISION);
		return  (decisionNodes != null && !decisionNodes.isEmpty()) &&
				decisionNodes.stream().anyMatch(x -> !hasImposedPolicy(network, x.getVariable()));
	}

	/**
	 * @return True if the network has the constraint {@link OnlyChanceNodes}, which admits only chance nodes.
	 */
	public static boolean hasOnlyChanceNodes(ProbNet network) {
        
        return network.hasConstraintOfClass(OnlyChanceNodes.class);
	}

	/**
	 * Replaces each decision node that has a policy, its first potential, by a chance node whose potential is that
	 * policy. Decision nodes in 'informationalPredecessors' are not changed. The decisions without policy still know
	 * what they knew: see {@link #knownThroughThePolicies} and, for a decision analysis network, {@link #reveal}.
	 *
	 * @param informationalPredecessors decisions to leave unchanged; null for none
	 */
	private static void replaceDecisionsWithPoliciesByChanceNodes(ProbNet probNet,
			List<Variable> informationalPredecessors) {
		// Change decision nodes by chance nodes whose probability potential
		// is given by the corresponding policy
		List<Node> decisions = probNet.getNodes(NodeType.DECISION);
		Map<Node, Set<Variable>> known = knownThroughThePolicies(decisions);
		Map<Variable, List<Variable>> madeAfter = new LinkedHashMap<>();
		if (probNet.getNetworkType() instanceof DecisionAnalysisNetworkType) {
			decisions.stream().filter(Node::hasPolicy)
					.forEach(decision -> madeAfter.put(decision.getVariable(), lastDecisionsBefore(decision)));
		}
		for (Node decision : decisions) {
			Variable varDecision = decision.getVariable();

			if ((informationalPredecessors == null) || (!informationalPredecessors.contains(varDecision))) {

				Potential policy = getPolicy(probNet, varDecision);

				if (policy != null) {
					List<Node> childrenOfDecision = probNet.getNode(varDecision).getChildren();
					Map<Node, List<State>> revealingStates = new LinkedHashMap<>();
					for (Node child : childrenOfDecision) {
						revealingStates.put(child, probNet.getLink(decision, child, true).getRevealingStates());
					}
					// Remove decision
					probNet.removeNode(decision);
					// Create a chance node for the same variable
					Node decisionNode = probNet.addNode(varDecision, NodeType.CHANCE);

					// Add the links to the children (chance and utility) of decision node
					for (Node child : childrenOfDecision) {
						NodeType type = child.getNodeType();
						if (type == NodeType.CHANCE || type == NodeType.UTILITY) {
							probNet.addLink(decisionNode, child, true).setRevealingStates(revealingStates.get(child));
						}
					}

					// Incoming Links for the variable
					List<Variable> domainPolicy = policy.getVariables();
					domainPolicy.remove(varDecision);
					for (Variable varInDomain : domainPolicy) {
                        probNet.addLink(varInDomain, varDecision, true);
                    }

					List<Potential> potentials = decisionNode.getPotentials();
					if (potentials != null) {
						for (Potential potential : potentials) {
							decisionNode.removePotential(potential);
						}
					}

					// Potential probability for the variable
					probNet.addPotential(policy);
				}
			}
		}
		known.forEach((decision, variables) -> {
			for (Variable variable : variables) {
				Node node = probNet.getNode(variable);
				if (!decision.isParent(node)) {
					probNet.addLink(node, decision, true);
				}
			}
		});
		madeAfter.forEach((variable, previous) -> reveal(probNet, probNet.getNode(variable), previous));
	}

	/** The decisions that come before this one and before no other that also does. */
	private static List<Variable> lastDecisionsBefore(Node decision) {
		List<Node> previous = ProbNetOperations.getPredecessorDecisions(decision, decision.getProbNet());
		return previous.stream()
				.filter(node -> previous.stream()
						.noneMatch(other -> ProbNetOperations.getNodeAncestors(other).contains(node)))
				.map(Node::getVariable).toList();
	}

	/**
	 * Makes a node of a decision analysis network known since the decisions in {@code previous} are made, or from the
	 * beginning if there are none.
	 */
	private static void reveal(ProbNet probNet, Node node, List<Variable> previous) {
		if (previous.isEmpty()) {
			node.setAlwaysObserved(true);
		}
		for (Variable variable : previous) {
			Node decision = probNet.getNode(variable);
			Link<Node> link = probNet.getLink(decision, node, true);
			if (link == null) {
				link = probNet.addLink(decision, node, true);
			}
			link.setRevealingStates(List.of(variable.getStates()));
		}
	}

	/**
	 * For each decision without policy that comes after decisions with one, those decisions and what was known when
	 * they were made. A decision comes after its ancestors.
	 */
	private static Map<Node, Set<Variable>> knownThroughThePolicies(List<Node> decisions) {
		Map<Node, Set<Variable>> known = new LinkedHashMap<>();
		List<Node> withPolicy = decisions.stream().filter(Node::hasPolicy).toList();
		if (withPolicy.isEmpty()) {
			return known;
		}
		for (Node decision : decisions) {
			if (!decision.hasPolicy()) {
				Set<Node> ancestors = ProbNetOperations.getNodeAncestors(decision);
				Set<Variable> variables = new LinkedHashSet<>();
				for (Node previous : withPolicy) {
					if (ancestors.contains(previous)) {
						previous.getParents().forEach(parent -> variables.add(parent.getVariable()));
						variables.add(previous.getVariable());
					}
				}
				known.put(decision, variables);
			}
		}
		return known;
	}

	/**
	 * @return True if the decision has an imposed policy.
	 */
	public static boolean hasImposedPolicy(ProbNet probNet, Variable decision) {
		return (getPolicy(probNet, decision) != null);
	}

	/**
	 * @return The imposed policy of the decision, or null if its node has no potential or is not in the network
	 */
	private static Potential getPolicy(ProbNet probNet, Variable decision) {
		Potential policy;

		Node decisionNode = probNet.getNode(decision);
		if (decisionNode == null) {
			policy = null;
		} else {
			List<Potential> potentials = decisionNode.getPotentials();
            if ((potentials == null) || (potentials.isEmpty())) {
				policy = null;
			} else {
				policy = potentials.get(0);
			}
		}
		return policy;
	}

	/**
	 * Projects the potentials of the network as tables, given the evidence, and builds with them the network of
	 * {@link ProbNet#buildMarkovDecisionNetwork}. It leaves out the potentials without variables that would not change
	 * the result: utilities of zero and probabilities of one.
	 */
	public static ProbNet projectTablesAndBuildMarkovDecisionNetwork(ProbNet network, EvidenceCase evidence)
			throws NonProjectablePotentialException {
        List<TablePotential> returnedProjectedPotentials = network.tableProjectPotentials(evidence);
		List<TablePotential> projectedPotentials = new ArrayList<>();

		for (TablePotential potential : returnedProjectedPotentials) {
            if (!potential.getVariables().isEmpty()) {
				projectedPotentials.add(potential);
			} else {
				if (potential.isAdditive()) {
					// It is a utility potential
					if (potential.getValues()[0] != 0) {
						projectedPotentials.add(potential);
					}
				} else {
					// It is a probability potential
					if (potential.getValues()[0] != 1) {
						projectedPotentials.add(potential);
					}
				}
			}
		}
        
        ProbNet markovNetworkInference = network.buildMarkovDecisionNetwork(projectedPotentials);

		return markovNetworkInference;
	}

}
