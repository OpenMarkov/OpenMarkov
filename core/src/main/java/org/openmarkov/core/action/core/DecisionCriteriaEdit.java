
/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;

import java.util.ArrayList;
import java.util.List;
import org.openmarkov.core.model.network.constraint.NetworkChange;

/**
 * Edit that adds, removes, renames, or moves up or down a decision criterion of the network. The other
 * {@link StateAction}s leave the criteria unchanged.
 */
@SuppressWarnings("serial") public class DecisionCriteriaEdit extends PNEdit {
    private final StateAction stateAction;
    private final List<Criterion> lastCriteria;
    private final Criterion modifiedCriterion;
    private final @Nullable String newName;
    
    /**
     * @param newName the new name of the criterion; used only with {@link StateAction#RENAME}
     */
    public DecisionCriteriaEdit(ProbNet probnet, StateAction stateAction, Criterion modifiedCriterion, String newName) {
        super(probnet);
        this.modifiedCriterion = modifiedCriterion;
        
        if (stateAction == StateAction.ADD) {
            this.newName = modifiedCriterion.getCriterionName();
        } else if (stateAction == StateAction.RENAME) {
            this.newName = newName;
        } else {
            this.newName = null;
        }
        this.stateAction = stateAction;
        this.lastCriteria = new ArrayList<>(probnet.getDecisionCriteria());
    }
    
    @Override protected List<NetworkChange> changes() {
        if (stateAction != StateAction.ADD && stateAction != StateAction.RENAME) {
            return List.of();
        }
        return List.of(new NetworkChange.CriterionNamed(modifiedCriterion, newName));
    }

    @Override protected void doEdit() {
        List<Criterion> criteria = this.probNet.getDecisionCriteria();
        switch (this.stateAction) {
            case ADD -> criteria.add(modifiedCriterion);
            case REMOVE -> criteria.remove(modifiedCriterion);
            case DOWN, UP -> {
                int criterionIndex = criteria.indexOf(modifiedCriterion);
                Criterion swapPos = criteria.get(criterionIndex);
                int movingPos = this.stateAction == StateAction.DOWN ? 1 : -1;
                criteria.set(criterionIndex, criteria.get(criterionIndex + movingPos));
                criteria.set(criterionIndex + movingPos, swapPos);
            }
            case RENAME -> this.modifiedCriterion.setCriterionName(newName);
            default -> {
            }
        }
    }
    
    public String getNewName() {
        return newName;
    }
    
    /** Returns the criterion that this edit adds, removes, renames or moves. */
    public Criterion getModifiedCriterion() {
        return modifiedCriterion;
    }
    
    public StateAction getStateAction() {
        return stateAction;
    }
    
    public List<Criterion> getLastCriteria() {
        return lastCriteria;
    }
}
