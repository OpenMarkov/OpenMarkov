/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.plugin;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.potential.canonical.MinPotential;
import org.openmarkov.core.model.network.potential.canonical.TuningPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;

import java.util.*;

/**
 * The registry of the kinds of potential: their names in network files, which of them suit a node, how to create
 * them, and the default potential of a node. A new kind of potential is added to the list {@link #POTENTIAL_KINDS}:
 * the program knows no other.
 *
 * @author Manuel Arias
 */
public class PotentialUtils {
    
    /** The time until it happens that a new event has. */
    public static final double TIME_TO_A_NEW_EVENT = 0.02;

    /** Whether a kind of potential suits a node whose potential has the given variables and role. */
    @FunctionalInterface public interface Validator {
        boolean validate(Node node, List<Variable> variables, PotentialRole role);
    }

    /**
     * Creates a potential of a kind over the given variables with the given role; the cycle length is used only by
     * the kinds that need it, and may be {@code null} for the others.
     */
    @FunctionalInterface public interface Creator {
        Potential create(List<Variable> variables, PotentialRole role, @Nullable CycleLength cycleLength);
    }

    /**
     * A kind of potential: its class; its names in network files, the first being the one written, or none if it
     * takes the name of its superclass; whether it suits a node, or {@code null} if it is never offered; and how to
     * create it, or {@code null} if it cannot be created from its variables and role.
     */
    public record PotentialKind(Class<? extends Potential> type, List<String> names, @Nullable Validator validator,
                                @Nullable Creator creator) {
    }

    /** The names, in a list that answers {@code false} when asked whether it contains {@code null}. */
    private static List<String> namesOf(String... names) {
        return Collections.unmodifiableList(Arrays.asList(names));
    }

    private static PotentialKind offered(Class<? extends Potential> type, Validator validator, Creator creator,
                                         String... names) {
        return new PotentialKind(type, namesOf(names), validator, creator);
    }

    /** A kind that is offered but cannot be created: an abstract class whose subclasses are the ones created. */
    private static PotentialKind withoutCreator(Class<? extends Potential> type, Validator validator, String... names) {
        return new PotentialKind(type, namesOf(names), validator, null);
    }

    /**
     * A subclass that is never offered and takes the name of its superclass, but that a node may already have, and
     * that can be chosen again for it.
     */
    private static PotentialKind unnamed(Class<? extends Potential> type, Creator creator) {
        return new PotentialKind(type, Collections.emptyList(), null, creator);
    }

