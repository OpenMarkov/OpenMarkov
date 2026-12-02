/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.dialog.common.PrefixedOtherPropertiesTablePanel;
import org.openmarkov.core.localize.StringDatabase;

import javax.swing.*;

/**
 * Tab of {@link NetworkPropertiesDialog} that shows the additional properties of a network, those not managed by
 * OpenMarkov directly, in a table with the name and the value of each one. The user can add, remove, edit and move
 * them; each change is applied to the network at once.
 *
 * @author jlgozalo
 * @version 1.0 jlgozalo initial
 */
public class NetworkOtherPropertiesPanel extends JPanel {
	private static final long serialVersionUID = 2760077067652885395L;
	/**
	 * label for the table to show the other properties
	 */
	private JLabel jLabelOtherPropertiesTable = null;
	/**
	 * table to show the other properties
	 */
	private PrefixedOtherPropertiesTablePanel otherPropertiesTablePanel = null;

	private final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	
	private ProbNet probNet = null;

	/**
	 * constructor without construction parameters
	 */
	public NetworkOtherPropertiesPanel() {
		this.setName("NetworkOtherPropertiesPanel");
		initialize();
	}
	
	/**
	 * Attaches the table to the network and shows its additional properties; from then on, the changes made in the
	 * table are applied to it.
	 *
	 * @param probNetProperties the ProbNet to get the properties from
	 */
	public void setProbNetProperties(final ProbNet probNetProperties) {
		this.probNet = probNetProperties;
		otherPropertiesTablePanel.setProperties(probNetProperties);
	}

	/**
	 * init the layout for this panel: the label, and to its right the table panel, which holds the table and its
	 * buttons.
	 */
	private void initialize() {
        final GroupLayout groupLayout = new GroupLayout(this);
		groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap()
						.addComponent(getJLabelOtherPropertiesTable(), GroupLayout.DEFAULT_SIZE,
								GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
						.addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
						.addComponent(getOtherPropertiesTablePanel(), GroupLayout.DEFAULT_SIZE,
								GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addContainerGap()));
		groupLayout.setVerticalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap().addGroup(
						groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING, false)
								.addComponent(getJLabelOtherPropertiesTable(), GroupLayout.Alignment.LEADING,
										GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
								.addComponent(getOtherPropertiesTablePanel(), GroupLayout.Alignment.LEADING,
										GroupLayout.DEFAULT_SIZE, 274, Short.MAX_VALUE))
						.addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
		setLayout(groupLayout);
	}

	/**
	 * This method initialises jLabelOtherPropertiesTable
	 *
	 * @return the JLabel for the Other Properties Table
	 */
	private JLabel getJLabelOtherPropertiesTable() {
		if (jLabelOtherPropertiesTable == null) {
			jLabelOtherPropertiesTable = new JLabel();
			jLabelOtherPropertiesTable.setName("jLabelOtherPropertiesTable");
			jLabelOtherPropertiesTable.setVerticalTextPosition(SwingConstants.TOP);
			jLabelOtherPropertiesTable.setVerticalAlignment(SwingConstants.TOP);
			jLabelOtherPropertiesTable.setText("a Label :");
			jLabelOtherPropertiesTable
					.setText(stringDatabase.getString("NetworkOtherPropertiesPanel.jLabelOtherPropertiesTable.Text"));
		}
		return jLabelOtherPropertiesTable;
	}

	/**
	 * This method initialises otherPropertiesTable.
	 *
	 * @return the PrefixedOtherPropertiesTablePanel for the other properties of
	 * the network
	 */
	private PrefixedOtherPropertiesTablePanel getOtherPropertiesTablePanel() {
		if (otherPropertiesTablePanel == null) {
            String[] columnNames = new String[]{stringDatabase.getString(
                    "NetworkOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyIdColumn"),
					stringDatabase.getString(
                            "NetworkOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyNameColumn"),
					stringDatabase.getString(
                            "NetworkOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyValueColumn"),
					// dialogStringResource
                    // .getValuesInAString("NetworkOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyTypeColumn)
			};
			otherPropertiesTablePanel = new PrefixedOtherPropertiesTablePanel(columnNames, new Object[][] {},
					stringDatabase
							.getString("NetworkOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyIdColumn.Prefix"),
					true, probNet);
			/*otherPropertiesTablePanel = new NetworkOtherPropertiesKeyTablePanel(columnNames, new Object[][] {},
					stringDatabase
							.getString("NetworkOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyIdColumn.Prefix"),
					true);*/// ,
			// notifier);
			// //
			// true
			// =>
			// not
			// show
			// the
			// id
			// column
		}
		return otherPropertiesTablePanel;
	}
}


