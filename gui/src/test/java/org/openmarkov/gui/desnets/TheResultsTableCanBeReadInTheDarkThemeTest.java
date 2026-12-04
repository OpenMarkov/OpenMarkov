/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import com.formdev.flatlaf.FlatDarculaLaf;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.Criterion.CECriterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JTextPane;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * With the dark theme, the text of the headers and of the grey rows of the table of DES results contrasts with their
 * light background at least as much as text has to, 4.5 to 1. The lines between the cells, which have the colour that
 * covers most of the table, are not text.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheResultsTableCanBeReadInTheDarkThemeTest {

    private static final int WIDTH = 900;

    private static final int HEIGHT = 400;

    private static final int HEADER = 0xCFE3FD;

    private static final int GREY_ROW = 0xDDDDDD;

    private LookAndFeel lookAndFeel;

    @BeforeEach void useTheDarkTheme() throws Exception {
        lookAndFeel = UIManager.getLookAndFeel();
        UIManager.setLookAndFeel(new FlatDarculaLaf());
    }

    @AfterEach void restoreTheLookAndFeel() throws Exception {
        UIManager.setLookAndFeel(lookAndFeel);
    }

    @Test void theHeadersAndTheGreyRows() throws Exception {
        String table = DESResultsWindow.generateTable(fourSeries(), new boolean[] { true, false });
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> {
            JTextPane pane = new JTextPane();
            pane.setContentType("text/html");
            pane.setText(table);
            pane.setSize(WIDTH, HEIGHT);
            Graphics2D graphics = image.createGraphics();
            pane.paint(graphics);
            graphics.dispose();
        });

        int lines = mostCommonColour(image);
        assertTrue(textContrast(image, HEADER, lines) >= 4.5, "headers: " + textContrast(image, HEADER, lines));
        assertTrue(textContrast(image, GREY_ROW, lines) >= 4.5, "grey rows: " + textContrast(image, GREY_ROW, lines));
    }

    /** Four series of two options, with a discounted cost and an effectiveness. */
    private static SimulationSummaryResults fourSeries() {
        EqualCriterion cost = new EqualCriterion("cost");
        cost.setCECriterion(CECriterion.Cost);
        cost.setDiscount(0.03);
        EqualCriterion effectiveness = new EqualCriterion("effectiveness");
        effectiveness.setCECriterion(CECriterion.Effectiveness);
        List<EqualCriterion> criteria = List.of(cost, effectiveness);
        Variable therapy = new Variable("Therapy", "none", "drug");
        SimulationSummaryResults results = new SimulationSummaryResults(new InferenceOptions(), therapy, criteria);
        for (int series = 0; series < 4; series++) {
            results.addEmptySeries();
            for (int option = 0; option < 2; option++) {
                CriteriaValues values = new CriteriaValues(criteria);
                values.setValue(cost, 6000 + series, 5000 + series);
                values.setValue(effectiveness, 4 + option, 4 + option);
                results.addCriteriaValues(series, therapy.getStates()[option], 0, values);
            }
        }
        results.calculateStatisticalProperties();
        return results;
    }

    /**
     * The greatest contrast between {@code background} and a pixel that is not a line, in the rows where
     * {@code background} covers at least half the width.
     */
    private static double textContrast(BufferedImage image, int background, int lines) {
        double greatest = 1;
        for (int y = 0; y < HEIGHT; y++) {
            int covered = 0;
            for (int x = 0; x < WIDTH; x++) {
                if (rgb(image, x, y) == background) {
                    covered++;
                }
            }
            if (covered < WIDTH / 2) {
                continue;
            }
            for (int x = 0; x < WIDTH; x++) {
                if (rgb(image, x, y) != lines) {
                    greatest = Math.max(greatest, contrast(rgb(image, x, y), background));
                }
            }
        }
        return greatest;
    }

    private static int mostCommonColour(BufferedImage image) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                counts.merge(rgb(image, x, y), 1, Integer::sum);
            }
        }
        return counts.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    private static int rgb(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    /** The contrast ratio of two colours, from 1 (equal) to 21 (black and white). */
    private static double contrast(int one, int other) {
        double lighter = Math.max(luminance(one), luminance(other));
        double darker = Math.min(luminance(one), luminance(other));
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double luminance(int rgb) {
        return 0.2126 * channel(rgb >> 16) + 0.7152 * channel(rgb >> 8) + 0.0722 * channel(rgb);
    }

    private static double channel(int value) {
        double c = (value & 0xFF) / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
