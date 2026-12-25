package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TableWithEvents;
import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Vector;

/**
 * Panel for editing a {@link DistributionTablePotential}: two combo boxes to choose the distribution and its
 * parametrization and, below them, a {@link TableWithEventsPanel} with the parameters of the distribution.
 * @author cmyago
 * @version 1.2.1
 */
@SuppressWarnings("serial") public class DistributionTablePotentialPanel
		extends ProbabilityTablePanel implements ItemListener{

	private JPanel jDistributionAndParametrization;
	private JLabel jlDistribution;
	private JComboBox<String> jcDistribution;
	private JLabel jlParametrization;
	private JComboBox<String> jcParametrization;
	private TableWithEventsPanel tableWithEventsPanel;

	protected Node node;
	private PotentialsTablePanelOperations tablePotentialsPanelOperations;
	protected DistributionTablePotential tteTablePotential;
	protected TablePotential tablePotential;
	protected TableWithEvents tableWithEvents;
	protected ParametrizedFunctionManager parametrizedFunctionManager;

//	protected ProbDensFunctionManager distributionManager;
	protected ProbDensFunction distribution;

	/**
	 * Creates a DistributionTablePotentialPanel for eventNode. If eventNode stores a DistributionTablePotential, this is displayed.
	 * Otherwise a new DistributionTablePotential with the Exact distribution, on the same variables, becomes the
	 * potential of the node, without an edit, and is displayed.
	 * @param eventNode - event node which contains the DistributionTablePotential
	 */
	public DistributionTablePotentialPanel(Node eventNode)
	{
		super();
		this.node = eventNode;


        this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();

		//15/11/2023 -FIXME when creating the potential for first time a UniformPotential is created
		if (!(eventNode.getPotentials().get(0) instanceof DistributionTablePotential)) {
			tteTablePotential = new DistributionTablePotential(eventNode.getPotentials().get(0).getVariables());
			node.setPotential(tteTablePotential);
		}
		else
			tteTablePotential = (DistributionTablePotential) eventNode.getPotentials().get(0);
        tableWithEvents =  tteTablePotential.getTableWithEvents();

        setLayout(new BorderLayout());
		this.add(getjDistributionAndParametrization(),BorderLayout.PAGE_START);

		this.add( getTableWithEventsPanel(),BorderLayout.CENTER);

//		jsP = new JScrollPane();
//		jsP.setName("DistributionTablePotentialPanel.jsP");

		repaint();

	}


	/**
	 * Does nothing: the panel shows the potential it took in the constructor.
	 */
	@Override
	public void setData(Node node) {

	}

	@Override
	public void close() {

		getTableWithEventsPanel().close();
	}

	/**
	 * Returns the label for the distribution combobox
	 * @return the label for the distribution combobox
	 */
	protected JLabel getJlDistribution() {
		if (jlDistribution==null){
			jlDistribution = new JLabel("Distribution: ");
		}
		return jlDistribution;
	}

	/**
	 * Returns the combobox with the list of possible distributions, in the order of their texts
	 * @return the combobox with the list of possible distributions, in the order of their texts
	 */
	protected JComboBox<String> getJcDistribution() {

		parametrizedFunctionManager = ParametrizedFunctionManager.getUniqueInstance();
		String[] distributionNames = parametrizedFunctionManager.getDistributionsMap().keySet().stream()
				.sorted(Comparator.comparing(DistributionTexts::ofTableDistribution)).toArray(String[]::new);

		if (jcDistribution == null){
			jcDistribution = new JComboBox<String>(distributionNames);
			jcDistribution.setRenderer(new JComboBoxFunctionRender<String>(DistributionTexts::ofTableDistribution));
			jcDistribution.setSelectedItem(tteTablePotential.getDistributionName());
			jcDistribution.addItemListener(this);
		}

		return jcDistribution;
	}

	/**
	 * Populates jcParametrization with the parametrizations of selectedDistribution, in the order of their texts
	 * @param selectedDistribution distribution whose parametrizations are shown
	 */
	private void populateJcParametrization(String selectedDistribution){
			parametrizedFunctionManager = ParametrizedFunctionManager.getUniqueInstance();
			Map<String, List<String>> distributionsMap = parametrizedFunctionManager.getDistributionsMap();
			List<String> parametrizations = new ArrayList<>(distributionsMap.get(selectedDistribution));
			parametrizations.sort(Comparator.comparing(
					parametrization -> DistributionTexts.ofTableParametrization(selectedDistribution, parametrization)));
			jcParametrization.setModel( new DefaultComboBoxModel(new Vector<>( parametrizations )) );
			jcParametrization.setRenderer(new JComboBoxFunctionRender<String>(
					parametrization -> DistributionTexts.ofTableParametrization(selectedDistribution, parametrization)));
			jcParametrization.setSelectedItem(tteTablePotential.getParametrizationName());
	}

	/**
	 * Returns the label for the jcParametrization combobox
	 * @return the label for the jcParametrization combobox
	 */
	protected JLabel getJlParametrization() {
		if (jlParametrization==null){
			jlParametrization = new JLabel("Parametrization: ");
		}
		return jlParametrization;
	}

	/**
	 * Returns the combobox with the parametrizations for the distibution selected in jcDistribution
	 * @return the combobox with the parametrizations for the distibution selected in jcDistribution
	 */
	private JComboBox<String> getJcParametrization() {
		if (jcParametrization == null){
			jcParametrization = new JComboBox<String>();
			populateJcParametrization(jcDistribution.getSelectedItem().toString());
			jcDistribution.setSelectedItem(tteTablePotential.getParametrizationName());
			jcParametrization.addItemListener(this);
		}

		return jcParametrization;
	}

	/**
	 * Returns the panel with the comboboxes for distribution and parametrization
	 * @return the panel with the comboboxes for distribution and parametrization
	 */
	protected JPanel getjDistributionAndParametrization() {
		if (jDistributionAndParametrization ==null){
			jDistributionAndParametrization = new JPanel(new FlowLayout(FlowLayout.CENTER, 10,10));
			//Distribution label + combobox
			JPanel jDistribution = new JPanel(new FlowLayout(FlowLayout.LEFT, 5,10));
			jDistribution.add(getJlDistribution());
			jDistribution.add(getJcDistribution());

			//Parametrization label + combobox
			JPanel jParametrization = new JPanel(new FlowLayout(FlowLayout.LEFT, 5,10));
			jParametrization.add(getJlParametrization());
			jParametrization.add(getJcParametrization());

			//Ditribution + Parametrizatoin
			jDistributionAndParametrization.add(jDistribution);
			jDistributionAndParametrization.add(jParametrization);
		}

		return jDistributionAndParametrization;
	}




	protected TableWithEventsPanel getTableWithEventsPanel() {
		if (tableWithEventsPanel ==null) {
			tableWithEventsPanel =new TableWithEventsPanel(node, tableWithEvents,tteTablePotential.getNumericVariables() );
		}
		return tableWithEventsPanel;
	}


	/**
	 * Changes the distribution of the potential, directly and not through an edit, to the distribution and
	 * parametrization selected in the combo boxes, which sets its parameters to their default values, and shows them
	 * in a new table.
	 * @param e the event of either combo box
	 */
	@Override
	public void itemStateChanged(ItemEvent e)
	{
		String sDistribution = jcDistribution.getItemAt(getJcDistribution().getSelectedIndex());
		String sParametrization = jcParametrization.getSelectedItem().toString();
		// if the distribution combobox is changed
		if (e.getSource() == jcDistribution) {

			if (sDistribution.compareTo(tteTablePotential.getDistributionName()) != 0) {
				//Change parametrizations
				populateJcParametrization(sDistribution);
				sParametrization = jcParametrization.getSelectedItem().toString();

			}
		}
		//Change table
		tableWithEventsPanel.close();
		this.remove(tableWithEventsPanel);
		tableWithEventsPanel = null;
		tteTablePotential.changeDistribution(sDistribution,sParametrization);
		tableWithEvents = tteTablePotential.getTableWithEvents();
		tableWithEventsPanel = getTableWithEventsPanel();
		this.add(tableWithEventsPanel, BorderLayout.CENTER);
		this.revalidate();
		this.repaint();
	}
	
}




