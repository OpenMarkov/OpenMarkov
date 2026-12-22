/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.OrientLinkEdit;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The description of an edit that orients several links names each variable, as the learning shows it to the user.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheOrientationOfSeveralLinksIsDescribedByTheNamesTest {

    @Test void eachVariableIsNamed() {
        ProbNet net = new ProbNet();
        Variable bronchitis = new Variable("Bronchitis", "no", "yes");
        Variable dyspnea = new Variable("Dyspnea", "no", "yes");
        Variable either = new Variable("TuberculosisOrCancer", "no", "yes");
        for (Variable variable : List.of(bronchitis, dyspnea, either)) {
            net.addNode(variable, NodeType.CHANCE);
        }
        COrientLinksEdit edit = new COrientLinksEdit(net, new ArrayList<>(
                List.of(new OrientLinkEdit(net, bronchitis, dyspnea, true), new OrientLinkEdit(net, either, dyspnea, true))));
        
        assertEquals("Orient links: Bronchitis → Dyspnea, TuberculosisOrCancer → Dyspnea", edit.toString());
    }
}
