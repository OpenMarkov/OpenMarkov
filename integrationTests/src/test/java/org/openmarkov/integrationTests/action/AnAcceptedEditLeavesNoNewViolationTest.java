/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.AllChanceVariablesHaveChancePotentials;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.constraint.UtilityNodes;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * An edit that the constraints accept, once done, leaves the network with no violation that it did not have. The
 * edits are those of {@link EditsOnSampleNetworks} on the networks of up to 25 nodes; each one is done and then the
 * network is put back. The two constraints that only a finished network meets do not count, and neither does a
 * violation that only changes its text, as when its node is renamed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
class AnAcceptedEditLeavesNoNewViolationTest {

    private static final int MOST_NODES = 25;

    /** What is known to happen, as "edit: what it leaves", with the reason. When one is corrected it leaves this map. */
    private static final Map<String, String> KNOWN = Map.ofEntries(
            Map.entry("TimeSliceEdit: a violation of OnlyAtemporalVariables",
                      "no constraint judges a change of time slice"),
            Map.entry("TimeSliceEdit: a violation of OnlyTemporalVariables",
                      "no constraint judges a change of time slice"),
            Map.entry("OrientLinkEdit: a violation of OnlyUndirectedLinks",
                      "only the constraint of the model network judges the orientation of a link"),
            Map.entry("InvertLinkEdit: a violation of MaxNumParents",
                      "a constraint that the network already breaks is not judged again"),
            Map.entry("AddNodeEdit: a violation of NoDiscretizedChanceNodes",
                      "the constraint judges a change of type of variable, not a new node"),
            Map.entry("AddNodeEdit: a violation of OnlyContinuousVariables",
                      "seen with a new event node with a numeric variable; the cause is not known"));

    /** What happened, as in {@link #KNOWN}, with how many times and one case. */
    private static final Map<String, String> found = new TreeMap<>();

    @BeforeAll static void doEveryAcceptedEdit() {
        List<Map<String, List<String>>> results =
                EditsOnSampleNetworks.networks().entrySet().stream().toList().parallelStream()
                                     .map(network -> new Executions().on(network.getKey(), network.getValue()))
                                     .toList();
        Map<String, List<String>> cases = new TreeMap<>();
        for (Map<String, List<String>> result : results) {
            result.forEach((kind, itsCases) -> cases.computeIfAbsent(kind, k -> new ArrayList<>()).addAll(itsCases));
        }
        cases.forEach((kind, itsCases) -> found.put(kind, itsCases.size() + " times, the first in " + itsCases.getFirst()));
    }

    @Test void anAcceptedEditLeavesNoNewViolation() {
        Map<String, String> unknown = new TreeMap<>(found);
        unknown.keySet().removeAll(KNOWN.keySet());

        assertEquals(Map.of(), unknown, "edits that the constraints accepted and that left something they should not");
    }

    @Test void whatIsKnownStillHappens() {
        Map<String, String> gone = new TreeMap<>(KNOWN);
        gone.keySet().removeAll(found.keySet());

        assertEquals(Map.of(), gone, "these no longer happen: they leave the map of what is known");
    }

    /** The accepted edits of one network, each done and then undone, and what they left. */
    private static final class Executions extends EditsOnSampleNetworks {

        private final Map<String, List<String>> cases = new TreeMap<>();
        private String networkName;
        private ProbNet network;
        private NetworkSnapshot before;
        private List<String> violationsBefore;

        Map<String, List<String>> on(String name, Builder<ProbNet> source) {
            try {
                ProbNet read = source.build();
                if (read.getNumNodes() > MOST_NODES) {
                    return this.cases;
                }
                doTheEditsOf(name, read, true);
                for (Map.Entry<String, Function<ProbNet, PNConstraint>> added : ADDED.entrySet()) {
                    ProbNet constrained = source.build();
                    constrained.addConstraint(added.getValue().apply(constrained));
                    // The two constraints on the type of the variables look at no link
                    doTheEditsOf(name + " + " + added.getKey(), constrained,
                                 !added.getKey().startsWith("Only"));
                }
            } catch (AssertionError e) {
                throw e;
            } catch (Exception e) {
                // A network that cannot be read has no edits
            }
            return this.cases;
        }

        private void doTheEditsOf(String name, ProbNet aNetwork, boolean alsoThoseOfLinks) {
            this.networkName = name;
            this.network = aNetwork;
            aNetwork.getPNESupport().setWithUndo(false);
            this.before = NetworkSnapshot.of(aNetwork);
            this.violationsBefore = violations();
            if (alsoThoseOfLinks) {
                linkEdits(aNetwork, sortedNodes(aNetwork));
            }
            editsExceptThoseOfLinks(aNetwork);
        }

        /** The violations of the network, without those of the constraints that only a finished network meets. */
        private List<String> violations() {
            List<String> violations = new ArrayList<>();
            ConstraintChecker collector = new ConstraintChecker(this.network) {
                @Override public ConstraintChecker addException(ConstraintViolatedException violation) {
                    violations.add(described(violation));
                    return this;
                }
            };
            for (PNConstraint constraint : this.network.getConstraints()) {
                if (!(constraint instanceof UtilityNodes) && !(constraint instanceof AllChanceVariablesHaveChancePotentials)) {
                    constraint.checkProbNet(this.network, collector);
                }
            }
            violations.sort(null);
            return violations;
        }

        @Override void editOnlyToAsk(String edit, String arguments, Builder<PNEdit> builder) {
        }

        @Override void edit(String edit, String arguments, Builder<PNEdit> builder) {
            PNEdit built;
            try {
                built = builder.build();
                if (!built.constraintsWillBeMet()) {
                    return;
                }
            } catch (Exception e) {
                return;
            }
            String where = this.networkName + ", " + arguments;
            try {
                built.executeEdit();
                List<String> after = violations();
                List<String> left = new ArrayList<>(after);
                this.violationsBefore.forEach(left::remove);
                for (String violation : left) {
                    // An edit that renames a node rewrites the violations it already had: only more of them count
                    String constraint = constraintOf(violation);
                    if (howManyOf(constraint, after) > howManyOf(constraint, this.violationsBefore)) {
                        add(edit + ": a violation of " + constraint, where + ": " + violation);
                    }
                }
            } catch (DoEditException | RuntimeException e) {
                // The edit could not be done, for a reason that is not a constraint
            }
            this.before.restore();
            if (!violations().equals(this.violationsBefore)) {
                throw new AssertionError("putting back " + this.networkName + " after " + edit + " " + arguments
                                         + " has not left the violations it had");
            }
        }

        private static String constraintOf(String violation) {
            return violation.substring(violation.indexOf('@') + 1, violation.indexOf('('));
        }

        private static long howManyOf(String constraint, List<String> violations) {
            return violations.stream().filter(violation -> constraintOf(violation).equals(constraint)).count();
        }

        private void add(String kind, String aCase) {
            this.cases.computeIfAbsent(kind, k -> new ArrayList<>()).add(aCase);
        }
    }
}
