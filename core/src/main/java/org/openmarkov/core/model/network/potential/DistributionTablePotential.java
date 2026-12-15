package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.Configuration;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionWithKnownInverseCDF;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * A potential whose conditioned variable follows a probability distribution (for an event, the
 * time to event, TTE) whose parameters depend on the configuration of the parents.
 * The parameters are stored in a {@link TableWithEvents}, with one row per parameter of the
 * distribution and one column per configuration of the parents that are not numeric; the event
 * parents are joined there into a single variable. Numeric parents do not index the table, but
 * the parameters can be functions of them.
 *
 * @author cmyago
 * @version 1.5
 */

public class DistributionTablePotential extends Potential implements DESSimulablePotential {


    /**
     * Probabilistic distribution for computing TTE of every configuration
     */
    private String distributionName;

    /**
     * Parametrization of distributionName
     */
    private String parametrizationName;

    /**
     * Name of the parameters of the probabilistic distribution for computing TTE of every configuration
     */
    private String[] distributionParameters;

    /**
     * Variable in which each state is one parameter of the distribution
     */
    private Variable distributionVariable;

    /**
     * ArrayList of parents with continuous variables. Empty if there is not continuous variables
     */
    private ArrayList<Variable> numericVariables;

    /**
     * TableWithEvents which stores the values of the distribution parameters
     */
    private TableWithEvents tableWithEvents;


    /**
     * Constructor of a DistributionTablePotential with probabilistic distribution "Exact"
     *
     * @param variables List of Variable whose first element is the node Variable and the rest are the Variable of the parents
     * @param role      role assumed by the potential
     */
    public DistributionTablePotential(List<Variable> variables, PotentialRole role) {
        this(variables, role, "Exact", "Nu");

    }

    /**
     * Constructor of DistributionTablePotential with probabilistic distribution given by distributionName
     *
     * @param variables        List of Variable whose first element is the node Variable and the rest are the Variable of the parents
     * @param role             role assumed by the potential
     * @param distributionName name of the probabilistic distribution used to compute TTE of the node
     */
    public DistributionTablePotential(List<Variable> variables, PotentialRole role, String distributionName, String parametrizationName) {
        super(variables, role);
        changeDistribution(distributionName, parametrizationName);
    }


    /**
     * Constructor of DistributionTablePotential which creates an object with the same values as potential.
     *
     * @param potential DistributionTablePotential whose values are used to create the new object
     */
    public DistributionTablePotential(DistributionTablePotential potential) {
        this(potential.getVariables(), potential.getPotentialRole(), potential.getDistributionName(), potential.getParametrizationName());
        // The copy shares the distribution variable of the original, by which the table is
        // indexed, and has its own copy of the table.
        this.distributionVariable = potential.distributionVariable;
        this.setTableWithEvents((TableWithEvents) potential.getTableWithEvents().copy());
        copyAttributesFrom(potential);
    }

    public DistributionTablePotential(List<Variable> variables) {
        this(variables, PotentialRole.CONDITIONAL_PROBABILITY);
    }