    /** Every kind of potential. */
    public static final List<PotentialKind> POTENTIAL_KINDS = List.of(
            offered(AugmentedProbTablePotential.class, AugmentedProbTablePotential::validate,
                    (vars, role, cycle) -> new AugmentedProbTablePotential(vars, role), "AugmentedProbTable"),
            offered(BinomialPotential.class, BinomialPotential::validate,
                    (vars, role, cycle) -> new BinomialPotential(vars, role), "Binomial"),
            offered(ConditionalGaussianPotential.class, ConditionalGaussianPotential::validate,
                    (vars, role, cycle) -> new ConditionalGaussianPotential(vars, role), "Conditional Gaussian"),
            offered(CycleLengthShift.class, CycleLengthShift::validate,
                    (vars, role, cycle) -> new CycleLengthShift(vars, Objects.requireNonNull(cycle,
                            "CycleLengthShift needs the cycle length of the network")), "CycleLengthShift"),
            offered(DeltaPotential.class, DeltaPotential::validate,
                    (vars, role, cycle) -> new DeltaPotential(vars, role), "Delta"),
            offered(DiscretizedCauchyPotential.class, DiscretizedCauchyPotential::validate,
                    (vars, role, cycle) -> new DiscretizedCauchyPotential(vars, role), "Discretized Cauchy"),
            offered(DistributionTablePotential.class, DistributionTablePotential::validate,
                    (vars, role, cycle) -> new DistributionTablePotential(vars, role), "DistributionTable"),
            offered(ExactDistrPotential.class, ExactDistrPotential::validate,
                    (vars, role, cycle) -> new ExactDistrPotential(vars, role), "Exact"),
            offered(ExponentialHazardPotential.class, ExponentialHazardPotential::validate,
                    (vars, role, cycle) -> new ExponentialHazardPotential(vars, role), "Hazard (Exponential)"),
            offered(ExponentialPotential.class, ExponentialPotential::validate,
                    (vars, role, cycle) -> new ExponentialPotential(vars, role), "Exponential"),
            offered(ExternalPotential.class, ExternalPotential::validate,
                    (vars, role, cycle) -> new ExternalPotential(vars, role), "External"),
            offered(FunctionPotential.class, FunctionPotential::validate,
                    (vars, role, cycle) -> new FunctionPotential(vars, role), "Function"),
            offered(FunctionPotentialOld.class, FunctionPotentialOld::validate,
                    (vars, role, cycle) -> new FunctionPotentialOld(vars, role), "FunctionOld"),
            withoutCreator(ICIPotential.class, ICIPotential::validate, "ICIModel"),
            offered(IncrementPotential.class, IncrementPotential::validate,
                    (vars, role, cycle) -> new IncrementPotential(vars, role), "Increment"),
            offered(IndicatorPotential.class, IndicatorPotential::validate,
                    (vars, role, cycle) -> new IndicatorPotential(vars, role), "Indicator"),
            offered(LinearCombinationPotential.class, LinearCombinationPotential::validate,
                    (vars, role, cycle) -> new LinearCombinationPotential(vars, role), "Linear combination", "Linear regression"),
            offered(MaxPotential.class, MaxPotential::validate,
                    (vars, role, cycle) -> new MaxPotential(vars), "OR / MAX"),
            offered(MinPotential.class, MinPotential::validate,
                    (vars, role, cycle) -> new MinPotential(vars), "AND / MIN"),
            offered(PiecewiseExponentialPotential.class, PiecewiseExponentialPotential::validate,
                    (vars, role, cycle) -> new PiecewiseExponentialPotential(vars, role), "Piecewise Exponential"),
            offered(ProductPotential.class, ProductPotential::validate,
                    (vars, role, cycle) -> new ProductPotential(vars, role), "Product"),
            offered(SameAsPrevious.class, SameAsPrevious::validate,
                    (vars, role, cycle) -> new SameAsPrevious(vars), "Same as previous"),
            offered(SumPotential.class, SumPotential::validate,
                    (vars, role, cycle) -> new SumPotential(vars, role), "Sum"),
            offered(TablePotential.class, TablePotential::validate,
                    (vars, role, cycle) -> new TablePotential(vars, role), "ProbTable", "Table"),
            offered(TransitionTablePotential.class, TransitionTablePotential::validate,
                    (vars, role, cycle) -> new TransitionTablePotential(vars, role), "TransitionTable"),
            offered(TreeADDPotential.class, TreeADDPotential::validate,
                    (vars, role, cycle) -> new TreeADDPotential(vars, role), "Tree/ADD"),
            offered(TreeWithEventsPotential.class, TreeWithEventsPotential::validate,
                    (vars, role, cycle) -> new TreeWithEventsPotential(vars, role), "Tree with Events"),
            offered(TreeWithExcludedEventsPotential.class, TreeWithExcludedEventsPotential::validate,
                    (vars, role, cycle) -> new TreeWithExcludedEventsPotential(vars, role), "Tree with Excluded Events"),
            offered(TuningPotential.class, TuningPotential::validate,
                    (vars, role, cycle) -> new TuningPotential(vars), "Tuning"),
            offered(UniformPotential.class, UniformPotential::validate,
                    (vars, role, cycle) -> new UniformPotential(vars, role), "Uniform"),
            offered(UnivariateDistrPotential.class, UnivariateDistrPotential::validate,
                    (vars, role, cycle) -> new UnivariateDistrPotential(vars, role), "UnivariateDistr"),
            offered(WeibullHazardPotential.class, WeibullHazardPotential::validate,
                    (vars, role, cycle) -> new WeibullHazardPotential(vars, role), "Hazard (Weibull)"),
            unnamed(AugmentedProbTable.class,
                    (vars, role, cycle) -> new AugmentedProbTable(vars, role)),
            unnamed(StrategicTablePotential.class,
                    (vars, role, cycle) -> new StrategicTablePotential(vars, role)),
            unnamed(TableWithFunctions.class,
                    (vars, role, cycle) -> new TableWithFunctions(vars, role)),
            unnamed(UncertainTablePotential.class,
                    (vars, role, cycle) -> new UncertainTablePotential(vars, role))
    );

