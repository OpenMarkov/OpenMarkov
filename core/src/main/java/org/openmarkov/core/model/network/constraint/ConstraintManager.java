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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Single registry of the constraints: for each one, how a network type treats it when the type does not say and how
 * to create it. It builds the list of constraints of a network type. A new constraint is added to the list
 * {@code CONSTRAINTS} of this class: the program knows no other.
 */
public class ConstraintManager {

    /**
     * A constraint the program knows: its class, how a network type treats it when the type does not say, and how to
     * create it, or {@code null} if it keeps data that only whoever adds it knows.
     */
    record Kind(Class<? extends PNConstraint> type, ConstraintBehavior defaultBehavior,
                @Nullable Supplier<? extends PNConstraint> creator) {
    }

    static <T extends PNConstraint> Kind kind(Class<T> type, ConstraintBehavior defaultBehavior, Supplier<T> creator) {
        return new Kind(type, defaultBehavior, creator);
    }

    /** A constraint that keeps data: only whoever knows the data creates it and adds it to a network. */
    static Kind builtByItsCaller(Class<? extends PNConstraint> type) {
        return new Kind(type, ConstraintBehavior.ADDED_BY_CALLER, null);
    }

    /** Every constraint. */
    private static final List<Kind> CONSTRAINTS = List.of(
            kind(AllChanceVariablesHaveChancePotentials.class, ConstraintBehavior.NO, AllChanceVariablesHaveChancePotentials::new),
            kind(DistinctLinks.class, ConstraintBehavior.YES, DistinctLinks::new),
            kind(DistinctVariableNames.class, ConstraintBehavior.YES, DistinctVariableNames::new),
            kind(EveryCycleHasAnEvent.class, ConstraintBehavior.NO, EveryCycleHasAnEvent::new),
            builtByItsCaller(MaxNumParents.class),
            builtByItsCaller(ModelNetworkConstraint.class),
            kind(NoAlwaysObservedDescendantOfDecision.class, ConstraintBehavior.YES, NoAlwaysObservedDescendantOfDecision::new),
            kind(NoBackwardLink.class, ConstraintBehavior.YES, NoBackwardLink::new),
            kind(NoCycle.class, ConstraintBehavior.YES, NoCycle::new),
            kind(NoDiscretizedChanceNodes.class, ConstraintBehavior.NO, NoDiscretizedChanceNodes::new),
            kind(NoEmptyName.class, ConstraintBehavior.YES, NoEmptyName::new),
            kind(NoEventNodes.class, ConstraintBehavior.YES, NoEventNodes::new),
            kind(NoLinkRestriction.class, ConstraintBehavior.YES, NoLinkRestriction::new),
            kind(NoMixedParents.class, ConstraintBehavior.NO, NoMixedParents::new),
            kind(NoMultipleLinks.class, ConstraintBehavior.YES, NoMultipleLinks::new),
            kind(NoRevelationArc.class, ConstraintBehavior.YES, NoRevelationArc::new),
            kind(NoSelfLoop.class, ConstraintBehavior.YES, NoSelfLoop::new),
            kind(NoUtilityParent.class, ConstraintBehavior.YES, NoUtilityParent::new),
            kind(OneRelationPerNode.class, ConstraintBehavior.YES, OneRelationPerNode::new),
            kind(OnlyAtemporalVariables.class, ConstraintBehavior.YES, OnlyAtemporalVariables::new),
            kind(OnlyChanceNodes.class, ConstraintBehavior.NO, OnlyChanceNodes::new),
            kind(OnlyContinuousVariables.class, ConstraintBehavior.ADDED_BY_CALLER, OnlyContinuousVariables::new),
            kind(OnlyDirectedLinks.class, ConstraintBehavior.YES, OnlyDirectedLinks::new),
            kind(OnlyDiscreteVariables.class, ConstraintBehavior.ADDED_BY_CALLER, OnlyDiscreteVariables::new),
            kind(OnlyOneAgent.class, ConstraintBehavior.YES, OnlyOneAgent::new),
            kind(OnlyOneOrphanInitialEvent.class, ConstraintBehavior.NO, OnlyOneOrphanInitialEvent::new),
            kind(OnlySelfLoopsWithEventAndChanceNodes.class, ConstraintBehavior.NO, OnlySelfLoopsWithEventAndChanceNodes::new),
            kind(OnlyTemporalVariables.class, ConstraintBehavior.NO, OnlyTemporalVariables::new),
            kind(OnlyUndirectedLinks.class, ConstraintBehavior.NO, OnlyUndirectedLinks::new),
            kind(UtilityNodes.class, ConstraintBehavior.NO, UtilityNodes::new),
            kind(ValidCriterionName.class, ConstraintBehavior.YES, ValidCriterionName::new),
            kind(ValidState.class, ConstraintBehavior.YES, ValidState::new)
    );

    private static final ConstraintManager INSTANCE = new ConstraintManager(CONSTRAINTS);

    private final Map<Class<? extends PNConstraint>, Kind> kindsByClass = new LinkedHashMap<>();

    /**
     * Holds the given constraints.
     *
     * @throws IllegalStateException if two of them are of the same class
     */
    ConstraintManager(List<Kind> kinds) {
        for (Kind kind : kinds) {
            if (this.kindsByClass.putIfAbsent(kind.type(), kind) != null) {
                throw new IllegalStateException("The constraint " + kind.type().getName() + " is registered twice");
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
     * Creates the constraint whose class has the given name, if it is registered and keeps no data.
     */
    public Optional<PNConstraint> create(String className) {
        return this.kindsByClass.values().stream()
                                .filter(kind -> kind.type().getName().equals(className) && kind.creator() != null)
                                .findFirst()
                                .map(ConstraintManager::create);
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
