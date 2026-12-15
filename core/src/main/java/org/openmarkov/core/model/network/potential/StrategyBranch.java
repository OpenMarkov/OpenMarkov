/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.treeadd.Threshold;

import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * A branch of a {@link StrategyTree}: some states of the variable the strategy asks for, or an interval of it when the
 * variable is numeric, followed by the rest of the strategy, which is {@code null} when nothing follows.
 *
 * @author Manuel Arias
 */
public class StrategyBranch {

    private final Variable variable;

    /** The states of the branch; {@code null} in a branch of a numeric variable. */
    private final List<State> states;

    /** The bounds of the interval of the branch; {@code null} in a branch of a variable with states. */
    private final Threshold lowerBound;
    private final Threshold upperBound;

    private StrategyTree next;

    private String indent = "    ";

    /** Creates a branch for {@code states} of {@code variable}, followed by {@code next}, which may be {@code null}. */
    public StrategyBranch(Variable variable, List<State> states, StrategyTree next) {
        this.variable = variable;
        this.states = states;
        this.lowerBound = null;
        this.upperBound = null;
        this.next = next;
    }

    /**
     * Creates a branch for the interval of the numeric {@code variable} between {@code lowerBound} and
     * {@code upperBound}, followed by {@code next}, which may be {@code null}.
     */
    public StrategyBranch(Variable variable, Threshold lowerBound, Threshold upperBound, StrategyTree next) {
        this.variable = variable;
        this.states = null;
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.next = next;
    }

    public Variable getVariable() {
        return variable;
    }

    public List<State> getStates() {
        return states;
    }

    public Threshold getLowerBound() {
        return lowerBound;
    }

    public Threshold getUpperBound() {
        return upperBound;
    }

    /** Returns the strategy that follows this branch, or {@code null} if nothing follows it. */
    public StrategyTree getNext() {
        return next;
    }

    public void setNext(StrategyTree next) {
        this.next = next;
    }

    /**
     * Returns a copy of this branch over the variables {@code variableOf} gives, followed by {@code next}; the states
     * are those of the new variable with the same names.
     */
    public StrategyBranch copyOver(UnaryOperator<Variable> variableOf, StrategyTree next) {
        Variable newVariable = variableOf.apply(variable);
        if (states != null) {
            return new StrategyBranch(newVariable, newVariable.ownStates(states), next);
        }
        return new StrategyBranch(newVariable, new Threshold(lowerBound), new Threshold(upperBound), next);
    }

    /** Writes the variable and the states of this branch, followed by the branches of the strategy that follows it. */
    @Override public String toString() {
        String out = variable.getName() + " = ";
        if (states != null) {
            out += states.stream().map(State::getName).collect(Collectors.joining(", "));
        }
        if (next != null) {
            out += " -> ";
        }
        if (lowerBound != null && upperBound != null) {
            out += indent + "Interval: (" + lowerBound + ", " + upperBound + ")";
        }
        if (next != null) {
            List<StrategyBranch> nextBranches = next.getBranches();
            for (StrategyBranch branch : nextBranches) {
                branch.indent = indent + "    ";
                if (nextBranches.size() > 1) {
                    out += " IF ";
                }
                out += branch.toString();
            }
        }
        return out;
    }
}
