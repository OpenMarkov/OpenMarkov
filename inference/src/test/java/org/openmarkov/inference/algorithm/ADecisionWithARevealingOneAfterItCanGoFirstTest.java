/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

/**
 * With decisions in no fixed order, a decision that reveals nothing can go first when the one after it reveals
 * something. «Refer?» reveals nothing and «Scan?», after it, reveals the scan, which costs 5 and tells the disease;
 * «Biopsy?» reveals the pathology, cures the disease (100) and harms without it (-50). The best is to refer, to scan
 * and to do the biopsy only with the disease: half of the times, 100, less 5.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ADecisionWithARevealingOneAfterItCanGoFirstTest extends HandMadeNetwork {

    /** The link from «Scan?» to «Biopsy?» only takes freedom away: it fixes the best order. */
    @ParameterizedTest @ValueSource(booleans = { false, true })
    void theBiopsyCanWaitForTheScan(boolean withALinkFromTheScanToTheBiopsy) throws Exception {
        Variable disease = new Variable("Disease", "absent", "present");
        Variable refer = new Variable("Refer?", "no", "yes");
        Variable scan = new Variable("Scan?", "no", "yes");
        Variable scanResult = new Variable("Scan result", "negative", "positive");
        Variable biopsy = new Variable("Biopsy?", "no", "yes");
        Variable pathology = new Variable("Pathology", "negative", "positive");
        Criterion criterion = net.getDecisionCriteria().getFirst();
        addChance(disease, List.of(), 0.5, 0.5);
        net.addNode(refer, NodeType.DECISION);
        net.addNode(scan, NodeType.DECISION);
        net.addLink(refer, scan, true);
        addChance(scanResult, List.of(disease, scan), 1, 0, 0, 1, 1, 0, 0, 1);
        reveal(scan, scanResult, 1);
        net.addNode(biopsy, NodeType.DECISION);
        addChance(pathology, List.of(disease, biopsy), 1, 0, 0, 1, 1, 0, 0, 1);
        reveal(biopsy, pathology, 1);
        if (withALinkFromTheScanToTheBiopsy) {
            net.addLink(scan, biopsy, true);
        }
        addUtility("Outcome", criterion, List.of(biopsy, disease), 0, -50, 0, 100);
        addUtility("Cost of the scan", criterion, List.of(scan), 0, -5);

        assertUtility(45);
    }
}
