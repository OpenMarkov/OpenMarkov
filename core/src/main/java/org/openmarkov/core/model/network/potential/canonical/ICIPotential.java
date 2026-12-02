/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.canonical;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.Projectable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Abstract base class for Independent Causal Influence (ICI) potentials.
 * ICI models decompose a joint conditional probability into independent
 * noisy contributions from each parent, combined via a deterministic function
 * (e.g., OR/MAX, AND/MIN, or Tuning). Each parent has its own noisy parameter
 * table, and there is a leak parameter for background causes.
 * <p>
 * Concrete subclasses include {@link MaxPotential} (OR/MAX family),
 * {@link MinPotential} (AND/MIN family), and {@link TuningPotential}.
 *
 * @author Manuel Arias
 * @see ICIFamily
 * @see ICIModelType
 */
@PotentialType(names = "ICIModel")
public abstract class ICIPotential extends Potential implements Projectable {
    
    /* Model type may be OR, causal MAX, AND, etc. */
    protected ICIModelType modelType;
    
    /* ICI family will be OR (which includes OR, causal MAX...), AND, etc. */
    protected ICIFamily family;
    
    /**
     * The auxiliary z variable of each parent, keyed by the parent, in the order of the parents
     */
    private Map<Variable, Variable> zVariables;
    
    /**
     * Noisy parameters for the canonical model, one row per parent in the order of the variables;
     * the leak parameters are kept apart, in {@code leakyParameters}
     */
    private double[][] noisyParameters;
    
    /**
     * Leak parameters for the canonical model
     */
    private double[] leakyParameters;
    
    private Variable leakyVariable = null;
    
    private @Nullable TablePotential expandedPotential = null;
    
    // Constructor
    
    /**
     * Creates a model of type {@code modelType} with the default noisy and leak parameters.
     *
     * @param variables the conditioned variable followed by its parents
     */
    public ICIPotential(ICIModelType modelType, List<Variable> variables) {
        // In principle, role will be "conditional probability"
        // and the first variable will be the conditioned variable
        super(variables, PotentialRole.CONDITIONAL_PROBABILITY);
        Variable conditionedVariable = getConditionedVariable();
        this.modelType = modelType;
        this.family = modelType.getFamily();
        this.noisyParameters = getDefaultNoisyParameters();
        this.leakyParameters = getDefaultLeakyParameters(conditionedVariable.getNumStates());
        zVariables = new LinkedHashMap<>();
        for (int i = 1; i < variables.size(); ++i) {
            zVariables.put(variables.get(i), createZVariable(variables.get(i), conditionedVariable));
        }
        leakyVariable = createLeakyVariable(conditionedVariable);
        
    }
    
    /**
     * Copy constructor. Copies the model type, noisy parameters, and leaky parameters
     * from the given potential.
     *
     * @param potential the ICI potential to copy
     */
    public ICIPotential(ICIPotential potential) {
        super(potential);
        this.modelType = potential.modelType;
        this.family = modelType.getFamily();
        this.noisyParameters = getDefaultNoisyParameters();
        Variable conditionedVariable = getConditionedVariable();
        this.leakyParameters = getDefaultLeakyParameters(conditionedVariable.getNumStates());
        zVariables = new LinkedHashMap<>();
        for (int i = 1; i < variables.size(); ++i) {
            zVariables.put(variables.get(i), createZVariable(variables.get(i), conditionedVariable));
        }
        leakyVariable = createLeakyVariable(conditionedVariable);
        for (int i = 1; i < variables.size(); ++i) {
            setNoisyParameters(variables.get(i), potential.getNoisyParameters(variables.get(i)).clone());
        }
        setLeakyParameters(potential.getLeakyParameters().clone());
    }
    
