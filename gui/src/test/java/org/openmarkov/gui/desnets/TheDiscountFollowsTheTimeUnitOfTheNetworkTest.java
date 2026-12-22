/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.CycleLength.DiscountUnit;
import org.openmarkov.core.model.network.CycleLength.Unit;
import org.openmarkov.core.model.network.EqualCriterion;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A network of events simulated for 10 years: «Care» costs 1200 a year and «Surgery» costs 1000 once, at year 5. Both
 * have a discount of 3 %. The same model written in years or in months gives the same discounted costs (error 744).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheDiscountFollowsTheTimeUnitOfTheNetworkTest {

    private static final Criterion CARE = new Criterion("Care cost");
    private static final Criterion SURGERY = new Criterion("Surgery cost");

    private static void assertDiscountedCosts(double care, double surgery, Unit timeUnit, int unitsInAYear,
                                              DiscountUnit discountUnit) throws Exception {
        for (Criterion criterion : List.of(CARE, SURGERY)) {
            criterion.setDiscount(0.03);
            criterion.setDiscountUnit(discountUnit);
        }
        ProbNet probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        probNet.setDecisionCriteria(List.of(CARE, SURGERY));
        probNet.setCycleLength(new CycleLength(timeUnit));
        probNet.getInferenceOptions().getTemporalOptions().setHorizon(10 * unitsInAYear);
        Variable operation = new Variable("Operation", "no", "yes");
        operation.setVariableType(VariableType.EVENT);
        Variable careCost = new Variable("Care");
        careCost.setDecisionCriterion(CARE);
        Variable surgeryCost = new Variable("Surgery");
        surgeryCost.setDecisionCriterion(SURGERY);
        Node operationNode = probNet.addNode(operation, NodeType.EVENT);
        Node careNode = probNet.addNode(careCost, NodeType.UTILITY);
        Node surgeryNode = probNet.addNode(surgeryCost, NodeType.UTILITY);
        probNet.addLink(operationNode, surgeryNode, true);
        operationNode.setPotential(new IndicatorPotential(List.of(operation), PotentialRole.CONDITIONAL_PROBABILITY,
                                                          5 * unitsInAYear, 1));
        careNode.setPotential(new ExactDistrPotential(List.of(careCost), PotentialRole.UNSPECIFIED,
                                                      new double[] { 1200.0 / unitsInAYear }));
        surgeryNode.setPotential(new ExactDistrPotential(List.of(surgeryCost), PotentialRole.UNSPECIFIED,
                                                         new double[] { 1000 }));

        DESInference inference = new DESInference(probNet);
        CriteriaValues results = inference.simulateOneIndividual(inference.decisionVariable.getStates()[0]);

        assertEquals(care, results.getSimulationResults(new EqualCriterion(CARE)).getDiscountedValue(), 1e-6);
        assertEquals(surgery, results.getSimulationResults(new EqualCriterion(SURGERY)).getDiscountedValue(), 1e-6);
    }

    /** The cost of {@code perTimeUnit} accrued during {@code time} with a discount of 3 % per time unit. */
    private static double accrued(double perTimeUnit, double time) {
        return perTimeUnit * (1 - Math.pow(1.03, -time)) / Math.log(1.03);
    }

    @Test void aDiscountPerYearIsTheSameInYearsAndInMonths() throws Exception {
        double care = accrued(1200, 10);
        double surgery = 1000 / Math.pow(1.03, 5);

        assertDiscountedCosts(care, surgery, Unit.YEAR, 1, DiscountUnit.YEAR);
        assertDiscountedCosts(care, surgery, Unit.MONTH, 12, DiscountUnit.YEAR);
    }

    @Test void aDiscountPerCycleIsAppliedInEachTimeUnit() throws Exception {
        assertDiscountedCosts(accrued(100, 120), 1000 / Math.pow(1.03, 60), Unit.MONTH, 12, DiscountUnit.CYCLE);
    }
}
