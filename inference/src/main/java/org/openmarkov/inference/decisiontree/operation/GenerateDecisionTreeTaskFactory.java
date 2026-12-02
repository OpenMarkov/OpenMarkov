package org.openmarkov.inference.decisiontree.operation;

import org.openmarkov.core.inference.tasks.GenerateDecisionTree;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Factory of the tasks that build a decision tree, so that {@link DecisionTreeManagerImpl} does not depend on a
 * specific algorithm.
 */
public interface GenerateDecisionTreeTaskFactory {
    /** Creates a task that builds the decision tree of {@code probNet} expanded down to {@code depth} levels. */
    GenerateDecisionTree createTask(ProbNet probNet, int depth);
}
