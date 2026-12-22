/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.factory;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two factory methods without callers build valid networks.
 *
 * @author Manuel Arias
 */
class DeadFactoryMethodsBuildValidNetworksTest {

	/** The super-value potential takes the parents besides its own variable. */
	@Test
	void theInfluenceDiagramWithASuperValueNodeCanBeBuilt() {
		ProbNet id = assertDoesNotThrow(IDFactory::buildIDSVDecideTestSymptom);

		assertNotNull(id);
		assertTrue(id.getNodes(NodeType.UTILITY).size() > 1,
				"The network is built around a super-value node adding up several utilities");
		assertEachNodeOwnsItsPotential(id);
	}

	/** The three-phases network has no repeated names and meets its own constraints. */
	@Test
	void theThreePhasesOfTestsNetworkIsWellFormed() {
		ProbNet dan = DANFactory.buildThreePhasesOfTestsDAN();

		List<String> names = dan.getNodes().stream().map(Node::getName).sorted().toList();
		assertEquals(names.size(), names.stream().distinct().count(), "Two nodes share a name: " + names);
		assertEquals(List.of(), dan.getUnsatisfiedConstraints(), "The network does not satisfy its own constraints");
		assertEachNodeOwnsItsPotential(dan);
	}

	/** A test result is a binary variable. */
	@Test
	void theTestResultsOfTheThreePhasesNetworkKeepTheirTwoStates() {
		ProbNet dan = DANFactory.buildThreePhasesOfTestsDAN();

		List<Node> testResults = dan.getNodes(NodeType.CHANCE)
									.stream()
									.filter(node -> node.getName().startsWith("Test Result"))
									.toList();

		assertEquals(5, testResults.size());
		for (Node testResult : testResults) {
			assertEquals(2, testResult.getVariable().getNumStates(),
					testResult.getName() + " lost its states: " + List.of(testResult.getVariable().getStates()));
		}
	}

	/** Every chance node needs a probability, and every utility node a utility. */
	@Test
	void everyChanceAndUtilityNodeOfTheThreePhasesNetworkHasAPotential() {
		ProbNet dan = DANFactory.buildThreePhasesOfTestsDAN();

		List<String> withoutPotential = dan.getNodes()
										   .stream()
										   .filter(node -> node.getNodeType() != NodeType.DECISION)
										   .filter(node -> node.getPotentials().isEmpty())
										   .map(Node::getName)
										   .sorted()
										   .collect(Collectors.toList());

		assertEquals(List.of(), withoutPotential, "These nodes have no potential at all");
	}

	/**
	 * The conditioned variable of a potential is the first one, by convention, and it has to be the
	 * variable of the node the potential hangs from. The cost potential was declared over the cost
	 * variable and hung from the node of the test result.
	 */
	private static void assertEachNodeOwnsItsPotential(ProbNet probNet) {
		for (Node node : probNet.getNodes()) {
			for (Potential potential : node.getPotentials()) {
				if (potential.getVariables().isEmpty()) {
					continue;
				}
				Variable conditioned = potential.getVariable(0);
				assertEquals(node.getVariable(), conditioned,
						"The potential of node " + node.getName() + " starts with " + conditioned.getName());
			}
		}
	}
}
