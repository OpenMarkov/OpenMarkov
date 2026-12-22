/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.io;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.reader.RestrictionsThatAreNotZeroOrOne;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * OpenMarkov writes only 0 (incompatible) and 1 (compatible) in the restriction table of a link, but a file may hold
 * other numbers. The drawing of the link read 0.2 as incompatible, the evaluation as compatible, and closing the
 * restriction dialog removed the whole restriction (error 510 of the pending list). Now the reader opens each such
 * number as the nearer of the two, and the window is told which links had one.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ALinkRestrictionThatIsNotZeroOrOneIsReadAsTheNearerTest {

    private static final String DATING = "/networks/dan/DAN-dating.pgmx";

    /** The restriction tables of a file: the numbers of each {@code <Values>} of a link restriction. */
    private static final Pattern RESTRICTION_VALUES =
            Pattern.compile("(?s)(role=\"linkRestriction\">.*?<Values>)([^<]*)(</Values>)");

    @TempDir Path folder;

    private URL dating() {
        return getClass().getResource(DATING);
    }

    private ProbNet read(URL file) throws Exception {
        return new PGMXReader().read(file).probNet();
    }

    /** A copy of DAN-dating with {@code written} instead of each 0 of its restriction tables. */
    private URL datingWithRestrictionZerosWrittenAs(String written) throws Exception {
        String text = Files.readString(Path.of(dating().toURI()));
        Matcher restriction = RESTRICTION_VALUES.matcher(text);
        StringBuilder changed = new StringBuilder();
        while (restriction.find()) {
            String values = restriction.group(2).replace("0.0", written);
            restriction.appendReplacement(changed, Matcher.quoteReplacement(restriction.group(1) + values
                                                                                    + restriction.group(3)));
        }
        restriction.appendTail(changed);
        assertNotEquals(text, changed.toString());
        return write(changed.toString());
    }

    private URL write(String text) throws Exception {
        Path file = folder.resolve("DAN-dating.pgmx");
        Files.writeString(file, text);
        return file.toUri().toURL();
    }

    private static double utilityOf(ProbNet network) throws Exception {
        return new DANDecompositionIntoSymmetricDANsEvaluation(network).getUtility().getValues()[0];
    }

    @Test
    void aNumberBelowOneHalfIsIncompatibleAlsoForTheEvaluation() throws Exception {
        ProbNet original = read(dating());
        ProbNet withTwoTenths = read(datingWithRestrictionZerosWrittenAs("0.2"));

        assertEquals(utilityOf(original), utilityOf(withTwoTenths), 1e-6);
        List<Link<Node>> restricted = original.getLinks().stream().filter(Link::hasRestrictions).toList();
        assertEquals(9, restricted.size());
        for (Link<Node> link : restricted) {
            Link<Node> read = withTwoTenths.getLink(withTwoTenths.getNode(link.getFrom().getName()),
                                                    withTwoTenths.getNode(link.getTo().getName()), true);
            assertArrayEquals(link.getRestrictionsPotential().getValues(), read.getRestrictionsPotential().getValues(),
                              0, link.toString());
        }
    }

    @Test
    void closingTheRestrictionDialogLeavesTheRestrictionAsItWas() throws Exception {
        ProbNet withTwoTenths = read(datingWithRestrictionZerosWrittenAs("0.2"));

        for (Link<Node> link : withTwoTenths.getLinks().stream().filter(Link::hasRestrictions).toList()) {
            boolean totalRestriction = link.hasTotalRestriction();
            link.tryResetRestrictionsPotential();   // what the restriction dialog does when it closes
            assertTrue(link.hasRestrictions(), link.toString());
            assertEquals(totalRestriction, link.hasTotalRestriction(), link.toString());
        }
    }

    @Test
    void theWindowIsToldWhichLinksHaveSuchNumbers() throws Exception {
        List<String> found = RestrictionsThatAreNotZeroOrOne.in(datingWithRestrictionZerosWrittenAs("0.2"));

        assertEquals(9, found.size());
        assertTrue(found.contains("Accept → ToDo: 0.2 opened as 0"), found.toString());
        assertTrue(found.stream().allMatch(line -> line.endsWith(": 0.2 opened as 0")), found.toString());
    }

    @Test
    void aNumberFromOneHalfUpIsCompatible() throws Exception {
        String text = Files.readString(Path.of(dating().toURI()));
        String acceptToToDo = "<Variable name=\"Accept\" />\\s*<Variable name=\"ToDo\" />\\s*</Variables>\\s*<Values>";
        String changed = text.replaceFirst("(" + acceptToToDo + ")0.0 1.0 0.0 1.0</Values>", "$10.2 0.9 0.7 1</Values>");
        assertNotEquals(text, changed);
        URL file = write(changed);
        
        assertEquals(List.of("Accept → ToDo: 0.2 opened as 0, 0.9 opened as 1, 0.7 opened as 1"),
                     RestrictionsThatAreNotZeroOrOne.in(file));
        ProbNet network = read(file);
        Link<Node> link = network.getLink(network.getNode("Accept"), network.getNode("ToDo"), true);
        assertArrayEquals(new double[] {0, 1, 1, 1}, link.getRestrictionsPotential().getValues(), 0);
    }

    @Test
    void aFileWithOnlyZerosAndOnesGivesNoWarning() throws Exception {
        assertEquals(List.of(), RestrictionsThatAreNotZeroOrOne.in(dating()));
    }
}
