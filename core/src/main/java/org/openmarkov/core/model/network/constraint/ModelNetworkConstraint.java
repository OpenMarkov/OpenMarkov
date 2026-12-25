/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import io.github.jorgericovivas.rust_essentials.tuples.Tuple2Record;
import io.github.jorgericovivas.rust_essentials.tuples.Tuples;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * This constraint ensures that the editions done during the learning of a
 * network respect the structure of the model net and the constraints
 * selected by the user: a link that is a directed link of the model network can be added, removed, inverted or
 * oriented only if the user allowed that kind of change. {@link #checkChange} checks the addition and the
 * removal, and the edits that invert or orient a link check theirs; {@link #checkProbNet} checks nothing.
 *
 * <p>It needs the model network and the three permissions, so {@code LearningManager} creates it
 * explicitly and not {@link ConstraintManager}.
 */
public class ModelNetworkConstraint extends PNConstraint {
    
    private final Set<Tuple2Record<String, String>> forbiddenLinksToModify;
    private final boolean linkAdditionAllowed;
    private final boolean linkRemovalAllowed;
    private final boolean linkInversionAllowed;
    
    // Constructors
    public ModelNetworkConstraint(ProbNet modelNet, boolean linkAdditionAllowed, boolean linkRemovalAllowed, boolean linkInversionAllowed) {
        this.linkAdditionAllowed = linkAdditionAllowed;
        this.linkRemovalAllowed = linkRemovalAllowed;
        this.linkInversionAllowed = linkInversionAllowed;
        var forbiddenLinksToModify = new HashSet<Tuple2Record<String, String>>();
        for (var sourceNode : modelNet.getNodes()) {
            for (var destinationNode : modelNet.getNodes()) {
                if (modelNet.getLink(sourceNode, destinationNode, true) != null) {
                    forbiddenLinksToModify.add(Tuples.record(sourceNode.getName(), destinationNode.getName()));
                }
            }
        }
        this.forbiddenLinksToModify = Collections.unmodifiableSet(forbiddenLinksToModify);
    }
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
    }
    
    /**
     * Returns {@code true} if the link that {@code simpleEdit} changes is not a directed link of the model network.
     */
    public boolean canEditBeDone(BaseLinkEdit simpleEdit) {
        return !this.forbiddenLinksToModify.contains(Tuples.record(simpleEdit.getVariableFrom()
                                                                             .getName(), simpleEdit.getVariableTo()
                                                                                                   .getName()));
    }
    
    private boolean isInTheModel(Node from, Node to) {
        return this.forbiddenLinksToModify.contains(Tuples.record(from.getName(), to.getName()));
    }
    
    public boolean isLinkAdditionAllowed() {
        return this.linkAdditionAllowed;
    }
    
    public boolean isLinkRemovalAllowed() {
        return this.linkRemovalAllowed;
    }
    
    public boolean isLinkInversionAllowed() {
        return this.linkInversionAllowed;
    }
    
    /** Refuses adding or removing a link that is a directed link of the model network, unless the user allowed it. */
    @Override public void checkChange(ProbNet network, NetworkChange change, ConstraintChecker constraintChecker) {
        if (change instanceof NetworkChange.LinkAdded link && !linkAdditionAllowed
                && isInTheModel(link.from(), link.to())) {
            constraintChecker.addException(new ConstraintViolatedException.ModelDoesNotAllowAddingLink(this, link.from().getVariable(), link.to().getVariable()));
        }
        if (change instanceof NetworkChange.LinkRemoved link && !linkRemovalAllowed
                && isInTheModel(link.from(), link.to())) {
            constraintChecker.addException(new ConstraintViolatedException.ModelDoesNotAllowRemovingLink(this, link.from().getVariable(), link.to().getVariable()));
        }
    }
    
}
