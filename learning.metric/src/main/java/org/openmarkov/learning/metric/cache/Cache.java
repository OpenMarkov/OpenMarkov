/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.metric.cache;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.HashMap;

/**
 * Cache of the scores of adding and of removing each link during the learning process, indexed by the tail and the
 * head of the link, following the approach of Weka.
 *
 * @author joliva
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 */
public class Cache {

	/**
	 * change in score due to adding an arc
	 **/
	protected double[][] deltaScoreAdd;
	/**
	 * change in score due to deleting an arc
	 **/
	protected double[][] deltaScoreRem;

	/**
	 * number assigned to each variable
	 */
	protected HashMap<Variable, Integer> orderedVariables;

	protected int numNodes;

	/**
	 * Empties the cache and sizes it for the variables of {@code newNet}; every score becomes 0.
	 */
	public void flush(ProbNet newNet) {
		this.numNodes = newNet.getNumNodes();

		orderedVariables = new HashMap<Variable, Integer>();
		deltaScoreAdd = new double[numNodes][numNodes];
		deltaScoreRem = new double[numNodes][numNodes];

		int i = 0;
        for (Variable variable : newNet.getVariables()) {
            orderedVariables.put(variable, i);
			i++;
		}
	}

	/**
	 * Set the score of a given link edition. Any edit that is not an {@code AddLinkEdit} is stored as a link removal.
	 *
	 * @param edit   edition whose value is going to be put in the cache
	 * @param fValue value to put in cache
	 */
	public void cacheScore(PNEdit edit, double fValue) {
        Variable tail = ((BaseLinkEdit) edit).getVariableFrom();
        Variable head = ((BaseLinkEdit) edit).getVariableTo();

		if (edit.getClass() == AddLinkEdit.class) {
			deltaScoreAdd[orderedVariables.get(tail)][orderedVariables.get(head)] = fValue;
		} else {
			deltaScoreRem[orderedVariables.get(tail)][orderedVariables.get(head)] = fValue;
		}
	} // put 

	/**
	 * Obtain the score of a given link edition. For an edit that is neither an {@code AddLinkEdit} nor a
	 * {@code RemoveLinkEdit}, returns the score of removing the link plus that of adding the reversed link.
	 *
	 * @param edit edition whose score we want to get.
	 * @return cache value
	 */
	public double getScore(PNEdit edit) {
        Variable tail = ((BaseLinkEdit) edit).getVariableFrom();
        Variable head = ((BaseLinkEdit) edit).getVariableTo();

		if (edit.getClass() == AddLinkEdit.class) {
			return deltaScoreAdd[orderedVariables.get(tail)][orderedVariables.get(head)];
        }
        if (edit.getClass() == RemoveLinkEdit.class) {
            return deltaScoreRem[orderedVariables.get(tail)][orderedVariables.get(head)];
        }
        // InvertLinkEdit(tail→head) is approximated as Remove(tail→head) + Add(head→tail).
        // This assumes score decomposability: the inversion score equals the sum of
        // the individual remove and add scores. Valid for decomposable metrics (BIC, K2, etc.)
        // but may not hold for non-decomposable metrics like Accuracy.
        return deltaScoreRem[orderedVariables.get(tail)][orderedVariables.get(head)]
                + deltaScoreAdd[orderedVariables.get(head)][orderedVariables.get(tail)];
    } // get

	/**
	 * Returns score for adding a link between tail and head
	 * @param tail the tail
	 * @param head the head
	 * @return the score for adding the link
	 */
	public double getAddScore(ProbNet learnedNet, Variable tail, Variable head) {
		return deltaScoreAdd[orderedVariables.get(tail)][orderedVariables.get(head)];
	}

	/**
	 * Returns score for removing a link between tail and head
	 *
	 * @param tail the tail
	 * @param head the head
	 * @return the score for removing the link
	 */
	public double getRemoveScore(ProbNet learnedNet, Variable tail, Variable head) {
		return deltaScoreRem[orderedVariables.get(tail)][orderedVariables.get(head)];
	}

}
