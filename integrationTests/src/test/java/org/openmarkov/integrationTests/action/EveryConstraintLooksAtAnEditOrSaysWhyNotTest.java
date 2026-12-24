/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ScanResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Every constraint of the program either has its own {@code checkEdit}, with which it looks at the edits, or is in
 * one of the lists of this test with the reason why it looks at none.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
class EveryConstraintLooksAtAnEditOrSaysWhyNotTest {

    /** Constraints that describe a finished network: a network that is being drawn cannot meet them. */
    private static final Map<String, String> OF_A_FINISHED_NETWORK = Map.ofEntries(
            entry("UtilityNodes", "an empty network has no utility node, and a new utility node has no potential"),
            entry("AllChanceVariablesHaveChancePotentials", "a new chance node has no potential"));

    /** Constraints that no edit can break. */
    private static final Map<String, String> NO_EDIT_BREAKS_IT = Map.ofEntries(
            entry("OneRelationPerNode", "the edits of potentials leave a node with one potential or with none"),
            entry("ValidName", "no network has this constraint"));

    /** Constraints that an edit can break and that do not look at it. When one is corrected it leaves this list. */
    private static final Map<String, String> PENDING = Map.ofEntries(
            entry("NoLinkRestriction", "LinkRestrictionPotentialValueEdit: only the disabled menu item prevents it"),
            entry("NoRevelationArc", "RevelationStateEdit and RevelationIntervalEdit: only the disabled menu item "
                                     + "prevents them"));

    private static final Set<String> constraints = new TreeSet<>();
    private static final Set<String> withCheckEdit = new TreeSet<>();

    /** Whether {@code aClass} comes from the compiled tests of a module rather than from the program. */
    private static boolean isOfTheProgram(ClassInfo aClass) {
        return !String.valueOf(aClass.getClasspathElementURI()).contains("/test-classes");
    }

    @BeforeAll static void findTheConstraintsAndThoseWithCheckEdit() {
        try (ScanResult scan = new ClassGraph().enableClassInfo().enableMethodInfo().ignoreClassVisibility()
                                               .acceptPackages("org.openmarkov").scan()) {
            for (ClassInfo constraint : scan.getSubclasses(PNConstraint.class)) {
                if (isOfTheProgram(constraint) && !constraint.isAbstract()) {
                    constraints.add(constraint.getSimpleName());
                    if (constraint.hasDeclaredMethod("checkEdit")) {
                        withCheckEdit.add(constraint.getSimpleName());
                    }
                }
            }
        }
    }

    private static Set<String> listed() {
        Set<String> listed = new TreeSet<>();
        listed.addAll(OF_A_FINISHED_NETWORK.keySet());
        listed.addAll(NO_EDIT_BREAKS_IT.keySet());
        listed.addAll(PENDING.keySet());
        return listed;
    }

    @Test void someConstraintsHaveCheckEdit() {
        assertFalse(withCheckEdit.isEmpty());
    }

    @Test void everyConstraintHasCheckEditOrIsInAList() {
        Set<String> inNeitherPlace = new TreeSet<>(constraints);
        inNeitherPlace.removeAll(withCheckEdit);
        inNeitherPlace.removeAll(listed());

        assertEquals(Set.of(), inNeitherPlace,
                     "these constraints have no checkEdit and no list of this test says why");
    }

    @Test void theListsHoldOnlyConstraintsOfTheProgram() {
        Set<String> gone = listed();
        gone.removeAll(constraints);

        assertEquals(Set.of(), gone, "these names in the lists of this test are not constraints of the program");
    }

    @Test void aConstraintWithCheckEditIsInNoList() {
        Set<String> inBothPlaces = listed();
        inBothPlaces.retainAll(withCheckEdit);

        assertEquals(Set.of(), inBothPlaces, "these constraints have checkEdit: they leave the lists of this test");
    }

    @Test void noConstraintIsInTwoLists() {
        assertEquals(OF_A_FINISHED_NETWORK.size() + NO_EDIT_BREAKS_IT.size() + PENDING.size(), listed().size());
    }
}
