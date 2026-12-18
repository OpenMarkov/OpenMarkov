/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.spnb;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The superparent classifier chooses its links with the accuracy computed from the training set of each fold, with
 * the class counts of that set and alpha added once per state of each feature.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class TheSuperParentAccuracyUsesOnlyTheTrainingSetTest {

    @ParameterizedTest(name = "class {0}")
    @CsvSource(delimiter = ';', value = {
            "Bronchitis; [Tuberculosis->Dyspnea, TuberculosisOrCancer->Smoker]",
            "Smoker; [Dyspnea->Tuberculosis, LungCancer->X-ray, Tuberculosis->TuberculosisOrCancer]"})
    void theLinksBetweenFeaturesAreThoseOfTheAccuracyOfEachFold(String classVariable, String links) throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/BN-asia10k.csv",
                                                                           new ArrayList<Variable>());
        LearningManager manager = new LearningManager(database, LearningAlgorithm.class, null, null);
        LearningAlgorithm algorithm = new SuperParentNBDescription().create(manager.getLearnedNet(), database,
                                                                            new SuperParentNBParameters(0.5, false));
        algorithm.setClassVariableName(classVariable);
        manager.init(algorithm);
        manager.learn();

        assertEquals(links, manager.getLearnedNet().getLinks().stream()
                                   .filter(link -> !link.getFrom().getName().equals(classVariable))
                                   .map(link -> link.getFrom().getName() + "->" + link.getTo().getName())
                                   .sorted().toList().toString());
    }
}
