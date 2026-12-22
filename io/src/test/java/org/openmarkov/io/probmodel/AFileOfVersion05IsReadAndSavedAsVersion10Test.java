/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.PurposeType;
import org.openmarkov.core.model.network.modelUncertainty.ExponentialFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.potential.AugmentedProbTablePotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.reader.TablesAFileLeavesOut;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two networks, one of events and a Bayesian one, written by the program that saved files in version 0.5. Each one is
 * read with its numbers and formulas, and saved in version 1.0, from which it is read alike.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AFileOfVersion05IsReadAndSavedAsVersion10Test {

    @TempDir Path folder;

    private static URL file(String name) {
        return AFileOfVersion05IsReadAndSavedAsVersion10Test.class.getClassLoader().getResource("format-0-5/" + name);
    }

    private static ProbNetInfo read(String name) throws Exception {
        return new PGMXReader().read(file(name));
    }

    @ParameterizedTest @ValueSource(strings = { "des-0.5.0.pgmx", "bn-0.5.0.pgmx" })
    void theFileFollowsTheSchema(String name) throws Exception {
        assertEquals(List.of(), FormatManager.getInstance().schemaProblems(file(name)));
    }

    @Test void aTableOfFormulasIsNotATableLeftOut() throws Exception {
        assertEquals(List.of(), TablesAFileLeavesOut.in(file("bn-0.5.0.pgmx")));
    }

    private ProbNet savedAndRead(ProbNetInfo file) throws Exception {
        Path saved = folder.resolve("saved.pgmx");
        assertInstanceOf(PGMXWriter_1_0.class, file.writer());
        file.writer().write(saved.toString(), file.probNet(), List.of());
        assertTrue(Files.readString(saved).contains("formatVersion=\"1.0.0\""));
        return new PGMXReader().read(saved.toUri().toURL()).probNet();
    }

    private static <T extends Potential> T relation(ProbNet network, String node, Class<T> type) {
        return assertInstanceOf(type, network.getNode(node).getPotentials().getFirst());
    }

    private static List<String> formulas(VariableExpression[] formulas) {
        return Arrays.stream(formulas).map(VariableExpression::asStringExpression).toList();
    }

    @Test void aNetworkOfEvents() throws Exception {
        ProbNetInfo file = read("des-0.5.0.pgmx");
        checkNetworkOfEvents(file.probNet());
        checkNetworkOfEvents(savedAndRead(file));
    }

    private static void checkNetworkOfEvents(ProbNet network) throws Exception {
        assertEquals(13, network.getNodes().size());
        assertArrayEquals(new double[] { 0.5, 0.5 }, relation(network, "Sex", TablePotential.class).getValues());
        assertArrayEquals(new double[] { 100, 2000 },
                          relation(network, "CareCost", ExactDistrPotential.class).getValues());
        assertEquals(PurposeType.TERMINAL_EVENT.getName(), network.getNode("Death").getPurpose());
        ProbDensFunction drugCost = relation(network, "Drug cost", ExactDistrPotential.class)
                .getUncertainValues()[0].getProbDensFunction();
        assertEquals(0.02, assertInstanceOf(ExponentialFunction.class, drugCost).getLambda());
        EvidenceCase female = new EvidenceCase();
        female.addFinding(new Finding(network.getVariable("Sex"), 1));
        assertEquals(30, relation(network, "Visit cost", TreeWithExcludedEventsPotential.class)
                .sampleConditionedVariable(new double[] { 0.5 }, female));
    }

    @Test void aBayesianNetworkWithFormulas() throws Exception {
        ProbNetInfo file = read("bn-0.5.0.pgmx");
        checkBayesianNetwork(file.probNet());
        checkBayesianNetwork(savedAndRead(file));
    }

    private static void checkBayesianNetwork(ProbNet network) {
        assertArrayEquals(new double[] { 0.9, 0.1, 0.2, 0.8 }, relation(network, "Y", TablePotential.class).getValues());
        assertArrayEquals(new double[] { 50 }, relation(network, "Age", ExactDistrPotential.class).getValues());
        assertEquals(List.of("{Age} + 20", "5", "70", "{Age}/10"),
                     formulas(relation(network, "Weight", UnivariateDistrPotential.class).getAugmentedProbTable()
                                                                                       .getFunctionValues()));
        assertEquals(List.of("1-{Age}/100", "{Age}/100"),
                     formulas(relation(network, "Z", AugmentedProbTablePotential.class).getAugmentedProbTable()
                                                                                      .getFunctionValues()));
    }
}
