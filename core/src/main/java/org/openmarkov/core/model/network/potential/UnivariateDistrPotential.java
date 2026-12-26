/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.expression.ReferencedExpression;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.ExactFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionType;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionWithKnownInverseCDF;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * A potential defined by a univariate probability density function (e.g., Normal, Beta,
 * Gamma) whose parameters may depend on the parent variables. The distribution type
 * is specified by a {@link ProbDensFunction}
 * class, and its parameters are stored in an {@link AugmentedProbTable}. Used for numeric
 * conditioned variables.
 */
public class UnivariateDistrPotential extends TableWithEvents
        implements DESSimulablePotential, UncertaintyCarrier {
    
    public static final String PSEUDO_VARIABLE = "pseudoVariableDistributionName";
    private static final VariableExpression INITIALIZATION_VALUE = new VariableExpression(Collections.emptyList(), "1");
    protected AugmentedProbTable distributionTable;
    /**
     * finiteStatesVariables contains the finite-states and discretized parents
     */
    protected List<Variable> finiteStatesVariables;
    /**
     * parameterVariables contains the other parents, such as the numeric ones
     */
    protected List<Variable> parameterVariables;
    /**
     * Represents the probability distribution of the values of the table. It is internally described as a finite-states
     * variable whose states are given by the parameters of the distribution, and it is the first variable of the
     * distribution table.
     */
    protected Variable pseudoVariableDistribution;
    private Class<? extends ProbDensFunction> probDensFunctionClass;
    private String probDensFunctionName;
    private String probDensFunctionUnivariateName;
    private String probDensFunctionParametrizationName;
    private String[] probDensFunctionParametersName;
    private ProbDensFunctionManager probDensFunctionManager;
    
    /**
     * Creates the potential with the distribution {@link ExactFunction} and the expression 1 for every
     * parameter; a {@code null} role is taken as {@link PotentialRole#CONDITIONAL_PROBABILITY}.
     */
    
    public UnivariateDistrPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        if (this.role == null) {
            this.role = PotentialRole.CONDITIONAL_PROBABILITY;
        }
        classifyVariables();
        setProbDensFunctionClass(ExactFunction.class);
        setDistributionTable();
        
    }
    
    /**
     * Creates the potential with the distribution of the given name and parametrization, and the
     * expression 1 for every parameter.
     */
    public UnivariateDistrPotential(List<Variable> variables, String name, String parametrization, PotentialRole role) {
        
        this(variables, role);
        setProbDensFunctionClass(getProbDensFunction(name, parametrization));
        setDistributionTable();
    }
    
    /**
     * Creates the potential with the distribution {@code probDensFunctionClass} and the expression 1
     * for every parameter.
     */
    public UnivariateDistrPotential(List<Variable> variables, Class<? extends ProbDensFunction> probDensFunctionClass,
                                    PotentialRole role) {
        this(variables, role);
        setProbDensFunctionClass(probDensFunctionClass);
        setDistributionTable();
    }
    
    public UnivariateDistrPotential(UnivariateDistrPotential potential) {
        super(potential);
        // Copies of the lists, not the lists themselves, so that editing one potential does not
        // change the other.
        finiteStatesVariables = new ArrayList<>(potential.getFiniteStatesVariables());
        parameterVariables = new ArrayList<>(potential.getParameterVariables());

        setProbDensFunctionClass(potential.getProbDensFunctionClass());
        setDistributionTable((AugmentedProbTable) (potential.getDistributionTable()).copy());
        // setProbDensFunctionClass built a pseudo variable for this copy, so the table it just took
        // from the original has to be written on that one and not on the original's.
        List<Variable> distributionTableVariables = new ArrayList<>(getDistributionTable().getVariables());
        distributionTableVariables.set(0, pseudoVariableDistribution);
        getDistributionTable().setVariables(distributionTableVariables);
        
        this.tableVariables = new ArrayList<>(potential.tableVariables);
    }
    
    /**
     * Creates the potential with the role {@link PotentialRole#CONDITIONAL_PROBABILITY}.
     */
    public UnivariateDistrPotential(List<Variable> variables) {
        this(variables, PotentialRole.CONDITIONAL_PROBABILITY);
    }
    
    /**
     * Returns {@code false} in a discrete-event simulation network and, otherwise, whether the variable
     * of {@code node} is numeric.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        if (node.getProbNet().getNetworkType() instanceof DESNetworkType) {
            return false;
        }
        return (node.getVariable().getVariableType() == VariableType.NUMERIC);
        
    }
    
    public ProbDensFunctionManager getProbDensFunctionManager() {
        if (probDensFunctionManager == null) {
            probDensFunctionManager = ProbDensFunctionManager.getUniqueInstance();
        }
        return probDensFunctionManager;
    }
    
    public void setProbDensFunctionManager(ProbDensFunctionManager probDensFunctionManager) {
        this.probDensFunctionManager = probDensFunctionManager;
    }
    
    public Class<? extends ProbDensFunction> getProbDensFunction(String univariateName, String parametrization) {
        
        return getProbDensFunctionManager().getProbDensFunctionClass(univariateName, parametrization);
    }
    
    public Class<? extends ProbDensFunction> getProbDensFunctionClass() {
        return probDensFunctionClass;
    }
    
    /**
     * Sets the density function, takes from its annotation the names of the function, of its parameters
     * and of its parametrization, and builds a new pseudo variable for the parameters. The distribution
     * table is not rebuilt: {@link #setDistributionTable()} does that.
     */
    public void setProbDensFunctionClass(Class<? extends ProbDensFunction> distributionClass) {
        this.probDensFunctionClass = distributionClass;
        ProbDensFunctionType annotation = distributionClass.getAnnotation(ProbDensFunctionType.class);
        probDensFunctionName = annotation.name();
        probDensFunctionUnivariateName = annotation.univariateName();
        if (probDensFunctionUnivariateName.equals("default")) {
            probDensFunctionUnivariateName = probDensFunctionName;
        }
        probDensFunctionParametersName = annotation.parameters();
        setProbDensFunctionParametrizationName(probDensFunctionParametersName[0]);
        for (int i = 1; i < probDensFunctionParametersName.length; i++) {
            setProbDensFunctionParametrizationName(
                    getProbDensFunctionParametrizationName() + ", " + probDensFunctionParametersName[i]);
        }
        translateDistributionIntoPseudoVariable(probDensFunctionParametersName);
    }
    
    public String getProbDensFunctionName() {
        return probDensFunctionName;
    }
    
    public void setProbDensFunctionName(String probDensFunctionName) {
        this.probDensFunctionName = probDensFunctionName;
    }
    
    public String[] getProbDensFunctionParametersName() {
        return probDensFunctionParametersName;
    }
    
    public void setProbDensFunctionParametersName(String[] probDensFunctionParametersName) {
        this.probDensFunctionParametersName = probDensFunctionParametersName;
    }
    
    public String getProbDensFunctionUnivariateName() {
        return probDensFunctionUnivariateName;
    }
    
    public void setProbDensFunctionUnivariateName(String probDensUnivariateName) {
        this.probDensFunctionUnivariateName = probDensUnivariateName;
    }
    
    public String getProbDensFunctionParametrizationName() {
        return probDensFunctionParametrizationName;
    }
    
    public void setProbDensFunctionParametrizationName(String probDensFunctionParametrizationName) {
        this.probDensFunctionParametrizationName = probDensFunctionParametrizationName;
    }
    
    public List<Variable> getFiniteStatesVariables() {
        return finiteStatesVariables;
    }
    
    public void setFiniteStatesVariables(List<Variable> finiteStatesVariables) {
        this.finiteStatesVariables = finiteStatesVariables;
    }
    
    public List<Variable> getParameterVariables() {
        return parameterVariables;
    }
    
    public void setParameterVariables(List<Variable> parameterVariables) {
        this.parameterVariables = parameterVariables;
    }
    
    /**
     * Builds a new pseudo variable whose states are the given names of the parameters.
     */
    protected void translateDistributionIntoPseudoVariable(String[] probDensFunctionParametersName) {
        pseudoVariableDistribution = new Variable(PSEUDO_VARIABLE, probDensFunctionParametersName);
    }
    
    public Variable getPseudoVariableDistribution() {
        return pseudoVariableDistribution;
    }
    
    public void setPseudoVariableDistribution(Variable pseudoVariableDistribution) {
        this.pseudoVariableDistribution = pseudoVariableDistribution;
    }
    
    public AugmentedProbTable getAugmentedProbTable() {
        return distributionTable;
    }
    
    public AugmentedProbTable getDistributionTable() {
        return distributionTable;
    }
    
    public void setDistributionTable(AugmentedProbTable tableDistr) {
        this.distributionTable = tableDistr;
    }
    
    /**
     * Replaces the distribution table with a new one over the pseudo variable and the finite-states
     * parents, with the expression 1 in every cell.
     */
    public void setDistributionTable() {
        List<Variable> vDistributionTable = new ArrayList<>(finiteStatesVariables);
        vDistributionTable.addFirst(pseudoVariableDistribution);
        setDistributionTable(new AugmentedProbTable(vDistributionTable, role));
        initializeAugmentedProbTable();
    }
    
    /** Sets every cell of the distribution table to the expression 1 and to the number 1. */
    protected void initializeAugmentedProbTable() {
        VariableExpression[] functionValues = distributionTable.getFunctionValues();
        Arrays.fill(functionValues, INITIALIZATION_VALUE);
        Arrays.fill(distributionTable.getValues(), 1);
    }
    
    /** Sets the numbers of the parameters, and the expression of each parameter that is not a formula. */
    public void setParameters(double[] numbers) {
        distributionTable.setValues(numbers);
        VariableExpression[] expressions = distributionTable.getFunctionValues();
        for (int i = 0; i < Math.min(numbers.length, expressions.length); i++) {
            if (expressions[i] == null || expressions[i].references().isEmpty()) {
                expressions[i] = new VariableExpression(Collections.emptyList(),
                                                        ReferencedExpression.toExpression(numbers[i]));
            }
        }
    }

    /** Sets the expression of a parameter, and its number when the expression is a number. */
    public void setParameter(int index, VariableExpression expression) {
        distributionTable.getFunctionValues()[index] = expression;
        if (expression.references().isEmpty()) {
            try {
                distributionTable.getValues()[index] = Double.parseDouble(expression.evaluateWith(Collections.emptyMap()));
            } catch (NonProjectablePotentialException.CannotEvaluate
                     | NonProjectablePotentialException.CannotResolveVariable | NumberFormatException notANumber) {
                // the number stays as it was
            }
        }
    }

    /**
     * Verifies that the given values are valid parameters for the configured probability
     * density function, delegating to the function's own parameter check.
     *
     * @param values candidate distribution parameter values
     */
    public void checkDistributionValues(double[] values) {
        ProbDensFunction p = getProbDensFunctionManager().newInstance(probDensFunctionName, values);
        p.verifyParameters(values);
    }
    
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions) throws NonProjectablePotentialException {
        return asExactDistribution().tableProject(evidenceCase, inferenceOptions);
    }
    
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> alreadyProjectedPotentials) throws NonProjectablePotentialException {
        return asExactDistribution().tableProject(evidenceCase, inferenceOptions, alreadyProjectedPotentials);
    }

    /**
     * An "Exact" distribution with numbers as parameters, as format 1.0 writes the relation that
     * format 0.2 keeps as {@link ExactDistrPotential}, says the same and is projected as one.
     *
     * @throws NonProjectablePotentialException.PotentialCannotBeConvertedToATable for any other distribution
     */
    private ExactDistrPotential asExactDistribution() throws NonProjectablePotentialException.PotentialCannotBeConvertedToATable {
        ExactDistrPotential exact = exactRelation();
        if (exact == null) {
            throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
        }
        return exact;
    }

    /** @return the exact relation that an "Exact" distribution with numbers stands for; null for any other */
    public @Nullable ExactDistrPotential exactRelation() {
        if (!isExactWithNumbers()) {
            return null;
        }
        List<Variable> exactVariables = new ArrayList<>(finiteStatesVariables);
        exactVariables.addFirst(variables.getFirst());
        return new ExactDistrPotential(exactVariables, role, distributionTable.getValues().clone());
    }

    private boolean isExactWithNumbers() {
        return probDensFunctionClass != null && ExactFunction.class.isAssignableFrom(probDensFunctionClass)
                && parameterVariables.isEmpty() && Arrays.stream(distributionTable.getFunctionValues())
                .allMatch(function -> function == null || function.references().isEmpty());
    }
    
    /**
     * The distribution of the conditioned variable for a configuration of its parents: its parameters are the column
     * of the finite-state parents in {@code configuration}, with the formulas worked out with the values that the
     * numeric parents have there.
     */
    public ProbDensFunction probDensFunction(EvidenceCase configuration)
            throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
        List<Variable> tableVariables = distributionTable.getVariables();
        int[] offsets = distributionTable.getOffsets();
        int column = 0;
        for (int i = 1; i < tableVariables.size(); i++) {
            column += configuration.getState(tableVariables.get(i)) * offsets[i];
        }
        // The values of what has been observed, only if some parameter is a formula
        Map<Variable, String> values = null;
        double[] parameters = new double[pseudoVariableDistribution.getNumStates()];
        for (int i = 0; i < parameters.length; i++) {
            VariableExpression expression = distributionTable.getFunctionValues()[column + i];
            if (expression == null || expression.references().isEmpty()) {
                parameters[i] = distributionTable.getValues()[column + i];
            } else {
                if (values == null) {
                    values = configuration.getFindingsMap();
                }
                parameters[i] = Double.parseDouble(expression.evaluateWith(values));
            }
        }
        return getProbDensFunctionManager().newInstance(probDensFunctionName, parameters);
    }

    @Override public Potential copy() {
        return new UnivariateDistrPotential(this);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The two lists the parents are sorted into, the table of the distribution and the functions
     * of its parameters follow.
     */
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        classifyVariables();
        distributionTable.replaceVariable(oldVariable, variable);
        distributionTable.replaceVariableInFunctions(oldVariable, variable);
    }

    /**
     * Shifts the variables and, with them, the two lists the parents are sorted into, the table of the distribution
     * and the formulas of its parameters, all at once, so that two cycles of the same variable are not taken for each
     * other.
     */
    @Override public void shift(ProbNet probNet, int timeDifference) {
        List<Variable> shiftedVariables = getShiftedVariables(probNet, timeDifference);
        Map<Variable, Variable> shifted = new HashMap<>();
        for (int position = 0; position < shiftedVariables.size(); position++) {
            shifted.put(variables.get(position), shiftedVariables.get(position));
        }
        setVariables(new ArrayList<>(shiftedVariables));
        classifyVariables();
        List<Variable> tableVariables = new ArrayList<>();
        for (Variable variable : distributionTable.getVariables()) {
            tableVariables.add(shifted.getOrDefault(variable, variable));
        }
        distributionTable.setVariables(tableVariables);
        distributionTable.replaceVariablesInFunctions(shifted);
    }

    /**
     * Sorts the parents into the finite-state ones, which give the distribution table its shape, and
     * the numeric parameter ones, whose values feed the density function. The conditioned variable
     * belongs to neither list.
     */
    private void classifyVariables() {
        finiteStatesVariables = new ArrayList<>();
        parameterVariables = new ArrayList<>();
        for (Variable variable : variables.subList(1, variables.size())) {
            if ((variable.getVariableType() == VariableType.FINITE_STATES) || (
                    variable.getVariableType() == VariableType.DISCRETIZED
            )) {
                finiteStatesVariables.add(variable);
            } else {
                parameterVariables.add(variable);
            }
        }
    }

    /**
     * {@link Potential#deepCopy} re-points only {@code variables}; this method also works out again,
     * from the variables the copy has, the two lists the parents are sorted into, the list the table of
     * events is built on, and the variables of the distribution table, which would otherwise still be
     * those of the source network.
     *
     * <p>The first variable of the distribution table is the pseudo variable that stands for the
     * parameters of the density function. It is not a node of the network and cannot be looked up
     * there; the copy already built its own in the copy constructor, and that is the one used.
     */
    @Override public Potential deepCopy(ProbNet copyNet) {
        UnivariateDistrPotential potential = (UnivariateDistrPotential) super.deepCopy(copyNet);
        potential.classifyVariables();
        potential.rebuildTableVariables();
        List<Variable> variablesOfDistributionTable = new ArrayList<>(potential.finiteStatesVariables);
        variablesOfDistributionTable.addFirst(potential.pseudoVariableDistribution);
        potential.distributionTable.setVariables(variablesOfDistributionTable);
        return potential;
    }

    @Override public void scalePotential(double scale) {
        if (isExactWithNumbers()) {
            // The table of the distribution does not scale itself; an exact value is scaled here
            double[] values = distributionTable.getValues();
            for (int i = 0; i < values.length; i++) {
                values[i] *= scale;
            }
            setParameters(values);
        } else {
            this.getDistributionTable().scalePotential(scale);
        }
    }
    
    public Variable getChildVariable() {
        return this.getVariable(0);
    }
    
    public void setChildVariable(Variable childVariable) {
        this.getVariables().set(0, childVariable);
    }
    
    @Override public UncertainValue[] getUncertainValues() {
        return getDistributionTable().getUncertainValues();
    }
    
    @Override public void setUncertainValues(UncertainValue[] uncertainValues) {
        getDistributionTable().setUncertainValues(uncertainValues);
    }
    
    public double[] getValues() {
        return getDistributionTable().getValues();
    }
    
    public void setValues(double[] values) {
        this.getDistributionTable().setValues(values);
    }
    
    @Override public String toString() {
        String out = variables.getFirst().getName();
        if (variables.size() == 1) {
            out += " = ";
        } else if (variables.size() > 1) {
            out += " | ";
            // Print variables
            out += variables.stream().skip(1).map(Variable::getName).collect(Collectors.joining(", "));
            out += " = ";
        }
        out += "UnivariateName" + probDensFunctionUnivariateName + " Parametrization" + probDensFunctionParametrizationName + " ";
        
        if (getDistributionTable().getValues().length == 1) {
            out += getDistributionTable().getValues()[0];
        } else if (getDistributionTable().getValues().length > 1) {
            out += "{" + Arrays.stream(getDistributionTable().getValues())
                               .mapToObj(Double::toString)
                               .collect(Collectors.joining(", ")) + "}";
        }
        return out.toString();
    }
    
    /**
     * Returns a copy with the finite-state variables reordered as given; the numeric parameter
     * variables are re-added and the distribution table is reordered accordingly, keeping the
     * pseudo-variable as its first variable. The list {@code newOrderOfVariables} is changed by this
     * method.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        int size = newOrderOfVariables.size();
        // orderVariables has the order of the parents of the AugmentedProbTable, so
        // parameterVariables should be added
        newOrderOfVariables.addAll(getParameterVariables());
        UnivariateDistrPotential newPotential = new UnivariateDistrPotential(newOrderOfVariables,
                                                                             getProbDensFunctionClass(), getPotentialRole());
        newOrderOfVariables.removeFirst();
        // I do use getVariable(0) for be compliant with the comparison in int[]
        // accOffsets = potential.getAccumulatedOffsets(orderVariables);
        newOrderOfVariables.addFirst(getAugmentedProbTable().getVariable(0));
        AugmentedProbTable newDistributionTable = (AugmentedProbTable) getAugmentedProbTable()
                .reorder(newOrderOfVariables.subList(0, size));
        newPotential.setDistributionTable(newDistributionTable);
        newPotential.copyAttributesFrom(this);
        return newPotential;
    }
    
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        UnivariateDistrPotential copy = new UnivariateDistrPotential(this);
        AugmentedProbTable reorderedTable = distributionTable.reorder(variable, newOrder);
        copy.setDistributionTable(reorderedTable);
        return copy;
    }
    
    /** Returns the value that the distribution for the configuration {@code parents} gives to the random number. */
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents)
            throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
        ProbDensFunction distribution = probDensFunction(parents);
        if (distribution instanceof ProbDensFunctionWithKnownInverseCDF invertible) {
            return invertible.getInverseCumulativeDistributionFunction(randomNumbers[0]);
        }
        return distribution.getSample(new Random(Double.doubleToLongBits(randomNumbers[0])));
    }
    
}
