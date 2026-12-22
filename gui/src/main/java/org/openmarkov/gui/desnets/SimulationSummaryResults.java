package org.openmarkov.gui.desnets;

import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.model.network.Criterion.CECriterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Stores the simulation results for every series of simulations. It keeps individual and aggregated results.
 *
 * @author cmyago
 * @version 2
 */
public class SimulationSummaryResults {

    private final InferenceOptions inferenceOptions;
    private final MonteCarloOptions monteCarloOptions;

    private final List<EqualCriterion> criteria;
    private final Variable decisionVariable;


    /**
     * Results of every series: for each option of the decision, by name, the values of the criteria in each simulation.
     * TODO: Consider not to keep all the series until simulation ends but writing to disk the results when one series finishes and remove data to save RAM.
     */
    private final List<HashMap<String, CriteriaValues>> seriesList;
    /**
     * Array with the ICER for every series
     */
    private final double[] icerSeries;
    /**
     * Array with the discounted ICER for every series
     */
    private final double[] discountedIcerSeries;


    /**
     * Creates a new SimulationSummaryResults object according to inferenceOptions, decisionVariable and criteria
     *
     * @param inferenceOptions - values to perform the inference
     * @param decisionVariable - variable with the different health interventions
     * @param criteria         - list of decision criteria
     */
    SimulationSummaryResults(InferenceOptions inferenceOptions, Variable decisionVariable, List<EqualCriterion> criteria) {
        this.inferenceOptions = inferenceOptions;
        this.monteCarloOptions = inferenceOptions.getMonteCarloOptions();
        this.decisionVariable = decisionVariable;

        seriesList = new ArrayList();
        icerSeries = new double[monteCarloOptions.getNumSeries()];
        discountedIcerSeries = new double[monteCarloOptions.getNumSeries()];
        this.criteria = criteria;

    }

    /**
     * Adds a new series structure to the list of series. Afterwards it will be populated with the simulation values
     */
    public void addEmptySeries() {
        HashMap<String, CriteriaValues> seriesData = new HashMap<>();
        for (State decisionState : decisionVariable.getStates()) {
            CriteriaValues criteriaValues = new CriteriaValues(criteria, monteCarloOptions.getNumSimulations());
            seriesData.put(decisionState.getName(), criteriaValues);
        }
        seriesList.add(seriesData);
    }


    /**
     * Adds the results of a single simulation for all the criteriaToAdd given by [seriesNumber, decisionState, simulationNumber] )
     *
     * @param seriesNumber     - number of series for which data are stored
     * @param decisionState    - decision intervention
     * @param simulationNumber - number of the simulation in the series
     * @param criteriaToAdd    - values of the criteria in that simulation, in position 0
     */
    public void addCriteriaValues(int seriesNumber, State decisionState, int simulationNumber, CriteriaValues criteriaToAdd) {
        CriteriaValues criteriaValues = seriesList.get(seriesNumber).get(decisionState.getName());
        criteriaValues.setValuesForCriteria(criteriaToAdd, simulationNumber);
    }

    /**
     * Calculates the statistical properties of every criterion for every decision in every series. It does not compute
     * the ICER.
     */
    public void calculateStatisticalProperties() {
        for (HashMap<String, CriteriaValues> series : seriesList) {
            //HashMap<String, CriteriaValues>-->HashMap<intervention, CriteriaValues>
            Collection<CriteriaValues> criteriaValuesCollection = series.values();
            //<CriteriaValues>
            for (CriteriaValues criteriaValues : criteriaValuesCollection) {
                criteriaValues.calculateStatisticalProperties();
            }
//            calculateICER(cost, effectiveness, intervention1, intervention2);
        }

    }

