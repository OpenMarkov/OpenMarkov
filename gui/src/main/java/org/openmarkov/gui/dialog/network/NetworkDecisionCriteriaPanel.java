/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NetworkCurrency;
import org.openmarkov.core.model.network.ProbNet;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

/**
 * Tab of {@link NetworkPropertiesDialog} that shows the decision criteria of a network, in a table where the user can
 * add, rename, remove and reorder them and change their units, and the currency in which the costs of the network are
 * measured. Each change is applied to the network at once, as an edit. The panel is empty for a network that has only
 * chance nodes.
 */
public class NetworkDecisionCriteriaPanel extends JPanel {
	
	private static final long serialVersionUID = -6784346878691434149L;
	
	private DecisionCriteriaTablePanel decisionCriteriaTablePanel;
	
	private JPanel currencyPanel;
	
	/** The currency of each item of the selector; null for the item that says what the cost is measured in. */
	private final List<NetworkCurrency> currencyOfEachItem = new ArrayList<>();
	
	private boolean showingTheCurrency;
	
	protected StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	
	private ProbNet probNet;	
	private final Window parent;
    
    /**
	 * Constructor.
	 * If not a network of only chance nodes, the panel is initialized
	 *
	 * @param owner parent window
	 * @param probNet    the network whose decision criteria are shown
	 */
	public NetworkDecisionCriteriaPanel(Window owner, ProbNet probNet) {
		this.setName("NetworkDecisionCriteriaPanel");
		this.probNet = probNet;
		this.parent = owner;
		if(!probNet.onlyChanceNodes()) {			
			initialize();
		}		
	}

	/**
	 * Initialises the decision criteria table
	 */
	private void initialize() {
		add(getDecisionCriteriaTablePanel());
		setFieldFromProperties(probNet);
	}
	
	private void reset(){
		removeAll();
	}
	
	
	/**
	 * Gets the decision criteria table, creating it on the first call.
	 */
	private DecisionCriteriaTablePanel getDecisionCriteriaTablePanel() {
		if (decisionCriteriaTablePanel == null) {
			StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
			String[] columnNames = {
					stringDatabase.getString("NetworkDecisionCriteriaPanel.DecisionCriteria.ValuesTable.Columns.Id.Text"),
					stringDatabase.getString("NetworkDecisionCriteriaPanel.DecisionCriteria.ValuesTable.Columns.Name.Text"),
					stringDatabase.getString("NetworkDecisionCriteriaPanel.DecisionCriteria.ValuesTable.Columns.Unit.Text") };
			decisionCriteriaTablePanel = new DecisionCriteriaTablePanel(columnNames, probNet, parent);
			decisionCriteriaTablePanel.setName("DecisionCriteriaPanel");
			decisionCriteriaTablePanel.setBorder(new EmptyBorder(0, 0, 0, 0));
		}
		return decisionCriteriaTablePanel;
	}
	
	/**
	 * Fills the table with the name and the unit of each decision criterion of {@code probNet}; does nothing if the
	 * network has no list of criteria.
	 */
	public void setFieldFromProperties(ProbNet probNet) {
		// StringsWithProperties agents = probNet.getAgents();
		List<Criterion> decisionCriteria = probNet.getDecisionCriteria();
		if (decisionCriteria != null) {
			Object[][] data = new Object[decisionCriteria.size()][2];
			for (int i = 0; i < decisionCriteria.size(); i++) {
				data[i][0] = decisionCriteria.get(i).getCriterionName();
				data[i][1] = decisionCriteria.get(i).getCriterionUnit();
			}
			// initialising data structure for the table model
			getDecisionCriteriaTablePanel().setData(data);
		}
	}
	
	/**
	 * Empties the panel and, if {@code probNet} has nodes other than chance nodes, fills it again for that network.
	 * The dialog calls it to know whether to show this tab.
	 *
	 * @return whether the panel applies to {@code probNet}, that is, whether the network has nodes other than chance
	 * nodes
	 */
	public boolean update(ProbNet probNet) {
		this.probNet = probNet;
        this.reset();
		boolean isUsable = !probNet.onlyChanceNodes();
		if(isUsable) {
			initialize();
		}
		return isUsable;
	}

}
