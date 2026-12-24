/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.constraint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.DecisionCriteriaEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.ProbNet;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A criterion is neither added nor renamed with an empty name; the other changes of a criterion are not checked.
 *
 * @author Manuel Arias
 */
class ACriterionIsNotGivenAnEmptyNameTest {
    
    private ProbNet probNet;
    private Criterion cost;
    
    @BeforeEach void aNetworkWithACriterion() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new ValidCriterionName());
        cost = new Criterion("Cost");
        probNet.getDecisionCriteria().add(cost);
    }
    
    private List<ConstraintViolatedException> refusals(StateAction action, Criterion criterion, String newName) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new DecisionCriteriaEdit(probNet, action, criterion, newName).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private static void assertEmptyNameRefused(List<ConstraintViolatedException> refusals) {
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.CriterionNameIsEmpty.class, refusals.getFirst());
    }
    
    @Test void renamingToAnEmptyNameIsRefused() {
        assertEmptyNameRefused(refusals(StateAction.RENAME, cost, " "));
    }
    
    @Test void addingACriterionWithAnEmptyNameIsRefused() {
        assertEmptyNameRefused(refusals(StateAction.ADD, new Criterion(""), null));
    }
    
    @Test void addingACriterionWithTheNameOfAnotherIsRefused() {
        List<ConstraintViolatedException> refusals = refusals(StateAction.ADD, new Criterion("cost"), null);
        
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.CriterionNameIsAlreadyPresent.class, refusals.getFirst());
    }
    
    @Test void aNewNameIsAccepted() {
        assertTrue(refusals(StateAction.RENAME, cost, "Effectiveness").isEmpty());
        assertTrue(refusals(StateAction.ADD, new Criterion("Effectiveness"), null).isEmpty());
    }
    
    @Test void removingACriterionIsNotChecked() {
        assertTrue(refusals(StateAction.REMOVE, cost, null).isEmpty());
    }
}
