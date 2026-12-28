/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.type.NetworkType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Single registry of the constraints: for each one, its name in network files, how a network type treats it when the
 * type does not say and how to create it. It builds the list of constraints of a network type. A new constraint is
 * added to the list {@code CONSTRAINTS} of this class: the program knows no other.
 */
public class ConstraintManager {

    /**
     * Files saved before the constraints had a name of their own named each one by the full name of its class: this
     * prefix and the name of the constraint.
     */
    private static final String PREFIX_OF_THE_OLD_NAMES = "org.openmarkov.core.model.network.constraint.";

    /**
     * A constraint the program knows: its name in network files, its class, how a network type treats it when the type
     * does not say, and how to create it, or {@code null} if it keeps data that only whoever adds it knows.
     */
    record Kind(String name, Class<? extends PNConstraint> type, ConstraintBehavior defaultBehavior,
                @Nullable Supplier<? extends PNConstraint> creator) {

        /** @return the name that files saved before the constraints had a name of their own give to this one */
        String oldName() {
            return PREFIX_OF_THE_OLD_NAMES + this.name;
        }
    }

    static <T extends PNConstraint> Kind kind(String name, Class<T> type, ConstraintBehavior defaultBehavior,
                                              Supplier<T> creator) {
        return new Kind(name, type, defaultBehavior, creator);
    }

    /** A constraint that keeps data: only whoever knows the data creates it and adds it to a network. */
    static Kind builtByItsCaller(String name, Class<? extends PNConstraint> type) {
        return new Kind(name, type, ConstraintBehavior.ADDED_BY_CALLER, null);
    }

    /** Every constraint. */
    private static final List<Kind> CONSTRAINTS = List.of(
            kind("AllChanceVariablesHaveChancePotentials", AllChanceVariablesHaveChancePotentials.class, ConstraintBehavior.NO, AllChanceVariablesHaveChancePotentials::new),
            kind("DistinctLinks", DistinctLinks.class, ConstraintBehavior.YES, DistinctLinks::new),
            kind("DistinctVariableNames", DistinctVariableNames.class, ConstraintBehavior.YES, DistinctVariableNames::new),
            kind("EveryCycleHasAnEvent", EveryCycleHasAnEvent.class, ConstraintBehavior.NO, EveryCycleHasAnEvent::new),
            builtByItsCaller("FixedNodes", FixedNodes.class),
            builtByItsCaller("MaxNumParents", MaxNumParents.class),
            builtByItsCaller("ModelNetworkConstraint", ModelNetworkConstraint.class),
            kind("NoAlwaysObservedDescendantOfDecision", NoAlwaysObservedDescendantOfDecision.class, ConstraintBehavior.YES, NoAlwaysObservedDescendantOfDecision::new),
            kind("NoBackwardLink", NoBackwardLink.class, ConstraintBehavior.YES, NoBackwardLink::new),
            kind("NoCycle", NoCycle.class, ConstraintBehavior.YES, NoCycle::new),
            kind("NoDiscretizedChanceNodes", NoDiscretizedChanceNodes.class, ConstraintBehavior.NO, NoDiscretizedChanceNodes::new),
            kind("NoEmptyName", NoEmptyName.class, ConstraintBehavior.YES, NoEmptyName::new),
            kind("NoEventNodes", NoEventNodes.class, ConstraintBehavior.YES, NoEventNodes::new),
            kind("NoLinkRestriction", NoLinkRestriction.class, ConstraintBehavior.YES, NoLinkRestriction::new),
            kind("NoMixedParents", NoMixedParents.class, ConstraintBehavior.NO, NoMixedParents::new),
            kind("NoMultipleLinks", NoMultipleLinks.class, ConstraintBehavior.YES, NoMultipleLinks::new),
            kind("NoRevelationArc", NoRevelationArc.class, ConstraintBehavior.YES, NoRevelationArc::new),
            kind("NoSelfLoop", NoSelfLoop.class, ConstraintBehavior.YES, NoSelfLoop::new),
            kind("NoUtilityParent", NoUtilityParent.class, ConstraintBehavior.YES, NoUtilityParent::new),
            kind("OneRelationPerNode", OneRelationPerNode.class, ConstraintBehavior.YES, OneRelationPerNode::new),
            kind("OnlyAtemporalVariables", OnlyAtemporalVariables.class, ConstraintBehavior.YES, OnlyAtemporalVariables::new),
            kind("OnlyChanceNodes", OnlyChanceNodes.class, ConstraintBehavior.NO, OnlyChanceNodes::new),
            kind("OnlyContinuousVariables", OnlyContinuousVariables.class, ConstraintBehavior.ADDED_BY_CALLER, OnlyContinuousVariables::new),
            kind("OnlyDirectedLinks", OnlyDirectedLinks.class, ConstraintBehavior.YES, OnlyDirectedLinks::new),
            kind("OnlyDiscreteVariables", OnlyDiscreteVariables.class, ConstraintBehavior.ADDED_BY_CALLER, OnlyDiscreteVariables::new),
            kind("OnlyOneAgent", OnlyOneAgent.class, ConstraintBehavior.YES, OnlyOneAgent::new),
            kind("OnlyOneOrphanInitialEvent", OnlyOneOrphanInitialEvent.class, ConstraintBehavior.NO, OnlyOneOrphanInitialEvent::new),
            kind("OnlySelfLoopsWithEventAndChanceNodes", OnlySelfLoopsWithEventAndChanceNodes.class, ConstraintBehavior.NO, OnlySelfLoopsWithEventAndChanceNodes::new),
            kind("OnlyTemporalVariables", OnlyTemporalVariables.class, ConstraintBehavior.NO, OnlyTemporalVariables::new),
            kind("OnlyUndirectedLinks", OnlyUndirectedLinks.class, ConstraintBehavior.NO, OnlyUndirectedLinks::new),
            kind("UtilityNodes", UtilityNodes.class, ConstraintBehavior.NO, UtilityNodes::new),
            kind("ValidCriterionName", ValidCriterionName.class, ConstraintBehavior.YES, ValidCriterionName::new),
            kind("ValidState", ValidState.class, ConstraintBehavior.YES, ValidState::new)
    );

