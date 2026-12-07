/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.dialog.common.PrefixedDataTablePanel;
import org.openmarkov.core.localize.StringDatabase;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.List;

/**
 * Panel to set the parents of a node.
 *
 * @author jlgozalo
 * @version 1.0
 */
public class NodeParentsPanel extends JPanel implements ItemListener {
	/** Smallest size the panel prefers; it grows when its content needs more. */
	private static final Dimension SMALLEST_PREFERRED_SIZE = new Dimension(700, 300);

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
	 * Table where the parents are shown.
	 */
	private PrefixedDataTablePanel prefixedDataTablePanelParentsTable;
	/**
	 * Label for the table
	 */
	private JLabel jLabelNodeParentsTable;
	/**
	 * Object where all information will be saved.
	 */
	private Node node = null;
	/**
	 * Specifies if the node whose additionalProperties are edited is new.
	 */
    private boolean newNode;

	/**
	 * constructor without construction parameters
	 */
	public NodeParentsPanel() {
		this(false);// , new ElementObservable());
	}

	/**
	 * Creates the panel and lays out its table of parents, which stays empty
	 * until {@link #setFieldsFromProperties(Node)} is called.
	 */
	public NodeParentsPanel(Node node) {// , ElementObservable notifier) {
		this(false);// , notifier);
		this.node = node;
			initialize();
	}

	/**
	 * Creates an empty panel, without table, that only records whether the node is new.
	 *
	 * @param newNode - true if the node is a new node; otherwise false
	 */
	public NodeParentsPanel(final boolean newNode) {// , ElementObservable notifier) {
		this.newNode = newNode;
		// this.notifier = notifier;
		setName("NodeParentsPanel");
	}

	/**
	 * Returns an array of arrays of objects that contains in each row the name
	 * and the title of each node of the arraylist.
	 *
	 * @param nodes arraylist of nodes.
	 * @return an array of arrays of objects that contains the name and the
	 * title of the nodes.
	 */
	private static Object[][] fillArrayWithNodes(List<Node> nodes) {
        int i;
        int l = nodes.size();
        Object[][] result = new Object[l][2];
		for (i = 0; i < l; i++) {
			result[i][0] = "p_" + i; // internal name for the parent
			result[i][1] = nodes.get(i).getName();
		}
		return result;
	}

	/**
     * {@code Initialize}
	 * <p>
	 * initialize the layout for this panel
	 */
	private void initialize() {
        final GroupLayout groupLayout = new GroupLayout(this);
		groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap()
						.addComponent(getJLabelNodeParentsTable(), GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE,
								GroupLayout.PREFERRED_SIZE).addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
						.addComponent(getPrefixedDataTablePanelParentsTable(), GroupLayout.DEFAULT_SIZE, 484,
								Short.MAX_VALUE).addContainerGap()));
		groupLayout.setVerticalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap().addGroup(
						groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
								.addComponent(getPrefixedDataTablePanelParentsTable(), GroupLayout.PREFERRED_SIZE, 229,
										GroupLayout.PREFERRED_SIZE).addComponent(getJLabelNodeParentsTable()))
						.addContainerGap(14, Short.MAX_VALUE)));
		setLayout(groupLayout);
	}

	/**
	 * @return The JLabel node parents table
	 */
	protected JLabel getJLabelNodeParentsTable() {
		if (jLabelNodeParentsTable == null) {
			jLabelNodeParentsTable = new JLabel();
			jLabelNodeParentsTable.setName("jLabelNodeParentsTable");
			jLabelNodeParentsTable.setText("a Label");
			jLabelNodeParentsTable.setText(
					StringDatabase.getUniqueInstance().getString("NodeParentsPanel.jLabelNodeParentsTable.Text"));
		}
		return jLabelNodeParentsTable;
	}

	/**
	 * This method initializes prefixedDataTablePanelParentsTable
	 * @return a new parents table.
	 */
	protected PrefixedDataTablePanel getPrefixedDataTablePanelParentsTable() {
		if (prefixedDataTablePanelParentsTable == null) {
			prefixedDataTablePanelParentsTable = new PrefixedDataTablePanel(node, new String[] { "",
					StringDatabase.getUniqueInstance().getString(
							"NodeParentsPanel.prefixedDataTablePanelParentsTable.Columns.Name.Text") },
					new Object[][] {}, new Object[][] {}, StringDatabase.getUniqueInstance()
					.getString("NodeParentsPanel.prefixedDataTablePanelParentsTable.Title"), true);// ,
			// notifier);
			prefixedDataTablePanelParentsTable.setName("prefixedDataTablePanelParentsTable");
		}
		return prefixedDataTablePanelParentsTable;
	}

	/**
	 * Returns the node whose parents this panel shows.
	 */
	public Node getNetworkProperties() {
		return node;
	}

	/**
	 * Sets the node of this panel; the table is not refreshed.
	 *
	 * @param nodeProperties the nodeProperties to set
	 */
	public void setNodeProperties(final Node nodeProperties) {
		this.node = nodeProperties;
	}

	public boolean isNewNode() {
		return newNode;
	}

	public void setNewNode(boolean newNode) {
		this.newNode = newNode;
	}

	/**
	 * Invoked when an item has been selected.
	 *
	 * @param e event information.
	 */
	@Override public void itemStateChanged(ItemEvent e) {
		subItemStateChanged(e);
	}

	/**
	 * Invoked when an item has been selected. This method must be overridden in
	 * subclasses to listen to their combobox components.
	 *
	 * @param e event information.
	 */
	protected void subItemStateChanged(ItemEvent e) {
	}

	/**
	 * Fills the table with the names of the parents of the given node.
	 *
	 * @param node node whose parents are shown.
	 */
	public void setFieldsFromProperties(Node node) {
		getPrefixedDataTablePanelParentsTable().setData(fillArrayWithNodes(node.getParents()));
		// getPrefixedDataTablePanelParentsTable().setPrefixedData(
		// fillArrayWithNodeWrapper(node.getPossibleParents()));
	}
}
