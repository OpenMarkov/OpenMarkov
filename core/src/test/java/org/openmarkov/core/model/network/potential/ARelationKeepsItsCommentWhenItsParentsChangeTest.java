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
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.ExactFunction;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A relation whose node gains a parent, or whose parents are put in another order, keeps its comment, its criterion
 * and its properties.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ARelationKeepsItsCommentWhenItsParentsChangeTest {

    private static final PotentialRole ROLE = PotentialRole.CONDITIONAL_PROBABILITY;

    private final Variable y = new Variable("Y");
    private final Variable x = new Variable("X", "x0", "x1");
    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable b = new Variable("B", "b0", "b1");
    private final Variable number = new Variable("Number");

    private Potential markedRelation(String relationClass) {
        Potential relation = switch (relationClass) {
            case "Uniform" -> new UniformPotential(List.of(x, a), ROLE);
            case "Binomial" -> new BinomialPotential(new ArrayList<>(List.of(x, number, a)), ROLE);
            case "Product" -> new ProductPotential(List.of(y, number), ROLE);
            case "Same as previous" -> new SameAsPrevious(new ArrayList<>(List.of(x, a)));
            case "Cycle length shift" -> new CycleLengthShift(List.of(x, a), new CycleLength(CycleLength.Unit.YEAR, 1));
            case "Table" -> new TablePotential(List.of(x, a, b), ROLE);
            case "Exact" -> new ExactDistrPotential(new ArrayList<>(List.of(y, a, b)), ROLE);
            case "Univariate" -> new UnivariateDistrPotential(new ArrayList<>(List.of(y, a, b)), ExactFunction.class, ROLE);
            case "Augmented table" -> new AugmentedProbTablePotential(new ArrayList<>(List.of(x, a, b)), ROLE);
            case "Function" -> new FunctionPotential(List.of(y, number), ROLE, new VariableExpression(List.of(number), "{Number}*2"));
            case "Linear combination" -> linearCombination();
            default -> throw new IllegalArgumentException(relationClass);
        };
        relation.setComment("a comment");
        relation.setCriterion(new Criterion("cost"));
        relation.properties.put("key", "value");
        return relation;
    }

    private LinearCombinationPotential linearCombination() {
        LinearCombinationPotential relation = new LinearCombinationPotential(List.of(y, number), ROLE,
                new VariableExpression[]{VariableExpression.Common.CONSTANT, number.asVariableExpression()},
                new double[]{3, 2});
        relation.setCovarianceMatrix(new double[]{4, 1, 9});
        return relation;
    }

    private static void assertMarked(Potential relation) {
        assertEquals("a comment", relation.getComment());
        assertEquals("cost", relation.getCriterion().getCriterionName());
        assertEquals(Map.of("key", "value"), relation.properties);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Uniform", "Binomial", "Product", "Same as previous", "Cycle length shift", "Table", "Exact",
                            "Univariate", "Augmented table", "Function", "Linear combination"})
    void whenItsNodeGainsAParent(String relationClass) {
        Variable newParent = new Variable("New", "n0", "n1");

        Potential relation = markedRelation(relationClass).addVariable(newParent);

        assertEquals(newParent, relation.getVariables().getLast());
        assertMarked(relation);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Exact", "Univariate", "Augmented table"})
    void whenItsParentsArePutInAnotherOrder(String relationClass) {
        Potential relation = markedRelation(relationClass);
        List<Variable> newOrder = relationClass.equals("Exact") ? List.of(b, a)
                : List.of(relation.getVariable(0), b, a);

        assertMarked(relation.reorder(new ArrayList<>(newOrder)));
    }

    @Test void aLinearCombinationKeepsItsUncertainty() {
        LinearCombinationPotential relation = (LinearCombinationPotential) linearCombination().addVariable(a);

        assertArrayEquals(new double[]{3, 2, 0}, relation.getCoefficients());
        assertArrayEquals(new double[]{4, 1, 9, 0, 0, 0}, relation.getCovarianceMatrix());
    }

    @Test void aFunctionKeepsItsFormula() {
        FunctionPotential relation = (FunctionPotential) markedRelation("Function").addVariable(a);

        assertEquals("{Number}*2", relation.getFunction().asStringExpression());
        assertEquals(List.of(y, number, a), relation.getVariables());
    }
}