    private static final ConstraintManager INSTANCE = new ConstraintManager(CONSTRAINTS);

    private final Map<Class<? extends PNConstraint>, Kind> kindsByClass = new LinkedHashMap<>();

    /** Each constraint by its name and by its old name. */
    private final Map<String, Kind> kindsByName = new HashMap<>();

    /**
     * Holds the given constraints.
     *
     * @throws IllegalStateException if two of them are of the same class, or if a name or an old name is that of two
     */
    ConstraintManager(List<Kind> kinds) {
        for (Kind kind : kinds) {
            if (this.kindsByClass.putIfAbsent(kind.type(), kind) != null) {
                throw new IllegalStateException("The constraint " + kind.type().getName() + " is registered twice");
            }
            for (String name : List.of(kind.name(), kind.oldName())) {
                if (this.kindsByName.putIfAbsent(name, kind) != null) {
                    throw new IllegalStateException("The name " + name + " is that of two constraints");
                }
            }
        }
    }

    /**
     * Singleton pattern.
     *
     * @return The unique instance.
     */
    public static ConstraintManager getUniqueInstance() {
        return INSTANCE;
    }

    /**
     * The constraints every network of the given type has: those that are YES by default, plus those
     * the type declares YES, minus those it declares NO.
     *
     * @throws IllegalStateException if the type declares YES a constraint that is not registered or that keeps data,
     *                               which only whoever knows the data can create
     */
    public ArrayList<PNConstraint> buildConstraintList(NetworkType type) {
        ArrayList<PNConstraint> constraints = new ArrayList<>();
        for (Kind kind : this.kindsByClass.values()) {
            if (kind.defaultBehavior() == ConstraintBehavior.YES) {
                constraints.add(create(kind));
            }
        }

        HashMap<Class<? extends PNConstraint>, ConstraintBehavior> overwrittenConstraints = type
                .getOverwrittenConstraints();
        for (Class<? extends PNConstraint> constraintClass : overwrittenConstraints.keySet()) {
            if (overwrittenConstraints.get(constraintClass) == ConstraintBehavior.YES) {
                // A network type may re-declare as YES a constraint that is already mandatory by
                // default (MDP does it with NoCycle, NoSelfLoop and OnlyDirectedLinks). Adding it
                // again would put the same constraint twice in the list.
                boolean alreadyPresent = constraints.stream()
                                                    .anyMatch(constraint -> constraint.getClass() == constraintClass);
                if (!alreadyPresent) {
                    constraints.add(create(kindOf(constraintClass)));
                }
            } else if (overwrittenConstraints.get(constraintClass) == ConstraintBehavior.NO) {
                constraints.removeIf(constraint -> constraint.getClass() == constraintClass);
            }
        }
        return constraints;
    }

    private Kind kindOf(Class<? extends PNConstraint> constraintClass) {
        Kind kind = this.kindsByClass.get(constraintClass);
        if (kind == null) {
            throw new IllegalStateException("The constraint " + constraintClass.getName() + " is not registered");
        }
        return kind;
    }

    private static PNConstraint create(Kind kind) {
        if (kind.creator() == null) {
            throw new IllegalStateException("The constraint " + kind.type().getName()
                                            + " keeps data, so only whoever knows the data can create it");
        }
        return kind.creator().get();
    }

    /**
     * Creates the constraint that has {@code name}, or the old name {@code name}, in network files, if it keeps no data.
     */
    public Optional<PNConstraint> create(String name) {
        return Optional.ofNullable(this.kindsByName.get(name))
                       .filter(kind -> kind.creator() != null)
                       .map(ConstraintManager::create);
    }

    /**
     * @return the name of the constraints of {@code constraintClass} in network files
     * @throws IllegalStateException if {@code constraintClass} is not registered
     */
    public String nameOf(Class<? extends PNConstraint> constraintClass) {
        return kindOf(constraintClass).name();
    }

    /** @return every name that network files give to a constraint: the name of each one and its old name */
    public Set<String> namesRead() {
        return Collections.unmodifiableSet(this.kindsByName.keySet());
    }

    /**
     * Returns the default behavior of {@code constraintClass}, or {@code null} if it is not one of the
     * constraint classes.
     */
    public ConstraintBehavior getDefaultBehavior(Class<?> constraintClass) {
        Kind kind = this.kindsByClass.get(constraintClass);
        return kind == null ? null : kind.defaultBehavior();
    }

    /**
     * Returns every constraint class.
     */
    public static @NotNull Stream<Class<? extends PNConstraint>> findAllConstraints() {
        return INSTANCE.kindsByClass.keySet().stream();
    }
}
