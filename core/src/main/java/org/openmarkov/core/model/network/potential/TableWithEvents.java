package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * A potential for a node with event parents: a table whose variables are the conditioned variable,
 * the parents that are not events, and one variable whose states are the names of the event parents.
 *
 * <p>The diagram shows what this class, its subclasses and {@link DistributionTablePotential} keep, and which
 * of it is derived from the variables of the potential.
 *
 * <p><img src="doc-files/table-with-events.png" alt="Class diagram of the TableWithEvents family"
 *         style="max-width:100%">
 *
 * @author cmyago
 * @version 2.0
 * FIXME Check if this has to extend Potential
 *
 */


public class TableWithEvents extends Potential implements DESSimulablePotential {
    
    protected TablePotential tablePotential = null;
    
    /**
     * True if a tableWithFunctions is used
     */
    protected boolean useTableWithFunctions = false;
    protected TableWithFunctions tableWithFunctions = null;
    
    protected Variable events = null;
    
    protected List<Variable> tableVariables = null;
    
    
    public TableWithEvents(List<Variable> variables, PotentialRole role) {
        this(variables, role, false);
    }
    
    
    /**
     * @param useTableWithFunctions true if the node containing this potential has parents with variables with VariableType.NUMERIC
     */
    public TableWithEvents(List<Variable> variables, PotentialRole role, boolean useTableWithFunctions) {
        
        super(variables, role);
        List<Variable> parents = variables.subList(1, variables.size());
        setEventAsStates(parents);
        rebuildTableVariables();
        //At the moment there is always a TablePotential
        setTablePotential(new TablePotential(tableVariables, role));
        //TablePotential when there is no numeric parents, TableWithFunctions when there are numeric parents
        this.useTableWithFunctions = useTableWithFunctions;
        if (useTableWithFunctions) {
            tableWithFunctions = new TableWithFunctions(tableVariables, role);
            
        }
    }
    
    
    /**
     * Recomputes {@code tableVariables} from the variables this potential currently has: the
     * conditioned one, then every parent that is not an event, and last the single variable that
     * stands for all the event parents together, when there is one. Kept apart from the constructor
     * so that a deep copy, which changes the variables underneath, can ask for them to be worked out
     * again instead of carrying over the ones of the network it came from.
     */
    protected void rebuildTableVariables() {
        tableVariables = new ArrayList<>();
        tableVariables.add(variables.get(0));
        for (Variable variable : variables.subList(1, variables.size())) {
            if (variable.getVariableType() != VariableType.EVENT) {
                tableVariables.add(variable);
            }
        }
        if (events != null) {
            tableVariables.add(events);
        }
    }
    
    /**
     * Copy constructor. Everything this potential holds beyond the variables it shares with any
     * other one: the table, whether the values are given by functions and the table of functions
     * itself. The variable that stands for all
     * the event parents together and the list of variables the table is built on are not copied but
     * <b>worked out again</b> from the variables, because that is what they are: derived from them.
     *
     * @param potential potential to copy
     */
    public TableWithEvents(TableWithEvents potential) {
        super(potential);
        this.setTablePotential(new TablePotential(potential.getTablePotential()));
        this.useTableWithFunctions = potential.useTableWithFunctions;
        if (potential.tableWithFunctions != null) {
            this.tableWithFunctions = (TableWithFunctions) potential.tableWithFunctions.copy();
        }
        // The copied tables still name the events variable of the original, which nobody will
        // ever give a finding for: they have to be put on the one built for this copy.
        putTablesOnTheVariablesOfThisPotential();
    }
    
