/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.menutoolbar.menu;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.toolplugin.ToolPlugin;

import javax.swing.JMenuItem;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the {@code Tools} menu, two tools of a group with the same priority are in the alphabetical order of their text,
 * whatever the order in which the program finds them.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ToolsWithTheSamePriorityAreInAlphabeticalOrderTest {

    private record Tool(String text, int priorityInGroup) implements ToolPlugin {
        @Override public JMenuItem toMenuItem(ToolContext context) {
            return new JMenuItem(this.text);
        }

        @Override public @NotNull ToolPluginGroup pluginGroup() {
            return ToolPluginGroup.PROCESSING;
        }
    }

    private static List<String> texts(List<Tool> tools) {
        return MainMenu.itemsInMenuOrder(tools, null).stream().map(JMenuItem::getText).toList();
    }

    @Test void theOrderDoesNotDependOnTheOrderInWhichTheToolsAreFound() {
        Tool evaluation = new Tool("Bayesian network evaluation", 4);
        Tool crossValidation = new Tool("Cross-validation", 4);
        Tool first = new Tool("Learning", 1);

        List<String> expected = List.of("Learning", "Bayesian network evaluation", "Cross-validation");
        assertEquals(expected, texts(List.of(crossValidation, evaluation, first)));
        assertEquals(expected, texts(List.of(evaluation, first, crossValidation)));
    }
}
