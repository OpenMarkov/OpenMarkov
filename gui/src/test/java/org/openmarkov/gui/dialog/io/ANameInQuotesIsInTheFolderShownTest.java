/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.io;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * On Windows, a name typed in quotes is taken without them, in the folder that the dialog shows.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANameInQuotesIsInTheFolderShownTest {

    @Test void theQuotesAreTakenAwayAndTheFolderIsKept(@TempDir File folder) {
        File asia = new File(folder, "asia.pgmx");

        assertEquals(asia, OMFileChooser.withoutQuotes(new File(folder, "\"asia.pgmx\""), folder));
        assertEquals(asia, OMFileChooser.withoutQuotes(new File("\"asia.pgmx\""), folder));
        assertEquals(asia, OMFileChooser.withoutQuotes(new File("\"" + asia.getPath() + "\""), new File("other")));
        assertEquals(asia, OMFileChooser.withoutQuotes(asia, new File("other")));
    }
}
