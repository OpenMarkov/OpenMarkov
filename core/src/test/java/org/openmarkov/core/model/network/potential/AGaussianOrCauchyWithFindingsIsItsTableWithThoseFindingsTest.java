/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A «Conditional Gaussian» or a «Discretized Cauchy» with any set of findings, on the node or on its parents, gives the
 * same numbers as its whole table restricted to those findings, whatever the order of the parents in its parameters.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AGaussianOrCauchyWithFindingsIsItsTableWithThoseFindingsTest {

    private static final double DELTA = 1e-12;

    private static final Variable X = new Variable("X", "low", "medium", "high");
    private static final Variable P = new Variable("P", "0", "1");
    private static final Variable Q = new Variable("Q", "a", "b", "c");
    private static final Variable R = new Variable("R", "no", "yes");
    private static final List<Variable> VARIABLES = List.of(X, P, Q, R);

    private static final TablePotential FIRST = parameter(0, 0.3);
    private static final TablePotential SECOND = parameter(1, 0.2);

    /** A table over the parents, in the order of the relation, with a different value in each configuration. */
    private static TablePotential parameter(double start, double step) {
        TablePotential table = new TablePotential(List.of(P, Q, R), PotentialRole.CONDITIONAL_PROBABILITY);
        for (int i = 0; i < table.getValues().length; i++) {
            table.getValues()[i] = start + step * i;
        }
        return table;
    }

    private static Potential relation(boolean gaussian, TablePotential first, TablePotential second) {
        if (gaussian) {
            var potential = new ConditionalGaussianPotential(VARIABLES, PotentialRole.CONDITIONAL_PROBABILITY);
            potential.setMean(first);
            potential.setVariance(second);
            return potential;
        }
        var potential = new DiscretizedCauchyPotential(VARIABLES, PotentialRole.CONDITIONAL_PROBABILITY);
        potential.setMedian(first);
        potential.setScale(second);
        return potential;
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void anySetOfFindingsAndAnyOrder(boolean gaussian) throws Exception {
        TablePotential whole = relation(gaussian, FIRST, SECOND).tableProject(new EvidenceCase(), null);

        for (Potential relation : List.of(relation(gaussian, FIRST, SECOND),
                                          relation(gaussian, FIRST.reorder(List.of(R, P, Q)), SECOND),
                                          relation(gaussian, FIRST, SECOND.reorder(List.of(Q, R, P))))) {
            for (EvidenceCase findings : allSetsOfFindings()) {
                TablePotential expected = whole.tableProject(findings, null);
                TablePotential projected = relation.tableProject(findings, null);
                assertEquals(expected.getVariables(), projected.getVariables());
                assertArrayEquals(expected.getValues(), projected.getValues(), DELTA, findings.toString());
            }
        }
    }

    /** Every combination of a state, or no finding, for each variable. */
    private static List<EvidenceCase> allSetsOfFindings() throws Exception {
        List<EvidenceCase> sets = List.of(new EvidenceCase());
        for (Variable variable : VARIABLES) {
            List<EvidenceCase> extended = new ArrayList<>(sets);
            for (EvidenceCase findings : sets) {
                for (int state = 0; state < variable.getNumStates(); state++) {
                    EvidenceCase more = new EvidenceCase(findings);
                    more.addFinding(new Finding(variable, state));
                    extended.add(more);
                }
            }
            sets = extended;
        }
        return sets;
    }
}
