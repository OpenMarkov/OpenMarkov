/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.inference;

import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Cost and effectiveness of each option of a decision in each sample of a probabilistic cost-effectiveness analysis,
 * whatever process computed them.
 *
 * @author Manuel Arias
 */
public final class CEPSAResults {

    private final List<String> optionNames;

    private final String costLabel;

    private final String effectivenessLabel;

    /** For each sample, the CEP of each option. */
    private final List<CEP[]> samples;

    private CEPSAResults(Builder builder) {
        this.optionNames = builder.optionNames;
        this.costLabel = builder.costLabel;
        this.effectivenessLabel = builder.effectivenessLabel;
        this.samples = List.copyOf(builder.samples);
    }

    /**
     * The results of a probabilistic analysis by variable elimination: each potential, one per sample, holds the CEP
     * of each option of {@code decision}, in the order of its states.
     *
     * @throws IllegalArgumentException if a potential does not hold one CEP per option
     */
    public static CEPSAResults fromPotentials(Variable decision,
                                              @SuppressWarnings("rawtypes") Collection<? extends GTablePotential> potentials) {
        List<String> names = Arrays.stream(decision.getStates()).map(State::getName).toList();
        Builder builder = new Builder(names, "Cost", "Effectiveness");
        for (GTablePotential<?> potential : potentials) {
            builder.addSample(potential.elementTable.stream().map(CEP.class::cast).toArray(CEP[]::new));
        }
        return builder.build();
    }

    public int getNumSamples() {
        return samples.size();
    }

    public int getNumOptions() {
        return optionNames.size();
    }

    public List<String> getOptionNames() {
        return optionNames;
    }

    public String getCostLabel() {
        return costLabel;
    }

    public String getEffectivenessLabel() {
        return effectivenessLabel;
    }

    public CEP get(int sample, int option) {
        return samples.get(sample)[option];
    }

    /** Whether the option is possible with the findings in some sample. */
    public boolean isPossible(int option) {
        return samples.isEmpty() || samples.stream().anyMatch(sample -> !sample[option].isZero());
    }

    /** Whether the cost or the effectiveness of some possible option changes with the willingness to pay. */
    public boolean dependsOnWillingnessToPay() {
        return samples.stream().flatMap(Arrays::stream).anyMatch(cep -> !cep.isZero() && cep.getNumIntervals() != 1);
    }

    /**
     * For each option, the fraction of the samples in which it has the greatest net monetary benefit at {@code wtp}
     * among the options that {@code shown} marks and are possible in the sample; 0 for the others. A tie goes to the
     * first option.
     */
    public double[] probabilityOfBeingCostEffective(double wtp, boolean[] shown) {
        double[] wins = new double[getNumOptions()];
        for (CEP[] sample : samples) {
            int best = -1;
            double greatestBenefit = Double.NEGATIVE_INFINITY;
            for (int option = 0; option < sample.length; option++) {
                if (shown[option] && !sample[option].isZero()) {
                    double benefit = sample[option].getNetMonetaryBenefit(wtp);
                    if (benefit > greatestBenefit) {
                        greatestBenefit = benefit;
                        best = option;
                    }
                }
            }
            if (best != -1) {
                wins[best]++;
            }
        }
        if (!samples.isEmpty()) {
            for (int option = 0; option < wins.length; option++) {
                wins[option] /= samples.size();
            }
        }
        return wins;
    }

    /** Collects the samples of the results one by one. */
    public static final class Builder {

        private final List<String> optionNames;

        private final String costLabel;

        private final String effectivenessLabel;

        private final List<CEP[]> samples = new ArrayList<>();

        /** @param optionNames the options of the decision, in the order in which each sample gives their values */
        public Builder(List<String> optionNames, String costLabel, String effectivenessLabel) {
            this.optionNames = List.copyOf(optionNames);
            this.costLabel = costLabel;
            this.effectivenessLabel = effectivenessLabel;
        }

        /** @throws IllegalArgumentException if there is not one CEP per option */
        public Builder addSample(CEP[] oneCEPPerOption) {
            requireOnePerOption(oneCEPPerOption.length);
            samples.add(oneCEPPerOption.clone());
            return this;
        }

        /**
         * Adds a sample whose costs and effectivenesses, one per option, do not depend on the willingness to pay.
         *
         * @throws IllegalArgumentException if there is not one cost and one effectiveness per option
         */
        public Builder addSample(double[] costs, double[] effectivenesses) {
            requireOnePerOption(costs.length);
            requireOnePerOption(effectivenesses.length);
            CEP[] ceps = new CEP[costs.length];
            for (int option = 0; option < ceps.length; option++) {
                ceps[option] = new CEP.CEPBuilder().build(null, costs[option], effectivenesses[option]);
            }
            samples.add(ceps);
            return this;
        }

        public CEPSAResults build() {
            return new CEPSAResults(this);
        }

        private void requireOnePerOption(int values) {
            if (values != optionNames.size()) {
                throw new IllegalArgumentException(
                        values + " values for the " + optionNames.size() + " options " + optionNames);
            }
        }
    }
}
