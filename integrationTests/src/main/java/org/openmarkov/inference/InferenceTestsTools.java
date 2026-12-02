package org.openmarkov.inference;

import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.tasks.CEAnalysis;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEOptimalIntervention;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VETemporalEvolution;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;


/**
 * Checks for the integration tests that the inference tasks of variable elimination run on a network and give a
 * result. A missing result throws {@link NullPointerException}.
 */
public class InferenceTestsTools {
    
    /** Does {@link #testResolveNetwork(ProbNet, EvidenceCase, boolean)} with the optimal intervention checked. */
    public static void testResolveNetwork(ProbNet probNet, EvidenceCase evidenceCase)
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        testResolveNetwork(probNet, evidenceCase, true);
    }
    
    /**
     * Evaluates {@code probNet}, with {@code evidenceCase} as pre-resolution evidence if it is not {@code null}, and,
     * when {@code checkStrategyTree} is {@code true} and the network has decision nodes, checks that its optimal
     * intervention is computed.
     */
    public static void testResolveNetwork(ProbNet probNet, EvidenceCase evidenceCase, boolean checkStrategyTree)
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        VEEvaluation veEvaluation;
        if (evidenceCase != null) {
            veEvaluation = new VEEvaluation(probNet);
            veEvaluation.setPreResolutionEvidence(evidenceCase);
        } else {
            veEvaluation = new VEEvaluation(probNet);
        }
        double meu = veEvaluation.getUtility().getFirstValue();
        
        if (checkStrategyTree && thereAreDecisionNodes(probNet)) {
            VEOptimalIntervention veOptimalStrategy = new VEOptimalIntervention(probNet, evidenceCase);
            assertNotNull(veOptimalStrategy.getOptimalIntervention());
        }
    }
    
    private static void assertNotNull(Object object) {
        Objects.requireNonNull(object);
    }
    
    /**
     * Runs a propagation in {@code probNet}, with {@code evidenceCase} as pre-resolution evidence and with the optimal
     * policies when it is not a Bayesian network, and checks that every variable of the network that is not numeric
     * has a posterior probability.
     *
     * @param variables the variables of interest of the propagation
     */
    public static void testPropagateNetwork(ProbNet probNet, List<Variable> variables, EvidenceCase evidenceCase)
            throws IncompatibleEvidenceException, ConstraintViolatedException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, CannotNormalizePotentialException {
        VEPropagation vePropagation;
        if (!probNet.getNetworkType().equals(BayesianNetworkType.getUniqueInstance())) {
            VEEvaluation veEvaluation = new VEEvaluation(probNet);
            vePropagation = new VEPropagation(probNet, veEvaluation.getOptimalPolicies());
        } else {
            vePropagation = new VEPropagation(probNet);
        }
        
        
        vePropagation.setVariablesOfInterest(variables);
        vePropagation.setPreResolutionEvidence(evidenceCase);
        HashMap<Variable, TablePotential> posteriorValues = vePropagation.getPosteriorValues();
        for (Variable variable : probNet.getVariables()) {
            if (variable.getVariableType() != VariableType.NUMERIC) {
                assertNotNull(posteriorValues.get(variable));
            }
        }
    }
    
    /**
     * Runs the checks that apply to the type of {@code probNet}: propagation for a Bayesian network; evaluation and
     * propagation for an influence diagram or a Markov influence diagram, plus the cost-effectiveness analyses when
     * the network has a cost criterion and an effectiveness criterion; and temporal evolution for a Markov influence
     * diagram that allows temporal variables. Other network types are not checked.
     * <p>
     * The cost-effectiveness analyses add to {@code preResolutionEvidence} a finding in the first state of each
     * informational predecessor of each decision.
     *
     * @param numSimulations    the number of simulations of the probabilistic sensitivity analysis
     * @param useMultithreading whether the probabilistic sensitivity analysis runs its simulations in several threads
     */
    public static void testBasicInference(ProbNet probNet, EvidenceCase preResolutionEvidence, int numSimulations,
                                          boolean useMultithreading) throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException, CannotNormalizePotentialException {
        if (probNet.getNetworkType().equals(BayesianNetworkType.getUniqueInstance())) {
            testPropagateNetwork(probNet, probNet.getVariables(), preResolutionEvidence);
            
        } else if (probNet.getNetworkType().equals(InfluenceDiagramType.getUniqueInstance())) {
            testResolutionAndPropagation(probNet, preResolutionEvidence);
            if (hasCostEffectiveness(probNet)) {
                testCEADecisionNetwork(probNet, preResolutionEvidence);
                testCEAGlobalNetwork(probNet, preResolutionEvidence);
                testCEPSANetwork(probNet, preResolutionEvidence, numSimulations, useMultithreading);
            }
        } else if (probNet.getNetworkType().equals(MIDType.getUniqueInstance())) {
            testResolutionAndPropagation(probNet, preResolutionEvidence);
            if (hasCostEffectiveness(probNet)) {
                testCEADecisionNetwork(probNet, preResolutionEvidence);
                testCEAGlobalNetwork(probNet, preResolutionEvidence);
                testCEPSANetwork(probNet, preResolutionEvidence, numSimulations, useMultithreading);
            }
            if (!probNet.hasConstraintOfClass(OnlyAtemporalVariables.class)) {
                testTemporalEvolutionNetwork(probNet, preResolutionEvidence);
            }
        }
    }
    
    private static void testResolutionAndPropagation(ProbNet probNet, EvidenceCase preResolutionEvidence)
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException, CannotNormalizePotentialException {
        testResolveNetwork(probNet, preResolutionEvidence);
        
        // TODO - Check propagate errors
        testPropagateNetwork(probNet, probNet.getVariables(), preResolutionEvidence);
    }
    
    private static boolean thereAreDecisionNodes(ProbNet network) {
        return !network.getNodes(NodeType.DECISION).isEmpty();
    }
    
    private static void testTemporalEvolutionNetwork(ProbNet probNet, EvidenceCase evidenceCase)
            throws IncompatibleEvidenceException, ConstraintViolatedException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, CannotNormalizePotentialException {
        HashMap<String, Variable> filteredTemporalVariables = new HashMap<>();
        for (Variable variable : probNet.getVariables()) {
            if (variable.isTemporal()) {
                if (variable.getVariableType() != VariableType.NUMERIC) {
                    Variable oldVariable = filteredTemporalVariables.get(variable.getBaseName());
                    if (oldVariable != null) {
                        if (variable.getTimeSlice() < oldVariable.getTimeSlice()) {
                            filteredTemporalVariables.remove(oldVariable);
                            filteredTemporalVariables.put(variable.getBaseName(), variable);
                        }
                    } else {
                        filteredTemporalVariables.put(variable.getBaseName(), variable);
                    }
                } else {
                    if (probNet.getNode(variable).getNodeType() == NodeType.UTILITY) {
                        Variable oldVariable = filteredTemporalVariables.get(variable.getBaseName());
                        if (oldVariable != null) {
                            if (variable.getTimeSlice() < oldVariable.getTimeSlice()) {
                                filteredTemporalVariables.remove(oldVariable);
                                filteredTemporalVariables.put(variable.getBaseName(), variable);
                            }
                        } else {
                            filteredTemporalVariables.put(variable.getBaseName(), variable);
                        }
                    }
                }
            }
        }
        
        for (Variable variable : filteredTemporalVariables.values()) {
            
            VETemporalEvolution veTemporalEvolution = new VETemporalEvolution(probNet, variable);
            veTemporalEvolution.setPreResolutionEvidence(evidenceCase);
            ProbNet expandedNetwork = veTemporalEvolution.getExpandedNetwork();
            assertNotNull(veTemporalEvolution.getTemporalEvolution());
            for (int i = variable.getTimeSlice();
                 i < expandedNetwork.getInferenceOptions().getTemporalOptions().getHorizon(); i++) {
                Variable variableInSlicei = expandedNetwork.getVariable(variable.getBaseName(), i);
                assertNotNull(veTemporalEvolution.getTemporalEvolution().get(variableInSlicei));
                
            }
        }
    }
    
    
    private static void testCEADecisionNetwork(ProbNet probNet, EvidenceCase evidenceCase)
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        List<Variable> decisionVariables = probNet.getVariables(NodeType.DECISION);
        
        for (Variable decisionVariable : decisionVariables) {
            List<Variable> informationalPredecesors = ProbNetOperations
                    .getInformationalPredecessors(probNet, decisionVariable);
            informationalPredecesors.remove(decisionVariable);
            
            for (Variable informationalPredecesor : informationalPredecesors) {
                // Set the first state as an evidence
                Finding finding = new Finding(informationalPredecesor, informationalPredecesor.getStates()[0]);
                evidenceCase.addFinding(finding);
            }
            CEAnalysis veceaDecision = new VECEAnalysis(probNet);
            veceaDecision.setPreResolutionEvidence(evidenceCase);
            veceaDecision.setDecisionVariable(decisionVariable);
            assertNotNull(veceaDecision.getUtility());
        }
    }
    
    private static boolean hasCostEffectiveness(ProbNet probNet) {
        
        boolean hasCost = false;
        boolean hasEffectiveness = false;
        
        for (Criterion criterion : probNet.getDecisionCriteria()) {
            if (criterion.getCECriterion() == Criterion.CECriterion.Cost) {
                hasCost = true;
            } else if (criterion.getCECriterion() == Criterion.CECriterion.Effectiveness) {
                hasEffectiveness = true;
            }
        }
        
        return hasCost && hasEffectiveness;
    }
    
    
    private static void testCEAGlobalNetwork(ProbNet probNet, EvidenceCase evidenceCase)
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        CEAnalysis veceaGlobal = new VECEAnalysis(probNet);
        veceaGlobal.setPreResolutionEvidence(evidenceCase);
        assertNotNull(veceaGlobal.getUtility());
    }
    
    
    private static void testCEPSANetwork(ProbNet probNet, EvidenceCase evidenceCase, int numSimulations,
                                         boolean useMultithreading) throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        List<Variable> decisionVariables = probNet.getVariables(NodeType.DECISION);
        
        for (Variable decisionVariable : decisionVariables) {
            List<Variable> informationalPredecesors = ProbNetOperations
                    .getInformationalPredecessors(probNet, decisionVariable);
            informationalPredecesors.remove(decisionVariable);
            
            for (Variable informationalPredecesor : informationalPredecesors) {
                // Set the first state as an evidence
                Finding finding = new Finding(informationalPredecesor, informationalPredecesor.getStates()[0]);
                evidenceCase.addFinding(finding);
            }
            VECEPSA vecepsa = new VECEPSA(probNet);
            vecepsa.setPreResolutionEvidence(evidenceCase);
            vecepsa.setDecisionVariable(decisionVariable);
            vecepsa.setNumSimulations(numSimulations);
            vecepsa.setUseMultithreading(useMultithreading);
            assertNotNull(vecepsa.getCEPPotentials());
        }
    }
    
    
}
