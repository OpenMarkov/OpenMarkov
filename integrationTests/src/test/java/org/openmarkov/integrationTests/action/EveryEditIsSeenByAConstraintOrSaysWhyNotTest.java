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
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Every edit of the program is either named by a constraint, which then checks it in {@code checkEdit}, or is in
 * one of the lists of this test with the reason why no constraint names it. An edit that is in neither place is
 * done without any constraint looking at it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
class EveryEditIsSeenByAConstraintOrSaysWhyNotTest {

    /** Edits that check the constraints in another way. */
    private static final Map<String, String> CHECKED_IN_ANOTHER_WAY = Map.ofEntries(
            entry("InvertLinkEdit", "checks the whole network on a copy with the link inverted"),
            entry("InvertLinkAndUpdatePotentialsEdit", "checks the whole network on a copy with the link inverted"),
            entry("MultiAddLinkEdit", "each of its parts is an AddLinkEdit"),
            entry("ListPNEdit", "holds edits already done; each part is executed as an edit"),
            entry("ChangeNetworkTypeEdit", "the network checks itself against the constraints of the new type"),
            entry("VariableTypeConstraintEdit", "checks the network against the constraint it adds"),
            entry("RawSetType", "a step of VariableTypeEdit, which the constraints check"),
            entry("AbsorbParentsEdit", "its steps are edits that are checked: links, nodes and potentials"),
            entry("PasteEdit", "checks the whole network after pasting"),
            entry("ChangeNodeTypeEdit", "its step SetNodeTypeEdit checks the whole network"),
            entry("SetNodeTypeEdit", "checks the whole network and restores the type if it fails"));

    /** Edits that change something no constraint reads. */
    private static final Map<String, String> BREAKS_NO_CONSTRAINT = Map.ofEntries(
            entry("CycleLengthEdit", "the cycle length"),
            entry("TemporalOptionsEdit", "options of the inference"),
            entry("MonteCarloOptionsEdit", "options of the inference"),
            entry("MulticriteriaEdit", "attributes of the criteria, not their names"),
            entry("DecisionCriterionUnitEdit", "the unit of a criterion"),
            entry("NetworkCurrencyEdit", "the currency"),
            entry("NetworkCommentEdit", "a comment"),
            entry("NodeCommentEdit", "a comment"),
            entry("RelevanceEdit", "the relevance of a node"),
            entry("PrecisionEdit", "the precision of a variable"),
            entry("UnitEdit", "the unit of a variable"),
            entry("EventNodeAlwaysAppendEdit", "a flag of an event node"),
            entry("NetworkDefaultStatesEdit", "the states that future nodes get"),
            entry("ICIPotentialEdit", "numbers of a potential"),
            entry("UncertainValuesRemoveEdit", "numbers of a potential"),
            entry("ICITablePotentialValueEdit", "numbers of a potential"),
            entry("EventTablePotentialValueEdit", "numbers of a potential"),
            entry("RemoveConstraintEdit", "removes a constraint"),
            entry("RawSetPartitionedInterval", "the limits of the intervals of a variable"),
            entry("PartitionedIntervalEdit", "the limits of the intervals of a variable"),
            entry("NodePartitionedIntervalEdit", "the limits of the intervals of a variable"),
            entry("RawSetRevelation", "removes the revelation conditions of a link"),
            entry("RawSetRestriction", "removes the restriction of a link"),
            entry("RemoveLinkRestrictionEdit", "removes the restriction of a link"),
            entry("AddFindingEdit", "the evidence, which is not in the network"),
            entry("RemoveFindingEdit", "the evidence, which is not in the network"),
            entry("AutoArrangeEdit", "the position of the nodes"),
            entry("MoveNodeEdit", "the position of a node"),
            entry("OtherPropertyEdit", "an additional property"));

    /**
     * Edits that change the potential or the criterion of a node. They cannot leave a node with two potentials;
     * whether they can break the two constraints on potentials that only an MDP has is not decided.
     */
    private static final Map<String, String> POTENTIALS_NOT_DECIDED_FOR_MDP = Map.ofEntries(
            entry("SetPotentialEdit", "replaces the potentials of a node by one or by none"),
            entry("RemovePolicyEdit", "removes the potential of a decision node"),
            entry("SetPotentialVariablesEdit", "reorders the variables of a potential"),
            entry("PotentialChangeEdit", "replaces a potential by another"),
            entry("TablePotentialValueEdit", "replaces a potential by a copy with other numbers"),
            entry("AugmentedPotentialValueEdit", "replaces a potential by a copy with other numbers"),
            entry("UncertainValuesEdit", "replaces a potential by one with the same variables"),
            entry("RawSetPotentialEdit", "sets as many potentials as the node had"),
            entry("ImposePolicyEdit", "sets the potential of a decision node"),
            entry("NodeDecisionCriteriaEdit", "the criterion of a variable"));