    /**
     * Calculates the statistical properties for every decision in every series based on the inference options. It also computes the ICER.
     * ICER = (cost_intervention2 - cost_intervention1)/(effectiveness_intervention2 - effectiveness_intervention1)
     *
     * @param cost          decision criteria for cost when computing icer
     * @param effectiveness decision criteria for effectiveness when computing icer
     * @param intervention1 decision intervention for control
     * @param intervention2 decision intervention for treatment
     */
    public void calculateStatisticalProperties(EqualCriterion cost, EqualCriterion effectiveness, String intervention1, String intervention2) {
        for (HashMap<String, CriteriaValues> series : seriesList) {
            //HashMap<String, CriteriaValues>-->HashMap<intervention, CriteriaValues>
            Collection<CriteriaValues> criteriaValuesCollection = series.values();
            //<CriteriaValues>
            for (CriteriaValues criteriaValues : criteriaValuesCollection) {
                criteriaValues.calculateStatisticalProperties();
            }
            calculateICER(cost, effectiveness, intervention1, intervention2);
        }

    }




    public List<EqualCriterion> getCriteria() {
        return criteria;
    }


    public Variable getDecisionVariable() {
        return decisionVariable;
    }


    /**
     * List with one element per series. Each series is a map storing the results for each decision value, by name.
     * Each of these results is CriteriaValues with the results of the criterion for each simulation of the series.
     */
    public List<HashMap<String, CriteriaValues>> getSeriesList() {
        return seriesList;
    }


    public MonteCarloOptions getMonteCarloOptions() {
        return monteCarloOptions;
    }

    /** Whether some criterion has the role of cost and some other that of effectiveness. */
    public boolean hasCostAndEffectiveness() {
        return criteria.stream().anyMatch(criterion -> criterion.getCECriterion() == CECriterion.Cost)
                && criteria.stream().anyMatch(criterion -> criterion.getCECriterion() == CECriterion.Effectiveness);
    }

    /**
     * The results as a probabilistic cost-effectiveness analysis with one sample per series. The cost of an option is
     * the sum of the means of the criteria whose role is cost, each one times its cost-effectiveness scale, and
     * likewise its effectiveness; a criterion with a discount gives its discounted mean.
     */
    public CEPSAResults toCEPSAResults() {
        CEPSAResults.Builder builder = builderOfResults();
        for (HashMap<String, CriteriaValues> series : seriesList) {
            addSample(builder, series, results -> results.getMean(), results -> results.getDiscountedMean());
        }
        return builder.build();
    }

    /**
     * The results of the first series with one sample per individual, whose cost and effectiveness are obtained as in
     * {@link #toCEPSAResults()} from the values of the individual instead of the means.
     */
    public CEPSAResults individualsOfTheFirstSeries() {
        CEPSAResults.Builder builder = builderOfResults();
        HashMap<String, CriteriaValues> series = seriesList.getFirst();
        int numIndividuals = series.values().iterator().next().getSimulationResults(criteria.getFirst()).getValues().length;
        for (int i = 0; i < numIndividuals; i++) {
            int individual = i;
            addSample(builder, series, results -> results.getValue(individual),
                      results -> results.getDiscountedValue(individual));
        }
        return builder.build();
    }

    private CEPSAResults.Builder builderOfResults() {
        return new CEPSAResults.Builder(optionNames(), label(CECriterion.Cost, "Cost"),
                                        label(CECriterion.Effectiveness, "Effectiveness"));
    }

    private List<String> optionNames() {
        return Arrays.stream(decisionVariable.getStates()).map(State::getName).toList();
    }

    /** Adds the cost and the effectiveness of each option in {@code series}, with the given value of each criterion. */
    private void addSample(CEPSAResults.Builder builder, HashMap<String, CriteriaValues> series,
                           ToDoubleFunction<SimulationResults> value,
                           ToDoubleFunction<SimulationResults> discountedValue) {
        List<String> options = optionNames();
        double[] costs = new double[options.size()];
        double[] effectivenesses = new double[options.size()];
        for (int option = 0; option < options.size(); option++) {
            CriteriaValues values = series.get(options.get(option));
            for (EqualCriterion criterion : criteria) {
                SimulationResults results = values.getSimulationResults(criterion);
                double scaled = criterion.getCeScale()
                        * (criterion.getDiscount() > 0 ? discountedValue : value).applyAsDouble(results);
                if (criterion.getCECriterion() == CECriterion.Cost) {
                    costs[option] += scaled;
                } else if (criterion.getCECriterion() == CECriterion.Effectiveness) {
                    effectivenesses[option] += scaled;
                }
            }
        }
        builder.addSample(costs, effectivenesses);
    }

