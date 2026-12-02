package org.openmarkov.learning.algorithm.naivebayes;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

/**
 * Interface for discriminative Bayesian classifiers that operate around a designated root (class) variable.
 */
public interface IDiscriminativeBayes {

    /**
     * Adds a link from the root (class) node to every other node that does not have it yet,
     * which gives the structure of naive Bayes.
     */
    void setRelationsForRootVariable();

    /**
     * Returns the nodes of the network other than the root (class) node.
     */
    List<Node> getNonRootNodes();

    /**
     * Returns the node of the class variable, which is the root of the classifier.
     */
    Node getRootNode();

    /**
     * Returns the variable associated to the root node.
     *
     * @return the root variable
     */
    default Variable getRootVariable() {
        return getRootNode().getVariable();
    }

    /**
     * Returns the variables of the nodes other than the root (class) node.
     */
    default List<Variable> getNonRootVariables() {
        return getNonRootNodes().stream().map(Node::getVariable).toList();
    }

}
