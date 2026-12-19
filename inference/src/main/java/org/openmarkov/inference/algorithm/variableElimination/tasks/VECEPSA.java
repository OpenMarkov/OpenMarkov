/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.inference.tasks.CEAnalysis;
import org.openmarkov.core.inference.tasks.CE_PSA;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DistributionsOfAColumn;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.modelUncertainty.XORShiftRandom;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Probabilistic sensitivity analysis of a cost-effectiveness analysis by variable elimination: it samples the
 * uncertain parameters of the network as many times as asked and makes a {@link VECEAnalysis} of each sample.
 *
 * @author jperez-martin
 */
public class VECEPSA extends VariableElimination implements CE_PSA {

    private Collection<GTablePotential> ceaResults;

    private int progress;

    private boolean useMultithreading;

    private int numSimulations;
    
    private Variable decisionVariable;
    
    private Long seed;
    
    /**
     * @param network a symmetric network having at least two criteria (and usually decisions and utility nodes)
     */
    public VECEPSA(ProbNet network) throws NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        super(network);
        DistributionsOfAColumn.mustGoTogetherIn(network);
    }
    
    private void resolve()
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        List<GTablePotential> results = new ArrayList<>();
        progress = 0;
        getProgress().start(InferenceProgress.Stage.SIMULATIONS);
        Random randomGenerator = new XORShiftRandom();
        if (seed != null) {
            randomGenerator.setSeed(seed);
        }
        if (useMultithreading) {
            try (ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())) {
                List<Future<GTablePotential>> list = new ArrayList<>();
                for (int i = 0; i < numSimulations; ++i) {
                    Random ofTheSimulation = new XORShiftRandom();
                    ofTheSimulation.setSeed(randomGenerator.nextLong());
                    Simulation simulation = new Simulation(probNet, ofTheSimulation);
                    list.add(executor.submit(simulation));
                }
                try {
                    int simulationIndex = 0;
                    for (Future<GTablePotential> result : list) {
                        results.add(resultOf(result));
                        progress = simulationIndex * 100 / numSimulations;
                        simulationIndex++;
                        getProgress().advanceTo((double) simulationIndex / numSimulations);
                        getProgress().checkNotStopped();
                    }
                } finally {
                    // After a failure or a stop, the simulations left are not made
                    executor.shutdownNow();
                }
            }
        } else {
            for (int i = 0; i < numSimulations; ++i) {
                sampleNetworkPotentials(probNet, randomGenerator);
                CEAnalysis veEvaluation = new VECEAnalysis(probNet);
                veEvaluation.setPreResolutionEvidence(getPreResolutionEvidence());
                veEvaluation.setDecisionVariable(this.decisionVariable);
                results.add(veEvaluation.getUtility());
                progress = i * 100 / numSimulations;
                getProgress().advanceTo((i + 1.0) / numSimulations);
                getProgress().checkNotStopped();
            }
        }
        this.ceaResults = results;
        progress = 100;
    }
    
    /** Waits for the result of a simulation; if the simulation failed, throws its exception. */
    private static GTablePotential resultOf(Future<GTablePotential> simulation)
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        try {
            return simulation.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InferenceStoppedException();
        } catch (ExecutionException e) {
            switch (e.getCause()) {
                case NonProjectablePotentialException failure -> throw failure;
                case IncompatibleEvidenceException failure -> throw failure;
                case NotEvaluableNetworkException.NotApplicableNetwork failure -> throw failure;
                case ConstraintViolatedException failure -> throw failure;
                case RuntimeException failure -> throw failure;
                case Error failure -> throw failure;
                case null, default -> throw new UnreachableException(e);
            }
        }
    }
    
    public void setUseMultithreading(boolean useMultithreading) {
        this.useMultithreading = useMultithreading;
    }
    
    public void setNumSimulations(int numSimulations) {
        this.numSimulations = numSimulations;
    }
    
    /** @param seed the seed of the random numbers, to get the same analysis again; null, a different one each time */
    public void setSeed(Long seed) {
        this.seed = seed;
    }
    
    private static void sampleNetworkPotentials(ProbNet probNet, Random randomGenerator) {
        for (Node node : probNet.getNodes()) {
            List<Potential> sampledPotentials = new ArrayList<>();
            for (Potential potential : node.getPotentials()) {
                sampledPotentials.add(potential.sample(randomGenerator));
            }
            node.setPotentials(sampledPotentials);
        }
        
    }
    
    @Override public Collection<GTablePotential> getCEPPotentials()
            throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
        if (ceaResults == null) {
            resolve();
        }
        return ceaResults;
    }
    
    @Override public void setDecisionVariable(Variable decisionSelected) {
        this.decisionVariable = decisionSelected;
    }
    
    /** One simulation of the analysis, on its own copy of the network so that it can run alongside the others. */
    private class Simulation implements Callable<GTablePotential> {
        
        final ProbNet probNet;
        
        final Random randomGenerator;
        
        Simulation(ProbNet probNet, Random randomGenerator) {
            super();
            this.probNet = probNet;
            this.randomGenerator = randomGenerator;
        }
        
        @Override
        public GTablePotential call() throws IncompatibleEvidenceException, NonProjectablePotentialException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
            ProbNet sampled = probNet.copy();
            sampleNetworkPotentials(sampled, randomGenerator);
            CEAnalysis veEvaluation = new VECEAnalysis(sampled);
            veEvaluation.setPreResolutionEvidence(getPreResolutionEvidence());
            veEvaluation.setDecisionVariable(decisionVariable);
            return veEvaluation.getUtility();
        }
    }
    
}
