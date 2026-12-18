/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.nbderived.fanb.ForestAugmentedNBDescription;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBDescription;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBParameters;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.util.LearningEditProposal;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * In the interactive learning with KDB and with FAN, no proposal is a link that the network already has, and filling
 * the table twice gives the same proposals; the automatic learning gives the same networks as before.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class TheProposalsOfKDBAndFANAreNewLinksTest {

    private LearningManager manager;

    private LearningAlgorithm open(boolean kdb) throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/BN-asia10k.csv",
                                                                           new ArrayList<Variable>());
        manager = new LearningManager(database, LearningAlgorithm.class, null, null);
        LearningAlgorithm algorithm = kdb
                ? new KDBDescription().create(manager.getLearnedNet(), database, new KDBParameters(0.5, 1))
                : new ForestAugmentedNBDescription().create(manager.getLearnedNet(), database, new AlphaParameters(0.5));
        algorithm.setClassVariableName("Bronchitis");
        manager.init(algorithm);
        return algorithm;
    }

    /** What the dialog shows: the best proposal and the next ones, up to 50. */
    private static List<LearningEditProposal> table(LearningAlgorithm algorithm) {
        List<LearningEditProposal> table = new ArrayList<>();
        LearningEditProposal proposal = algorithm.getBestEdit(true, true);
        while (table.size() < 50 && proposal != null) {
            table.add(proposal);
            proposal = algorithm.getNextEdit(true, true);
        }
        return table;
    }

    private static String links(ProbNet net) {
        return net.getLinks().stream().map(link -> link.getFrom().getName() + "->" + link.getTo().getName())
                  .sorted().toList().toString();
    }

    @ParameterizedTest(name = "KDB {0}")
    @CsvSource(delimiter = ';', value = {
            "true; [Bronchitis->Dyspnea, Bronchitis->LungCancer, Bronchitis->Smoker, Bronchitis->Tuberculosis, "
            + "Bronchitis->TuberculosisOrCancer, Bronchitis->VisitToAsia, Bronchitis->X-ray, Dyspnea->Smoker, "
            + "Dyspnea->TuberculosisOrCancer, Dyspnea->VisitToAsia, TuberculosisOrCancer->LungCancer, "
            + "TuberculosisOrCancer->Tuberculosis, TuberculosisOrCancer->X-ray]",
            "false; [Bronchitis->Dyspnea, Bronchitis->LungCancer, Bronchitis->Smoker, Bronchitis->Tuberculosis, "
            + "Bronchitis->TuberculosisOrCancer, Bronchitis->VisitToAsia, Bronchitis->X-ray, "
            + "TuberculosisOrCancer->LungCancer, TuberculosisOrCancer->X-ray]"})
    void theProposalsAreNewLinks(boolean kdb, String automatic) throws Exception {
        LearningAlgorithm algorithm = open(kdb);
        List<LearningEditProposal> first = table(algorithm);
        List<LearningEditProposal> second = table(algorithm);
        assertFalse(first.isEmpty());
        ProbNet net = manager.getLearnedNet();
        for (LearningEditProposal proposal : first) {
            BaseLinkEdit edit = (BaseLinkEdit) proposal.getEdit();
            assertNull(net.getLink(net.getNode(edit.getVariableFrom()), net.getNode(edit.getVariableTo()), true),
                       proposal.toString());
        }
        assertEquals(first.toString(), second.toString());

        open(kdb);
        manager.learn();
        assertEquals(automatic, links(manager.getLearnedNet()));
    }
}
