/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.configuration;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Whether the system is dark is answered from what the system last said, not by asking it again: after a notice of a
 * change, the answer is the one of the notice.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheSystemThemeIsRememberedTest {

    @Test void theAnswerIsTheOneOfTheLastNotice() {
        boolean atStart = Theme.OSisDark();
        try {
            // What the listener of the system theme does with a notice, here under «Light» so nothing is repainted
            Theme.mustFollowTheSystem(Theme.systemIsDark, Theme.LIGHT, !atStart);

            assertEquals(!atStart, Theme.OSisDark());
        } finally {
            Theme.systemIsDark.set(atStart);
        }
    }
}
