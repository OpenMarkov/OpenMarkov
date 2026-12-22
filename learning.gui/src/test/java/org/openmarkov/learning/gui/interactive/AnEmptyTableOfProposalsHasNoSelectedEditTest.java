/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.gui.interactive;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * A table of proposals filled with no proposal has no selected edit, so «Block edit» and «Unblock edit» find nothing
 * to block or unblock.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnEmptyTableOfProposalsHasNoSelectedEditTest {

    @Test void itHasNoSelectedEdit() {
        EditProposalTable table = new EditProposalTable(null);
        table.fill(List.of());
        assertNull(table.getSelectedEdit());
        assertNull(table.getSelectedEditProposal());
    }
}
