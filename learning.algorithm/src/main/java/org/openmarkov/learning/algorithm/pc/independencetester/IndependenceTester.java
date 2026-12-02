/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.pc.independencetester;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;

import java.util.List;

/**
 * A test of the independence of two variables of a database given a set of other variables.
 *
 * @author joliva
 */
public interface IndependenceTester {
    
    /**
     * Tests the dependency level of two variables A and B given an adjacency set of variables Z.
     *
     * @param caseDatabase    {@code caseDatabase} case database
     * @param node1           {@code Node} first variable.
     * @param node2           {@code Node} second variable.
     * @param adjacencySubset {@code List} of {@code Node}
     *                        representing the separation set (i.e. the conditional set).
     * @return the score obtained in the independence test: the higher it is, the more the data
     *         support that the two variables are independent given the set (usually a p-value).
     */
    double test(CaseDatabase caseDatabase, Node node1, Node node2, List<Node> adjacencySubset);
}