    /**
     * {@inheritDoc} Each state of a new parent gets the parameters that the node had, and a new event parent those of
     * the first event; a link from the event to itself is a parent too (error 99).
     */
    @Override public Potential addVariable(Variable variable) {
        if (!keepsItsParametersWithOrWithout(variable) || variables.subList(1, variables.size()).contains(variable)) {
            return super.addVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.add(variable);
        return withParents(newVariables);
    }

    @Override public boolean keepsItsValuesWithALinkToItself() {
        return true;
    }

    /** {@inheritDoc} The parameters kept are those with the removed parent in its first state (error 99). */
    @Override public Potential removeVariable(Variable variable) {
        int parent = variables.lastIndexOf(variable);
        if (parent < 1 || !keepsItsParametersWithOrWithout(variable)) {
            return super.removeVariable(variable);
        }
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.remove(parent);
        return withParents(newVariables);
    }

    /** Numeric parents give the parameters by functions, which are not carried over. */
    private boolean keepsItsParametersWithOrWithout(Variable variable) {
        return !hasFunctionValues() && variable.getVariableType() != VariableType.NUMERIC;
    }

    /** This distribution on {@code newVariables}, with the parameters of this one for the same states. */
    private DistributionTablePotential withParents(List<Variable> newVariables) {
        DistributionTablePotential result = new DistributionTablePotential(newVariables, role, distributionName,
                                                                           parametrizationName);
        Map<Variable, Variable> sameAs = new HashMap<>();
        sameAs.put(result.distributionVariable, distributionVariable);
        if (result.tableWithEvents.events != null && tableWithEvents.events != null) {
            sameAs.put(result.tableWithEvents.events, tableWithEvents.events);
        }
        ValuesOfTheSameStates.copy(getTablePotential(), result.getTablePotential(), sameAs);
        result.copyAttributesFrom(this);
        return result;
    }


    /**
     * Returns whether {@code node} belongs to a discrete-event simulation network and is an event node or the first of
     * {@code variables} is numeric.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        if (!(node.getProbNet().getNetworkType() instanceof DESNetworkType)) {
            return false;
        }
        VariableType variableType = variables.getFirst().getVariableType();
        return ((node.getNodeType() == NodeType.EVENT) || (variableType == VariableType.NUMERIC));
    }


    /**
     * Changes the probabilistic distribution contained is this potential. The values of the distribution parameters are set to default.
     * Any exception is printed and not thrown.
     *
     * @param distributionName name of the new probabilistic distribution
     * @param distributionParametrization name of its parametrization
     */
    public void changeDistribution(String distributionName, String distributionParametrization) {
        try {
            this.distributionName = distributionName;
            this.parametrizationName = distributionParametrization;
            List<String> distributionParametersList = ParametrizedFunctionManager.getUniqueInstance().getParameters(distributionName, distributionParametrization);
            distributionParameters = distributionParametersList.toArray(new String[distributionParametersList.size()]);

            State[] states = new State[distributionParameters.length];
            for (int i = 0; i < distributionParameters.length; i++) {
                states[i] = new State(distributionParameters[i]);
            }
            setDistributionVariable(new Variable("distributionVariable", states));
            numericVariables = numericParents();
            this.tableWithEvents = new TableWithEvents(variablesOfTheTable(), role, (numericVariables.size() > 0));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** The parents that are numeric, in their order. */
    private ArrayList<Variable> numericParents() {
        ArrayList<Variable> numericParents = new ArrayList<>(variables.subList(1, variables.size()));
        numericParents.removeIf(v -> v.getVariableType() != VariableType.NUMERIC);
        return numericParents;
    }

    /** The variables of the table of parameters: the distribution variable, then the parents that are not numeric. */
    private List<Variable> variablesOfTheTable() {
        List<Variable> tableVariables = new ArrayList<>(variables.subList(1, variables.size()));
        tableVariables.removeIf(v -> v.getVariableType() == VariableType.NUMERIC);
        tableVariables.addFirst(distributionVariable);
        return tableVariables;
    }

    /** {@inheritDoc} The table of parameters, its table of functions and the list of numeric parents go on them too. */
    @Override
    public void setVariables(List<Variable> variables) {
        super.setVariables(variables);
        numericVariables = numericParents();
        tableWithEvents.setVariables(variablesOfTheTable());
    }

    /**
     * Returns true if this instance of DistributionTablePotential values may have functions as a value in a cell
     *
     * @return true if this instance of DistributionTablePotential values may have functions as a value in a cell. False otherwise
     */
    public boolean hasFunctionValues() {
        return !(numericVariables.isEmpty());
    }

    /**
     * Returns the TableWithEvents object where the distribution parameters are stored
     *
     * @return the TableWithEvents object where the  distribution parameters (numeric and function) are stored
     */
    public TableWithEvents getTableWithEvents() {
        return tableWithEvents;
    }

    /**
     * Returns the TablePotential associated to its TableWithEvents object where the distribution parameters are stored
     *
     * @return the TablePotentialobject where the numeric distribution parameters are stored
     */
    public TablePotential getTablePotential() {
        return tableWithEvents.getTablePotential();
    }

    /**
     * Sets a TableWithEvents with the values for the distribution parameters
     * TODO Throw an Exception if the table is not compatible with the probabilistic distribution
     *
     * @param tableWithEvents the tableWithEvents to be stored
     */
    public void setTableWithEvents(TableWithEvents tableWithEvents) {
        this.tableWithEvents = tableWithEvents;
    }

    /**
     * Returns a String object with the name of the probabilistic distribution used for computing TTE
     *
     * @return String with the name of the probabilistic distribution used for computing TTE
     */
    public String getDistributionName() {
        return distributionName;
    }

    /**
     * Sets the name of the probabilistic distribution used for computing TTE to distributionName.
     * The parameters and their table do not change; {@link #changeDistribution} rebuilds them.
     *
     * @param distributionName String with the name of the distribution to be set
     */
    public void setDistributionName(String distributionName) {
        this.distributionName = distributionName;
    }

    /**
     * Returns a Variable object with the distribution parameters as states.
     *
     * @return Variable with the distribution parameters as states
     */
    public Variable getDistributionVariable() {
        return distributionVariable;
    }

    /**
     * Sets a Variable object with the distribution parameters as states.
     *
     * @param distributionVariable Variable to be set
     */
    public void setDistributionVariable(Variable distributionVariable) {
        this.distributionVariable = distributionVariable;
    }

    /**
     * List of Variable with the Numeric Parent Variables which can be used as function parameters
     *
     * @return List of Variable with the Numeric Parent Variables which can be used as function parameters
     */
    public ArrayList<Variable> getNumericVariables() {
        return numericVariables;
    }

    /**
     * Sets List of Variable with the Numeric Parent Variables which can be used as function parameters.
     */
    public void setNumericVariables(ArrayList<Variable> numericVariables) {
        this.numericVariables = numericVariables;
    }

    //14/08/2022 FIXME revise functions use
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {

        //Extract FINITE_STATES and EVENT Variables and convert to the format of a TableWithEvents to find the position in the table
        EvidenceCase stateConfiguration = tableWithEvents.convert(parents);
        //Extract Numeric Variables which are the Function Variables
        EvidenceCase numericConfiguration = null;
        if (tableWithEvents.isUseTableWithFunctions()) {
            numericConfiguration = new Configuration();
            for (Variable numericVariable : numericVariables) {
                numericConfiguration.addFinding(parents.getFinding(numericVariable));
            }
        }
        //Extract parameters from the table
        ProbDensFunctionWithKnownInverseCDF distribution = null;
        int i = 0;
        double[] paramValues = new double[distributionParameters.length];
        try {
            for (State sParam : distributionVariable.getStates()) {
                Finding f = new Finding(distributionVariable, sParam);

                stateConfiguration.addFinding(f);

                if (tableWithEvents.isUseTableWithFunctions()) {
                    paramValues[i++] = tableWithEvents.getTableWithFunctions().getEvaluatedFunctionValue(stateConfiguration, numericConfiguration);
                } else {
                    paramValues[i++] = tableWithEvents.getTablePotential().getValue(stateConfiguration);
                }
                stateConfiguration.removeFinding(distributionVariable);
            }
            distribution = ParametrizedFunctionManager.getUniqueInstance().getParametrizedClass(distributionName, parametrizationName).getDeclaredConstructor().newInstance();
//            distribution = ParametrizedFunctionManager.getUniqueInstance().getParametrizedClass(distributionName, parametrizationName).newInstance();
            distribution.setParameters(paramValues);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException | NoSuchMethodException |
                 NonProjectablePotentialException.CannotEvaluate |
                 NonProjectablePotentialException.CannotResolveVariable e) {
            throw new UnrecoverableException(e);
        }
        //11/12/2022 I need to control the randomNumber sequence in order to avoid nuisance variance
        return distribution.getInverseCumulativeDistributionFunction(randomNumbers[0]);
    }

    /**
     * Parametrization of distributionName
     */
    public String getParametrizationName() {
        return parametrizationName;
    }

    public void setParametrizationName(String parametrizationName) {
        this.parametrizationName = parametrizationName;
    }


//    /**
//     * Generates a TTE since the event is "triggered" by initial event, another event or change in state
//     * *  The event will happend at triggering_time + TTE
//     *
//     * @param findings one or more findings to create the Configuration for extracting TTE
//     * @param random
//     * @return
//     */
//    public double sampleVariable(List<Finding> findings, Random random) {
//
//        return sampleVariable(random, tableWithEvents.convert(findings));
//    }


    @Override
    public Potential copy() {
        return new DistributionTablePotential(this);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The table of parameters and the list of numeric parents follow, or the parameters would
     * keep being looked up with the variable that has just been replaced.
     */
    @Override
    public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        if (numericVariables.contains(oldVariable) && tableWithEvents.getTableWithFunctions() != null) {
            tableWithEvents.getTableWithFunctions().replaceVariableInFunctions(numericVariables, oldVariable, variable);
        }
        numericVariables.replaceAll(numeric -> numeric == oldVariable ? variable : numeric);
        tableWithEvents.replaceVariable(oldVariable, variable);
    }

    //Scale potential
    //TODO
    /**
     * Not yet implemented for this potential: does nothing.
     */
    @Override
    public void scalePotential(double scale) {
    }


    /**
     * Not supported by this potential: always returns {@code null}.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return null;
    }
    /** {@inheritDoc} A new state of a parent repeats the parameters of its first state. */
    @Override public Potential withTheNewStatesOf(Variable variable, int oldNumStates, int[] oldStateOf) {
        TableWithEvents table = tableWithEvents.withTheNewStatesOfTheTable(variable, oldNumStates, oldStateOf);
        if (table == null) {
            return null;
        }
        DistributionTablePotential copy = new DistributionTablePotential(this);
        copy.setTableWithEvents(table);
        return copy;
    }

    /** A copy whose table of parameters keeps each parameter with its state of {@code variable} in {@code newOrder}. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        DistributionTablePotential reordered = new DistributionTablePotential(this);
        reordered.setTableWithEvents((TableWithEvents) tableWithEvents.reorder(variable, newOrder));
        return reordered;
    }



    //Table projects
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions)
            throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }


    @Override
    public DistributionTablePotential project(EvidenceCase evidenceCase)
            throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }


    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                List<TablePotential> alreadyProjectedPotentials)
            throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }


    //Is uncertaing
    @Override
    public boolean isUncertain() {
        return false;
    }


}

