/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.logging;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The console shows only informative messages, warnings and errors, while the log that the user can save from the
 * unexpected error dialog keeps the debug messages too.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class DebugMessagesStayOutOfTheConsoleTest {

    @Test
    void theConsoleLeavesOutDebugMessages() {
        assertThat(LogManager.getContext(false)).isInstanceOf(LoggerContext.class);
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        assertThat(context.getConfiguration().getRootLogger().getAppenderRefs())
                .filteredOn(reference -> reference.getRef().equals("Console"))
                .extracting(AppenderRef::getLevel)
                .containsExactly(Level.INFO);
    }

    @Test
    void theSavedLogKeepsDebugMessages() {
        String message = "Debug message " + UUID.randomUUID();
        OpenMarkovLogger.LOGGER.debug(message);
        assertThat(OpenMarkovLogger.getCapturedLogs()).contains(message);
    }
}
