/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.network;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.util.List;

/**
 * Tab of {@link NetworkPropertiesDialog} that shows the agents of a network in a table where the user can add, rename,
 * remove and reorder them; each change is applied to the network at once, as an edit. The panel is empty for a network
 * that has no list of agents.
 */
public class NetworkAgentsPanel extends JPanel {
	
	private static final long serialVersionUID = 4263545721155432856L;	
	
	protected StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	
	private NetworkAgentsTablePanel newtworkAgentsTablePanel;
	private ProbNet probNet;
    
    /**
	 * Constructor. If the probNet admits agents and has a list of them, even an empty one, the panel is activated
	 */
	public NetworkAgentsPanel(ProbNet probNet) {
		this.setName("NetworkAgentsPanel");
		this.probNet = probNet;
		if(admitsAgents(probNet)) {
			initialize();			
		}
	}

	private static boolean admitsAgents(ProbNet probNet) {
		return probNet.isMultiagent() && probNet.getAgents() != null;
	}

	/**
	 * Gets the panel table and sets its properties  
	 */
	private void initialize() {
		add(getNetworkAgentsTablePanel());
		setFieldFromProperties(probNet);		
	}
	
	private void reset() {
		removeAll();
	}

	/**
	 * Gets the agents table
	 * 
	 * @return a table of agents
	 */
	private NetworkAgentsTablePanel getNetworkAgentsTablePanel() {
		if (newtworkAgentsTablePanel == null) {
			String[] columnNames = { "Key", "Agents" };
			newtworkAgentsTablePanel = new NetworkAgentsTablePanel(columnNames, probNet);
			newtworkAgentsTablePanel.setName("networkAgentsPanel");
			newtworkAgentsTablePanel.setBorder(new EmptyBorder(0, 0, 0, 0));
		}
		return newtworkAgentsTablePanel;
	}
	
	/**
	 * Fills the table with the names of the agents of {@code probNet}; does nothing if the network has no list of
	 * agents.
	 */
	public void setFieldFromProperties(ProbNet probNet) {
		// StringsWithProperties agents = probNet.getAgents();
		List<StringWithProperties> agents = probNet.getAgents();
		if (agents != null) {
			Object[][] data = new Object[agents.size()][1];
			for (int i = 0; i < agents.size(); i++) {
				data[i][0] = agents.get(i).getString();
			}
			// initialising data structure for the table model
			getNetworkAgentsTablePanel().setData(data);
		}
	}
	
	/**
	 * Empties the panel and, if {@code probNet} has a list of agents, fills it again for that network. The dialog
	 * calls it to know whether to show this tab.
	 *
	 * @return whether the panel applies to {@code probNet}, that is, whether the network admits agents and has a list of them
	 */
	public boolean update(ProbNet probNet) {
		this.probNet = probNet;
		this.reset();
		boolean isUsable = admitsAgents(probNet);
		if(isUsable) {
			initialize();
		}
		return isUsable;
	}

}
