/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.em;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Explains why a network gives probability zero to a case.
 *
 * @author Manuel Arias
 */
final class ImpossibleCases {

    private static final int MAX_FINDINGS_SHOWN = 10;

    private ImpossibleCases() {
    }

    /**
     * Returns one text for each node whose relation gives probability zero to its state in the case, whatever the
     * parents without a finding are. If there is none, the zero comes from several relations together, and the only
     * text lists the findings.
     */
    static List<String> reasons(ProbNet probNet, EvidenceCase evidence) throws NonProjectablePotentialException {
        List<String> reasons = new ArrayList<>();
        for (Node node : probNet.getNodes()) {
            Potential potential = node.getPotential();
            if (evidence.contains(node.getVariable()) && isImpossible(potential, evidence)) {
                List<Variable> parents = potential.getVariables().stream()
                        .filter(variable -> variable != node.getVariable()).toList();
                String whenParents = findings(evidence, parents);
                reasons.add(findings(evidence, List.of(node.getVariable()))
                                    + (whenParents.isEmpty() ? "" : " when " + whenParents)
                                    + (isTheLeakTheReason(potential, evidence) ? ", because of its leak" : ""));
            }
        }
        if (reasons.isEmpty()) {
            List<Variable> observed = evidence.getVariables().stream()
                    .sorted(Comparator.comparing(Variable::getName)).toList();
            reasons.add(findings(evidence, observed) + ", all together");
        }
        return reasons;
    }

    private static boolean isImpossible(Potential potential, EvidenceCase evidence)
            throws NonProjectablePotentialException {
        return Arrays.stream(potential.tableProject(evidence, null).getValues()).allMatch(value -> value == 0);
    }

    /** Returns whether the state of a canonical model would be possible with another leak. */
    private static boolean isTheLeakTheReason(Potential potential, EvidenceCase evidence)
            throws NonProjectablePotentialException {
        if (!(potential instanceof ICIPotential)) {
            return false;
        }
        ICIPotential withAnotherLeak = (ICIPotential) potential.copy();
        double[] leak = new double[potential.getVariable(0).getNumStates()];
        Arrays.fill(leak, 1.0 / leak.length);
        withAnotherLeak.setLeakyParameters(leak);
        return !isImpossible(withAnotherLeak, evidence);
    }

    private static String findings(EvidenceCase evidence, List<Variable> variables) {
        List<Finding> findings = variables.stream().filter(evidence::contains).map(evidence::getFinding).toList();
        return findings.stream().limit(MAX_FINDINGS_SHOWN)
                       .map(finding -> finding.getVariable().getName() + " = " + finding.getState())
                       .collect(Collectors.joining(", "))
                + (findings.size() > MAX_FINDINGS_SHOWN ? ", ..." : "");
    }
}
