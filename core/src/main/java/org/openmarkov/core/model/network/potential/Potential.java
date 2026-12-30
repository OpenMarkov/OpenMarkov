/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.localize.Localizable;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.stringformat.LocalizationFormatter;
import org.openmarkov.java.cloneUtils.CloneUtils;

import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Abstract base class for all potentials in OpenMarkov. A potential represents a
 * conditional probability table (CPT), a utility function, or any parametric
 * distribution associated with a node in a probabilistic graphical model.
 * <p>
 * Subclasses must implement {@link #project} and {@link #copy}.
 * The methods {@link #tableProject}, {@link #isUncertain}, {@link #scalePotential},
 * and {@link #reorder} have default implementations in this class that either return
 * a safe default ({@link #isUncertain}) or throw {@link UnsupportedOperationException}
 * / {@link NonProjectablePotentialException}. Subclasses should override them as needed.
 * <p>
 * A new kind of potential is added, with its names, its {@code validate} method and its constructor, to the list
 * {@link org.openmarkov.core.model.network.potential.plugin.PotentialUtils#POTENTIAL_KINDS}: the program does not
 * search for potentials, it knows only those in that list. A test fails if a potential of the program is missing from
 * it.
 *
 * @author Manuel Arias
 * @author fjdiez
 * @version 1.0
 */
public abstract class Potential implements Localizable {
    
    // Constants
    /**
     * Maximum size of a String used in toString()
     */
    protected static final int STRING_MAX_LENGTH = 300;
    // Attributes
    /**
     * This object contains all the information that the parser reads from disk
     * that does not have a direct connection with the attributes stored in the
     * {@code Potential} object.
     */
    public Map<String, Object> properties;
    //    /**
    //     * Utility variable associated to the <code>Node</code> that contains
    //     * this potential.
    //     */
    //    protected Variable             utilityVariable;
    
    protected List<Variable> variables;
    /**
     * Decision criterion. It is used only during inference. In edition,
     * the node/variable has a criterion, but the potential does not.
     */
    protected Criterion criterion;
    
    protected PotentialRole role;
    protected String comment = "";
    
    // Constructor
    
    /**
     * Creates a potential over a copy of {@code variables} (no variables if it is {@code null}).
     */
    public Potential(List<Variable> variables, PotentialRole role) {
        this.variables = variables != null ? new ArrayList<>(variables) : new ArrayList<>();
        properties = new HashMap<>();
        this.role = role;
    }
    
    //    /**
    //     * @param variables <code>List</code> of <code>Variable</code>s.
    //     * @param utilityVariable
    //     */
    //    public Potential (Variable utilityVariable, List<Variable> variables)
    //    {
    //        this(variables, PotentialRole.UTILITY);
    //        this.utilityVariable = utilityVariable;
    //    }
    
    /**
     * Creates a potential with the variables and the role of {@code potential}, and its comment,
     * criterion and properties (see {@link #copyAttributesFrom}). Subclasses call it from their copy
     * constructors.
     *
     * @param potential potential whose shared state is copied into the new instance
     */
    protected Potential(Potential potential) {
        this(potential.getVariables(), potential.getPotentialRole());
        copyAttributesFrom(potential);
    }
    
    /**
     * Takes the comment, the criterion and the properties of another potential.
     */
    public void copyAttributesFrom(Potential potential) {
        this.comment = potential.getComment();
        this.criterion = CloneUtils.safeClone(potential.getCriterion());
        // Its own map with the same entries, not the map itself: what the copy is told belongs to
        // the copy.
        if (potential.properties != null) {
            this.properties = new HashMap<>(potential.properties);
        }
    }
    
    // Methods
    
    /**
     * Returns whether a potential of this type makes sense for {@code node} with the given variables
     * and role. Potential types declare their own {@code validate}; this one accepts everything.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        // Default implementation: always return true
        return true;
    }
    
    /**
     * Converts a variable array to a list.
     *
     * @param variables array of variables
     *
     * @return a new {@code List} containing the given variables
     */
    protected static List<Variable> toList(Variable[] variables) {
        List<Variable> variablesArrayList = new ArrayList<>();
        Collections.addAll(variablesArrayList, variables);
        return variablesArrayList;
    }
    
    /**
     * Returns the projection of the given variable's potential: the factor already projected that is
     * conditioned on it or, failing that, the single table its potential projects to.
     *
     * <p>Almost all potentials project to a single table conditioned on their own variable. A
     * canonical model may give one small table per parent instead, written on a pseudo variable, and
     * then nothing in the list is conditioned on the variable asked about: in that case this method
     * takes the variable's potential from the network carried by {@code inferenceOptions} and
     * projects it to a single table.
     *
     * @param variable         the variable whose projection is wanted
     * @param potentials       the factors projected so far
     * @param evidenceCase     evidence to project onto, should the table have to be built
     * @param inferenceOptions inference options, which carry the network; may be {@code null}
     *
     * @return the projection of {@code variable}, never {@code null}
     * @throws NonProjectablePotentialException if the table has to be built and cannot be
     * @throws UnrecoverableException wrapping an {@link InvalidArgumentException} if there is no
     *                                projection and no way to build one
     */
    protected static TablePotential findPotentialByVariable(Variable variable, List<TablePotential> potentials,
                                                            EvidenceCase evidenceCase,
                                                            InferenceOptions inferenceOptions)
            throws NonProjectablePotentialException {
        for (TablePotential potential : potentials) {
            if (variable.equals(potential.getConditionedVariable())) {
                return potential;
            }
        }
        TablePotential collapsed = collapseOnDemand(variable, potentials, evidenceCase, inferenceOptions);
        if (collapsed != null) {
            return collapsed;
        }
        // Two things bring you here. Either nothing has projected that variable yet, which means the
        // potentials are being visited out of topological order; or its potential factorizes and the
        // network was not reachable to ask it for the table.
        throw new UnrecoverableException(new InvalidArgumentException(
                "No projected potential is conditioned on " + variable.getName()
                        + ", so it cannot be found among the " + potentials.size()
                        + " projected so far. Either it has not been projected yet, or its potential"
                        + " contributed several factors rather than a single table."));
    }

    /** The variable's own potential projected to a single table, or null if it cannot be reached. */
    private static @Nullable TablePotential collapseOnDemand(Variable variable, List<TablePotential> potentials,
                                                             EvidenceCase evidenceCase,
                                                             InferenceOptions inferenceOptions)
            throws NonProjectablePotentialException {
        if (inferenceOptions == null || inferenceOptions.probNet == null) {
            return null;
        }
        Node node = inferenceOptions.probNet.getNode(variable);
        if (node == null || node.getPotentials().isEmpty()) {
            return null;
        }
        return node.getPotentials().getFirst().tableProject(evidenceCase, inferenceOptions, potentials);
    }
    
    /**
     * @return The conditional probability table of this potential given the
     * evidence
     *
     * @throws NonProjectablePotentialException if this potential cannot be converted to a table
     */
    public TablePotential getCPT(EvidenceCase evidenceCase)
            throws NonProjectablePotentialException {
        List<TablePotential> potentials = Collections.singletonList(tableProject(evidenceCase, null));
        Set<Variable> variablesToEliminate = new LinkedHashSet<>();
        // Fill it with variables appearing in all potentials except this
        for (TablePotential tablePotential : potentials) {
            variablesToEliminate.addAll(tablePotential.getVariables());
        }
        variables.forEach(variablesToEliminate::remove);
        return DiscretePotentialOperations
                .multiplyAndMarginalize(potentials, variables, new ArrayList<>(variablesToEliminate));
    }
    
    /**
     * Returns the conditional probability table given by this potential, with no evidence.
     *
     * @throws NonProjectablePotentialException if this potential cannot be converted to a table
     */
    public TablePotential getCPT() throws NonProjectablePotentialException {
        return getCPT(new EvidenceCase());
    }
    
    /**
     * Returns {@code true} if no variable of this potential is numeric.
     */
    protected boolean noNumericVariables() {
        if (variables != null) {
            for (Variable variable : variables) {
                if (variable.getVariableType() == VariableType.NUMERIC) {
                    return false;
                }
            }
        }
        return true;
    }
    
    /**
     * Returns a copy of the list of variables: changing it does not change the potential.
     */
    public List<Variable> getVariables() {
        return new ArrayList<>(variables);
    }
    
    public void setVariables(List<Variable> variables) {
        this.variables = variables;
    }
    
    public Variable getVariable(int position) {
        return variables.get(position);
    }
    
    /**
     * Replaces one variable with another in this potential's variable list. Does nothing if
     * {@code variableToReplace} is not in the list.
     *
     * @param variableToReplace the variable to be replaced
     * @param variable          the replacement variable
     */
    public void replaceVariable(Variable variableToReplace, Variable variable) {
        // TODO - Check if OOPN and ConditionalGaussian potential are still running
        //        if (variableToReplace.equals (utilityVariable))
        //        {
        //        	utilityVariable = variable;
        //        }
        //        else
        
        if (variables.contains(variableToReplace)) {
            replaceVariable(variables.indexOf(variableToReplace), variable);
        }
    }
    
    /**
     * Replaces the variable at the given position with a new variable.
     *
     * @param position index of the variable to replace
     * @param variable the replacement variable
     */
    public void replaceVariable(int position, Variable variable) {
        variables.remove(position);
        variables.add(position, variable);
    }
    
    public boolean contains(Variable variable) {
        return variables.contains(variable);
    }
    
    /**
     * Projects this potential onto the evidence and returns it as a single table. This default
     * throws {@link NonProjectablePotentialException}; potentials that can be converted to a table
     * override it.
     *
     * @param alreadyProjectedPotentials {@code List} of already projected potentials
     *
     * @return the table resulting from the projection
     *
     * @throws NonProjectablePotentialException if this potential cannot be converted to a table
     */
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                List<TablePotential> alreadyProjectedPotentials)
            throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }

    /**
     * Returns the factors this potential contributes to inference, projected onto the evidence. By
     * default exactly one: the table {@link #tableProject} returns. A canonical model may override it
     * to return one small table per parent instead, so that its whole table is never built.
     *
     * <p>{@link #findPotentialByVariable} looks for a parent's projection in
     * {@code alreadyProjectedPotentials} by conditioned variable; when none of the factors of the
     * parent is conditioned on it, it builds the parent's table from the network.
     *
     * @param evidenceCase               evidence to project onto
     * @param inferenceOptions           inference options
     * @param alreadyProjectedPotentials the factors contributed so far, in topological order
     *
     * @return one or more factors, never empty
     *
     * @throws NonProjectablePotentialException if the potential cannot be projected
     */
    public List<TablePotential> tableProjectToFactors(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                      List<TablePotential> alreadyProjectedPotentials)
            throws NonProjectablePotentialException {
        return List.of(tableProject(evidenceCase, inferenceOptions, alreadyProjectedPotentials));
    }
    
    //    /** @return isUtility <code>boolean</code> */
    //    public boolean isUtility ()
    //    {
    //        return role == PotentialRole.UTILITY;
    //    }
    
    /**
     * Projects this potential onto the given evidence, returning a single table potential.
     * Convenience overload that delegates to the three-argument version with an empty list.
     *
     * @param evidenceCase     evidence to project onto
     * @param inferenceOptions inference options
     *
     * @return the projected table potential
     *
     * @throws NonProjectablePotentialException if the potential cannot be projected
     */
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions)
            throws NonProjectablePotentialException {
        return tableProject(evidenceCase, inferenceOptions, new ArrayList<TablePotential>());
    }
    
    /**
     * Projects this potential onto the given evidence, returning a potential
     * (not necessarily a {@link TablePotential}).
     *
     * @param evidenceCase evidence to project onto
     *
     * @return the projected potential
     *
     * @throws NonProjectablePotentialException if the potential cannot be projected
     */
    public abstract Potential project(EvidenceCase evidenceCase) throws NonProjectablePotentialException;
    
    /**
     * Returns whether the potential is additive in the inference, which is the case when it has a
     * criterion. Only the potentials that are in a Markov network
     * and were associated to a utility node/variable in the original network have a criterion and we must maximize them.
     * This characterization of "utility potentials" is relevant only during inference.
     */
    public boolean isAdditive() {
        return criterion != null;
    }
    
    public int getNumVariables() {
        return variables.size();
    }
    
    /**
     * Returns the first variable of this potential, or {@code null} if it has no variables.
     */
    public Variable getConditionedVariable() {
        return variables.isEmpty() ? null : variables.getFirst();
    }
    
    /**
     * Generates new {@code Finding}s generated by an
     * {@code EvidenceCase}. In principle this method does not generate any
     * new finding, but it is overridden in some of its subclasses.
     */
    public Collection<Finding> getInducedFindings(EvidenceCase evidenceCase) {
        return new ArrayList<>();
    }
    
    public PotentialRole getPotentialRole() {
        return role;
    }
    
    public void setPotentialRole(PotentialRole role) {
        this.role = role;
    }
    
    public String getComment() {
        return comment;
    }
    
    public void setComment(String comment) {
        this.comment = comment;
    }
    
    /**
     * Shifts the potential in time as indicated by {@code timeDifference}: each temporal variable is replaced,
     * through {@link #replaceVariable(int, Variable)}, with the one returned by {@link #getShiftedVariables}.
     *
     * @param probNet the network the shifted variables are taken from
     */
    public final void shift(ProbNet probNet, int timeDifference) {
        List<Variable> shifted = getShiftedVariables(probNet, timeDifference);
        List<Integer> positions = new ArrayList<>();
        for (int position = 0; position < variables.size(); position++) {
            if (variables.get(position) != shifted.get(position)) {
                positions.add(position);
            }
        }
        // The furthest in the direction of the shift go first: none is replaced with one still to be replaced.
        Comparator<Integer> byTimeSlice = Comparator.comparingInt(position -> variables.get(position).getTimeSlice());
        positions.sort(timeDifference > 0 ? byTimeSlice.reversed() : byTimeSlice);
        for (int position : positions) {
            replaceVariable(position, shifted.get(position));
        }
    }
    
    /**
     * Adds to {@code probNet} a directed link from each of the other variables of the potential to its
     * first variable.
     * <p>
     * Condition: The role of the potential must be utility or conditional
     * probability
     * Condition: The network must contain all the variables of the potential
     */
    public void createDirectedLinks(ProbNet probNet) {
        int numVariables = variables.size();
        if (numVariables > 1) {
            Variable childVariable = variables.getFirst();
            for (int i = 1; i < numVariables; i++) {
                probNet.addLink(variables.get(i), childVariable, true);
                
            }
        }
    }
    
    /**
     * Returns the variables of this potential, with each temporal variable replaced by the variable
     * of {@code probNet} that has the same base name and is {@code timeDifference} time slices later.
     * Condition: The network must contain the shifted variables; otherwise the list holds
     * {@code null} in their place.
     */
    public List<Variable> getShiftedVariables(ProbNet probNet, int timeDifference) {
        List<Variable> shiftedVariables = new ArrayList<>(variables.size());
        
        for (Variable variable : variables) {
            if (variable.isTemporal()) {
                shiftedVariables.add(probNet.getShiftedVariable(variable, timeDifference));
            } else {
                shiftedVariables.add(variable);
            }
        }
        
        return shiftedVariables;
    }
    
    public String toString() {
        return toShortString();
    }
    
    /**
     * Returns a compact string representation of this potential, showing variables
     * and role (e.g., "P(X | Y, Z)" for conditional probability). It is empty for a potential with no
     * variables.
     *
     * @return short string representation
     */
    public String toShortString() {
        String out = new String();
        int numVariables = (variables != null) ? variables.size() : 0;
        if (numVariables != 0) { // Not a constant potential
            switch (role) {
                case CONDITIONAL_PROBABILITY -> {
                    out += "P(" + variables.getFirst().getName();
                    if (numVariables > 1) {
                        out += " | " + stringifyVariables(1);
                    }
                    out += ")";
                }
                case JOINT_PROBABILITY -> {
                    out += "P(" + stringifyVariables(0) + ")";
                }
                case null, default -> {
                    out += numVariables + " Variables: " + variables.getFirst().getName();
                    for (int i = 1; i < numVariables - 1; i++) {
                        out += ", " + variables.get(i).getName();
                    }
                    if (numVariables > 1) {
                        out += ", " + variables.get(numVariables - 1).getName();
                    }
                }
            }
        }
        return out;
    }
    
    @Override public @NotNull String path() {
        return "";
    }
    
    @Override public @NotNull String localize(LocalizationFormatter formatter) {
        return this.toShortString();
    }
    
    
    /**
     * Returns the names of the variables from position {@code firstVariable} on, separated by commas.
     */
    private String stringifyVariables(int firstVariable) {
        // Print variables
        return variables.stream().skip(firstVariable).map(Variable::getName).collect(Collectors.joining(", "));
    }
    
    /**
     * Returns a string representation suitable for display in a Tree/ADD potential.
     *
     * @return tree ADD string representation
     */
    public String treeADDString() {
        return toString();
    }
    
    /**
     * @param randomGenerator the generator the numbers are drawn from
     * @return A sampled potential. By default, itself, i.e., not sampled.
     */
    public Potential sample(Random randomGenerator) {
        return this; // By default
    }
    
    @Override public boolean equals(Object arg0) {
        // Asking whether something equals null is not an error: it is how collections probe for
        // absence, and every one of them expects "no" rather than a NullPointerException.
        if (arg0 == null || arg0.getClass() != this.getClass()) {
            return false;
        }
        Potential potential = (Potential) arg0;
        return variables.equals(potential.variables) && role == potential.role;
    }

    /**
     * Hashes the exact class, the variables and the role, which every subclass also compares in
     * {@link #equals}; the values, which are edited in place, are left out. Changing the variables or
     * the role changes the hash, so a potential must not be put into a hash-based collection before
     * they are settled.
     */
    @Override public int hashCode() {
        return Objects.hash(getClass(), variables, role);
    }
    
    /**
     * When this potential represents a conditional probability, returns a value for the first variable,
     * sampled with the probability distribution. If this variable is finite-states, it returns the index of
     * the sampled state. If the variable is numeric, it returns the value sampled.
     *
     * <p>Default implementation throws {@link UnsupportedOperationException}; subclasses that support
     * sampling must override it.</p>
     *
     * @param randomGenerator Random generator
     * @param sampledParents  Sampled parents
     *
     * @return a value for the first variable, sampled with the probability distribution.
     * @throws UnsupportedOperationException if this potential does not support sampling.
     */
    public int sampleConditionedVariable(Random randomGenerator, Map<Variable, Integer> sampledParents) {
        throw new UnsupportedOperationException(
                "sampleConditionedVariable not implemented for " + getClass().getSimpleName());
    }
    
    /**
     * Return a copy instance of the potential
     *
     * @return potential copy
     */
    public abstract Potential copy();
    
    /**
     * Return true if potential has uncertainty values
     *
     * @return whether the potential has uncertainty or not
     */
    public boolean isUncertain() {
        return false;
    }
    
    /**
     * Returns a potential with the variables of this one plus {@code variable}. Unless a subclass says
     * otherwise, the result is a new {@link UniformPotential} with the same role, comment, criterion
     * and properties, or this potential itself when it already contains {@code variable}, except when
     * {@code variable} is its first variable (a link from its node to itself), which is then added again.
     */
    public Potential addVariable(Variable variable) {
        Potential newPotential;
        if (!variables.contains(variable)) {
            List<Variable> newVariables = new ArrayList<>(variables);
            newVariables.add(variable);
            newPotential = new UniformPotential(newVariables, role);
        } else {
            //DESnets - 18/03/2023 - due to self-loop, the conditioned variable can be repeated - FIXME
            if (variable.equals(variables.get(0))){
                List<Variable> newVariables = new ArrayList<Variable>(variables);
                newVariables.add(variable);
                newPotential = new UniformPotential(newVariables, role);
            } else{
                newPotential = this;
            }
        }
        if (newPotential != this) {
            newPotential.copyAttributesFrom(this);
        }
        return newPotential;
    }
    
    /**
     * @return whether {@link #addVariable} and {@link #removeVariable} keep the values of this potential for a link
     * from its node to itself, which makes its variable a parent too; otherwise that link leaves a uniform potential
     */
    public boolean keepsItsValuesWithALinkToItself() {
        return false;
    }

    /**
     * Returns a potential without {@code variable} among its variables. Unless a subclass says otherwise, the
     * result is a new uniform potential with the comment, the criterion and the properties of this one, or this
     * potential itself if it does not contain {@code variable}.
     */
    public Potential removeVariable(Variable variable) {
        Potential newPotential;
        if (variables.contains(variable)) {
            List<Variable> newVariables = new ArrayList<>(variables);
            newVariables.remove(variable);
            newPotential = new UniformPotential(newVariables, role);
            newPotential.copyAttributesFrom(this);
        } else {
            newPotential = this;
        }
        return newPotential;
    }
    
    /**
     * Returns the probability for the given configuration of state indices.
     *
     * <p>Default implementation throws {@link UnsupportedOperationException}; subclasses that support
     * it must override it.</p>
     *
     * @param sampledStateIndexes map from each variable to its state index
     *
     * @return the probability value for the configuration
     *
     * @throws NonProjectablePotentialException if the potential cannot compute the probability
     * @throws UnsupportedOperationException if this potential does not support it.
     */
    public double getProbability(HashMap<Variable, Integer> sampledStateIndexes) throws NonProjectablePotentialException {
        throw new UnsupportedOperationException("getProbability not implemented for " + getClass().getSimpleName());
    }
    
    /**
     * Returns the probability for the configuration specified by the evidence case.
     *
     * @param evidenceCase evidence case defining the variable-state configuration
     *
     * @return the probability value for the configuration
     *
     * @throws NonProjectablePotentialException if the potential cannot compute the probability
     */
    public double getProbability(EvidenceCase evidenceCase) throws NonProjectablePotentialException {
        HashMap<Variable, Integer> configuration = new HashMap<>();
        for (Finding finding : evidenceCase.getFindings()) {
            configuration.put(finding.getVariable(), finding.getStateIndex());
        }
        return getProbability(configuration);
    }
    
    /**
     * Replaces a numeric variable with its discretized counterpart, matching by name.
     *
     * @param convertedParentVariable the discretized version of a previously numeric variable
     */
    public void replaceNumericVariable(Variable convertedParentVariable) {
        int varIndex = -1;
        for (int i = 0; i < variables.size(); ++i) {
            if (variables.get(i).getName().equals(convertedParentVariable.getName())) {
                varIndex = i;
            }
        }
        if (varIndex != -1) {
            variables.set(varIndex, convertedParentVariable);
        }
    }
    
    /**
     * Multiplies the values of the potential by {@code scale}. This default throws
     * {@link UnsupportedOperationException}; scalable potentials override it.
     */
    public void scalePotential(double scale) {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " is not scalable");
    }
    
    /**
     * @param copiedObject writes what is being copied, for the error message; called only if the variable is missing
     * @return the variable of {@code copyNet} named as {@code variable}
     * @throws InvalidArgumentException if {@code copyNet} has no such variable
     */
    public static Variable findVariableToCopy(ProbNet copyNet, Variable variable, Supplier<String> copiedObject) {
        Variable copied = copyNet.getVariable(variable.getName());
        if (copied == null) {
            throw new InvalidArgumentException(variable.getName(), "copyNet",
                    "network " + copyNet.getName() + " has no such variable, needed to copy " + copiedObject.get());
        }
        return copied;
    }

    /**
     * Returns a copy of this potential, made with the copy constructor of its class, whose variables
     * are the variables of {@code copyNet} with the same names.
     *
     * @throws InvalidArgumentException if {@code copyNet} lacks one of the variables
     */
    public Potential deepCopy(ProbNet copyNet) {
        Potential potential;
        try {
            //this creates an instance of the subclass
            potential = this.getClass().getConstructor(this.getClass()).newInstance(this);
        } catch (InstantiationException | IllegalAccessException | IllegalArgumentException |
                 InvocationTargetException | NoSuchMethodException | SecurityException e) {
            throw new UnreachableException(e);
        }
        
        List<Variable> newReferences = new ArrayList<>();
        for (Variable variable : this.variables) {
            newReferences.add(findVariableToCopy(copyNet, variable, () -> "the " + getClass().getSimpleName()
                    + " over " + this.variables));
        }
        
        potential.setVariables(newReferences);
        potential.setPotentialRole(this.getPotentialRole());
        potential.setComment(this.comment);
        
        return potential;
    }
    
    public Criterion getCriterion() {
        return criterion;
    }
    
    public void setCriterion(Criterion criterion) {
        this.criterion = criterion;
    }
    
    
    /**
     * Copy this potential to another potential with the same variables but
     * with the order received in {@code newOrderOfVariables}, which must hold the same variables as
     * this potential. This default throws {@link UnsupportedOperationException}; reorderable
     * potentials override it.
     *
     * @return The {@code Potential} generated
     */
    public Potential reorder(List<Variable> newOrderOfVariables) {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " is not reorderable");
    }
    
    /**
     * Copy this potential to another potential with the same variables but
     * with changes in the order of states in one of the variables. This default throws
     * {@link UnsupportedOperationException}; reorderable potentials override it.
     *
     * @param variable the variable whose order of states has changed
     * @param newOrder array of {@code State}s in the new order
     *
     * @return The {@code Potential} generated
     */
    public Potential reorder(Variable variable, State[] newOrder) {
        throw new UnsupportedOperationException(getClass().getSimpleName() + " is not reorderable");
    }

    /**
     * A copy of this potential once {@code variable}, one of its parents, has gained or lost states, with its numbers
     * for the states that are still there; {@code null}, which this default returns, if it does not keep them.
     *
     * @param oldStateOf the old index of each state of {@code variable}, or -1 for a new one
     */
    public @Nullable Potential withTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
        return null;
    }

    /**
     * Why the states of {@code variable} cannot be put in another order in this potential, or
     * {@code null} when they can. The reason is written here once and used both by
     * {@link #reorder(Variable, State[])} and by whoever asks before reordering anything.
     */
    public @Nullable String whyStatesCannotBeReordered(Variable variable) {
        return null;
    }
}
