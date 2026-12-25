/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;

import java.util.*;

import static java.util.stream.Collectors.groupingBy;

/**
 * Constraint that requires the parents of each utility node to be either all utility nodes or all chance, decision
 * or event nodes. A super-value node ({@code SV_SUM}, {@code SV_PRODUCT}) cannot be a parent of a utility node.
 *
 * @author ckonig
 */
public class NoMixedParents extends PNConstraint {
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        for (Node utilityNode : probNet.getNodes(NodeType.UTILITY)) {
            List<Node> parents = probNet.getParents(utilityNode);
            this.checkParents(utilityNode, parents, constraintChecker);
        }
    }
    
    enum MixedParentsGroup {
        UTILITY,
        CHANCE_OR_DECISION,
        WRONG_GROUP;
        
        static MixedParentsGroup of(NodeType nodeType) {
            return switch (nodeType) {
                case CHANCE, DECISION, EVENT -> MixedParentsGroup.CHANCE_OR_DECISION;
                case UTILITY -> MixedParentsGroup.UTILITY;
                case SV_SUM, SV_PRODUCT -> MixedParentsGroup.WRONG_GROUP;
            };
        }
    }
    
    /**
     * Adds to {@code constraintChecker} a violation for each way in which {@code parents} break this constraint as
     * the parents of {@code child}; nothing if {@code child} is not a utility node.
     */
    public void checkParents(Node child, List<Node> parents, ConstraintChecker constraintChecker) {
        if (child.getNodeType() != NodeType.UTILITY) {
            return;
        }
        var nodesByType = parents.stream().collect(groupingBy(node -> MixedParentsGroup.of(node.getNodeType())));
        var wrongNodes = nodesByType.remove(MixedParentsGroup.WRONG_GROUP);
        if (wrongNodes != null) {
            for (Node wrongNode : wrongNodes) {
                constraintChecker.addException(new ConstraintViolatedException.MixedParentDoesntAllowThisNodeType(this, child, wrongNode));
            }
        }
        if (nodesByType.size() <= 1) {
            return;
        }
        //At this point, the nodesByType map contains UTILITY and CHANCE_OR_DECISION groups
        constraintChecker.addException(new ConstraintViolatedException.MixedParentContainsMoreThanOneSet(
                this,
                child,
                nodesByType.remove(MixedParentsGroup.CHANCE_OR_DECISION),
                nodesByType.remove(MixedParentsGroup.UTILITY)
        ));
    }
    
    public static boolean parentNodeIsNotMixed(Node parent) {
        NodeType parentNodeType = parent.getNodeType();
        boolean metCondition = parentNodeType == NodeType.UTILITY || parentNodeType == NodeType.CHANCE || parentNodeType == NodeType.DECISION;
        return metCondition;
    }
    
    /**
     * Refuses a new directed link into a utility node whose parents would break this constraint with the new one,
     * and the inversion of a link into a utility node that leaves it as such a parent of the other node.
     */
    @Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
        if (change instanceof NetworkChange.LinkAdded link && link.directed()) {
            Node child = link.to();
            List<Node> parents = new ArrayList<>(child.getParents());
            parents.add(link.from());
            checkParents(child, parents, constraintChecker);
        }
        if (change instanceof NetworkChange.LinkInverted link && link.to().getNodeType() == NodeType.UTILITY) {
            List<Node> parents = new ArrayList<>(link.from().getParents());
            parents.add(link.to());
            checkParents(link.from(), parents, constraintChecker);
        }
    }
    
}