    /** Edits that can break a constraint and that nothing checks. When one is corrected it leaves this list. */
    private static final Map<String, String> PENDING = Map.ofEntries(
            entry("AbsorbNodeEdit", "DistinctVariableNames: the node that merges the utility children gets a name "
                                    + "that another variable may have"),
            entry("NetworkAgentEdit", "OnlyOneAgent: the window offers the agents when the network has a list of "
                                      + "agents, whatever its constraints"),
            entry("NodeAgentEdit", "OnlyOneAgent: as NetworkAgentEdit"),
            entry("RemoveNodeEdit", "UtilityNodes: the last utility node of an MDP can be removed"),
            entry("CRemoveNodeEdit", "UtilityNodes: it executes RemoveNodeEdit"),
            entry("RemoveSelectedEdit", "UtilityNodes: it executes CRemoveNodeEdit"),
            entry("LinkRestrictionPotentialValueEdit", "NoLinkRestriction: only the disabled menu item prevents it"),
            entry("RevelationStateEdit", "NoRevelationArc: only the disabled menu item prevents it"),
            entry("RevelationIntervalEdit", "NoRevelationArc: only the disabled menu item prevents it"),
            entry("OrientLinkEdit", "NoCycle, MaxNumParents and other constraints on links; only PC learning uses it"),
            entry("COrientLinksEdit", "as OrientLinkEdit, which it executes; only PC learning uses it"),
            entry("RemoveMarkovNetNodeEdit", "adds links between the neighbours; only Hugin propagation uses it, on "
                                             + "its own network"),
            entry("AddPotentialEdit", "adds nodes, links and a potential; the program does not use it"),
            entry("RemovePotentialsEdit", "removes potentials; the program does not use it"));

    private static final Set<String> edits = new TreeSet<>();
    private static final Set<String> seenByAConstraint = new TreeSet<>();

    /** Whether {@code aClass} comes from the compiled tests of a module rather than from the program. */
    private static boolean isOfTheProgram(ClassInfo aClass) {
        return !String.valueOf(aClass.getClasspathElementURI()).contains("/test-classes");
    }

    @BeforeAll static void findTheEditsAndThoseThatAConstraintNames() {
        try (ScanResult scan = new ClassGraph().enableClassInfo().enableInterClassDependencies()
                                               .ignoreClassVisibility().acceptPackages("org.openmarkov").scan()) {
            for (ClassInfo edit : scan.getSubclasses(PNEdit.class)) {
                if (isOfTheProgram(edit) && !edit.isAbstract() && !edit.isAnonymousInnerClass()) {
                    edits.add(edit.getSimpleName());
                }
            }
            for (ClassInfo constraint : scan.getSubclasses(PNConstraint.class)) {
                if (isOfTheProgram(constraint)) {
                    for (ClassInfo named : constraint.getClassDependencies()) {
                        if (edits.contains(named.getSimpleName()) && named.extendsSuperclass(PNEdit.class)) {
                            seenByAConstraint.add(named.getSimpleName());
                        }
                    }
                }
            }
        }
    }

    private static Set<String> listed() {
        Set<String> listed = new TreeSet<>();
        listed.addAll(CHECKED_IN_ANOTHER_WAY.keySet());
        listed.addAll(BREAKS_NO_CONSTRAINT.keySet());
        listed.addAll(POTENTIALS_NOT_DECIDED_FOR_MDP.keySet());
        listed.addAll(PENDING.keySet());
        return listed;
    }

    @Test void theConstraintsNameSomeEdits() {
        assertFalse(seenByAConstraint.isEmpty());
    }

    @Test void everyEditIsNamedByAConstraintOrIsInAList() {
        Set<String> inNeitherPlace = new TreeSet<>(edits);
        inNeitherPlace.removeAll(seenByAConstraint);
        inNeitherPlace.removeAll(listed());

        assertEquals(Set.of(), inNeitherPlace,
                     "no constraint names these edits and no list of this test says why");
    }

    @Test void theListsHoldOnlyEditsOfTheProgram() {
        Set<String> gone = listed();
        gone.removeAll(edits);

        assertEquals(Set.of(), gone, "these names in the lists of this test are not edits of the program");
    }

    @Test void anEditThatAConstraintNamesIsInNoList() {
        Set<String> inBothPlaces = listed();
        inBothPlaces.retainAll(seenByAConstraint);

        assertEquals(Set.of(), inBothPlaces, "a constraint names these edits: they leave the lists of this test");
    }

    @Test void noEditIsInTwoLists() {
        int entries = CHECKED_IN_ANOTHER_WAY.size() + BREAKS_NO_CONSTRAINT.size()
                      + POTENTIALS_NOT_DECIDED_FOR_MDP.size() + PENDING.size();

        assertEquals(entries, listed().size());
    }
}