    /**
     * Works out again everything that is derived from the variables of this potential - the
     * variable standing for the event parents and the list of variables the table is built on -
     * and puts the table, and the table of functions if there is one, on them. To be called
     * whenever the variables change underneath.
     */
    private void putTablesOnTheVariablesOfThisPotential() {
        setEventAsStates(variables.subList(1, variables.size()));
        rebuildTableVariables();
        tablePotential.setVariables(tableVariables);
        if (tableWithFunctions != null) {
            tableWithFunctions.setVariables(tableVariables);
        }
    }
    
    
    /**
     * Extract the event parents and fill the states of {@code events} with its names, or set it to
     * {@code null} if there are no event variables. For example,
     * if node A has as parents events E1, E2 and E3 {@code events} will be a Finite-States variable with
     * three states: E1, E2, E3
     */
    public void setEventAsStates(List<Variable> variables) {
        ArrayList<State> states = new ArrayList<>();
        int i = 0;
        for (Variable variable : variables) {
            if (variable.getVariableType() == VariableType.EVENT) {
                states.add(new State(variable.getName()));
            }
        }
        events = null;
        if (!states.isEmpty()) {
            events = new Variable("Events", states.toArray(new State[0]));
        }
    }
    
    
    /**
     * Converts an evidence case to the variables of the table: a finding of an event variable becomes
     * a finding of {@code events} in the state named after it, findings of finite-states variables are
     * kept, and the rest are dropped.
     *
     * @param configuration configuration to be converted
     *
     * @return the converted evidence case
     */
    public EvidenceCase convert(EvidenceCase configuration) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
        EvidenceCase tteConfiguration = new EvidenceCase();
        for (Finding finding : configuration.getFindings()) {
            switch (finding.getVariable().getVariableType()) {
                case EVENT:
                    tteConfiguration.addFinding(new Finding(events, events.getState(finding.getVariable().getName())));
                    break;
                case FINITE_STATES:
                    tteConfiguration.addFinding(finding);
                    break;
                default:
                    break;
            }
        }
        return tteConfiguration;
    }
    
    
    public Variable getEvents() {
        return events;
    }
    
    public TablePotential getTablePotential() {
        return tablePotential;
    }
    
    public void setTablePotential(TablePotential tablePotential) {
        this.tablePotential = tablePotential;
    }
    
    public TableWithFunctions getTableWithFunctions() {
        return tableWithFunctions;
    }
    
    public void setTableWithFunctions(TableWithFunctions tableWithFunctions) {
        this.tableWithFunctions = tableWithFunctions;
    }
    
    /**
     * The list of variables of tablePotential and tableWithFunctions
     */
    public List<Variable> getTableVariables() {
        return tableVariables;
    }
    
    public Variable getChildVariable() {
        return this.getVariable(0);
    }
    
    public void setChildVariable(Variable childVariable) {
        this.getVariables().set(0, childVariable);
    }
    
    public UncertainValue[] getUncertainValues() {
        return getTablePotential().getUncertainValues();
    }
    
    public void setUncertainValues(UncertainValue[] uncertainValues) {
        getTablePotential().setUncertainValues(uncertainValues);
    }
    
    public double[] getValues() {
        return getTablePotential().getValues();
    }
    
    public void setValues(double[] values) {
        tablePotential.setValues(values);
        if (tableWithFunctions == null) {
            //TODO
        }
    }
    
    /**
     * Returns the list of variables itself, not a copy.
     */
    @Override public List<Variable> getVariables() {
        return variables;
    }
    
    
    @Override public void setVariables(List<Variable> variables) {
        super.setVariables(variables);
        putTablesOnTheVariablesOfThisPotential();
    }
    
    /**
     * {@inheritDoc}
     *
     * <p>The table inside has to follow, or it would keep asking for the variable that has just
     * been replaced. The variable of the events is built again because its states are the names
     * of the event parents, and the new parent may not be called like the old one.
     */
    @Override public void replaceVariable(int position, Variable variable) {
        super.replaceVariable(position, variable);
        putTablesOnTheVariablesOfThisPotential();
    }
    
    //TODO
    @Override public void setComment(String comment) {
        super.setComment(comment);
        this.getTablePotential().setComment(comment);
    }
    
    //TODO
    @Override public String toString() {
        StringBuilder buffer = new StringBuilder();
        buffer.append(variables.get(0).getName());
        if (variables.size() == 1) {
            buffer.append(" = ");
        } else if (variables.size() > 1) {
            buffer.append(" | ");
            // Print variables
            for (int i = 1; i < variables.size() - 1; i++) {
                buffer.append(variables.get(i));
                buffer.append(", ");
            }
            buffer.append(variables.get(variables.size() - 1));
            buffer.append(" = ");
        }
        
        if (getTablePotential().getValues().length == 1) {
            buffer.append(getTablePotential().getValues()[0]);
        } else if (getTablePotential().getValues().length > 1) {
            buffer.append("{");
            for (int i = 0; i < getTablePotential().getValues().length; i++) {
                buffer.append(getTablePotential().getValues()[i]);
                if (i != getTablePotential().getValues().length - 1) {
                    buffer.append(",");
                }
            }
            buffer.append("}");
        }
        buffer.append("\n Role: " + this.getPotentialRole());
        buffer.append("\n Criterion: " + ((criterion == null) ? "null" : criterion.toString()));
        return buffer.toString();
    }
    
    /**
     * True if a tableWithFunctions is used
     */
    public boolean isUseTableWithFunctions() {
        return useTableWithFunctions;
    }
    


