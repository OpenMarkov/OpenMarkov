/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.testTags.TestSpeed;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes to the file named by the system property {@code editDecisions.out} whether each of many edits on many
 * networks would be accepted, and otherwise what refuses it. No edit is done. The files written before and after a
 * change in the code are equal if the change alters no answer. Without the property it does nothing.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
@EnabledIfSystemProperty(named = "editDecisions.out", matches = ".+")
class TheAnswerToEveryEditIsWrittenDownTest {

    private static final int MOST_NODES = 60;

    @Test void theAnswerToEveryEditIsWrittenDown() throws Exception {
        Map<String, EditsOnSampleNetworks.Builder<ProbNet>> networks = EditsOnSampleNetworks.networks();
        // In parallel, but written in the order of the names
        List<String> answers = networks.entrySet().stream().toList().parallelStream()
                                       .map(network -> new Questions().about(network.getKey(), network.getValue()))
                                       .toList();
        try (Writer writer = Files.newBufferedWriter(Path.of(System.getProperty("editDecisions.out")))) {
            for (String answer : answers) {
                writer.write(answer);
            }
        }
    }
    /** The questions about one network and their answers. */
    private static final class Questions extends EditsOnSampleNetworks {

        private final StringBuilder out = new StringBuilder();
        private String networkName;

        String about(String name, Builder<ProbNet> source) {
            try {
                askAboutTheNetwork(name, source);
            } catch (Exception e) {
                throw new IllegalStateException("asking about " + name, e);
            }
            return this.out.toString();
        }

        private void askAboutTheNetwork(String name, Builder<ProbNet> source) throws Exception {
            ProbNet network;
            try {
                network = source.build();
            } catch (Exception e) {
                this.out.append(name + "\tNOT READ\t" + e.getClass().getSimpleName() + "\n");
                return;
            }
            if (network.getNumNodes() > MOST_NODES) {
                return;
            }
            this.networkName = name;
            askEveryEdit(network);
            for (Map.Entry<String, Function<ProbNet, PNConstraint>> added : ADDED.entrySet()) {
                ProbNet constrained = source.build();
                constrained.addConstraint(added.getValue().apply(constrained));
                this.networkName = name + " + " + added.getKey();
                if (added.getKey().equals("OnlyDiscreteVariables") || added.getKey().equals("OnlyContinuousVariables")) {
                    askEveryEditExceptThoseOfLinks(constrained); // these two constraints look at no link
                } else {
                    askEveryEdit(constrained);
                }
            }
        }

        private void askEveryEdit(ProbNet network) {
            NetworkSnapshot before = NetworkSnapshot.of(network);
            linkEdits(network, sortedNodes(network));
            assertUnchanged(before);
            askEveryEditExceptThoseOfLinks(network);
        }

        private void askEveryEditExceptThoseOfLinks(ProbNet network) {
            NetworkSnapshot before = NetworkSnapshot.of(network);
            editsExceptThoseOfLinks(network);
            assertUnchanged(before);
        }


        private void assertUnchanged(NetworkSnapshot before) {
            assertTrue(before.takeAgain().changeSince(before).isEmpty(), "asking has changed " + this.networkName);
        }
        @Override void edit(String edit, String arguments, Builder<PNEdit> builder) {
            String line = this.networkName + "\t" + edit + "\t" + arguments + "\t" + answer(builder);
            this.out.append(line.replaceAll("\\R", " ")).append("\n");
        }

        private static String answer(Builder<PNEdit> builder) {
            try {
                PNEdit edit = builder.build();
                ConstraintChecker checker = new ConstraintChecker(edit.getProbNet());
                edit.checkConstraints(checker);
                if (checker.getViolations().isEmpty()) {
                    return "OK";
                }
                return checker.getViolations().stream()
                              .map(EditsOnSampleNetworks::described)
                              .sorted()
                              .collect(Collectors.joining(" | "));
            } catch (Exception e) {
                return "THROWS " + e.getClass().getSimpleName();
            }
        }
    }
}
