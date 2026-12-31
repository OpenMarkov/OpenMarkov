/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEOptimalIntervention;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The optimal strategy of an influence diagram puts first the decision made first, also when the decisions share no
 * utility.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheOptimalStrategyFollowsTheOrderOfTheDecisionsTest extends HandMadeNetwork {

    TheOptimalStrategyFollowsTheOrderOfTheDecisionsTest() {
        super(InfluenceDiagramType.getUniqueInstance());
    }

    /** The vaccine is decided first; then the symptom is seen and the treatment is decided. */
    @Test void theVaccineComesBeforeTheSymptomAndTheTreatment() throws Exception {
        Criterion criterion = new Criterion("Health");
        net.setDecisionCriteria(new ArrayList<>(List.of(criterion)));
        Variable vaccinate = new Variable("Vaccinate?", "no", "yes");
        Variable symptom = new Variable("Symptom", "absent", "present");
        Variable treat = new Variable("Treat?", "no", "yes");
        net.addNode(vaccinate, NodeType.DECISION);
        net.addNode(treat, NodeType.DECISION);
        net.addLink(vaccinate, treat, true);
        addChance(symptom, List.of(), 0.7, 0.3);
        net.addLink(symptom, treat, true);
        addUtility("Protection", criterion, List.of(vaccinate), 0, 2);
        addUtility("Cure", criterion, List.of(symptom, treat), 5, 0, 4, 3);

        StrategyTree strategy = new VEOptimalIntervention(net).getOptimalIntervention();

        assertSame(vaccinate, strategy.getRootVariable());
        StrategyTree afterTheVaccine = strategy.getBranches().getFirst().getNext();
        assertSame(symptom, afterTheVaccine.getRootVariable());
        assertEquals(List.of(treat, treat),
                     afterTheVaccine.getNextInterventions().stream().map(StrategyTree::getRootVariable).toList());
    }
}
