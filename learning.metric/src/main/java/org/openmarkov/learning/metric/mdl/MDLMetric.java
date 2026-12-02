/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.metric.mdl;

import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.InvertLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.metric.annotation.MetricType;
import org.openmarkov.learning.metric.entropy.EntropyMetric;

import java.util.HashMap;

/**
 * This class implements the MDL metric: the entropy metric minus, for each node, half its dimension (the number of
 * free parameters of its table) times the logarithm of the number of cases.
 *
 * @author joliva
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
@MetricType(name = "MDL") public class MDLMetric extends EntropyMetric {

	//Membern
	//Members
	/**
	 * HashMap with the dimension of each node. (We do not want to
	 * recalculate the dimension of all the nodes of the net every time
	 * we make an edition)
	 */
	protected HashMap<String, Double> nodesDimensions;

	//Constructor

	public MDLMetric() {
		super();
		nodesDimensions = new HashMap<String, Double>();
	}

	@Override public void init(ProbNet probNet, CaseDatabase caseDatabase) {
		super.init(probNet, caseDatabase);
		calculateDimension();
	}

	/**
	 * Returns the score of the entropy metric minus half the dimension of the network times the logarithm of the
	 * number of cases.
	 */
	@Override public double getScore() {
		return super.getScore() - (calculateDimension() / 2) * Math.log(caseDatabase.getCases().length);
	}

	/**
	 * Scores the associated network with the link given in the received
	 * edition added. We only have to recalculate the entropy and dimension
	 * of the destination node. If parameter change is true, the new score and
	 * dimension of the destination node are stored.
	 *
     * @param change {@code boolean} indicates whether the edition has been executed, so that the new values must be
	 *               stored
     * @return {@code double} change in the score of the net brought by the given edition
	 */
	@Override protected double score(AddLinkEdit edit, boolean change) {
        
        Node destinationNode = probNet.getNode(edit.getVariableTo());
		double coefficient = Math.log(caseDatabase.getCases().length) / 2;
		/* Dimension of the node without adding the link */
        double lastNodeDimension = nodesDimensions.get(destinationNode.getName());
		/* To calculate the new dimension, we subtract the last dimension
		 * of the destination node and sum the new dimension of this node*/
        double newNodeDimension = (edit.getVariableFrom().getNumStates() * lastNodeDimension);

		/*If change is true, store the new dimension of the node to avoid repeating the
		 * calculations */
		if (change) {
			nodesDimensions.put(destinationNode.getName(), newNodeDimension);
		}
		return super.score(edit, change) - (newNodeDimension - lastNodeDimension) * coefficient;
	}

	/**
	 * Scores the associated network with the link given in the received
	 * edition removed. We only have to recalculate the entropy and dimension
	 * of the destination node. If parameter change is true, the new score and
	 * dimension of the destination node are stored.
	 *
     * @param change {@code boolean} indicates whether the edition has been executed, so that the new values must be
	 *               stored
     * @return {@code double} change in the score of the net brought by the given edition
	 */
	@Override protected double score(RemoveLinkEdit edit, boolean change) {
        
        Node destinationNode = probNet.getNode(edit.getVariableTo());
		double coefficient = Math.log(caseDatabase.getCases().length) / 2;

		/* dimension of the node before removing the link */
		double lastNodeDimension = nodesDimensions.get(destinationNode.getName());
		/* To calculate the dimension, we subtract the last dimension
		 * of the destination node and sum the new dimension of this node*/
        double newNodeDimension = lastNodeDimension / (edit.getVariableFrom().getNumStates());
		/*If change is true, store the new dimension of the node*/
		if (change) {
			nodesDimensions.put(destinationNode.getName(),newNodeDimension);
		}

		return super.score(edit, change) - (newNodeDimension - lastNodeDimension) * coefficient;
	}

	/**
	 * Scores the associated network with the link given in the received
	 * edition inverted. We have to recalculate the entropies and dimensions
	 * of the destinations nodes before and after the inversion. If parameter
	 * change is true, the new scores and dimensions of both nodes are stored.
	 *
     * @param change {@code boolean} indicates whether the edition has been executed, so that the new values must be
	 *               stored
     * @return {@code double} change in the score of the net brought by the given edition
	 */
	@Override protected double score(InvertLinkEdit edit, boolean change) {
        
        Node initialDestinationNode = probNet.getNode(edit.getVariableTo());
        Node initialOriginNode = probNet.getNode(edit.getVariableFrom());
		double coefficient = Math.log(caseDatabase.getCases().length) / 2;

		/* dimension of the node before the inversion */
		double lastNodeDimension = nodesDimensions.get(initialDestinationNode.getName());
        double newNodeDimension = lastNodeDimension / edit.getVariableFrom().getNumStates();

		/*If change is true, store the new dimension of the node*/
		if (change) {
			nodesDimensions.put(initialDestinationNode.getName(), newNodeDimension);
		}

		double result = super.score(edit, change) - (newNodeDimension - lastNodeDimension) * coefficient;

		/* We do the calculations for the final destination node*/
        lastNodeDimension = nodesDimensions.get(initialOriginNode.getName());
        newNodeDimension = ((edit.getVariableTo().getNumStates()) * lastNodeDimension);

		/*If change is true, store the new dimension of the node to avoid repeating the
		 * calculations */
		if (change) {
			nodesDimensions.put(initialOriginNode.getName(), newNodeDimension);
		}

		result -= ((newNodeDimension - lastNodeDimension) * coefficient);
		return result;
	}

	/**
	 * Calculates the dimension of the net as the sum of the dimensions
	 * of each node, and stores the dimension of each node.
	 *
	 * @return double dimension of the net
	 */
	protected double calculateDimension() {
		double newDimension = 0;

		for (Node node : probNet.getNodes()) {
			newDimension += nodeDimension(node, true);
		}
		return newDimension;
	}

	/**
	 * Calculates the dimension of the given node as the product of
	 * its number of states minus one and the number of possible configurations
	 * of its parents.
	 *
     * @param node   {@code Node} whose dimension we want to calculate.
     * @param change {@code boolean} indicates whether to store the dimension of the node.
	 * @return double dimension of this node
	 */
	protected double nodeDimension(Node node, boolean change) {
		int numStates = node.getVariable().getNumStates();
		int parentsConfigurations = 1;
        
        for (Node parent : node.getParents()) {
			parentsConfigurations *= parent.getVariable().getNumStates();
		}
        double nodeDimension = (numStates - 1) * parentsConfigurations;
		/* Store the dimension of the node to avoid repeating the calculations */
		if (change) {
			nodesDimensions.put(node.getName(), nodeDimension);
		}
		return nodeDimension;
	}
}