/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.IndicatorPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The trace of a simulation of events: an event with two utilities, a fee of 5 and a cost of 30, which happens once.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheTraceOfASimulationTest {

    private static final String NAME = "TheTraceOfASimulationTest";

    private final File results = new File(MonteCarloOptions.DESNET_RESULTS_DIRECTORY);
    private final File logs = new File(results, MonteCarloOptions.TEXTUAL_LOG_DIRECTORY);
    private boolean resultsExisted;
    private boolean logsExisted;

    @BeforeEach void lookAtTheFolders() {
        resultsExisted = results.exists();
        logsExisted = logs.exists();
    }

    /** The trace is written where the program writes it: what this test writes there is removed. */
    @AfterEach void leaveTheFoldersAsTheyWere() {
        for (File trace : traces()) {
            trace.delete();
        }
        if (!logsExisted) {
            logs.delete();
        }
        if (!resultsExisted) {
            results.delete();
        }
    }

    @Test void theUtilitiesOfAnEventAreWrittenOnce() throws Exception {
        DESInference inference = new DESInference(network(NAME));
        inference.simulateOneIndividual(inference.decisionVariable.getStates()[0]);
        inference.getDesLogTextWriter().endLog();

        List<String> trace = Files.readAllLines(traces()[0].toPath());

        assertEquals(1, trace.stream().filter(line -> line.contains("Accrue immediate utilities")).count(),
                     String.join("\n", trace));
        assertEquals(List.of("30", "5"), trace.stream().filter(line -> line.contains("\tValue accrued (total)"))
                                              .map(line -> line.replaceAll(".*: ", "")).sorted().toList());
    }

    @Test void aTraceThatCannotBeCreatedIsNamed() {
        Throwable refused = assertThrows(UnrecoverableException.class,
                                         () -> new DESInference(network("no such folder/" + NAME))).getCause();

        assertTrue(refused.getMessage().contains(Path.of("no such folder", NAME) + "-")
                           && refused.getMessage().contains("cannot be created"), refused.getMessage());
    }

    private File[] traces() {
        File[] traces = logs.listFiles((_, name) -> name.startsWith(NAME));
        return traces == null ? new File[0] : traces;
    }

    private static ProbNet network(String name) {
        ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
        network.setName(name);
        Criterion cost = new Criterion("Cost");
        network.setDecisionCriteria(List.of(cost, new Criterion("Effectiveness")));
        network.getInferenceOptions().getTemporalOptions().setHorizon(10);
        network.getInferenceOptions().getMonteCarloOptions().setTextualLog(true);
        Variable checkup = new Variable("Checkup", "no", "yes");
        checkup.setVariableType(VariableType.EVENT);
        Node event = network.addNode(checkup, NodeType.EVENT);
        event.setPotential(new IndicatorPotential(List.of(checkup), PotentialRole.CONDITIONAL_PROBABILITY, 3.2, 1));
        addUtility(network, "Fee", cost, event, 5);
        addUtility(network, "Care", cost, event, 30);
        return network;
    }

    private static void addUtility(ProbNet network, String name, Criterion criterion, Node event, double value) {
        Variable utility = new Variable(name);
        utility.setDecisionCriterion(criterion);
        Node node = network.addNode(utility, NodeType.UTILITY);
        network.addLink(event, node, true);
        node.setPotential(new ExactDistrPotential(List.of(utility), PotentialRole.UNSPECIFIED, new double[]{value}));
    }
}
