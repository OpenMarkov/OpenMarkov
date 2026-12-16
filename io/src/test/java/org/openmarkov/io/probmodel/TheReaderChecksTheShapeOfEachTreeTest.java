/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.Threshold;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_0_2;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In an influence diagram, the tree of C asks for A: «a0» goes on to ask for N, numeric from 0 to 10, with the branches
 * [0, 5) and [5, 10]; «a1» ends in a table and has the label «L»; «a2» references «L». The decision D has an imposed
 * policy, a tree on A whose «a0» has the label «P» and whose «a1» and «a2» reference it. Each test breaks the tree in
 * the network or in its file, and the reader refuses it with a message that names the node (errors 677 to 680).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheReaderChecksTheShapeOfEachTreeTest {

    private final Variable a = new Variable("A", "a0", "a1", "a2");
    private final Variable n = new Variable("N", true, 0, 10, true, 0.1);
    private final Variable x = new Variable("X", "x0", "x1");
    private final Variable c = new Variable("C", "c0", "c1");
    private final Variable d = new Variable("D", "d0", "d1");
    private ProbNet network;
    private TreeADDPotential treeOfC;
    private TreeADDPotential policy;
    @TempDir private Path folder;

    @BeforeEach void buildTheNetwork() {
        network = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        network.addNode(a, NodeType.CHANCE).setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
        network.addNode(n, NodeType.CHANCE);
        network.addNode(x, NodeType.CHANCE).setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY));
        network.addNode(c, NodeType.CHANCE);
        network.addNode(d, NodeType.DECISION);
        network.addLink(a, c, true);
        network.addLink(n, c, true);
        network.addLink(a, d, true);
        TreeADDQuestion onN = new TreeADDQuestion(n, new ArrayList<>(List.of(
                new TreeADDBranch(new Threshold(0, false), new Threshold(5, false), table(c, 0.1, 0.9)),
                new TreeADDBranch(new Threshold(5, false), new Threshold(10, true), table(c, 0.2, 0.8)))));
        TreeADDBranch a1 = new TreeADDBranch(states(1), table(c, 0.3, 0.7));
        a1.setLabel("L");
        treeOfC = new TreeADDPotential(new ArrayList<>(List.of(c, a, n)), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                       new ArrayList<>(List.of(new TreeADDBranch(states(0), onN), a1,
                                                               new TreeADDBranch(states(2), "L"))));
        network.getNode(c).setPotential(treeOfC);
        TreeADDBranch p = new TreeADDBranch(states(0), new TablePotential(List.of(d), PotentialRole.POLICY,
                                                                           new double[] {0.6, 0.4}));
        p.setLabel("P");
        policy = new TreeADDPotential(new ArrayList<>(List.of(d, a)), a, PotentialRole.POLICY,
                                      new ArrayList<>(List.of(p, new TreeADDBranch(states(1), "P"),
                                                              new TreeADDBranch(states(2), "P"))));
        network.getNode(d).setPotential(policy);
    }

    private static TablePotential table(Variable variable, double... values) {
        return new TablePotential(List.of(variable), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private List<State> states(int... indices) {
        List<State> states = new ArrayList<>();
        for (int index : indices) {
            states.add(a.getStates()[index]);
        }
        return states;
    }

    private List<TreeADDBranch> branchesOnN() {
        return treeOfC.getBranches().getFirst().getSubtree().getBranches();
    }

    private ProbNet savedAndOpened(String format, UnaryOperator<String> edit) throws Exception {
        Path file = folder.resolve("network.pgmx");
        (format.equals("0.2") ? new PGMXWriter_0_2() : new PGMXWriter_1_0()).write(file.toString(), network,
                                                                                    List.of());
        Files.writeString(file, edit.apply(Files.readString(file)));
        return new PGMXReader().read(file.toUri().toURL()).probNet();
    }

    private ProbNet savedAndOpened() throws Exception {
        return savedAndOpened("0.2", UnaryOperator.identity());
    }

    private String refusal(UnaryOperator<String> edit) {
        return assertThrows(ProbNetParserException.class, () -> savedAndOpened("0.2", edit)).getExceptionMessage();
    }

    private String refusal() {
        return assertThrows(PGMXParserException.TreeNotWellFormed.class, this::savedAndOpened).getExceptionMessage();
    }

    @ParameterizedTest @ValueSource(strings = {"0.2", "1.0"})
    void aSoundNetworkOpens(String format) throws Exception {
        ProbNet opened = savedAndOpened(format, UnaryOperator.identity());

        List<TreeADDBranch> branches = ((TreeADDPotential) opened.getNode("C").getPotential()).getBranches();
        assertAll(() -> assertEquals(List.of(), ((TreeADDPotential) opened.getNode("C").getPotential()).problems()),
                  () -> assertSame(branches.get(1), branches.get(2).getBranchWithTheEnd()),
                  () -> assertEquals(List.of(), ((TreeADDPotential) opened.getNode("D").getPotential()).problems()));
    }

    @Test void aQuestionForAVariableThatIsNotAParentIsRefused() {
        branchesOnN().getFirst().setSubtree(new TreeADDQuestion(x, new ArrayList<>(List.of(
                new TreeADDBranch(new ArrayList<>(List.of(x.getStates())), table(c, 0.5, 0.5))))));

        assertEquals("The relation of C cannot be read: in its tree, under A = a0, then N in [0.0, 5.0), there is a"
                     + " question for X, which is not one of the variables the tree can ask for.", refusal());
    }

    @Test void aStateInTwoBranchesIsRefused() {
        treeOfC.getBranches().get(1).setStates(states(1, 0));

        assertEquals("The relation of C cannot be read: in its tree, the state a0 of A is in two branches.",
                     refusal());
    }

    @Test void intervalsThatShareValuesAreRefused() {
        branchesOnN().getFirst().setUpperBound(new Threshold(6, false));

        assertEquals("The relation of C cannot be read: in its tree, under A = a0, the branches [0.0, 6.0) and"
                     + " [5.0, 10.0] of N share values.", refusal());
    }

    @Test void anIntervalWrittenBackwardsIsRefused() {
        branchesOnN().getFirst().setLowerBound(new Threshold(7, false));

        assertEquals("The relation of C cannot be read: in its tree, the branch A = a0, then N in [7.0, 5.0) holds"
                     + " no value.", refusal());
    }

    @Test void aLabelThatTwoBranchesHaveIsRefused() {
        branchesOnN().getFirst().setLabel("L");

        assertEquals("The relation of C cannot be read: in its tree, two branches have the label L.", refusal());
    }

    @Test void aReferenceThatLeadsBackIsRefusedInsteadOfOverflowingTheStack() {
        treeOfC.getBranches().getFirst().setLabel("K");
        TreeADDBranch below = new TreeADDBranch(new Threshold(5, false), new Threshold(10, true), "K");
        branchesOnN().set(1, below);

        assertEquals("The relation of C cannot be read: in its tree, the branch A = a0, then N in [5.0, 10.0] uses"
                     + " the label K, which leads back to that branch.", refusal());
    }

    @Test void aReferenceWithoutItsLabelInAPolicyIsRefused() {
        policy.getBranches().getFirst().setLabel("Q");

        assertEquals("The relation of D cannot be read: in its tree, the branch A = a1 uses the label P, which no"
                     + " branch of the tree has.", refusal());
    }

    @Test void aStateWithoutABranchOpens() throws Exception {
        treeOfC.getBranches().remove(2);

        Potential opened = savedAndOpened().getNode("C").getPotential();

        assertEquals(2, ((TreeADDPotential) opened).getBranches().size());
    }

    @Test void aLabelWithBlanksAtItsEndsIsTheLabelWithoutThem() throws Exception {
        ProbNet opened = savedAndOpened("0.2", file -> file.replace("<Label>L</Label>", "<Label> L </Label>")
                                                         .replace("<Reference>L</Reference>",
                                                                  "<Reference>L </Reference>"));

        List<TreeADDBranch> branches = ((TreeADDPotential) opened.getNode("C").getPotential()).getBranches();
        assertAll(() -> assertEquals("L", branches.get(1).getLabel()),
                  () -> assertSame(branches.get(1), branches.get(2).getBranchWithTheEnd()));
    }

    @Test void aBranchWithAPotentialAndAReferenceIsRefused() {
        String message = refusal(file -> file.replace("<Label>L</Label>", "<Label>L</Label><Reference>P</Reference>"));

        assertTrue(message.matches("The relation of C cannot be read: the branch of its tree at line \\d+ has both a"
                                   + " Potential and a Reference, and it can only have one of them\\."), message);
    }

    @Test void aBranchWithNeitherAPotentialNorAReferenceIsRefused() {
        String message = refusal(file -> file.replace("<Reference>L</Reference>", ""));

        assertTrue(message.matches("The relation of C cannot be read: the branch of its tree at line \\d+ has neither"
                                   + " a Potential nor a Reference\\."), message);
    }

    @Test void aBranchWithoutThresholdsIsRefused() {
        String message = refusal(file -> file.replaceFirst("(?s)(<Branch>\\s*)<Thresholds>.*?</Thresholds>", "$1"));

        assertTrue(message.matches("The relation of C cannot be read: the branch of its tree at line \\d+ needs 2"
                                   + " thresholds, and it has 0\\."), message);
    }

    @Test void aTreeWithoutItsTopVariableIsRefused() {
        String message = refusal(file -> file.replaceFirst("<TopVariable[^>]*/>", ""));

        assertEquals("The file cannot be read: the relation of C has no TopVariable.", message);
    }
}
