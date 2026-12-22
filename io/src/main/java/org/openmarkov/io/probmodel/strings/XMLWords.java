/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel.strings;

import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.inference.TemporalOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.PotentialRole;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The words that a ProbModelXML file writes for the closed concepts of core, such as the type of a node or the unit of
 * the cycle. Each table gives the word of every constant, so a new constant without its word does not compile.
 *
 * @author Manuel Arias
 */
public final class XMLWords {

    /** The role of a variable, which is the type of its node */
    public static final Words<NodeType> NODE_TYPES = new Words<>(NodeType.class, type -> switch (type) {
        case CHANCE -> "chance";
        case DECISION -> "decision";
        case UTILITY -> "utility";
        case EVENT -> "event";
        case SV_SUM -> "svSum";
        case SV_PRODUCT -> "svProduct";
    });

    /** The type of a variable */
    public static final Words<VariableType> VARIABLE_TYPES = new Words<>(VariableType.class, type -> switch (type) {
        case FINITE_STATES -> "finiteStates";
        case NUMERIC -> "numeric";
        case DISCRETIZED -> "discretized";
        case EVENT -> "event";
    });

    /** The role of a relation; {@code unspecified} is also read */
    public static final Words<PotentialRole> POTENTIAL_ROLES = new Words<>(PotentialRole.class, role -> switch (role) {
        case CONDITIONAL_PROBABILITY -> "conditionalProbability";
        case JOINT_PROBABILITY -> "jointProbability";
        case POLICY -> "policy";
        case LINK_RESTRICTION -> "linkRestriction";
        case UNSPECIFIED -> "utility";
    }, Map.of("unspecified", PotentialRole.UNSPECIFIED));

    /** The unit of time of a network of events */
    public static final Words<CycleLength.Unit> TIME_UNITS = new Words<>(CycleLength.Unit.class, unit -> switch (unit) {
        case YEAR -> "year";
        case MONTH -> "month";
        case WEEK -> "week";
        case DAY -> "day";
        case HOUR -> "hour";
        case MINUTE -> "minute";
        case SECOND -> "second";
        case MILISECOND -> "millisecond";
    });

    /** The unit of the cycle of a network; the words of {@link #TIME_UNITS} are also read */
    public static final Words<CycleLength.Unit> CYCLE_UNITS = new Words<>(CycleLength.Unit.class, unit -> switch (unit) {
        case YEAR -> "YEAR";
        case MONTH -> "MONTH";
        case WEEK -> "WEEK";
        case DAY -> "DAY";
        case HOUR -> "HOUR";
        case MINUTE -> "MINUTE";
        case SECOND -> "SECOND";
        case MILISECOND -> "MILISECOND";
    }, Arrays.stream(CycleLength.Unit.values()).collect(Collectors.toMap(TIME_UNITS::of, Function.identity())));

    /** The unit of the discount rate of a criterion */
    public static final Words<CycleLength.DiscountUnit> DISCOUNT_UNITS =
            new Words<>(CycleLength.DiscountUnit.class, unit -> switch (unit) {
                case YEAR -> "YEAR";
                case CYCLE -> "CYCLE";
            });

    /** The type of analysis of the decision criteria */
    public static final Words<MulticriteriaOptions.Type> ANALYSIS_TYPES =
            new Words<>(MulticriteriaOptions.Type.class, type -> switch (type) {
                case UNICRITERION -> "UNICRITERION";
                case COST_EFFECTIVENESS -> "COST_EFFECTIVENESS";
            });

    /** The moment of a cycle at which the transitions happen */
    public static final Words<TemporalOptions.TransitionTime> TRANSITION_TIMES =
            new Words<>(TemporalOptions.TransitionTime.class, time -> switch (time) {
                case BEGINNING -> "BEGINNING";
                case HALF -> "HALF";
                case END -> "END";
            });

    /** The role of a decision criterion in a cost-effectiveness analysis */
    public static final Words<Criterion.CECriterion> CE_CRITERIA =
            new Words<>(Criterion.CECriterion.class, criterion -> switch (criterion) {
                case Cost -> "Cost";
                case Effectiveness -> "Effectiveness";
            });

    private XMLWords() {
    }
}
