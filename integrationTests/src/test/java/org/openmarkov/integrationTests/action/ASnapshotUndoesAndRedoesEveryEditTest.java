/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * For every case of {@link EditUndoCases} and of {@link GuiEditUndoCases}, the difference between the
 * snapshots taken before and after the edit undoes and redoes it: the file written from the network is the same
 * as before the edit, or as after it. Nothing of the edit is used but its {@code executeEdit()}.
 *
 * @author Manuel Arias
 */
class ASnapshotUndoesAndRedoesEveryEditTest {

    /** The kinds of object a snapshot may keep by reference: those that nothing changes inside. */
    private static final List<Class<?>> KEPT_BY_REFERENCE = List.of(String.class, Number.class, Boolean.class,
            Character.class, Enum.class, Record.class, Class.class, VariableExpression.class, PNConstraint.class,
            NetworkType.class, ProbDensFunctionManager.class, PNESupport.class, ProbNet.class);

    @TempDir Path directory;

    @Tag(TestSpeed.FAST)
    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void theDifferenceBetweenTheSnapshotsUndoesAndRedoesTheEdit(EditUndoCases.Case testCase) throws Exception {
        PNEdit edit = testCase.build().create();
        ProbNet net = edit.getProbNet();
        String fileBefore = write(net);
        NetworkSnapshot before = NetworkSnapshot.of(net);

        edit.executeEdit();
        String fileAfter = write(net);
        NetworkSnapshot.Change change = before.takeAgain().changeSince(before);

        change.undo();
        assertEquals(fileBefore, write(net), testCase + ": undoing");
        change.redo();
        assertEquals(fileAfter, write(net), testCase + ": redoing");
        change.undo();
        assertEquals(fileBefore, write(net), testCase + ": undoing after redoing");
    }

    @Tag(TestSpeed.FAST)
    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void theSnapshotTakenBeforeTheEditPutsTheNetworkBack(EditUndoCases.Case testCase) throws Exception {
        PNEdit edit = testCase.build().create();
        ProbNet net = edit.getProbNet();
        String fileBefore = write(net);
        NetworkSnapshot before = NetworkSnapshot.of(net);

        edit.executeEdit();
        before.restore();

        assertEquals(fileBefore, write(net), testCase.toString());
    }

    @Tag(TestSpeed.FAST)
    @Test void theCasesKeepByReferenceOnlyObjectsThatNothingChangesInside() throws Exception {
        Set<String> unknown = new TreeSet<>();
        for (EditUndoCases.Case testCase : cases()) {
            PNEdit edit = testCase.build().create();
            addUnknownClasses(NetworkSnapshot.of(edit.getProbNet()), unknown);
            edit.executeEdit();
            addUnknownClasses(NetworkSnapshot.of(edit.getProbNet()), unknown);
        }
        assertTrue(unknown.isEmpty(), explain(unknown));
    }

    @Tag(TestSpeed.MEDIUM)
    @Test void theNetworksOfTheRepositoryKeepByReferenceOnlyObjectsThatNothingChangesInside() throws Exception {
        Path networks = Path.of(getClass().getClassLoader().getResource("networks/dan/DAN-dating.pgmx").toURI())
                            .getParent().getParent();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(networks)) {
            files = walk.filter(file -> file.toString().endsWith(".pgmx")).sorted().toList();
        }
        Set<String> unknown = new TreeSet<>();
        List<String> unread = new ArrayList<>();
        int read = 0;
        for (Path file : files) {
            if (Files.size(file) > 100_000) {
                continue;
            }
            ProbNet net;
            try {
                net = new PGMXReader().read(file.toUri().toURL()).probNet();
            } catch (Exception e) {
                unread.add(file.getFileName() + ": " + e.getClass().getSimpleName());
                continue; // some of these files are there because they cannot be read
            }
            read++;
            addUnknownClasses(NetworkSnapshot.of(net), unknown);
        }
        assertTrue(read >= 100, "only " + read + " networks of " + networks + " could be read; not read: " + unread);
        assertTrue(unknown.isEmpty(), explain(unknown));
    }

    private static void addUnknownClasses(NetworkSnapshot snapshot, Set<String> unknown) {
        for (Class<?> kept : snapshot.classesKeptByReference()) {
            if (KEPT_BY_REFERENCE.stream().noneMatch(known -> known.isAssignableFrom(kept))) {
                unknown.add(kept.getName());
            }
        }
    }

    private static String explain(Set<String> unknown) {
        return "A snapshot keeps objects of these classes by reference, so it does not put back what is inside "
               + "them. If something can change inside them, add the class to the classes of the state in "
               + "NetworkSnapshot; if nothing can, add it to the list of this test: " + unknown;
    }

    private String write(ProbNet net) throws Exception {
        Path file = directory.resolve("network.pgmx");
        new PGMXWriter_1_0().write(file.toString(), net, List.of());
        return Files.readString(file);
    }

    private static List<EditUndoCases.Case> cases() {
        return Stream.concat(EditUndoCases.all().stream(), GuiEditUndoCases.all().stream()).toList();
    }
}
