/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Before simulating, each value of the file of data is checked against its node: it must be one of its states or, if
 * the node is numeric, a finite number. A column that names no node of the network is not looked at.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AValueOfTheFileOfDataFitsItsNodeTest {

    @TempDir Path folder;
    private ProbNet probNet;

    /** «Sex», with the states «male» and «female», and «Age», numeric, are the chance nodes. */
    @BeforeEach void aNetworkWithTwoNodesWithoutEvents() {
        probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        Criterion cost = new Criterion("Cost");
        Criterion effectiveness = new Criterion("Effectiveness");
        probNet.setDecisionCriteria(List.of(cost, effectiveness));
        probNet.getInferenceOptions().getTemporalOptions().setHorizon(10);
        Variable sex = new Variable("Sex", "male", "female");
        probNet.addNode(sex, NodeType.CHANCE)
               .setPotential(new TablePotential(List.of(sex), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.5, 0.5}));
        Variable age = new Variable("Age");
        probNet.addNode(age, NodeType.CHANCE)
               .setPotential(new ExactDistrPotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{50}));
        Variable care = new Variable("Care");
        care.setDecisionCriterion(cost);
        Node careNode = probNet.addNode(care, NodeType.UTILITY);
        careNode.setPotential(new ExactDistrPotential(List.of(care), PotentialRole.UNSPECIFIED, new double[]{10}));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "Sex,Age|male,50|woman,61;      has «woman» in line 3, which is not a state of «Sex»",
            "Sex,Age|male,50||female,old;   has «old» in line 4, which is not a number, for «Age»",
            "Sex,Age|male,NaN;              has «NaN» in line 2, which is not a number, for «Age»"})
    void aValueThatDoesNotFitIsRefused(String text, String reason) throws Exception {
        Path file = theDataAre(text);

        Throwable refused = assertThrows(UnrecoverableException.class, () -> new DESInference(probNet)).getCause();

        assertInstanceOf(InvalidArgumentException.class, refused);
        assertTrue(refused.getMessage().contains(file.toString()) && refused.getMessage().contains(reason),
                   refused.getMessage());
    }

    @Test void theOtherValuesAreTaken() throws Exception {
        theDataAre("Sex,City,Age|male,Madrid,50|female,Lugo,61.5");

        assertDoesNotThrow(() -> new DESInference(probNet));
    }

    private Path theDataAre(String text) throws Exception {
        Path file = Files.writeString(folder.resolve("data.csv"), text.replace('|', '\n'));
        probNet.getInferenceOptions().getMonteCarloOptions().setInputFilePath(file);
        return file;
    }
}
