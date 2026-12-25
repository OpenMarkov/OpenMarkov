/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.edition.networkEditorPanel;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.window.MainGUI;

import javax.swing.SwingUtilities;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * While a work changes the network in another thread, its tab neither paints it nor follows its edits; when the work
 * ends, the tab shows the network as it is.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class ANetworkThatAnotherThreadChangesIsNotPaintedTest {

    @Test void theTabWaitsForTheWorkToEnd() throws Exception {
        ProbNet net = new ProbNet();
        net.setName("changing");
        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "no", "yes");
        net.addNode(a, NodeType.CHANCE).setCoordinateX(100);
        net.addNode(b, NodeType.CHANCE).setCoordinateX(300);
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
            try {
                assertTrue(coloursPainted(tab) > 1);

                int[] during = tab.<int[], Exception>runChangingTheNetwork(null, "title", new InferenceProgress(), () -> {
                    new AddLinkEdit(net, a, b, true).executeEdit();
                    return new int[]{(int) coloursPainted(tab), tab.getVisualNetwork().getVisualLinks().size()};
                });

                assertEquals("[1, 0]", Arrays.toString(during));
                assertTrue(coloursPainted(tab) > 1);
                assertEquals(1, tab.getVisualNetwork().getVisualLinks().size());
                assertTrue(tab.getModified());

                net.getPNESupport().undo();
                assertEquals(0, tab.getVisualNetwork().getVisualLinks().size());
            } catch (Exception failure) {
                throw new IllegalStateException(failure);
            } finally {
                tab.closeWithoutAsking();
            }
        });
    }

    private static long coloursPainted(NetworkEditorPanel tab) {
        BufferedImage image = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
        tab.doPaint(image.createGraphics());
        return Arrays.stream(image.getRGB(0, 0, 600, 300, null, 0, 600)).distinct().count();
    }
}
