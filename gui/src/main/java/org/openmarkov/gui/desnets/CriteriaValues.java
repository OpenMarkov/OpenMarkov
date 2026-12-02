package org.openmarkov.gui.desnets;

import org.openmarkov.core.model.network.EqualCriterion;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;

/**
 * This class associates a set of criteria with its simulation results
 *
 * @version 2.1 13/11/2020 added discounted values
 * @author cmyago
 */
public class CriteriaValues {
    /**
     * Simulation results of each criterion.
     */
    private HashMap<EqualCriterion, SimulationResults> criteriaValuesHashMap;
    /**
     * Set of criteria
     */
    private final List<EqualCriterion> criteria;

    CriteriaValues(List<EqualCriterion> criteria) {
        this(criteria, 1);
    }

    /**
     * Creates a CriteriaValues with the set of criteria given by criteria and any criteria has numberOfValues values of simulation
     */
    CriteriaValues(List<EqualCriterion> criteria, int numberOfValues) {
        this.criteria = criteria;
        criteriaValuesHashMap = new HashMap<EqualCriterion, SimulationResults>();
        for (EqualCriterion criterion : criteria) {
            criteriaValuesHashMap.put(criterion, new SimulationResults(numberOfValues));
        }
    }

    /**
     * Sets the value and the discounted value of {@code criterion} in {@code position}.
     */
    public void setValue(EqualCriterion criterion, int position, double value, double discountedValue) {
        SimulationResults simulationValues = criteriaValuesHashMap.get(criterion);
        simulationValues.setValue(position, value, discountedValue);
    }

    /**
     * Sets value for criterion in position=0
     */
    public void setValue(EqualCriterion criterion, double value, double discountedValue) {
        setValue(criterion, 0, value, discountedValue);
    }


    /**
     * Adds {@code value} and {@code discountedValue} to the values of {@code criterion} stored in {@code position}.
     */
    public void sumValue(EqualCriterion criterion, int position, double value, double discountedValue) {
        SimulationResults simulationValues = criteriaValuesHashMap.get(criterion);
        simulationValues.sumValue(position, value, discountedValue);
    }


    /**
     * Adds {@code value} and {@code discountedValue} to the values of {@code criterion} stored in position 0.
     */
    public void sumValue(EqualCriterion criterion, double value, double discountedValue) {
        sumValue(criterion, 0, value, discountedValue);
    }


    /**
     * Returns the value, not discounted, of {@code criterion} in {@code position}.
     */
    public double getValue(EqualCriterion criterion, int position) {
        SimulationResults simulationValues = criteriaValuesHashMap.get(criterion);
        double[] valueArray = simulationValues.getValues();
        return (valueArray[position]);
    }


    /**
     * Returns the value, not discounted, of {@code criterion} in position 0.
     */
    public double getValue(EqualCriterion criterion) {
        return getValue(criterion, 0);
    }


    /**
     * This method sets in the position simulationNumber and correspondent criterion the values in criteriaToAdd
     */
    public void setValuesForCriteria(CriteriaValues criteriaToAdd, int simulationNumber) {
        for (EqualCriterion criterionToAdd : criteriaToAdd.getCriteria()) {
            SimulationResults simulationResults = criteriaValuesHashMap.get(criterionToAdd);
            SimulationResults simulationResultsToAdd = criteriaToAdd.getCriteriaValuesHashMap().get(criterionToAdd);
            simulationResults.setValue(simulationNumber, simulationResultsToAdd.getValue(), simulationResultsToAdd.getDiscountedValue());
        }
    }

//    /**
//     * This method add the value of every criterion of criteriaValues the value of every criterion of this CriteriaValues
//     * It is intended to CriteriaValues with only one value
//     * @param criteriaValues - criteriaValues with only one value per criterion
//     */
//    public void sumValues(CriteriaValues criteriaValues) {
//
//        for (EqualCriterion criterion:criteriaValues.getCriteria()){
//            SimulationResultsOD simulationResults = criteriaValuesHashMap.get(criterion);
//            SimulationResultsOD simulationResultsToAdd =criteriaValues.getSimulationResults(criterion);
//            double valueToAdd = simulationResultsToAdd.getValue();
//            double discountedValueToAdd =
//            simulationResults.sumValue(valueToAdd, ) ;
//        }
//
//    }

    /**
     * True if criterion is in CriteriaValues
     */
    public boolean contains(EqualCriterion criterion) {
        return criteriaValuesHashMap.containsKey(criterion);
    }


    public List<EqualCriterion> getCriteria() {
        return criteria;
    }


    /**
     * Returns the simulation results of {@code criterion}, or null if it is not one of the criteria.
     */
    public SimulationResults getSimulationResults(EqualCriterion criterion) {
        return criteriaValuesHashMap.get(criterion);
    }


    public HashMap<EqualCriterion, SimulationResults> getCriteriaValuesHashMap() {
        return criteriaValuesHashMap;
    }

    public void setCriteriaValuesHashMap(HashMap<EqualCriterion, SimulationResults> criteriaValuesHashMap) {
        this.criteriaValuesHashMap = criteriaValuesHashMap;
    }

    /**
     * Computes the statistics of the results of every criterion
     */
    public void calculateStatisticalProperties() {
        Collection<SimulationResults> simulationResultsCollection = criteriaValuesHashMap.values();
        for (SimulationResults simulationResult : simulationResultsCollection) {
            simulationResult.calculateStatisticalProperties();
        }
    }


    @Override
    public String toString() {
//        String result = "";
//        for (EqualCriterion key: criteriaValuesHashMap.keySet()){
//                result+= key.getCriterionName() +": "+  criteriaValuesHashMap.get(key).toString() + "\n";
//        }
//        return result;


        String result = "";
        for (EqualCriterion key : criteria) {
            result += key.getCriterionName() + ";" + criteriaValuesHashMap.get(key).toString() + ";";
        }
        return result;
    }


}