    /**
     * Checks whether an ICI model can be the potential of {@code node}: the network must not be a network of events
     * ({@link DESNetworkType}), the role must be conditional probability or policy, there must be at least one parent,
     * and every variable must be finite-states or discretized.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        // Common to every canonical model, so that they are offered in the same cases
        return !(node.getProbNet().getNetworkType() instanceof DESNetworkType)
                && (role == PotentialRole.CONDITIONAL_PROBABILITY || role == PotentialRole.POLICY)
                && variables.size() > 1
                && variables.stream().allMatch(variable -> variable.getVariableType() == VariableType.FINITE_STATES
                        || variable.getVariableType() == VariableType.DISCRETIZED);
    }
    
    /**
     * Computes default noisy parameters for all parent variables.
     *
     * @return a 2D array where each row corresponds to a parent variable's noisy parameters
     */
    public double[][] getDefaultNoisyParameters() {
        double[][] noisyParameters = new double[variables.size() - 1][];
        
        for (int i = 1; i < variables.size(); ++i) {
            Variable parent = variables.get(i);
            noisyParameters[i - 1] = initializeNoisyParameters(variables.getFirst(), parent);
        }
        return noisyParameters;
    }
    
    /**
     * Returns the default noisy parameters of {@code parent}. Each state of the parent gives all the probability to the
     * state of the same index of the conditioned variable, and the states of the parent whose index is beyond the
     * last state of the conditioned variable give it to that last state.
     *
     * @return the noisy parameters, with the states of the conditioned variable varying fastest
     */
    public static double[] initializeNoisyParameters(Variable conditionedVariable, Variable parent) {
        int numStatesConditioned = conditionedVariable.getNumStates();
        double[] probabilities = new double[numStatesConditioned * parent.getNumStates()];
        for (int j = 0; j < parent.getNumStates(); ++j) {
            probabilities[j * numStatesConditioned + Math.min(j, numStatesConditioned - 1)] = 1.0;
        }
        return probabilities;
    }
    
    /**
     * Returns the default leak parameters for the ICI model. The leak represents
     * background causes not explicitly modeled.
     *
     * @param numStates number of states of the conditioned variable
     * @return default leak parameter array
     */
    public abstract double[] getDefaultLeakyParameters(int numStates);
    
    // Methods
    
    /**
     * Returns the f function potential
     *
     * @return TablePotential containing the f function
     */
    public abstract TablePotential getFFunctionPotential();
    
