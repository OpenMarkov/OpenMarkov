/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.costeffectiveness;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.network.StrategyTreePanel;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog that displays a cost-effectiveness intervention strategy as a tree that can be expanded but not edited.
 */
@SuppressWarnings("serial") public class InterventionDialog extends OkCancelDialog {

	/**
	 * Builds the dialog for {@code strategyTree}, which must not be {@code null}; {@code probNet} gives the nodes of
	 * the variables of the strategy.
	 */
	public InterventionDialog(Window owner, ProbNet probNet, StrategyTree strategyTree) {
		super(owner);
		StrategyTreePanel strategyPanel = new StrategyTreePanel(probNet, strategyTree);

		setMinimumSize(new Dimension(500, 500));
		JPanel panel = new JPanel(new BorderLayout());
		panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
		strategyPanel.setMinimumSize(new Dimension(450, 400));
		panel.add(strategyPanel, BorderLayout.CENTER);

		add(panel);
		pack();

		Toolkit toolkit = Toolkit.getDefaultToolkit();
		Dimension screenSize = toolkit.getScreenSize();
		int x = (int) (screenSize.getWidth() - getSize().getWidth()) / 2;
		int y = (int) (screenSize.getHeight() - getSize().getHeight()) / 2;
		setLocation(new Point(x, y));
		setTitle(stringDatabase.getString("Decision.Intervention.Title"));
		setResizable(true);
	}

}
