/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.modelUncertainty;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * For the map of two parameters, the sampled network keeps one relation in the node of both, with the two iteration
 * variables, and each configuration of them gives each parameter its point (error 682).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TwoParametersOfTheSameRelationShareOneCopyOfItTest {

    private static final int INTERVALS = 2;

    private final ProbNet net = SensitivityAnalysisFactory.buildIDDecideTestSA();

    private ProbNet sampled(String first, double min1, double max1, String second, double min2, double max2) {
        return SystematicSampling.sampleNetwork(net, SystematicSampling.getUncertainParameter(net, first), min1, max1,
                                                SystematicSampling.getUncertainParameter(net, second), min2, max2,
                                                INTERVALS, "I1", "I2");
    }

    /** The value of {@code table} for the states given after the name of each of its variables; the first varies fastest. */
    private static double valueAt(TablePotential table, ProbNet sampled, Object... statesOfVariables) {
        HashMap<String, Integer> configuration = new HashMap<>();
        for (int i = 0; i < statesOfVariables.length; i += 2) {
            String name = (String) statesOfVariables[i];
            Object state = statesOfVariables[i + 1];
            configuration.put(name, state instanceof Integer index ? index
                    : sampled.getVariable(name).getStateIndex((String) state));
        }
        int index = 0;
        int step = 1;
        for (Variable variable : table.getVariables()) {
            index += configuration.get(variable.getName()) * step;
            step *= variable.getNumStates();
        }
        return table.getValues()[index];
    }

    @Test void sensitivityAndSpecificity() throws Exception {
        ProbNet sampled = sampled("specificity", 0.5, 1.0, "sensitivity", 0.6, 1.0);
        List<Potential> relations = sampled.getNode("Result of test").getPotentials();

        assertEquals(1, relations.size());
        TablePotential table = (TablePotential) relations.getFirst();
        for (int i = 0; i <= INTERVALS; i++) {
            for (int j = 0; j <= INTERVALS; j++) {
                double specificity = 0.5 + 0.25 * i;
                double sensitivity = 0.6 + 0.2 * j;
                assertEquals(specificity, valueAt(table, sampled, "Result of test", "negative", "Do test?", "yes",
                                                  "Disease", "absent", "I1", i, "I2", j), 1e-9);
                assertEquals(1 - specificity, valueAt(table, sampled, "Result of test", "positive", "Do test?", "yes",
                                                      "Disease", "absent", "I1", i, "I2", j), 1e-9);
                assertEquals(sensitivity, valueAt(table, sampled, "Result of test", "positive", "Do test?", "yes",
                                                  "Disease", "present", "I1", i, "I2", j), 1e-9);
                assertEquals(1 - sensitivity, valueAt(table, sampled, "Result of test", "negative", "Do test?", "yes",
                                                      "Disease", "present", "I1", i, "I2", j), 1e-9);
            }
        }
    }

    @Test void twoUtilitiesOfTheSameTable() throws Exception {
        ProbNet sampled = sampled("utility not treated", 8.5, 9.5, "utility treated disease", 7.5, 8.5);
        List<Potential> relations = sampled.getNode("Health state").getPotentials();

        assertEquals(1, relations.size());
        TablePotential table = ((ExactDistrPotential) relations.getFirst()).getTablePotential();
        for (int i = 0; i <= INTERVALS; i++) {
            for (int j = 0; j <= INTERVALS; j++) {
                assertEquals(8.5 + 0.5 * i, valueAt(table, sampled, "Disease", "absent", "Therapy", "yes", "I1", i,
                                                    "I2", j), 1e-9);
                assertEquals(7.5 + 0.5 * j, valueAt(table, sampled, "Disease", "present", "Therapy", "yes", "I1", i,
                                                    "I2", j), 1e-9);
            }
        }
    }
}
