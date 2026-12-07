/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.dialog.common.PrefixedOtherPropertiesTablePanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;

/**
 * Panel to set other additionalProperties in the node not managed by OpenMarkov
 * directly: a label and a table with the name and the value of each property,
 * with buttons to add, remove and move rows.
 *
 * @author jlgozalo
 * @version 1.0
 */
public class NodeOtherPropsTablePanel extends JPanel implements ItemListener {
	/** Smallest size the panel prefers; it grows when its content needs more. */
	private static final Dimension SMALLEST_PREFERRED_SIZE = new Dimension(700, 375);

	@Override public Dimension getPreferredSize() {
		Dimension preferred = super.getPreferredSize();
		return new Dimension(Math.max(preferred.width, SMALLEST_PREFERRED_SIZE.width),
		                     Math.max(preferred.height, SMALLEST_PREFERRED_SIZE.height));
	}

	/**
	 * serial uid
	 */
	private static final long serialVersionUID = 1047978130482205148L;
	/**
	 * String database
	 */
	protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	/**
	 * label for the table to show the other additionalProperties
	 */
	private JLabel jLabelOtherPropertiesTable = null;
	/**
	 * table to show the other additionalProperties
	 */
	private PrefixedOtherPropertiesTablePanel otherPropertiesTablePanel = null;
	//private NodeOtherPropertiesKeyTablePanel otherPropertiesTablePanel = null;
	/**
	 * Object where all information will be saved.
	 */
	private Node nodeProperties = null;
	/**
	 * Specifies if the node whose additionalProperties are edited is new.
	 */
    private boolean newNode;

	/**
	 * constructor without construction parameters
	 */
	public NodeOtherPropsTablePanel() {
		this(true);
	}

	/**
	 * This method initialises this instance.
	 *
	 * @param newNode true if the node is a new node; otherwise false
	 */
	public NodeOtherPropsTablePanel(final boolean newNode) {
		this.newNode = newNode;
		setName("NodeOtherPropsTablePanel");
			initialize();
	}

	/**
	 * Get the node Properties in this panel
	 *
	 * @return the nodeProperties
	 */
	public Node getNodeProperties() {
		return nodeProperties;
	}
	
	/**
	 * Sets the node of this panel and fills the table with its additional properties.
	 *
	 * @param nodeProperties the nodeProperties to set
	 */
	public void setNodeProperties(final Node nodeProperties) {
		this.nodeProperties = nodeProperties;
		otherPropertiesTablePanel.setProperties(nodeProperties);
	}

	public boolean isNewNode() {
		return newNode;
	}

	public void setNewNode(boolean newNode) {
		this.newNode = newNode;
	}

	/**
	 * init the layout for this panel: the label on the left and the table of
	 * properties on its right.
	 */
	private void initialize() {
        final GroupLayout groupLayout = new GroupLayout(this);
		groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap()
						.addComponent(getJLabelOtherPropertiesTable(), GroupLayout.DEFAULT_SIZE,
								GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
						.addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
						.addComponent(getOtherPropertiesTablePanel(), GroupLayout.PREFERRED_SIZE,
								GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE).addGap(61, 61, 61)));
		groupLayout.setVerticalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap().addGroup(
						groupLayout.createParallelGroup(GroupLayout.Alignment.TRAILING)
								.addComponent(getOtherPropertiesTablePanel(), GroupLayout.Alignment.LEADING,
										GroupLayout.DEFAULT_SIZE, 274, Short.MAX_VALUE)
								.addComponent(getJLabelOtherPropertiesTable(), GroupLayout.Alignment.LEADING))
						.addContainerGap(89, Short.MAX_VALUE)));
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
					.setText(stringDatabase.getString("NodeOtherPropertiesPanel.jLabelOtherPropertiesTable.Text"));
		}
		return jLabelOtherPropertiesTable;
	}

	/**
	 * This method initialises otherPropertiesTablePanel.
	 *
	 * @return the table of the additional properties of the node
	 */
	private PrefixedOtherPropertiesTablePanel getOtherPropertiesTablePanel() {
		if (otherPropertiesTablePanel == null) {
            String[] columnNames = new String[]{stringDatabase.getString(
                    "NodeOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyIdColumn"),
					stringDatabase.getString(
                            "NodeOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyNameColumn"),
					stringDatabase.getString(
                            "NodeOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyValueColumn"),
					// dialogStringResource
                    // .getValuesInAString("NodeOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyTypeColumn)
			};
			// ,
			otherPropertiesTablePanel = new PrefixedOtherPropertiesTablePanel(columnNames, new Object[][] {},
					stringDatabase.getString("NodeOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyIdColumn.Prefix"),
					true, nodeProperties);
			/*otherPropertiesTablePanel = new NodeOtherPropertiesKeyTablePanel(columnNames, new Object[][] {},
					stringDatabase.getString("NodeOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyIdColumn.Prefix"),
					true, nodeProperties);*/
			/*otherPropertiesTablePanel = new PrefixedOtherPropertiesTablePanel(columnNames, new Object[][] {},
					stringDatabase
							.getString("NodeOtherPropertiesPanel.OtherPropertiesTablePanel.PropertyIdColumn.Prefix"),
					true);*/
		}
		return otherPropertiesTablePanel;
	}

	/**
	 * Invoked when an item has been selected.
	 *
	 * @param e event information.
	 */
	@Override public void itemStateChanged(ItemEvent e) {
	}

	/**
	 * Fills the table with the additional properties of the given node, which
	 * becomes the node whose properties the table edits.
	 *
	 * @param nodeProperties node to read.
	 */
	public void setFieldsFromProperties(Node nodeProperties) {
		getOtherPropertiesTablePanel().setProperties(nodeProperties);
		//.setData( additionalProperties.getOtherProperties() );
	}
}
