package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.inference.DES.DESRecord;
import org.openmarkov.inference.DES.exception.NodeMustBeChance;

import java.util.ArrayList;
import java.util.Collection;

/**
 * Simulation data of a chance node: the value of its variable, whether it has been computed in the current pass, and
 * the records of its chance parents.
 *
 * @author cmyago
 * @version 3 - 10/06/2022 - adapted to Collection
 */
public class ChanceRecord extends DESRecord {


    /**
     * True if the value of recordVariable has been computed in the current simulation
     */
    protected boolean evaluated;
    /**
     * ChanceRecords of the chance parents
     */
    Collection<ChanceRecord> chanceRecordParents;

//    /**
//     * Constructor. Object created at the beginning of the simulation (time =0)
//     *
//     * @param chanceNode    node for which the record is created
//     * @param variableValue if the variable represented by chanceNODE has VariableType.NUMERIC,it is its value.
//     *                      If the variable is "Finite States" numericValue is the index of the recorded state.
//     * @param isFromFile    true if the value of the chanceRecord variable is taken from a file
//     * @throws OpenMarkovException when chanceNode hasn't NodeType.CHANCE or Variable.VariableType isn't VariableType.NUMERIC or VariableType.FINITE_STATES
//     */
//    public ChanceRecord(Node chanceNode, double variableValue, boolean isFromFile) throws OpenMarkovException {
//        this(chanceNode, variableValue, 0);
//    }


//    /**
//     * Constructor. Object created at the beginning of the simulation (time =0)
//     *
//     * @param chanceNode    node for which the record is created
//     * @param variableValue if the variable represented by chanceNODE has VariableType.NUMERIC,it is its value.
//     *                      If the variable is "Finite States" numericValue is the index of the recorded state.
//     * @throws OpenMarkovException when chanceNode hasn't NodeType.CHANCE or Variable.VariableType isn't VariableType.NUMERIC or VariableType.FINITE_STATES
//     */
//    public ChanceRecord(Node chanceNode, double variableValue) throws OpenMarkovException {
//        this(chanceNode, variableValue, 0);
//    }


    /**
     * Constructor. Object created at the beginning of the simulation (time =0) with value 0
     *
     * @param chanceNode node for which the record is created
     * @throws OpenMarkovException when chanceNode hasn't NodeType.CHANCE or Variable.VariableType isn't VariableType.NUMERIC or VariableType.FINITE_STATES
     */
    public ChanceRecord(Node chanceNode) throws OpenMarkovException {
        this(chanceNode, 0);
    }


    /**
     * Constructor
     *
     * @param chanceNode    node for which the record is created
     * @param variableValue not kept: the record is cleared afterwards, so its value is 0
     * @throws OpenMarkovException when chanceNode hasn't NodeType.CHANCE or Variable.VariableType isn't VariableType.NUMERIC or VariableType.FINITE_STATES
     */
    public ChanceRecord(Node chanceNode, double variableValue) throws OpenMarkovException {
        super(chanceNode);
        if ((chanceNode.getNodeType() != NodeType.CHANCE)
                || ((chanceNode.getVariable().getVariableType() != VariableType.NUMERIC)
                && (chanceNode.getVariable().getVariableType() != VariableType.FINITE_STATES)))
            throw new NodeMustBeChance(chanceNode);
        setVariableValue(variableValue);
        clear();
    }


    /**
     * Sets the value and the clock back to 0 and marks the node as not evaluated.
     */
    public void clear() {
        super.clear();
        evaluated = false;
    }


    /**
     * True if the value of recordVariable has been computed in the current simulation
     */
    public boolean isEvaluated() {
        return evaluated;
    }

    /**
     * Marks the node as evaluated
     */
    public void setEvaluated() {
        this.evaluated = true;
    }

    /**
     * Marks the node as no evaluated
     */
    public void resetEvaluationStatus() {
        evaluated = false;
    }

    /**
     * @param pending the chance nodes still to be computed in this pass
     * @return true if none of its chance parents, other than itself, is pending: the others have their current value,
     * computed before or the one they start with
     */
    public boolean isUpdatableAmong(Collection<ChanceRecord> pending) {
        return chanceRecordParents.stream().filter(chanceRecord -> !chanceRecord.equals(this)).noneMatch(pending::contains);
    }



    /**
     * Sets the value of the variable and marks the node as evaluated.
     */
    @Override
    public void setVariableValue(double variableValue) {
        this.evaluated = true;
        this.variableValue = variableValue;
    }


    @Override
    public String toString() {

        String result = super.toString();

        return result;
    }


    /**
     * Takes from {@code chanceEvaluation} the records of the chance parents of the node.
     */
    public void setChanceRecordParents(ChanceEvaluation chanceEvaluation) {
        chanceRecordParents = new ArrayList<>();
        chanceParents.forEach(chanceParent -> chanceRecordParents.add((ChanceRecord) chanceEvaluation.getDESRecord(chanceParent)));
    }

}
