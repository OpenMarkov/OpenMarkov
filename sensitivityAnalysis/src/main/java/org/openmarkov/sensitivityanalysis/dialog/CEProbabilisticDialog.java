/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.sensitivityanalysis.dialog;

import org.openmarkov.gui.dialog.costeffectiveness.CEProbabilisticPanel;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.gui.loader.element.OpenMarkovLogoIcon;

import javax.swing.JDialog;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;

/**
 * Window with the scatter plot and the acceptability curve of the results of a probabilistic cost-effectiveness
 * analysis.
 *
 * @author jperez-martin
 */
public class CEProbabilisticDialog extends JDialog {

    /** Shows {@code results} in a new window of {@code owner}. */
    public CEProbabilisticDialog(Window owner, String title, CEPSAResults results) {
        super(owner);
        setTitle(title);
        setIconImage(OpenMarkovLogoIcon.getUniqueInstance().getOpenMarkovLogoIconImage16());
        setContentPane(new CEProbabilisticPanel(results));
        pack();

        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        Rectangle bounds = owner.getBounds();
        int width = screenSize.width / 2;
        int height = screenSize.height / 2;
        int x = bounds.x / 2 - width / 2;
        int y = bounds.y / 2 - height / 2;
        this.setBounds(x, y, width, height);
        setLocationRelativeTo(owner);
        setMinimumSize(new Dimension(width, height / 2));
        setResizable(true);
        repaint();
        pack();
        this.setVisible(true);
    }
}