    private static final Map<Class<? extends Potential>, PotentialKind> KINDS_BY_CLASS = new LinkedHashMap<>();

    /**
     * Every name of a kind of potential, mapped to its class.
     */
    public static final HashMap<String, Class<? extends Potential>> POTENTIALS_BY_NAME = new HashMap<>();

    static {
        for (PotentialKind kind : POTENTIAL_KINDS) {
            if (KINDS_BY_CLASS.putIfAbsent(kind.type(), kind) != null) {
                throw new IllegalStateException("The potential " + kind.type().getName() + " is registered twice");
            }
            for (String name : kind.names()) {
                Class<? extends Potential> other = POTENTIALS_BY_NAME.putIfAbsent(name, kind.type());
                if (other != null) {
                    throw new IllegalStateException("The potentials " + other.getName() + " and "
                                                    + kind.type().getName() + " have the same name, " + name);
                }
            }
        }
    }

    /** The classes of the kinds of potential that have names of their own. */
    public static final List<Class<? extends Potential>> POTENTIAL_CLASSES = POTENTIAL_KINDS
            .stream().filter(kind -> !kind.names().isEmpty()).<Class<? extends Potential>>map(PotentialKind::type)
            .toList();

    /**
     * Returns the main name of {@code clazz}, or that of its nearest superclass with names of its own; an empty
     * string when none has one.
     */
    public static String getPotentialName(Class<?> clazz) {
        for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
            PotentialKind kind = KINDS_BY_CLASS.get(c);
            if (kind != null && !kind.names().isEmpty()) {
                return kind.names().getFirst();
            }
        }
        return "";
    }

    /**
     * Returns the names of {@code clazz} itself, without looking at its superclasses; an empty list when it has none.
     */
    public static List<String> getNames(Class<?> clazz) {
        PotentialKind kind = KINDS_BY_CLASS.get(clazz);
        return kind == null ? Collections.emptyList() : kind.names();
    }

    /**
     * Returns the potential class known by {@code name}, or {@code null} if there is none.
     */
    public static Class<? extends Potential> getClassByName(String name) {
        return PotentialUtils.POTENTIALS_BY_NAME.get(name);
    }

    /**
     * Creates a potential of the kind {@code potentialClass} over {@code variables} with {@code role}; the cycle
     * length, when given, is used by the kinds that need it.
     *
     * @throws IllegalArgumentException if the kind is not registered or cannot be created from its variables and role
     */
    public static Potential instanciateSafely(Class<? extends Potential> potentialClass, List<Variable> variables,
                                              PotentialRole role, CycleLength... cycleLength) {
        PotentialKind kind = KINDS_BY_CLASS.get(potentialClass);
        if (kind == null || kind.creator() == null) {
            throw new IllegalArgumentException("A potential " + potentialClass.getName()
                                               + " cannot be created from its variables and role");
        }
        return kind.creator().create(variables, role, cycleLength.length == 0 ? null : cycleLength[0]);
    }

    /**
     * Returns the classes of the kinds of potential that suit {@code node}, with the variables and the role of its
     * potential or, when it has none, with its variable and those of its parents and the role
     * {@code CONDITIONAL_PROBABILITY}.
     *
     * @return a list of potential classes.
     */
    public static List<Class<? extends Potential>> getFilteredPotentialClasses(Node node) throws ThereIsNoPotentialInNodeException {
        Potential potential = node.getPotential();
        List<Variable> variables = potential != null ? potential.getVariables() : PotentialOperations.variableAndParents(node.getProbNet(), node.getVariable());
        PotentialRole potentialRole = potential != null ? potential.getPotentialRole() : PotentialRole.CONDITIONAL_PROBABILITY;
        List<Class<? extends Potential>> filteredPotentials = new ArrayList<>();
        for (PotentialKind kind : POTENTIAL_KINDS) {
            if (kind.validator() != null && kind.validator().validate(node, variables, potentialRole)) {
                filteredPotentials.add(kind.type());
            }
        }
        return filteredPotentials;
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
            case EVENT -> new DeltaPotential(variableAndParents, PotentialRole.CONDITIONAL_PROBABILITY,
                                             TIME_TO_A_NEW_EVENT);
        };
    }
    
    @Nullable public static Potential generateDefaultPotential(Node node) {
        return PotentialUtils.generateDefaultPotential(node.getProbNet(), node.getVariable(), node.getNodeType());
    }
    
}

