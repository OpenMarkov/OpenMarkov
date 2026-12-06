/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.constraint.annotation.Constraint;
import org.openmarkov.core.model.network.type.NetworkType;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Stream;

/**
 * Single registry of the constraint classes and of the default behavior each one declares; it builds the list of
 * constraints of a network type.
 */
public class ConstraintManager {
    /** Every constraint class, each one annotated with {@link Constraint}. */
    private static final List<Class<? extends PNConstraint>> CONSTRAINTS = List.of(
            AllChanceVariablesHaveChancePotentials.class,
            DistinctLinks.class,
            DistinctVariableNames.class,
            EveryCycleHasAnEvent.class,
            MaxNumParents.class,
            ModelNetworkConstraint.class,
            NoAlwaysObservedDescendantOfDecision.class,
            NoBackwardLink.class,
            NoCycle.class,
            NoDiscretizedChanceNodes.class,
            NoEmptyName.class,
            NoEventNodes.class,
            NoLinkRestriction.class,
            NoMixedParents.class,
            NoMultipleLinks.class,
            NoRevelationArc.class,
            NoSelfLoop.class,
            NoUtilityParent.class,
            OneRelationPerNode.class,
            OnlyAtemporalVariables.class,
            OnlyChanceNodes.class,
            OnlyContinuousVariables.class,
            OnlyDirectedLinks.class,
            OnlyDiscreteVariables.class,
            OnlyOneAgent.class,
            OnlyOneOrphanInitialEvent.class,
            OnlySelfLoopsWithEventAndChanceNodes.class,
            OnlyTemporalVariables.class,
            OnlyUndirectedLinks.class,
            UtilityNodes.class,
            ValidCriterionName.class,
            ValidState.class
    );

    private static final ConstraintManager INSTANCE = new ConstraintManager();
    private final HashMap<Class<? extends PNConstraint>, ConstraintBehavior> defaultConstraintBehaviors;

    @SuppressWarnings("unchecked") private ConstraintManager() {
        this.defaultConstraintBehaviors = new HashMap<>();
        ConstraintManager.findAllConstraints().forEach(plugin -> {
            Constraint lAnnotation = plugin.getAnnotation(Constraint.class);
            this.defaultConstraintBehaviors.put(plugin, lAnnotation.defaultBehavior());
        });
    }

    // Methods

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
     * the type declares YES, minus those it declares NO. A constraint class without a no-argument constructor is
     * left out.
     */
    public ArrayList<PNConstraint> buildConstraintList(NetworkType type) {
        // Init the list with those constraints that have the default value set to YES
        ArrayList<PNConstraint> constraints = new ArrayList<>();
        for (Class<? extends PNConstraint> constraintClass : defaultConstraintBehaviors.keySet()) {
            if (getDefaultBehavior(constraintClass) == ConstraintBehavior.YES) {
                addIfInstantiable(constraints, constraintClass);
            }
        }

        // Overwrite the list with the constraints specified in the corresponding network type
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
                    addIfInstantiable(constraints, constraintClass);
                }
            } else if (overwrittenConstraints.get(constraintClass) == ConstraintBehavior.NO) {
                constraints.removeIf(constraint -> constraint.getClass() == constraintClass);
            }
        }
        return constraints;

    }

    /**
     * Adds a new instance of the constraint to the list, unless it has no no-argument constructor:
     * a constraint that keeps data inside is created by whoever knows the data.
     */
    private static void addIfInstantiable(ArrayList<PNConstraint> constraints,
            Class<? extends PNConstraint> constraintClass) {
        try {
            constraints.add(constraintClass.getDeclaredConstructor().newInstance());
        } catch (NoSuchMethodException builtByItsCallerInstead) {
            // Nothing to add here.
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new UnreachableException(e);
        }
    }

    /**
     * Returns the default behavior declared by {@code constraintClass}, or {@code null} if it is not one of the
     * constraint classes.
     */
    public ConstraintBehavior getDefaultBehavior(Class<?> constraintClass) {
        return defaultConstraintBehaviors.get(constraintClass);
    }

    /**
     * Returns every constraint class.
     */
    public static @NotNull Stream<Class<? extends PNConstraint>> findAllConstraints() {
        return ConstraintManager.CONSTRAINTS.stream();
    }
}
