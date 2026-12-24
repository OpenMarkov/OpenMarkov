/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.DecisionCriteriaEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.ProbNet;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Every decision criterion must have a name, and no two criteria may share
 * one, whatever their capitals and surrounding spaces: criteria are matched
 * by name wherever a utility potential declares which criterion it
 * contributes to.
 */
public class ValidCriterionName
		extends PNConstraint {

    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        if (!(probNet instanceof ProbNet net)) {
            // Decision criteria live on ProbNet; a bare graph has none to check.
            return;
        }
        List<Criterion> criteria = net.getDecisionCriteria();
        if (criteria == null) {
            return;
        }
        Set<String> seenNames = new HashSet<>();
        for (Criterion criterion : criteria) {
            String name = criterion.getCriterionName();
            if (name == null || name.isBlank()) {
                constraintChecker.addException(
                        new ConstraintViolatedException.CriterionNameIsEmpty(this, criterion));
            } else if (!seenNames.add(Criterion.nameKey(name))) {
                constraintChecker.addException(
                        new ConstraintViolatedException.CriterionNameIsAlreadyPresent(this, criterion, name));
            }
        }
    }
    
    /** Refuses adding or renaming a criterion with a name that is empty or that another criterion has. */
    @Override public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
        if (edit instanceof DecisionCriteriaEdit criteriaEdit
                && (criteriaEdit.getStateAction() == StateAction.ADD || criteriaEdit.getStateAction() == StateAction.RENAME)) {
            Criterion modified = criteriaEdit.getModifiedCriterion();
            String name = Criterion.nameKey(criteriaEdit.getNewName());
            if (name.isEmpty()) {
                constraintChecker.addException(new ConstraintViolatedException.CriterionNameIsEmpty(this, modified));
            }
            for (Criterion criterion : criteriaEdit.getLastCriteria()) {
                if (criterion != modified && criterion.isNamed(criteriaEdit.getNewName())) {
                    constraintChecker.addException(new ConstraintViolatedException.CriterionNameIsAlreadyPresent(this, modified, name));
                }
            }
        }
    }
}
