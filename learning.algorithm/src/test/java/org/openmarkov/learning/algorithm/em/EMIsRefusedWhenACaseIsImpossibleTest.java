/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.em;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.exception.CasesWithZeroProbabilityException;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * EM is refused, before learning, when the model network gives probability zero to some case of the database, and the
 * message says which relation does it.
 *
 * @author Manuel Arias
 */
class EMIsRefusedWhenACaseIsImpossibleTest {

    private static final ModelNetUse START_FROM_IT = new ModelNetUse(true, true, true, false, false, false);

    private final ProbNet model = new ProbNet();

    private Variable addNode(String name, List<Variable> parents, double... values) {
        Variable variable = new Variable(name, "no", "yes");
        model.addNode(variable, NodeType.CHANCE);
        parents.forEach(parent -> model.addLink(parent, variable, true));
        List<Variable> variables = new ArrayList<>(List.of(variable));
        variables.addAll(parents);
        model.getNode(variable).setPotential(
                new TablePotential(variables, PotentialRole.CONDITIONAL_PROBABILITY, values));
        return variable;
    }

    /** Prepares EM as the learning window does before opening the learned network. */
    private void prepare(List<String> columns, int[]... cases) throws Exception {
        CaseDatabase database = new CaseDatabase(
                columns.stream().map(name -> new Variable(name, "no", "yes", "?")).toList(), cases);
        LearningManager manager = new LearningManager(database, EMAlgorithm.class, model, START_FROM_IT);
        manager.init(new EMAlgorithm(manager.getLearnedNet(), database, 0.5));
    }

    private String reasons(List<String> columns, int[]... cases) {
        return assertThrows(CasesWithZeroProbabilityException.class, () -> prepare(columns, cases)).reasons;
    }

    /** A new OR / MAX relation has links of probability 1 and a leak of 0. */
    @Test void aNewCanonicalModelIsRefusedNamingItsLeakAndItsLinks() {
        Variable a = addNode("A", List.of(), 0.5, 0.5);
        Variable b = addNode("B", List.of(), 0.5, 0.5);
        Variable y = addNode("Y", List.of(a, b), 1, 0, 1, 0, 1, 0, 1, 0);
        model.getNode(y).setPotential(new MaxPotential(List.of(y, a, b)));

        assertEquals("Y = yes when A = no, B = no, because of its leak (2 cases)\nY = no when A = yes, B = no (1 case)",
                reasons(List.of("A", "B", "Y"), new int[][] {{0, 0, 0}, {0, 0, 1}, {1, 0, 0}, {0, 0, 1}, {1, 1, 1}}));
    }

    @Test void theMessageSaysWhatToDo() {
        addNode("A", List.of(), 1, 0);

        CasesWithZeroProbabilityException refusal = assertThrows(CasesWithZeroProbabilityException.class,
                () -> prepare(List.of("A"), new int[] {1}));

        assertThat(refusal.getExceptionMessage()).contains("A = yes (1 case)", "Change those zeros in the model network");
    }

    /** Only the parents with a value are named. */
    @Test void aMissingValueIsNotNamed() {
        Variable a = addNode("A", List.of(), 0.5, 0.5);
        Variable b = addNode("B", List.of(), 0.5, 0.5);
        addNode("Y", List.of(a, b), 1, 0, 0.5, 0.5, 1, 0, 0.5, 0.5);

        assertEquals("Y = yes when A = no (1 case)",
                reasons(List.of("A", "B", "Y"), new int[][] {{0, 2, 1}, {1, 2, 1}}));
    }

    /** A and C always have the state of H, which is not in the database: none of the two relations is the reason alone. */
    @Test void aZeroOfSeveralRelationsTogetherNamesTheCase() {
        Variable h = addNode("H", List.of(), 0.5, 0.5);
        addNode("A", List.of(h), 1, 0, 0, 1);
        addNode("C", List.of(h), 1, 0, 0, 1);

        assertEquals("A = yes, C = no, all together (1 case)",
                reasons(List.of("C", "A"), new int[][] {{0, 0}, {1, 1}, {0, 1}}));
    }

    @Test void theZerosThatNoCaseContradictsAreAccepted() {
        Variable a = addNode("A", List.of(), 0.5, 0.5);
        addNode("Y", List.of(a), 1, 0, 0.5, 0.5);

        assertDoesNotThrow(() -> prepare(List.of("A", "Y"), new int[][] {{0, 0}, {1, 0}, {1, 1}, {0, 2}, {2, 1}}));
    }
}