    /**
     * Returns the projection on {@code evidenceCase} of each potential of {@link #getSubpotentials}, in the same
     * order; {@code inferenceOptions} is not used.
     */
    public List<TablePotential> internalTableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions) throws NonProjectablePotentialException {
        List<TablePotential> projectedPotentials = new ArrayList<>();
        for (TablePotential subPotential : getSubpotentials()) {
            projectedPotentials.add(subPotential.tableProject(evidenceCase, null));
        }
        return projectedPotentials;
    }
    
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException {
        List<TablePotential> potentials = internalTableProject(evidenceCase, inferenceOptions);
        Set<Variable> variablesToEliminate = new LinkedHashSet<>(); // fixed order: reproducible results
        // Fill it with variables appearing in all potentials except this
        for (TablePotential tablePotential : potentials) {
            variablesToEliminate.addAll(tablePotential.getVariables());
        }
        variables.forEach(variablesToEliminate::remove);
        
        List<Variable> allVariables = new ArrayList<>(variables);
        allVariables.addAll(variablesToEliminate);
        while (allVariables.size() > variables.size()) {
            Variable variableToEliminate = allVariables.getLast();
            allVariables.removeLast();
            List<TablePotential> relatedPotentials = new ArrayList<>();
            int i = 0;
            while (i < potentials.size()) {
                if (potentials.get(i).getVariables().contains(variableToEliminate)) {
                    // remove potentials related to the deleted variable
                    relatedPotentials.add(potentials.get(i));
                    potentials.remove(i);
                } else {
                    ++i;
                }
            }
            //add resulting potential
            potentials.addFirst(DiscretePotentialOperations.multiplyAndMarginalize(relatedPotentials, allVariables));
        }
        return withDeclaredOrder(DiscretePotentialOperations.multiplyAndMarginalize(potentials, variables));
    }

    /**
     * Returns the given projected table with this model's conditioned variable in
     * first position, which is where every consumer of a conditional table looks
     * for it ({@code getConditionedVariable()} is defined as the first variable).
     * <p>
     * When the table has only variables of this model, they follow in their declared order, so the result does not
     * depend on how the product came out; otherwise the other variables keep the order they have in the table.
     */
    protected TablePotential withDeclaredOrder(TablePotential projected) {
        List<Variable> projectedVariables = projected.getVariables();
        List<Variable> declared = new ArrayList<>(variables);
        declared.retainAll(projectedVariables);
        if (declared.size() == projectedVariables.size()) {
            return declared.equals(projectedVariables) ? projected : (TablePotential) projected.reorder(declared);
        }
        Variable conditioned = variables.get(0);
        if (projectedVariables.size() < 2 || !projectedVariables.contains(conditioned)
                || projectedVariables.get(0) == conditioned) {
            return projected;
        }
        List<Variable> reordered = new ArrayList<>(projectedVariables.size());
        reordered.add(conditioned);
        for (Variable variable : projectedVariables) {
            if (variable != conditioned) {
                reordered.add(variable);
            }
        }
        return (TablePotential) projected.reorder(reordered);
    }
    
    /**
     * Answers where the parameters of a parent are kept, or refuses a variable that is not one of
     * the parents: the conditioned variable is in the list too, and its position gives no row.
     */
    private int parametersRowOf(Variable parent) {
        int position = variables.indexOf(parent);
        if (position < 1) {
            throw new UnrecoverableException(new InvalidArgumentException(this, "parent",
                    parent.getName() + " is not a parent of " + getConditionedVariable().getName()
                            + " in this ICI family"));
        }
        return position - 1;
    }
    
    /**
     * Returns the noisy parameters for the given parent variable: the array of this potential, not a copy.
     * Throws {@link UnrecoverableException} when {@code variable} is not a parent.
     *
     * @param variable the parent variable
     * @return the noisy parameter array for that parent
     */
    public double[] getNoisyParameters(Variable variable) {
        return noisyParameters[parametersRowOf(variable)];
    }
    
    /** @return how many numbers the noisy parameters of {@code parent} can have */
    public int[] noisyParametersSizes(Variable parent) {
        return new int[]{variables.getFirst().getNumStates() * parent.getNumStates()};
    }

    /** @return how many numbers the leaky parameters have */
    public int leakyParametersSize() {
        return variables.getFirst().getNumStates();
    }

    /**
     * Sets the noisy parameters, i.e. <i>P(z<sub>i</sub>|x<sub>i</sub>)</i>
     *
     * @param parent     parent variable (<i>X<sub>i</sub></i>) whose noisy parameters we want to set
     * @param parameters the noisy parameters. The length of the array must be the multiplication of the parent's and child's state number
     */
    public void setNoisyParameters(Variable parent, double[] parameters) {
        int row = parametersRowOf(parent);
        if (parameters.length != variables.getFirst().getNumStates() * parent.getNumStates()) {
            throw new UnrecoverableException(new InvalidArgumentException(Arrays.stream(parameters)
                    .boxed()
                    .toList(), "parameters", "The length of the array must be the multiplication of the parent's and child's state number "
                    + variables.getFirst().getNumStates() * parent.getNumStates() + " and is " + parameters.length));
        }
        expandedPotential = null;
        noisyParameters[row] = parameters;
    }
    
    /**
     * There will be a potential for each link, plus the leak potential and the f function
     *
     * @return {@code ArrayList} of {@code TablePotential}.
     */
    public List<TablePotential> getSubpotentials() {
        List<TablePotential> subpotentials = new ArrayList<>();
        
        // F function
        subpotentials.add(getFFunctionPotential());
        
        //Noisy potentials
        subpotentials.addAll(getNoisyPotentials());
        
        // Leak potential
        TablePotential leakyPotential = getLeakyPotential();
        if (leakyPotential != null) {
            subpotentials.add(leakyPotential);
        }
        
        return subpotentials;
    }
    
    /**
     * There will be a potential for each link, over the z variable of the parent and the parent. Each one carries its
     * own copy of the parameters, so writing on it does not reach this potential.
     *
     * @return {@code ArrayList} of {@code TablePotential}.
     */
    public List<TablePotential> getNoisyPotentials() {
        List<TablePotential> noisyPotentials = new ArrayList<>();
        
        //Noisy parents
        for (Variable parent : zVariables.keySet()) {
            List<Variable> linkVariables = Arrays.asList(zVariables.get(parent), parent);
            noisyPotentials.add(new TablePotential(linkVariables, PotentialRole.CONDITIONAL_PROBABILITY,
                                                   noisyParameters[variables.indexOf(parent) - 1].clone()));
        }
        
        return noisyPotentials;
    }
    
    /**
     * Takes the noisy parameters back from potentials shaped as {@link #getNoisyPotentials} hands them
     * out, which is over (the z variable of a parent, that parent). The parent is therefore the
     * SECOND variable of each one.
     *
     * @param noisyPotentials one potential per parent, over (z variable of the parent, parent)
     */
    public void setNoisyPotentials(List<TablePotential> noisyPotentials) {
        for (TablePotential noisyPotential : noisyPotentials) {
            Variable parent = noisyPotential.getVariable(1);
            if (variables.indexOf(parent) < 1) {
                throw new UnrecoverableException(new InvalidArgumentException(
                        "The potential over " + noisyPotential.getVariable(0).getName() + " and " + parent
                                .getName() + " cannot carry noisy parameters of " + getConditionedVariable()
                                .getName() + ": " + parent.getName() + " is not one of its parents"));
            }
            setNoisyParameters(parent, noisyPotential.getValues().clone());
        }
    }
    
    public double[] getLeakyParameters() {
        return leakyParameters;
    }
    
    /**
     * Sets the leak parameters, one per state of the conditioned variable; throws {@link UnrecoverableException} when
     * the length of the array is not that number of states.
     */
    public void setLeakyParameters(double[] leakyParameters) {
        if (leakyParameters.length != variables.getFirst().getNumStates()) {
            throw new UnrecoverableException(new InvalidArgumentException(Arrays.stream(leakyParameters)
                       .boxed()
                       .toList(), "parameters",
                       "The length of the array must be the conditioned variable's state number " + variables.getFirst()
                                                                                                                                                                .getNumStates() + " and is " + leakyParameters.length));
        }
        expandedPotential = null;
        this.leakyParameters = leakyParameters;
    }
    
    /**
     * Returns the leak potential as a table potential with a single variable (the leak variable).
     * It carries its own copy of the parameters, so writing on it does not reach this potential.
     *
     * @return the leak potential, or {@code null} if no leak parameters are set
     */
    public TablePotential getLeakyPotential() {
        TablePotential leakyPotential = null;
        if (this.leakyParameters != null) {
            ArrayList<Variable> leakVariables = new ArrayList<>();
            leakVariables.add(leakyVariable); // leak variable
            leakyPotential = new TablePotential(leakVariables, PotentialRole.CONDITIONAL_PROBABILITY,
                                                leakyParameters.clone());
        }
        return leakyPotential;
    }
    
    protected Variable getLeakyVariable() {
        return this.leakyVariable;
    }
    
    /**
     * @return collection of Z variables
     */
    protected Collection<Variable> getAuxiliaryVariables() {
        return zVariables.values();
    }
    
    public ICIModelType getModelType() {
        return modelType;
    }
    
    public ICIFamily getFamily() {
        return modelType.getFamily();
    }
    
    public String toString() {
        return super.toString()
                + "\nFamily: " + family + ". " +
                "Model: " + modelType + "\n" +
                "Number of variables: " + variables.size()
                + "\nVariables: " + "[" + variables.stream()
                                                   .map(Variable::getName)
                                                   .collect(Collectors.joining(", ")) + "]\n";
    }
    
    @Override public boolean equals(Object arg0) {
        boolean isEqual = super.equals(arg0) && arg0 instanceof ICIPotential
                && modelType == ((ICIPotential) arg0).modelType;
        if (isEqual) {
            ICIPotential otherPotential = (ICIPotential) arg0;
            for (int j = 1; j < variables.size(); ++j) {
                double[] values = getNoisyParameters(variables.get(j));
                Variable otherVariable = null;
                int k = 0;
                while (otherVariable == null && k < otherPotential.variables.size()) {
                    otherVariable = (
                            otherPotential.variables.get(k).getName().equals((variables.get(j).getName()))
                    ) ? otherPotential.variables.get(k) : null;
                    ++k;
                }
                double[] otherValues = otherPotential.getNoisyParameters(otherVariable);
                if (values.length == otherValues.length) {
                    for (int i = 0; i < values.length; i++) {
                        isEqual &= values[i] == otherValues[i];
                    }
                } else {
                    isEqual = false;
                }
            }
            
            double[] values = getLeakyParameters();
            double[] otherValues = otherPotential.getLeakyParameters();
            if (values.length == otherValues.length) {
                for (int i = 0; i < values.length; i++) {
                    isEqual &= values[i] == otherValues[i];
                }
            } else {
                isEqual = false;
            }
        }
        return isEqual;
    }
    
    /**
     * Replaces one of this model's variables and rebuilds what was named after it: the auxiliary
     * variables carry the conditioned variable's name and states, so replacing it rebuilds all of
     * them, and replacing a parent rebuilds only that parent's. The expanded table is dropped in
     * both cases, since it was computed over the variables that are no longer here.
     */
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        variables.remove(position);
        variables.add(position, variable);
        expandedPotential = null;
        
        if (position == 0) {
            Map<Variable, Variable> rebuilt = new LinkedHashMap<>();
            for (Variable parent : zVariables.keySet()) {
                rebuilt.put(parent, createZVariable(parent, variable));
            }
            zVariables = rebuilt;
            leakyVariable = createLeakyVariable(variable);
        } else {
            zVariables.remove(oldVariable);
            zVariables.put(variable, createZVariable(variable, variables.getFirst()));
        }
    }
    
    /**
     * Puts the discretized version of a parent in its place. It goes through
     * {@link #replaceVariable}, which rebuilds the auxiliary variable of that parent.
     */
    @Override public void replaceNumericVariable(Variable convertedParentVariable) {
        int position = -1;
        for (int i = 0; i < variables.size(); ++i) {
            if (variables.get(i).getName().equals(convertedParentVariable.getName())) {
                position = i;
            }
        }
        if (position != -1) {
            replaceVariable(position, convertedParentVariable);
        }
    }
    
    /**
     * Creates the auxiliary z variable of {@code parent}, which has the states of {@code child} and is named after
     * both.
     */
    private static Variable createZVariable(Variable parent, Variable child) {
        return new Variable("z_" + parent.getName() + "_" + child.getName(), child.getStates());
    }

    /**
     * Builds the leak variable of {@code child}: same states and time slice, and the base name of the child marked
     * with "-leaky".
     */
    private static Variable createLeakyVariable(Variable child) {
        Variable leakyVariable = new Variable(child.getBaseName() + "-leaky", child.getStates());
        leakyVariable.setTimeSlice(child.getTimeSlice());
        return leakyVariable;
    }
    
    @Override public int sampleConditionedVariable(Random randomGenerator, Map<Variable, Integer> sampledParents) {
        int[] iciSampledStates = new int[noisyParameters.length + 1];
        int childNumStates = variables.getFirst().getNumStates();
        
        // Sample noisy
        for (int i = 1; i < variables.size(); ++i) {
            double[] probabilities = noisyParameters[i - 1];
            int index = childNumStates * sampledParents.get(variables.get(i));
            int sampleIndex = 0;
            double randomPick = randomGenerator.nextDouble();
            double accumulatedProbability = probabilities[index + sampleIndex];
            // Stay inside the column of this parent's state even if it adds up to less than one.
            while (accumulatedProbability < randomPick && sampleIndex < childNumStates - 1) {
                ++sampleIndex;
                accumulatedProbability += probabilities[index + sampleIndex];
            }
            iciSampledStates[i - 1] = sampleIndex;
        }
        
        // Sample leaky
        int sampleIndex = 0;
        double randomPick = randomGenerator.nextDouble();
        double accumulatedProbability = leakyParameters[sampleIndex];
        while (accumulatedProbability < randomPick && sampleIndex < leakyParameters.length - 1) {
            ++sampleIndex;
            accumulatedProbability += leakyParameters[sampleIndex];
        }
        iciSampledStates[iciSampledStates.length - 1] = sampleIndex;
        // Sample child
        return computeFFunction(iciSampledStates);
    }
    
    /**
     * Computes the deterministic combination function (e.g., MAX, MIN) applied to the
     * sampled states of all ICI auxiliary variables plus the leak.
     *
     * @param iciSampledStates sampled state indices for each parent's Z-variable and the leak
     * @return the resulting state index for the conditioned variable
     */
    protected abstract int computeFFunction(int[] iciSampledStates);
    
    @Override
    public double getProbability(HashMap<Variable, Integer> sampledStateIndexes) throws NonProjectablePotentialException {
        if (expandedPotential == null) {
            expandedPotential = getCPT();
        }
        return expandedPotential.getProbability(sampledStateIndexes);
    }
    
    /**
     * Returns a copy whose variables, noisy parameters and z variables follow {@code newOrderOfVariables}; this
     * potential is not changed. The conditioned variable must stay in the first position.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        ICIPotential copy = (ICIPotential) copy();
        // Build new noisyParameters in the order of the new parent list
        double[][] newNoisyParams = new double[newOrderOfVariables.size() - 1][];
        for (int i = 1; i < newOrderOfVariables.size(); i++) {
            Variable parent = newOrderOfVariables.get(i);
            // getNoisyParameters uses this.variables (old order)
            newNoisyParams[i - 1] = this.getNoisyParameters(parent).clone();
        }
        // Rebuild zVariables in new parent order
        copy.zVariables = new LinkedHashMap<>();
        for (int i = 1; i < newOrderOfVariables.size(); i++) {
            Variable parent = newOrderOfVariables.get(i);
            copy.zVariables.put(parent, this.zVariables.get(parent));
        }
        copy.variables = new ArrayList<>(newOrderOfVariables);
        copy.noisyParameters = newNoisyParams;
        copy.expandedPotential = null;
        return copy;
    }

    /**
     * The conditioned variable has a reason: the function that combines the influences works on the
     * indices of its states (a maximum or a minimum, or for the tuning model a sum of increments), so
     * putting them in another order would change the distribution instead of renaming it.
     */
    @Override public @Nullable String whyStatesCannotBeReordered(Variable variable) {
        if (variable != variables.getFirst()) {
            return null;
        }
        return "the states of " + variable.getName() + " cannot be put in another order while it"
                + " carries a " + getClass().getSimpleName() + ", because that model combines the"
                + " influences of its parents with a maximum or a minimum over the indices of"
                + " those states, so its meaning depends on the order of its states";
    }

    /**
     * Returns a copy in which the noisy parameters of the parent {@code variable} follow the order {@code newOrder} of
     * its states; a variable that is not in this potential gives an unchanged copy. For the conditioned variable,
     * throws {@link NotSupportedOperationException} with the reason given by {@link #whyStatesCannotBeReordered}.
     */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        String why = whyStatesCannotBeReordered(variable);
        if (why != null) {
            throw new NotSupportedOperationException(why);
        }
        ICIPotential copy = (ICIPotential) copy();
        Variable conditioned = variables.getFirst();
        int numCondStates = conditioned.getNumStates();
        if (variable == conditioned) {
            // Build old-index map: oldIndex[newPos] = position of newOrder[newPos] in old state array
            State[] oldStates = conditioned.getStates();
            int[] oldIndex = buildOldIndex(oldStates, newOrder);
            // Reorder k-dimension of each noisy-parameter entry
            double[][] newNoisyParams = new double[noisyParameters.length][];
            for (int p = 0; p < noisyParameters.length; p++) {
                int numParentStates = variables.get(p + 1).getNumStates();
                double[] oldParams = noisyParameters[p];
                double[] newParams = new double[numParentStates * numCondStates];
                for (int j = 0; j < numParentStates; j++) {
                    for (int newK = 0; newK < numCondStates; newK++) {
                        newParams[j * numCondStates + newK] = oldParams[j * numCondStates + oldIndex[newK]];
                    }
                }
                newNoisyParams[p] = newParams;
            }
            copy.noisyParameters = newNoisyParams;
            // Reorder leakyParameters (indexed by conditioned state)
            double[] newLeaky = new double[numCondStates];
            for (int newK = 0; newK < numCondStates; newK++) {
                newLeaky[newK] = leakyParameters[oldIndex[newK]];
            }
            copy.leakyParameters = newLeaky;
        } else {
            int parentIdx = variables.indexOf(variable) - 1;
            if (parentIdx >= 0) {
                State[] oldStates = variable.getStates();
                int[] oldIndex = buildOldIndex(oldStates, newOrder);
                int numParentStates = variable.getNumStates();
                double[] oldParams = noisyParameters[parentIdx];
                double[] newParams = new double[numParentStates * numCondStates];
                for (int newJ = 0; newJ < numParentStates; newJ++) {
                    for (int k = 0; k < numCondStates; k++) {
                        newParams[newJ * numCondStates + k] = oldParams[oldIndex[newJ] * numCondStates + k];
                    }
                }
                copy.noisyParameters = copy.noisyParameters.clone();
                copy.noisyParameters[parentIdx] = newParams;
            }
        }
        copy.expandedPotential = null;
        return copy;
    }

    /** Returns the displacement array: oldIndex[newPos] = where newOrder[newPos] sat in oldStates. */
    private static int[] buildOldIndex(State[] oldStates, State[] newOrder) {
        int[] oldIndex = new int[newOrder.length];
        for (int newPos = 0; newPos < newOrder.length; newPos++) {
            for (int oldPos = 0; oldPos < oldStates.length; oldPos++) {
                if (oldStates[oldPos] == newOrder[newPos]) {
                    oldIndex[newPos] = oldPos;
                    break;
                }
            }
        }
        return oldIndex;
    }

    @Override public Potential deepCopy(ProbNet copyNet) {
        ICIPotential potential = (ICIPotential) super.deepCopy(copyNet);
        potential.expandedPotential = this.expandedPotential == null ? null : (TablePotential) this.expandedPotential.deepCopy(copyNet);
        potential.family = this.family;
        potential.modelType = this.modelType;
        potential.leakyParameters = this.leakyParameters.clone();
        // Each row of the noisy parameters is copied, as the copy constructor does.
        potential.noisyParameters = new double[this.noisyParameters.length][];
        for (int i = 0; i < this.noisyParameters.length; i++) {
            potential.noisyParameters[i] = this.noisyParameters[i] == null ? null : this.noisyParameters[i].clone();
        }
        // The auxiliary variables - one z per parent, plus the leak - are rebuilt from the copy's own
        // variables, exactly as the two constructors build them. They cannot be looked up in copyNet,
        // because they are not nodes of the network: it holds the child and the parents, not the z
        // variables nor the leak.
        Variable copiedChild = potential.getConditionedVariable();
        potential.zVariables = new LinkedHashMap<>();
        for (int i = 1; i < potential.variables.size(); ++i) {
            Variable copiedParent = potential.variables.get(i);
            potential.zVariables.put(copiedParent, createZVariable(copiedParent, copiedChild));
        }
        potential.leakyVariable = (this.leakyVariable == null) ? null : createLeakyVariable(copiedChild);
        return potential;
    }
    
}
