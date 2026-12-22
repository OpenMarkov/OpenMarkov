/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.CycleLength.Unit;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A network of events is saved with its unit of time in lower case and without a length. The files that have the unit
 * in upper case and a length are still read, and the other temporal networks are still saved that way.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANetworkOfEventsIsSavedWithOnlyItsUnitOfTimeTest {

    private static final String OLD_FORM = "<TimeUnit Value=\"1.0\" unit=\"YEAR\"/>";

    @TempDir Path folder;

    @ParameterizedTest @EnumSource(Unit.class)
    void anOldFileIsReadAndSavedInTheNewForm(Unit unit) throws Exception {
        String old = Files.readString(Path.of(getClass().getClassLoader().getResource("DES-illness.pgmx").toURI()));
        assertTrue(old.contains(OLD_FORM), "the file has the old form");
        Path oldFile = folder.resolve("old.pgmx");
        Files.writeString(oldFile, old.replace(OLD_FORM, "<TimeUnit Value=\"1.0\" unit=\"" + unit.name() + "\"/>"));

        ProbNet network = read(oldFile);
        assertEquals(unit, network.getCycleLength().getUnit());

        Path newFile = folder.resolve("new.pgmx");
        new PGMXWriter_1_0().write(newFile.toString(), network, List.of());
        String word = unit == Unit.MILISECOND ? "millisecond" : unit.name().toLowerCase(Locale.ROOT);
        assertTrue(Files.readString(newFile).contains("<TimeUnit unit=\"" + word + "\" />"));
        assertEquals(unit, read(newFile).getCycleLength().getUnit());
    }

    @Test
    void aNetworkWithCyclesKeepsTheirLength() throws Exception {
        ProbNet network = new ProbNet(MIDType.getUniqueInstance());
        network.setCycleLength(new CycleLength(Unit.MONTH, 6));
        Path file = folder.resolve("cycles.pgmx");

        new PGMXWriter_1_0().write(file.toString(), network, List.of());

        assertTrue(Files.readString(file).contains("<TimeUnit unit=\"MONTH\" Value=\"6.0\" />"));
        assertEquals(6, read(file).getCycleLength().getValue());
    }

    private static ProbNet read(Path file) throws Exception {
        return new PGMXReader().read(file.toUri().toURL()).probNet();
    }
}
