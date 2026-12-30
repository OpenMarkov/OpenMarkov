/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils.PotentialKind;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * When a temporal model is expanded, the relation of each node of the last cycle is copied to the next one. Whatever
 * its kind, the copy keeps no variable of the cycle it comes from, gives the same numbers, and the relation it was
 * copied from stays as it was.
 * <p>
 * Each kind of relation is created, as the registry creates it, for a node «C» of cycle 1: a chance node with states,
 * a numeric chance node or a utility node, whose parents are a chance node with states «S», a numeric one «K», both,
 * «C» in cycle 0 and «S» when it has states, or two utility nodes when it is a utility node.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryKindOfRelationCopiedToTheNextCycleFollowsItsVariablesTest {

    private enum Child { WITH_STATES, NUMERIC, UTILITY }

    private enum Parents { WITH_STATES, NUMERIC, BOTH, ITSELF_BEFORE, UTILITIES }

    private record Scene(ProbNet net, Node child, List<Variable> variables, PotentialRole role) {
    }

    private static Variable inCycle(int cycle, String name, String... states) {
        Variable variable = states.length == 0 ? new Variable(name) : new Variable(name, states);
        variable.setTimeSlice(cycle);
        return variable;
    }

    private static TablePotential table(double[] values, Variable... variables) {
        return new TablePotential(List.of(variables), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private static Scene scene(Child kindOfChild, Parents kindOfParents) {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        Variable s0 = inCycle(0, "S", "s0", "s1");
        Variable s1 = inCycle(1, "S", "s0", "s1");
        net.addNode(s0, NodeType.CHANCE).setPotential(table(new double[]{ 0.5, 0.5 }, s0));
        net.addNode(s1, NodeType.CHANCE);
        net.addLink(s0, s1, true);
        net.getNode(s1).setPotential(table(new double[]{ 0.9, 0.1, 0.2, 0.8 }, s1, s0));
        Variable child = kindOfChild == Child.WITH_STATES ? inCycle(1, "C", "c0", "c1") : inCycle(1, "C");
        List<Variable> parents = new ArrayList<>();
        if (kindOfParents == Parents.ITSELF_BEFORE) {
            Variable c0 = inCycle(0, "C", "c0", "c1");
            net.addNode(c0, NodeType.CHANCE).setPotential(table(new double[]{ 0.5, 0.5 }, c0));
            parents.add(c0);
        }
        if (kindOfParents == Parents.NUMERIC || kindOfParents == Parents.BOTH) {
            Variable k1 = inCycle(1, "K");
            net.addNode(k1, NodeType.CHANCE).setPotential(
                    new ExactDistrPotential(List.of(k1), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{ 3 }));
            parents.add(k1);
        }
        if (kindOfParents != Parents.NUMERIC && kindOfParents != Parents.UTILITIES) {
            parents.add(s1);
        }
        if (kindOfParents == Parents.UTILITIES) {
            for (String name : List.of("U1", "U2")) {
                Variable utility = inCycle(1, name);
                net.addNode(utility, NodeType.UTILITY);
                net.addLink(s1, utility, true);
                net.getNode(utility).setPotential(
                        new ExactDistrPotential(List.of(utility, s1), PotentialRole.UNSPECIFIED, new double[]{ 1, 2 }));
                parents.add(utility);
            }
        }
        boolean isUtility = kindOfChild == Child.UTILITY;
        Node node = net.addNode(child, isUtility ? NodeType.UTILITY : NodeType.CHANCE);
        for (Variable parent : parents) {
            net.addLink(parent, child, true);
        }
        List<Variable> variables = new ArrayList<>(List.of(child));
        variables.addAll(parents);
        net.getInferenceOptions().getTemporalOptions().setHorizon(2);
        return new Scene(net, node, variables,
                         isUtility ? PotentialRole.UNSPECIFIED : PotentialRole.CONDITIONAL_PROBABILITY);
    }

    /** The relation of the kind over the variables of the scene, or {@code null} if the kind does not take them. */
    private static Potential created(PotentialKind kind, Scene scene) {
        try {
            Potential potential = kind.creator().create(new ArrayList<>(scene.variables), scene.role,
                                                        scene.net.getCycleLength());
            scene.child.setPotential(potential);
            return potential;
        } catch (RuntimeException notForTheseVariables) {
            return null;
        }
    }

    private static List<String> names(List<Variable> variables) {
        return variables.stream().map(Variable::getName).toList();
    }

    private static List<String> oneCycleLater(List<Variable> variables) {
        return variables.stream().map(variable -> variable.isTemporal()
                ? variable.getBaseName() + " [" + (variable.getTimeSlice() + 1) + "]" : variable.getName()).toList();
    }

    /** The table of the relation without findings, or {@code null} if it has none. */
    private static TablePotential tableOf(Potential potential) {
        try {
            return potential.tableProject(new EvidenceCase(), null);
        } catch (Exception withoutTable) {
            return null;
        }
    }

    /** What is wrong with the copy of the relation in cycle 2; empty if nothing is. */
    private static List<String> wrongWith(Potential original, List<Variable> variables, ProbNet expanded)
            throws Exception {
        List<String> wrong = new ArrayList<>();
        TablePotential tableBefore = tableOf(original);
        Potential copy = expanded.getNode(expanded.getVariable("C [2]")).getPotentials().getFirst();
        List<Variable> ofTheCopy = copy.getVariables();
        if (!names(ofTheCopy).equals(oneCycleLater(variables))) {
            wrong.add("its variables are " + names(ofTheCopy));
        }
        List<String> left = VariablesInside.pathsTo(copy, variable -> variables.contains(variable)
                && !ofTheCopy.contains(variable));
        if (!left.isEmpty()) {
            wrong.add("it keeps variables of the cycle it comes from: " + left);
        }
        List<String> taken = VariablesInside.pathsTo(original, variable -> ofTheCopy.contains(variable)
                && !variables.contains(variable));
        if (!names(original.getVariables()).equals(names(variables)) || !taken.isEmpty()) {
            wrong.add("the relation it was copied from has changed: " + names(original.getVariables()) + taken);
        }
        if (tableBefore != null) {
            TablePotential tableAfter = tableOf(copy);
            if (tableAfter == null || !names(tableAfter.getVariables()).equals(oneCycleLater(tableBefore.getVariables()))
                    || !Arrays.equals(tableBefore.getValues(), tableAfter.getValues())) {
                wrong.add("its table is " + tableAfter + " instead of " + tableBefore);
            }
        }
        return wrong;
    }

    @Test void theCopyInTheNextCycle() throws Exception {
        List<String> wrong = new ArrayList<>();
        int copies = 0;
        for (PotentialKind kind : PotentialUtils.POTENTIAL_KINDS) {
            // «Same as previous» is not copied: the relation it stands for is. Its own tests cover it.
            if (kind.creator() == null || kind.type() == SameAsPrevious.class) {
                continue;
            }
            for (Child child : Child.values()) {
                for (Parents parents : Parents.values()) {
                    if (parents == Parents.ITSELF_BEFORE && child != Child.WITH_STATES
                            || parents == Parents.UTILITIES && child != Child.UTILITY) {
                        continue;
                    }
                    Scene scene = scene(child, parents);
                    Potential original = created(kind, scene);
                    if (original == null) {
                        continue;
                    }
                    copies++;
                    ProbNet expanded = TemporalNetOperations.expandNetwork(scene.net);
                    for (String problem : wrongWith(original, scene.variables, expanded)) {
                        wrong.add(kind.type().getSimpleName() + " of a " + child + " node with parents " + parents
                                          + ": " + problem);
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
        assertTrue(copies > 300, "only " + copies + " relations were copied");
    }
}