//    /**
//     * Converts a List of Finding with event Findings to the Configuration structure of a TableWithEvents
//     * @param findings list of findings to be converted to TableWithEvents Configuration format
//     * @return a Configuration object where its Finding object are translated to be used in a TableWithEvents
//     */
//    public Configuration convert(List<Finding> findings){
//        Configuration tteConfiguration = new Configuration();
//        for (Finding finding:findings) {
//            try  {
//                switch (finding.getVariable().getVariableType()){
//                    case EVENT:
//                        tteConfiguration.addFinding(new Finding(events, events.getState(finding.getVariable().getName())));
//                        break;
//                    case FINITE_STATES:
//                        tteConfiguration.addFinding(finding);
//                        break;
//                    default:
//                        break;
//                }
//            } catch (InvalidStateException |IncompatibleEvidenceException e) {
//                e.printStackTrace();
//            }
//        }
//        return tteConfiguration;
//    }


    
    
    //TODO
    @Override public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions)
            throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    //TODO
    @Override public TableWithEvents project(EvidenceCase evidenceCase)
            throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    //TODO
    @Override public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                          List<TablePotential> alreadyProjectedPotentials)
            throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    //TODO
    @Override public Potential copy() {
        return new TableWithEvents(this);
    }

    /**
     * A copy of this potential on {@code newVariables}, which differ from its variables in a parent, whose table keeps
     * the values of this one for the same states, as {@link ValuesOfTheSameStates} says; the event parents are matched
     * by their names (error 99 of the pending list). Not for a table of functions, which numeric parents need.
     */
    protected TableWithEvents withParents(List<Variable> newVariables) {
        TableWithEvents copy = (TableWithEvents) copy();
        copy.variables = new ArrayList<>(newVariables);
        copy.setEventAsStates(newVariables.subList(1, newVariables.size()));
        copy.rebuildTableVariables();
        copy.setTablePotential(new TablePotential(copy.tableVariables, role));
        ValuesOfTheSameStates.copy(tablePotential, copy.tablePotential,
                                   events == null || copy.events == null ? Map.of() : Map.of(copy.events, events));
        return copy;
    }

    /**
     * A copy whose table, and table of functions if it has one, gives each new state of {@code variable} the numbers of
     * its first state and leaves out those of a removed one; null if the table does not fit the old states.
     *
     * @param oldStateOf the old index of each state of {@code variable}, or -1 for a new one
     */
    protected TableWithEvents withTheNewStatesOfTheTable(Variable variable, int oldNumStates, int[] oldStateOf) {
        TableWithEvents copy = (TableWithEvents) copy();
        if (!tableVariables.contains(variable)) {
            return copy;
        }
        double[] values = tablePotential.getValues();
        int[] oldConfigurations = ValuesOfTheSameStates.configurationsWithTheOldStates(
                tableVariables, variable, oldNumStates, oldStateOf, values.length);
        if (oldConfigurations == null) {
            return null;
        }
        copy.setTablePotential(new TablePotential(copy.tableVariables, role,
                                                  Arrays.stream(oldConfigurations).mapToDouble(old -> values[old]).toArray()));
        if (tableWithFunctions != null) {
            String[] functions = tableWithFunctions.getFunctionValues();
            if (functions.length != values.length) {
                return null;
            }
            copy.tableWithFunctions = new TableWithFunctions(
                    copy.tableVariables, role,
                    Arrays.stream(oldConfigurations).mapToObj(old -> functions[old]).toArray(String[]::new));
        }
        return copy;
    }

    /** Whether {@link #withParents} can give this potential with {@code variable} added or removed as a parent. */
    protected boolean keepsItsValuesWithOrWithout(Variable variable) {
        return !useTableWithFunctions && variable.getVariableType() != VariableType.NUMERIC;
    }
    
    /**
     * {@inheritDoc}
     *
     * <p>{@link Potential#deepCopy} re-points the variables to the destination network and nothing
     * else, so what is derived from them has to be worked out again: the variable standing for the
     * event parents, the list of variables the table is built on, and the variables of the table
     * itself. The variable of the events is <b>not</b> a node of the destination network — it is
     * built here out of the names of the event parents, exactly as the constructor builds it — so
     * looking for it there would return nothing.
     */
    @Override public Potential deepCopy(ProbNet copyNet) {
        TableWithEvents potential = (TableWithEvents) super.deepCopy(copyNet);
        potential.putTablesOnTheVariablesOfThisPotential();
        return potential;
    }
    
    //TODO
    @Override public boolean isUncertain() {
        return false;
    }
    
    //TODO
    @Override public void scalePotential(double scale) {
        this.getTablePotential().scalePotential(scale);
    }
    
    /**
     * Not supported by this potential: always returns {@code null}.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return null;
    }
    
    /**
     * A copy whose table, and table of functions if it has one, keeps each number with its state of {@code variable}
     * in {@code newOrder}. An event parent does not index the table, so its copy is as it is.
     */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        TableWithEvents reordered = (TableWithEvents) copy();
        if (reordered.tableVariables.contains(variable)) {
            reordered.tablePotential = reordered.tablePotential.reorder(variable, newOrder);
            reordered.tablePotential.setVariables(reordered.tableVariables);
            if (reordered.tableWithFunctions != null) {
                reordered.tableWithFunctions = reordered.tableWithFunctions.reorder(variable, newOrder);
                reordered.tableWithFunctions.setVariables(reordered.tableVariables);
            }
        }
        return reordered;
    }
    
    /**
     * Not implemented for this potential: always returns {@link Double#NaN}.
     */
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws OpenMarkovException {
        return Double.NaN;
    }
    
}

