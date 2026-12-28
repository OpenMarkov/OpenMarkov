/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.pc;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.pc.independencetester.CrossEntropyIndependenceTester;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.util.LearningEditProposal;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the interactive learning with PC, the test that the table shows for each link depends only on the network: not on
 * whether «Only positive edits» was ticked before, nor on what was done and undone. «Finish» learns then the same
 * network by all those paths.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class TheTestOfALinkDependsOnlyOnTheNetworkTest {

    private static final String SMALL = "network/HeadToHead2.csv", ASIA = "network/BN-asia10k.csv";

    /** The interactive learning of a database, as the dialog drives it. */
    private static class Learning {

        final LearningManager manager;
        final PCAlgorithm pc;

        Learning(String data) throws Exception {
            CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase(data, new ArrayList<>());
            manager = new LearningManager(database, LearningAlgorithm.class, null, null);
            pc = new PCAlgorithm(net(), database, 0.5, new CrossEntropyIndependenceTester(), 0.05, null);
            manager.init(pc);
            net().getPNESupport().setWithUndo(true);
        }

        ProbNet net() {
            return manager.getLearnedNet();
        }

        /** The rows of the table, up to 50. */
        List<LearningEditProposal> rows(boolean onlyPositive) {
            List<LearningEditProposal> rows = new ArrayList<>();
            LearningEditProposal proposal = pc.getBestEdit(true, onlyPositive);
            while (rows.size() < 50 && proposal != null) {
                rows.add(proposal);
                proposal = pc.getNextEdit(true, onlyPositive);
            }
            return rows;
        }

        List<String> table(boolean onlyPositive) {
            return rows(onlyPositive).stream().map(row -> row.getEdit() + " " + row.getMotivation()).toList();
        }

        /** Applies the first removal of the table, seen with the box ticked or not. Returns false if there is none. */
        boolean applyTheFirstRemoval(boolean onlyPositive) throws Exception {
            LearningEditProposal first = pc.getBestEdit(true, true);
            if (first == null || !(first.getEdit() instanceof RemoveLinkEdit)) {
                return false;
            }
            manager.applyEdit(rows(onlyPositive).getFirst().getEdit());
            return true;
        }

        List<String> finish() throws Exception {
            manager.learnFromTheCurrentState();
            return net().getLinks().stream().map(link -> link.getFrom().getName()
                    + (link.isDirected() ? "->" : "--") + link.getTo().getName()).sorted().toList();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = { SMALL, ASIA })
    void theBoxOnlyHidesRows(String data) throws Exception {
        Learning learning = new Learning(data);
        do {
            List<String> positive = learning.rows(true).stream().filter(row -> row.getEdit() instanceof RemoveLinkEdit)
                                            .map(row -> row.getEdit() + " " + row.getMotivation()).toList();
            List<String> all = learning.table(false);
            assertEquals(positive, all.subList(0, positive.size()));
        } while (learning.applyTheFirstRemoval(true));
    }

    @ParameterizedTest
    @ValueSource(strings = { SMALL, ASIA })
    void withTheBoxTickedOrNot(String data) throws Exception {
        Learning ticked = new Learning(data), unticked = new Learning(data);
        while (ticked.applyTheFirstRemoval(true)) {
            unticked.applyTheFirstRemoval(false);
            assertEquals(ticked.table(false), unticked.table(false));
        }

        assertEquals(ticked.finish(), unticked.finish());
    }

    @ParameterizedTest
    @ValueSource(strings = { SMALL, ASIA })
    void afterUndoingARemoval(String data) throws Exception {
        Learning learning = new Learning(data);
        List<String> before = learning.table(false);
        while (learning.applyTheFirstRemoval(true)) {
            List<String> after = learning.table(false);

            learning.net().getPNESupport().undo();
            assertEquals(before, learning.table(false));
            learning.net().getPNESupport().redo();

            assertEquals(after, learning.table(false));
            before = after;
        }
    }

    /** The table is seen with everything undone, and not again until everything is redone. */
    @ParameterizedTest
    @ValueSource(strings = { SMALL, ASIA })
    void afterUndoingAndRedoingEveryRemoval(String data) throws Exception {
        Learning once = new Learning(data), redone = new Learning(data);
        List<String> atTheStart = redone.table(false);
        int removals = 0;
        while (once.applyTheFirstRemoval(true)) {
            redone.applyTheFirstRemoval(true);
            removals++;
        }

        for (int i = 0; i < removals; i++) {
            redone.net().getPNESupport().undo();
        }
        assertEquals(atTheStart, redone.table(false));
        for (int i = 0; i < removals; i++) {
            redone.net().getPNESupport().redo();
        }

        assertEquals(once.table(false), redone.table(false));
        assertEquals(once.finish(), redone.finish());
    }

    /** A link removed and added again by the user is not offered, but the tests of the others are as at the start. */
    @ParameterizedTest
    @ValueSource(strings = { SMALL, ASIA })
    void afterAddingALinkByHand(String data) throws Exception {
        Learning learning = new Learning(data);
        List<String> expected = new ArrayList<>(learning.table(false));
        RemoveLinkEdit removal = (RemoveLinkEdit) learning.rows(true).getFirst().getEdit();
        Variable from = removal.getVariableFrom(), to = removal.getVariableTo();
        expected.removeFirst();
        learning.applyTheFirstRemoval(true);
        List<String> without = learning.table(false);

        learning.manager.applyEdit(new AddLinkEdit(learning.net(), from, to, true));
        assertEquals(expected.stream().sorted().toList(), learning.table(false).stream().sorted().toList());

        learning.net().getPNESupport().undo();
        assertEquals(without, learning.table(false));
    }
}
