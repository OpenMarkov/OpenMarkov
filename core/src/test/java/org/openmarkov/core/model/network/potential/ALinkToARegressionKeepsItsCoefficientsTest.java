/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * A regression that gains a parent keeps its covariates and coefficients, and the parent comes in as a covariate with
 * coefficient 0, so the relation gives the same values whatever the state of the parent.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ALinkToARegressionKeepsItsCoefficientsTest {

    private static final Variable RISK = new Variable("Risk", "no", "yes");
    private static final Variable SEX = new Variable("Sex", "female", "male");
    private static final Variable UTILITY = new Variable("U");
    private static final Variable PARENT = new Variable("Parent", "absent", "present");

    static {
        RISK.setTimeSlice(1);
    }

    static Stream<GLMPotential> regressions() {
        List<Variable> risk = List.of(RISK, SEX);
        return Stream.of(new WeibullHazardPotential(risk, PotentialRole.CONDITIONAL_PROBABILITY, new double[] {1.5, -2.0, 0.7}, null),
                         new ExponentialHazardPotential(risk, PotentialRole.CONDITIONAL_PROBABILITY, new double[] {-2.0, 0.7}),
                         new ExponentialPotential(List.of(UTILITY, SEX), PotentialRole.UNSPECIFIED,
                                                  new VariableExpression[] {VariableExpression.Common.CONSTANT, SEX.asVariableExpression()},
                                                  new double[] {-2.0, 0.7}));
    }

    @ParameterizedTest @MethodSource("regressions")
    void theParentComesInWithCoefficientZero(GLMPotential regression) throws Exception {
        GLMPotential linked = assertInstanceOf(regression.getClass(), regression.addVariable(PARENT));

        assertAll(() -> assertEquals(append(regression.getVariables(), PARENT), linked.getVariables()),
                  () -> assertEquals(append(covariatesOf(regression), "{Parent}"), covariatesOf(linked)),
                  () -> assertArrayEquals(Arrays.copyOf(regression.getCoefficients(), regression.getCoefficients().length + 1),
                                          linked.getCoefficients()));
        for (int state = 0; state < 2; state++) {
            EvidenceCase withTheParent = new EvidenceCase(List.of(new Finding(SEX, 1), new Finding(PARENT, state)));
            assertArrayEquals(regression.tableProject(new EvidenceCase(List.of(new Finding(SEX, 1))), null).getValues(),
                              linked.tableProject(withTheParent, null).getValues(), 1e-12, "parent in state " + state);
        }
    }

    @Test void theUncertaintyOfTheCoefficientsGainsARowOfZeros() throws Exception {
        WeibullHazardPotential regression = new WeibullHazardPotential(List.of(RISK, SEX), PotentialRole.CONDITIONAL_PROBABILITY,
                                                                       new double[] {1.5, -2.0, 0.7},
                                                                       new double[] {4, 2, 9, 1, 3, 16});

        GLMPotential linked = (GLMPotential) regression.addVariable(PARENT);

        assertAll(() -> assertArrayEquals(new double[] {4, 2, 9, 1, 3, 16, 0, 0, 0, 0}, linked.getCovarianceMatrix()),
                  () -> assertArrayEquals(Arrays.copyOf(regression.getCholeskyDecomposition(), 10),
                                          linked.getCholeskyDecomposition(), 1e-12));
    }

    @Test void twoNewParentsLeaveTheUncertaintyOfTheOtherCoefficients() throws Exception {
        WeibullHazardPotential regression = new WeibullHazardPotential(List.of(RISK, SEX), PotentialRole.CONDITIONAL_PROBABILITY,
                                                                       new double[] {1.5, -2.0, 0.7},
                                                                       new double[] {4, 2, 9, 1, 3, 16});

        GLMPotential linked = (GLMPotential) regression.addVariable(PARENT)
                                                       .addVariable(new Variable("Other parent", "absent", "present")).copy();

        assertArrayEquals(Arrays.copyOf(regression.getCholeskyDecomposition(), 15), linked.getCholeskyDecomposition(), 1e-12);
    }

    @Test void drawingTheLinkKeepsTheCoefficientsAndUndoingItRemovesTheParent() throws Exception {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        net.addNode(SEX, NodeType.CHANCE);
        net.addNode(PARENT, NodeType.CHANCE);
        Node risk = net.addNode(RISK, NodeType.CHANCE);
        net.addLink(SEX, RISK, true);
        WeibullHazardPotential regression = new WeibullHazardPotential(List.of(RISK, SEX), PotentialRole.CONDITIONAL_PROBABILITY,
                                                                       new double[] {1.5, -2.0, 0.7}, null);
        risk.setPotential(regression);
        net.getPNESupport().setWithUndo(true);

        new AddLinkEdit(net, PARENT, RISK, true).executeEdit();

        WeibullHazardPotential linked = assertInstanceOf(WeibullHazardPotential.class, risk.getPotentials().getFirst());
        assertArrayEquals(new double[] {1.5, -2.0, 0.7, 0.0}, linked.getCoefficients());

        net.getPNESupport().undo();

        WeibullHazardPotential undone = assertInstanceOf(WeibullHazardPotential.class,
                                                         net.getNode(RISK).getPotentials().getFirst());
        assertAll(() -> assertEquals(List.of("Risk [1]", "Sex"), undone.getVariables().stream().map(Variable::getName).toList()),
                  () -> assertArrayEquals(new double[] {1.5, -2.0, 0.7}, undone.getCoefficients()));
    }

    private static List<String> covariatesOf(GLMPotential regression) {
        return Arrays.stream(regression.getCovariates()).map(VariableExpression::toString).toList();
    }

    private static <T> List<T> append(List<T> list, T last) {
        return Stream.concat(list.stream(), Stream.of(last)).toList();
    }
}
