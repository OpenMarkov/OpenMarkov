/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.inference.tasks.OptimalIntervention;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.gui.dialog.common.OkCancelDialog;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog that displays the optimal strategy (decision policies) computed by
 * inference, shown as a tree that can be expanded but not edited.
 */
@SuppressWarnings("serial") public class OptimalStrategyDialog extends OkCancelDialog {

	/**
	 * Creates the dialog for the strategy tree that {@code optimalIntervention} gives; {@code probNet} is the network
	 * whose variables the tree shows.
	 */
	public OptimalStrategyDialog(Window owner, ProbNet probNet, OptimalIntervention optimalIntervention)
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther {
		super(owner);
		StrategyTreePanel strategyPanel = new StrategyTreePanel(probNet, optimalIntervention.getOptimalIntervention());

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
		setTitle(stringDatabase.getString("Decision.ShowOptimalStrategy.Title"));
		setResizable(true);
	}

	/**
	 * Creates the dialog for {@code optimalStrategyTree}; {@code probNet} is the network whose variables the tree
	 * shows.
	 */
	public OptimalStrategyDialog(Window owner, ProbNet probNet, StrategyTree optimalStrategyTree) {
		super(owner);
		StrategyTreePanel strategyPanel = new StrategyTreePanel(probNet, optimalStrategyTree);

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
		setTitle(stringDatabase.getString("Decision.ShowOptimalStrategy.Title"));
		setResizable(true);
	}

}
