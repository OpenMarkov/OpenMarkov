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
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;
import org.openmarkov.plugin.PluginSearch;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Undoing an edit must leave the network as it was, and redoing it, as the edit left it. Each case builds a small
 * network, creates one edit on it, writes the network, executes the edit, and then undoes, redoes and undoes again
 * through the history of the network, comparing the text written each time. The written file is the yardstick
 * because it already knows how to put a whole network into words; what it does not write, this test cannot see.
 *
 * @author Manuel Arias
 */
public class UndoRestoresTheNetworkTest {

    @TempDir Path directory;

    @Tag(TestSpeed.FAST)
    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    public void undoAndRedoLeaveTheNetworkAsItWasBeforeAndAfterTheEdit(EditUndoCases.Case testCase) throws Exception {
        PNEdit edit = testCase.build().create();
        ProbNet net = edit.getProbNet();
        net.getPNESupport().setWithUndo(true);

        String before = write(net, "before");
        edit.executeEdit();
        String after = write(net, "after");
        assertFalse(differences(before, after).isEmpty(),
                    testCase + ": the edit leaves the file as it was, so this case checks nothing");

        net.getPNESupport().undo();
        assertSameNetwork(before, write(net, "undone"), testCase + ": undoing did not restore the network");
        net.getPNESupport().redo();
        assertSameNetwork(after, write(net, "redone"), testCase + ": redoing did not leave what the edit left");
        net.getPNESupport().undo();
        assertSameNetwork(before, write(net, "undone again"), testCase + ": undoing again did not restore the network");
    }

    private static void assertSameNetwork(String expected, String actual, String message) {
        List<String> differences = differences(expected, actual);
        assertTrue(differences.isEmpty(), message + "\n" + String.join("\n", differences));
    }

    /**
     * The lines where the two networks differ, at most ten of them.
     */
    private static List<String> differences(String before, String after) {
        List<String> linesBefore = before.lines().toList();
        List<String> linesAfter = after.lines().toList();
        List<String> differences = new ArrayList<>();
        for (int line = 0; line < Math.max(linesBefore.size(), linesAfter.size()) && differences.size() < 10; line++) {
            String oneLine = line < linesBefore.size() ? linesBefore.get(line).strip() : "(no line)";
            String otherLine = line < linesAfter.size() ? linesAfter.get(line).strip() : "(no line)";
            if (!oneLine.equals(otherLine)) {
                differences.add("line " + (line + 1) + "   expected: " + oneLine + "   actual: " + otherLine);
            }
        }
        return differences;
    }

    /**
     * Every concrete edit of the core and gui modules has a case here, or is named in the list of the ones
     * without one. A new edit class with neither makes this test fail.
     */
    @Tag(TestSpeed.FAST)
    @Test public void everyEditOfTheCoreAndGuiModulesIsAccountedFor() {
        Set<String> named = cases().stream()
                                   .map(testCase -> testCase.edit().getSimpleName())
                                   .collect(Collectors.toSet());
        named.addAll(withoutACase());

        List<String> unaccounted = concreteEdits().stream()
                                                                 .filter(name -> !named.contains(name))
                                                                 .sorted()
                                                                 .toList();

        assertTrue(unaccounted.isEmpty(),
                "These edits have neither a case nor an entry in WITHOUT_A_CASE: " + unaccounted);
    }

    /** Nothing is declared twice, and everything declared exists. */
    @Tag(TestSpeed.FAST)
    @Test public void theDeclarationsMatchTheEditsThatExist() {
        List<String> cased = cases().stream()
                                     .map(testCase -> testCase.edit().getSimpleName())
                                     .toList();
        List<String> declaredTwice = cased.stream()
                                          .filter(withoutACase()::contains)
                                          .toList();
        assertTrue(declaredTwice.isEmpty(),
                "These edits have a case and are also listed as having none: " + declaredTwice);

        Set<String> existing = concreteEdits();
        List<String> gone = Stream.concat(withoutACase().stream(), cased.stream())
                                  .distinct()
                                  .filter(name -> !existing.contains(name))
                                  .sorted()
                                  .toList();
        assertTrue(gone.isEmpty(), "These edits are named here but the program no longer has them: " + gone);
    }

    private static Set<String> withoutACase() {
        Set<String> names = new TreeSet<>(EditUndoCases.WITHOUT_A_CASE.keySet());
        names.addAll(GuiEditUndoCases.WITHOUT_A_CASE.keySet());
        return names;
    }

    private static Set<String> concreteEdits() {
        return PluginSearch.init().childrenOf(PNEdit.class).stream()
                           .filter(edit -> edit.getPackageName().startsWith("org.openmarkov.core.action")
                                           || edit.getPackageName().startsWith("org.openmarkov.gui.action"))
                           .filter(edit -> !Modifier.isAbstract(edit.getModifiers()))
                           .filter(edit -> edit.getEnclosingClass() == null)
                           .map(Class::getSimpleName)
                           .collect(Collectors.toSet());
    }

    private String write(ProbNet net, String name) throws Exception {
        Path file = directory.resolve(name + ".pgmx");
        new PGMXWriter_1_0().write(file.toString(), net, List.of());
        return Files.readString(file);
    }

    private static List<EditUndoCases.Case> cases() {
        return Stream.concat(EditUndoCases.all().stream(), GuiEditUndoCases.all().stream()).toList();
    }
}
