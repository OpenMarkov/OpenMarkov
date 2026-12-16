/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds the {@link TreeProblem}s of a tree.
 *
 * @author Manuel Arias
 */
final class TreeProblems {

    private TreeProblems() {
    }

    /** @return the problems of {@code tree}, those that make it unusable first */
    static List<TreeProblem> of(TreeADDPotential tree) {
        List<TreeProblem> problems = new ArrayList<>();
        Map<String, Integer> labels = new LinkedHashMap<>();
        new Walk(TreeADDPotential.variablesToAskFor(tree.getVariables(), tree.getConditionedVariable()),
                 tree.getLabeledBranches(), labels, problems).check(tree.getRoot(), List.of(), Map.of());
        labels.forEach((label, branches) -> {
            if (branches > 1) {
                problems.add(new TreeProblem.RepeatedLabel(label));
            }
        });
        problems.sort(Comparator.comparing(TreeProblem::onlyWarns));
        return problems;
    }

    /** The walk of a tree from its root, which gathers its problems. */
    private record Walk(List<Variable> variablesToAskFor, Map<String, TreeADDBranch> labeledBranches,
                        Map<String, Integer> labels, List<TreeProblem> problems) {

        /**
         * @param conditions the branches above {@code question}, from the root
         * @param statesLeft for each variable asked for above, the states its branches above leave
         */
        void check(TreeADDQuestion question, List<String> conditions, Map<Variable, List<State>> statesLeft) {
            Variable variable = question.getVariable();
            String where = conditions.isEmpty() ? "" : "under " + String.join(", then ", conditions) + ", ";
            if (!variablesToAskFor.contains(variable)) {
                problems.add(new TreeProblem.AsksForAVariableItCannot(where, variable.getName()));
            }
            boolean numeric = variable.getVariableType() == VariableType.NUMERIC;
            if (numeric) {
                checkIntervals(question, where, conditions);
            } else {
                checkStates(question, where, statesLeft.getOrDefault(variable, List.of(variable.getStates())));
            }
            for (TreeADDBranch branch : question.getBranches()) {
                if (branch.getLabel() != null) {
                    labels.merge(branch.getLabel(), 1, Integer::sum);
                }
                List<String> path = new ArrayList<>(conditions);
                path.add(condition(variable, branch));
                switch (branch.getEnd()) {
                    case BranchEnd.Subtree(TreeADDQuestion subtree) -> {
                        Map<Variable, List<State>> statesBelow = new HashMap<>(statesLeft);
                        if (!numeric && branch.getStates() != null) {
                            statesBelow.put(variable, branch.getStates());
                        }
                        check(subtree, path, statesBelow);
                    }
                    case BranchEnd.Reference(String label, TreeADDBranch _) -> {
                        TreeADDBranch labeled = labeledBranches.get(label);
                        if (labeled == null) {
                            problems.add(new TreeProblem.ReferenceWithoutLabel(String.join(", then ", path), label));
                        } else if (!branch.canReference(labeled)) {
                            problems.add(new TreeProblem.ReferenceThatLeadsBack(String.join(", then ", path), label));
                        }
                    }
                    case null, default -> { }
                }
            }
        }

        private void checkStates(TreeADDQuestion question, String where, List<State> statesLeft) {
            String variableName = question.getVariable().getName();
            Set<State> inABranch = new HashSet<>();
            for (TreeADDBranch branch : question.getBranches()) {
                List<State> states = branch.getStates();
                if (states == null || states.isEmpty()) {
                    problems.add(new TreeProblem.BranchWithoutStates(where, variableName));
                } else {
                    for (State state : states) {
                        if (!inABranch.add(state)) {
                            problems.add(new TreeProblem.StateInTwoBranches(where, variableName, state.getName()));
                        }
                    }
                }
            }
            List<String> withoutABranch = statesLeft.stream().filter(state -> !inABranch.contains(state))
                                                    .map(State::getName).toList();
            if (!withoutABranch.isEmpty()) {
                problems.add(new TreeProblem.StatesWithoutABranch(where, variableName,
                                                                  String.join(", ", withoutABranch)));
            }
        }

        private void checkIntervals(TreeADDQuestion question, String where, List<String> conditions) {
            Variable variable = question.getVariable();
            List<TreeADDBranch> withValues = new ArrayList<>();
            for (TreeADDBranch branch : question.getBranches()) {
                Threshold lower = branch.getLowerBound();
                Threshold upper = branch.getUpperBound();
                List<String> path = new ArrayList<>(conditions);
                path.add(condition(variable, branch));
                if (Double.isNaN(lower.getLimit()) || Double.isNaN(upper.getLimit())) {
                    problems.add(new TreeProblem.LimitThatIsNotANumber(String.join(", then ", path)));
                } else if (Threshold.leaveNoValueBetween(lower, upper)) {
                    problems.add(new TreeProblem.IntervalWithoutValues(String.join(", then ", path)));
                } else {
                    withValues.add(branch);
                }
            }
            withValues.sort(Comparator.comparingDouble((TreeADDBranch branch) -> branch.getLowerBound().getLimit())
                                      .thenComparing(branch -> branch.getLowerBound().belongsToLeft()));
            TreeADDBranch reachesFurthest = null;
            for (TreeADDBranch branch : withValues) {
                if (reachesFurthest != null && shareValues(reachesFurthest.getUpperBound(), branch.getLowerBound())) {
                    problems.add(new TreeProblem.IntervalsThatShareValues(where, variable.getName(),
                                                                          interval(reachesFurthest), interval(branch)));
                }
                if (reachesFurthest == null
                        || reachesFurther(branch.getUpperBound(), reachesFurthest.getUpperBound())) {
                    reachesFurthest = branch;
                }
            }
        }

        /** @return whether an interval that ends at {@code upper} and one that starts at {@code lower} share values */
        private static boolean shareValues(Threshold upper, Threshold lower) {
            return lower.getLimit() < upper.getLimit()
                    || lower.getLimit() == upper.getLimit() && upper.belongsToLeft() && !lower.belongsToLeft();
        }

        private static boolean reachesFurther(Threshold upper, Threshold otherUpper) {
            return upper.getLimit() > otherUpper.getLimit()
                    || upper.getLimit() == otherUpper.getLimit() && upper.belongsToLeft() && !otherUpper.belongsToLeft();
        }

        /** @return {@code branch} of a question on {@code variable} as the user reads it, such as "Age in [0.0, 50.0)" */
        private static String condition(Variable variable, TreeADDBranch branch) {
            if (variable.getVariableType() == VariableType.NUMERIC) {
                return variable.getName() + " in " + interval(branch);
            }
            List<State> states = branch.getStates() == null ? List.of() : branch.getStates();
            return states.isEmpty() ? variable.getName() + " with no state"
                                    : variable.getName() + " = " + String.join(" or ", states.stream()
                                                                                         .map(State::getName).toList());
        }

        private static String interval(TreeADDBranch branch) {
            Threshold lower = branch.getLowerBound();
            Threshold upper = branch.getUpperBound();
            return (lower.belongsToLeft() ? "(" : "[") + lower.getLimit() + ", " + upper.getLimit()
                    + (upper.belongsToLeft() ? "]" : ")");
        }
    }
}
