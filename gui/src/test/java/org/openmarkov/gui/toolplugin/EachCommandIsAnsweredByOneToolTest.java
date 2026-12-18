/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.toolplugin;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;

import javax.swing.JMenuItem;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The main window finds the tool that answers a command, and refuses two tools that answer the same one.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EachCommandIsAnsweredByOneToolTest {

    private record Answering(ActionCommands command) implements CommandTool {
        @Override public JMenuItem toMenuItem(ToolContext context) {
            return new JMenuItem();
        }

        @Override public @NotNull ToolPluginGroup pluginGroup() {
            return ToolPluginGroup.UNCATEGORIZED;
        }

        @Override public int priorityInGroup() {
            return 0;
        }

        @Override public void run(ToolContext context) {
        }
    }

    @Test void theToolOfACommandIsFound() {
        Answering tool = new Answering(ActionCommands.SENSITIVITY_ANALYSIS);
        ToolPluginManager manager = new ToolPluginManager(List.of(tool));

        assertEquals(tool, manager.toolFor(ActionCommands.SENSITIVITY_ANALYSIS).orElseThrow());
        assertTrue(manager.toolFor(ActionCommands.COST_EFFECTIVENESS_DETERMINISTIC).isEmpty());
    }

    @Test void twoToolsForTheSameCommandAreRefused() {
        assertThrows(IllegalStateException.class,
                     () -> new ToolPluginManager(List.of(new Answering(ActionCommands.SENSITIVITY_ANALYSIS),
                                                         new Answering(ActionCommands.SENSITIVITY_ANALYSIS))));
    }
}
