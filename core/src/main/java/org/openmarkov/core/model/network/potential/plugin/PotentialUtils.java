/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.plugin;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.plugin.ExtensionTree;
import org.openmarkov.plugin.PluginSearch;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Stream;

/**
 * Helpers for the potential plugins: finding a potential class by its name, creating potentials by
 * reflection, listing the potential classes that suit a node and building the default potential of a node.
 *
 * @author Manuel Arias
 */
public class PotentialUtils {
    
    /**
     * Returns the main name of {@code clazz}, taken from its {@link PotentialType} annotation or from that
     * of its nearest annotated superclass; an empty string when none has one.
     */
    public static String getPotentialName(Class<?> clazz) {
        // Walk up the class hierarchy to find the @PotentialType annotation.
        // Subclasses like UncertainTablePotential and StrategicTablePotential
        // don't have their own annotation and should inherit their parent's name.
        for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
            PotentialType annotation = c.getAnnotation(PotentialType.class);
            if (annotation != null) {
                String[] names = annotation.names();
                return names[0] == null ? "" : names[0];
            }
        }
        return "";
    }
    
    /**
     * Returns all the names in the {@link PotentialType} annotation of {@code clazz} itself, without
     * looking at its superclasses; an empty list when it has none.
     */
    public static List<String> getNames(Class<?> clazz) {
        PotentialType annotation = clazz.getAnnotation(PotentialType.class);
        if (annotation == null) {
            return Collections.emptyList();
        }
        return Arrays.asList(annotation.names());
    }
    
    /**
     * Every name given in a {@link PotentialType} annotation, mapped to the class that carries it.
     */
    public static final HashMap<String, Class<? extends Potential>> POTENTIALS_BY_NAME;
    
    static {
        HashMap<String, Class<? extends Potential>> potentialsByName = new HashMap<>();
        var potentialsByExceptionLevel = PluginSearch.init()
                                                     .extending(Potential.class).extensionTree()
                                                     .breathFirstLevelOrderQueue()
                                                     .stream().map(ExtensionTree::getCurrentClass).toList();
        potentialsByExceptionLevel.forEach(potentialClass -> {
            PotentialUtils.getNames(potentialClass).forEach(potentialName -> {
                potentialsByName.put(potentialName, potentialClass);
            });
        });
        potentialsByExceptionLevel.forEach(potentialClass -> {
            String potentialName = PotentialUtils.getPotentialName(potentialClass);
            if (potentialName == null || potentialName.isBlank()) return;
            potentialsByName.putIfAbsent(potentialName, potentialClass);
        });
        POTENTIALS_BY_NAME = potentialsByName;
    }
    
    /**
     * Returns the potential class known by {@code name}, or {@code null} if there is none.
     */
    public static Class<? extends Potential> getClassByName(String name) {
        return PotentialUtils.POTENTIALS_BY_NAME.get(name);
    }
    
    /**
     * Creates an instance of {@code potentialClass}: with a cycle length, through its constructor that
     * takes the variables and a {@link CycleLength}; without one, through the one that takes the variables
     * and the role. If that constructor is missing or fails, the one that takes only the variables is used.
     *
     * @param variables   List of variables
     * @param role        Potential role
     * @param cycleLength Cycle lenghts; only the first one is used
     *
     * @return a new Potential instance given the parameters.
     * @throws UnreachableException if the constructor that takes only the variables is missing or fails
     */
    public static Potential instanciateSafely(Class<? extends Potential> potentialClass, List<Variable> variables, PotentialRole role, CycleLength... cycleLength) {
        try {
            Constructor<? extends Potential> constructor;
            try {
                if (cycleLength != null && cycleLength.length != 0) {
                    constructor = potentialClass.getConstructor(List.class, CycleLength.class);
                    return constructor.newInstance(variables, cycleLength[0]);
                }
                constructor = potentialClass.getConstructor(List.class, PotentialRole.class);
                return constructor.newInstance(variables, role);
            } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                     InvocationTargetException e) {
                constructor = potentialClass.getConstructor(List.class);
                return constructor.newInstance(variables);
            }
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                 InvocationTargetException e) {
            throw new UnreachableException(e);
        }
    }
    
    /**
     * Returns the potential classes whose static {@code validate} method accepts {@code node} with the
     * variables and the role of its potential or, when it has none, with its variable and those of its
     * parents and the role {@code CONDITIONAL_PROBABILITY}.
     *
     * @return a list of potential classes.
     */
    public static List<Class<? extends Potential>> getFilteredPotentialClasses(Node node) throws ThereIsNoPotentialInNodeException {
        List<Class<? extends Potential>> filteredPotentials = new ArrayList<>();
        
        Potential potential = node.getPotential();
        List<Variable> variables = potential != null ? potential.getVariables() : PotentialOperations.variableAndParents(node.getProbNet(), node.getVariable());
        PotentialRole potentialRole = potential != null ? potential.getPotentialRole() : PotentialRole.CONDITIONAL_PROBABILITY;
        for (Class<? extends Potential> potentialClass : PotentialUtils.findAllPotentials().toList()) {
            try {
                Method validateMethod = potentialClass.getMethod("validate", Node.class, List.class, PotentialRole.class);
                if ((Boolean) validateMethod.invoke(null, node, variables, potentialRole)) {
                    filteredPotentials.add(potentialClass);
                }
            } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
                throw new UnreachableException(e);
            }
        }
        return filteredPotentials;
    }
    
    /**
     * Finds all the classes that extend {@link Potential} and carry the {@link PotentialType} annotation.
     */
    private static @NotNull Stream<Class<? extends Potential>> findAllPotentials() {
        return PluginSearch.init()
                           .annotatedWith(PotentialType.class)
                           .childrenOf(Potential.class)
                           .stream();
    }
    
    /**
     * Returns the default potential of a node of type {@code nodeType} whose variable is {@code variable},
     * over that variable and those of its parents: a table for a chance node, an exact distribution for a
     * utility node, a delta for an event node, and {@code null} for decision and super-value nodes.
     */
    @Nullable public static Potential generateDefaultPotential(ProbNet probNet, Variable variable, NodeType nodeType) {
        final ArrayList<Variable> variableAndParents = PotentialOperations.variableAndParents(probNet, variable);
        return switch (nodeType) {
            case DECISION, SV_PRODUCT, SV_SUM -> null;
            case CHANCE -> new TablePotential(variableAndParents, PotentialRole.CONDITIONAL_PROBABILITY);
            case UTILITY -> new ExactDistrPotential(variableAndParents, PotentialRole.UNSPECIFIED);
            case EVENT -> new DeltaPotential(variableAndParents, PotentialRole.CONDITIONAL_PROBABILITY, 0.02);
        };
    }
    
    @Nullable public static Potential generateDefaultPotential(Node node) {
        return PotentialUtils.generateDefaultPotential(node.getProbNet(), node.getVariable(), node.getNodeType());
    }
    
}