    /** The name of the criterion with {@code role} when it is the only one, {@code general} otherwise. */
    private String label(CECriterion role, String general) {
        List<EqualCriterion> withRole = criteria.stream().filter(criterion -> criterion.getCECriterion() == role)
                                                .toList();
        return withRole.size() == 1 ? withRole.getFirst().getCriterionName() : general;
    }

    /**
     * Calculates the ICER for decision interventions intervention1 and intervention2 for every series of simulations with cost and effectiveness given by the criteria cost and effectiveness.
     * ICER = (cost_intervention2 - cost_intervention1)/(effectiveness_intervention2 - effectiveness_intervention1)
     *
     * @param cost          decision criteria for cost when computing icer
     * @param effectiveness decision criteria for effectiveness when computing icer
     * @param intervention1 decision intervention for control
     * @param intervention2 decision intervention for treatment
     */
    private void calculateICER(EqualCriterion cost, EqualCriterion effectiveness, String intervention1, String intervention2) {

        for (int i = 0; i < monteCarloOptions.getNumSeries(); i++) {
            HashMap<String, CriteriaValues> seriesResult = seriesList.get(i);
            CriteriaValues resultsIntervention1 = seriesResult.get(intervention1);
            CriteriaValues resultsIntervention2 = seriesResult.get(intervention2);
            double costIntervention1 = resultsIntervention1.getSimulationResults(cost).getMean();
            double costIntervention2 = resultsIntervention2.getSimulationResults(cost).getMean();
            double effIntervention1 = resultsIntervention1.getSimulationResults(effectiveness).getMean();
            double effIntervention2 = resultsIntervention2.getSimulationResults(effectiveness).getMean();
            icerSeries[i] = (costIntervention2 - costIntervention1) / (effIntervention2 - effIntervention1);
            double discountedCostIntervention1 = resultsIntervention1.getSimulationResults(cost).getDiscountedMean();
            double discountedCostIntervention2 = resultsIntervention2.getSimulationResults(cost).getDiscountedMean();
            double discountedEffIntervention1 = resultsIntervention1.getSimulationResults(effectiveness).getDiscountedMean();
            double discountedEIntervention2 = resultsIntervention2.getSimulationResults(effectiveness).getDiscountedMean();
            discountedIcerSeries[i] = (discountedCostIntervention2 - discountedCostIntervention1) / (discountedEIntervention2 - discountedEffIntervention1);


        }

    }


    @Override
    public String toString() {
//        String result = "";
//        int i=0;
//        for (HashMap<String, CriteriaValues> series: seriesList){
//            result += "SERIES " + i + "\n";
//            for (Map.Entry<String, CriteriaValues> entry:series.entrySet())
//                result += entry.getKey() + ":\n"+ entry.getValue() ;
//            result += "ICER: " + icerSeries[i] + ". Discounted ICER: " + discountedIcerSeries[i++];
//            result += "\n\n";
//        }

        String result = "";
        int i = 0;
        for (HashMap<String, CriteriaValues> series : seriesList) {
            result += "SERIES;" + i + ";";
            for (Map.Entry<String, CriteriaValues> entry : series.entrySet())
                result += entry.getKey() + ";" + entry.getValue() + ";";
            result += "ICER;" + icerSeries[i] + ";Discounted ICER;" + discountedIcerSeries[i++];
            result += "\n";
        }


        return result;
    }
}
