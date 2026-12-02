/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.huginPropagation;

import org.openmarkov.core.model.graph.Graph;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A graph of {@link ClusterOfVariables} made of one or more trees, whose roots it keeps, together with the cluster
 * assigned to each variable.
 *
 * @author Manuel Arias
 * @author Francisco Javier Diez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
public abstract class ClusterForest extends Graph<ClusterOfVariables> {
	// Attributes
	protected int numClusters;
	protected final List<ClusterOfVariables> rootClusters;
	/**
     * A cluster containing each variable: the one where the evidence about the variable is introduced and its
	 * posterior probability is read.
	 */
	protected final Map<Variable, ClusterOfVariables> variables2Clusters;

	// Constructors

	public ClusterForest() {
		rootClusters = new ArrayList<ClusterOfVariables>();
		variables2Clusters = new HashMap<Variable, ClusterOfVariables>();
	}

	public ClusterForest(ClusterOfVariables rootCluster) {
		this();
		rootClusters.add(rootCluster);
	}

	// Methods

	/**
	 * Returns the root clusters and all their descendants.
	 */
	@Override public List<ClusterOfVariables> getNodes() {
		List<ClusterOfVariables> rootCliques = new ArrayList<>(getRootClusters());
		List<ClusterOfVariables> cliques = new ArrayList<ClusterOfVariables>();
        while (!rootCliques.isEmpty()) {
			int lastCliqueIndex = rootCliques.size() - 1;
			ClusterOfVariables cliqueToExpand = rootCliques.get(lastCliqueIndex);
			rootCliques.remove(lastCliqueIndex);
			List<ClusterOfVariables> children = cliqueToExpand.getChildren();
            rootCliques.addAll(children);
            cliques.add(cliqueToExpand);
		}
		return cliques;
	}

	/**
	 * Adds {@code cluster} to the root clusters.
	 */
	public void addCluster(ClusterOfVariables cluster) {
		rootClusters.add(cluster);
	}

	/**
	 * @return One of the clusters containing the variable; more precisely, the
     * cluster associated to that variable in the {@code hashMap}
	 * variables2Clusters, or {@code null} if there is none.
	 */
	public ClusterOfVariables getCluster(Variable variable) {
		return variables2Clusters.get(variable);
	}

	/**
	 * Returns the root clusters: the list itself, not a copy.
	 */
	public List<ClusterOfVariables> getRootClusters() {
		return rootClusters;
	}

	/**
	 * Does nothing.
	 */
	public void introduceFindingPotential(Variable variable, Potential potential) {
	}

	public void increaseNumNodes() {
		numClusters++;
	}

	public void setClusterAsRoot(ClusterOfVariables cluster) {
		rootClusters.add(cluster);
	}

	/**
	 * Returns the number of clusters created for this forest, as counted by {@link #increaseNumNodes()}.
	 */
	@Override public int getNumNodes() {
		return numClusters;
	}

	/**
	 * Generates a string with the root clusters, all the clusters and the links.
	 */
	public String toString() {
		String out = "Root cluster";
		if (rootClusters.size() > 1) {
			out += "s";
		}
		out += ":" + rootClusters.stream()
								 .map(ClusterOfVariables::toString)
								 .map(stringified -> "\n  " + stringified)
								 .collect(Collectors.joining())
				+ "\nNodes (" + getNodes().size() + "):" + getNodes().stream()
																	 .map(ClusterOfVariables::toString)
																	 .map(stringified -> "\n  " + stringified)
																	 .collect(Collectors.joining())
				+ "\nLinks (" + getLinks().size() + "):" + getLinks().stream()
																	 .map(link -> "\n  " + link.getFrom()
																							   .getName() + " -> " + link.getTo()
																														 .getName())
																	 .collect(Collectors.joining());
		return out;
	}
}