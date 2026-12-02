/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.gui.dialog.common.CommentHTMLScrollPane;
import org.openmarkov.core.localize.StringDatabase;

import javax.swing.*;
import javax.swing.border.LineBorder;

/**
 * Panel shown above the table of an ICI potential, with radio buttons to show
 * either the canonical parameters or the whole conditional probability table.
 * It also holds the groups net/compound, probabilities/values and
 * all/independent parameters, whose buttons are disabled.
 *
 * @author jlgozalo
 * @author maryebra
 * @version 1.0 jlgozalo
 */
public class ICIOptionsPanel extends JPanel {
	/**
	 * serial uid
	 */
	private static final long serialVersionUID = 1047978130482205148L;
	/**
	 * String database
	 */
	protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
	private int prevModelPolicySelected = -1;
	/**
	 * Specifies if the node whose additionalProperties are edited is new.
	 */
    private boolean newNode;
	/**
	 * buttongroups of the options *
	 */
	private ButtonGroup buttonGroupNetOrCompound = null;
	private ButtonGroup buttonGroupAllOrIndependent = null;
	private ButtonGroup buttonGroupTpcOrCanonical = null;
	private ButtonGroup buttonGroupProbabilityOrValue = null;
	/**
	 * radio buttons for the different options of the panel *
	 */
	private JRadioButton jRadioButtonNeto;
	private JRadioButton jRadioButtonCompound;
	private JRadioButton jRadioButtonTPC;
	private JRadioButton jRadioButtonCanonical;
	private JRadioButton jRadioButtonProbabilities;
	private JRadioButton jRadioButtonValues;
	private JRadioButton jRadioButtonIndependent;
	private JRadioButton jRadioButtonAll;
	/**
	 * the different options panel *
	 */
	private JPanel jPanelNetoOrCompound;
	private JPanel jPanelTpcOrCanonical;
	private JPanel jPanelProbabilityOrValue;
	private JPanel jPanelAllOrIndependant;
	/**
	 * Comment Scroll Panel box and its label
	 */
	private JLabel jLabelNodeRelationComment;
	private CommentHTMLScrollPane commentHTMLScrollPaneNodeProbsComment = null;
	/**
	 * object to manage the ItemChange events of the panel
	 */
	// private TablePotentialPanelListenerAssistant listener = null;
	private ICIOptionListenerAssistant listener = null;

	/**
	 * Creates an empty panel, without buttons, for a new node.
	 */
	public ICIOptionsPanel() {
		this(true); // new ElementObservable() );
	}

	/**
	 * Creates the panel and lays out its groups of option buttons. The node is not used.
	 */
	public ICIOptionsPanel(Node node) {
		this(true);// , notifier );
		this.listener = new ICIOptionListenerAssistant(this);
			initialize();
	}

	/**
	 * Creates an empty panel, without buttons, that only records whether the node is new.
	 *
	 * @param newNode true if the node is a new node; otherwise false
	 */
	public ICIOptionsPanel(final boolean newNode) {
		this.newNode = newNode;
	}

	/**
     * {@code Initialize}
	 * <p>
	 * initialize the layout for this panel
	 */
	private void initialize() {
		// setPreferredSize( new Dimension( 700, 375 ) );
        final GroupLayout groupLayout = new GroupLayout(this);
		groupLayout.setHorizontalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap().addGroup(
						groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
								groupLayout.createSequentialGroup()
										.addComponent(getJPanelTpcOrCanonical(), GroupLayout.PREFERRED_SIZE, 196,
												GroupLayout.PREFERRED_SIZE)
										.addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
										.addComponent(getJPanelNetoOrCompound(), GroupLayout.PREFERRED_SIZE, 137,
												GroupLayout.PREFERRED_SIZE)
										.addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
										.addComponent(getJPanelProbabilityOrValue(), GroupLayout.PREFERRED_SIZE, 151,
												GroupLayout.PREFERRED_SIZE)
										.addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
										.addComponent(getJPanelAllOrIndependant(), GroupLayout.DEFAULT_SIZE, 174,
												Short.MAX_VALUE))).addContainerGap()));
		groupLayout.setVerticalGroup(groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
				groupLayout.createSequentialGroup().addContainerGap().addGroup(
						groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING).addGroup(
								groupLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
										.addComponent(getJPanelAllOrIndependant(), GroupLayout.DEFAULT_SIZE, 58,
												Short.MAX_VALUE)
										.addComponent(getJPanelProbabilityOrValue(), GroupLayout.DEFAULT_SIZE, 58,
												Short.MAX_VALUE)
										.addComponent(getJPanelNetoOrCompound(), GroupLayout.DEFAULT_SIZE, 58,
												Short.MAX_VALUE)
										.addComponent(getJPanelTpcOrCanonical(), GroupLayout.DEFAULT_SIZE, 58,
												Short.MAX_VALUE))).addContainerGap()));
		setLayout(groupLayout);
	}

	/**
	 * @return the panel with the two buttons
	 */
	protected JPanel getJPanelTpcOrCanonical() {
		if (jPanelTpcOrCanonical == null) {
			jPanelTpcOrCanonical = new JPanel();
			jPanelTpcOrCanonical.setLayout(null);
			// jPanelTpcOrCanonical.setSize( 152, 58 );
			jPanelTpcOrCanonical.setBorder(new LineBorder(UIManager.getColor("List.dropLineColor"), 1, false));
			jPanelTpcOrCanonical.setName("jPanelTpcOrCanonical");
			initButtonGroupTpcOrCanonical();
			jPanelTpcOrCanonical.add(getJRadioButtonCanonical());
			jPanelTpcOrCanonical.add(getJRadioButtonTPC());
			jPanelTpcOrCanonical.setEnabled(true);
		}
		return jPanelTpcOrCanonical;
	}

	/**
	 * iniatilize the button group TPC or Canonical
	 */
	private void initButtonGroupTpcOrCanonical() {
		buttonGroupTpcOrCanonical = new ButtonGroup();
		buttonGroupTpcOrCanonical.add(getJRadioButtonTPC());
		buttonGroupTpcOrCanonical.add(getJRadioButtonCanonical());
	}

	/**
	 * @return the button for the TPC option to be displayed
	 */
	public JRadioButton getJRadioButtonTPC() {
		if (jRadioButtonTPC == null) {
			jRadioButtonTPC = new JRadioButton();
			jRadioButtonTPC.setBounds(1, 1, 189, 24);
			jRadioButtonTPC.setName("jRadioButtonTPC");
			jRadioButtonTPC.setText("New JRadioButton");
			jRadioButtonTPC.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonTPC.Text"));
			jRadioButtonTPC.addItemListener(this.listener);
			jRadioButtonTPC.setEnabled(true);
		}
		return jRadioButtonTPC;
	}

	/**
	 * @return the button for the Canonical option to be displayed
	 */
	public JRadioButton getJRadioButtonCanonical() {
		if (jRadioButtonCanonical == null) {
			jRadioButtonCanonical = new JRadioButton();
			jRadioButtonCanonical.setBounds(1, 25, 189, 24);
			jRadioButtonCanonical.setName("jRadioButtonCanonical");
			jRadioButtonCanonical.setText("New JRadioButton");
			jRadioButtonCanonical
					.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonCanonical.Text"));
			jRadioButtonCanonical.setEnabled(true);
			jRadioButtonCanonical.setSelected(true);
			jRadioButtonCanonical.addItemListener(this.listener);
		}
		return jRadioButtonCanonical;
	}

	/**
	 * @return the panel for net or compound values to be displayed
	 */
	protected JPanel getJPanelNetoOrCompound() {
		if (jPanelNetoOrCompound == null) {
			jPanelNetoOrCompound = new JPanel();
			jPanelNetoOrCompound.setLayout(null);
			// jPanelNetoOrCompound.setSize( 172, 58 );
			jPanelNetoOrCompound.setBorder(new LineBorder(UIManager.getColor("List.dropLineColor"), 1, false));
			jPanelNetoOrCompound.setName("jPanelNetoOrCompound");
			initButtonGroupNetOrCompound();
			jPanelNetoOrCompound.add(getJRadioButtonCompound());
			jPanelNetoOrCompound.add(getJRadioButtonNeto());
			jPanelNetoOrCompound.setEnabled(false);
		}
		return jPanelNetoOrCompound;
	}

	/**
	 * iniatilize the button group Net or Compound
	 */
	private void initButtonGroupNetOrCompound() {
		buttonGroupNetOrCompound = new ButtonGroup();
		buttonGroupNetOrCompound.add(getJRadioButtonNeto());
		buttonGroupNetOrCompound.add(getJRadioButtonCompound());
	}

	/**
	 * @return the button for the Net values to be displayed
	 */
	protected JRadioButton getJRadioButtonNeto() {
		if (jRadioButtonNeto == null) {
			jRadioButtonNeto = new JRadioButton();
			jRadioButtonNeto.setBounds(1, 1, 134, 24);
			jRadioButtonNeto.setName("jRadioButtonNeto");
			jRadioButtonNeto.setText("New JRadioButton");
			jRadioButtonNeto.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonNeto.Text"));
			// jRadioButtonNeto.addItemListener( this.listener );
			jRadioButtonNeto.setEnabled(false);
		}
		return jRadioButtonNeto;
	}

	/**
	 * @return the button for the Compound values to be displayed
	 */
	protected JRadioButton getJRadioButtonCompound() {
		if (jRadioButtonCompound == null) {
			jRadioButtonCompound = new JRadioButton();
			jRadioButtonCompound.setBounds(1, 25, 134, 24);
			jRadioButtonCompound.setName("jRadioButtonCompound");
			jRadioButtonCompound.setText("New JRadioButton");
			jRadioButtonCompound
					.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonCompound.Text"));
			// jRadioButtonCompound.addItemListener( this.listener );
			jRadioButtonCompound.setEnabled(false);
		}
		return jRadioButtonCompound;
	}

	/**
	 * @return the panel with the two buttons Probability or Value to be shown
	 */
	protected JPanel getJPanelProbabilityOrValue() {
		if (jPanelProbabilityOrValue == null) {
			jPanelProbabilityOrValue = new JPanel();
			jPanelProbabilityOrValue.setLayout(null);
			// jPanelProbabilityOrValue.setSize( 143, 58 );
			jPanelProbabilityOrValue.setBorder(new LineBorder(UIManager.getColor("List.dropLineColor"), 1, false));
			jPanelProbabilityOrValue.setName("jPanelProbabilityOrValue");
			initButtonGroupProbabilityOrValue();
			jPanelProbabilityOrValue.add(getJRadioButtonValues());
			jPanelProbabilityOrValue.add(getJRadioButtonProbabilities());
			jPanelProbabilityOrValue.setEnabled(false);// default
		}
		return jPanelProbabilityOrValue;
	}

	/**
	 * iniatilize the button group Probability Or Value
	 */
	private void initButtonGroupProbabilityOrValue() {
		buttonGroupProbabilityOrValue = new ButtonGroup();
		buttonGroupProbabilityOrValue.add(getJRadioButtonProbabilities());
		buttonGroupProbabilityOrValue.add(getJRadioButtonValues());
	}

	/**
	 * @return the button for the Probabilities values to be displayed
	 */
	protected JRadioButton getJRadioButtonProbabilities() {
		if (jRadioButtonProbabilities == null) {
			jRadioButtonProbabilities = new JRadioButton();
			jRadioButtonProbabilities.setBounds(1, 1, 149, 24);
			jRadioButtonProbabilities.setName("jRadioButtonProbabilities");
			jRadioButtonProbabilities.setText("New JRadioButton");
			jRadioButtonProbabilities
					.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonProbabilities." + "Text"));
			// jRadioButtonProbabilities.addItemListener( this.listener );
			jRadioButtonProbabilities.setEnabled(false);
		}
		return jRadioButtonProbabilities;
	}

	/**
	 * @return the button to show the table as values
	 */
	protected JRadioButton getJRadioButtonValues() {
		if (jRadioButtonValues == null) {
			jRadioButtonValues = new JRadioButton();
			jRadioButtonValues.setBounds(1, 25, 149, 24);
			jRadioButtonValues.setName("jRadioButtonValues");
			jRadioButtonValues.setText("New JRadioButton");
			jRadioButtonValues.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonValues.Text"));
			// jRadioButtonValues.addItemListener( this.listener );
			jRadioButtonValues.setEnabled(false);
		}
		return jRadioButtonValues;
	}

	/**
	 * @return a panel for all or independant buttons to be selected
	 */
	protected JPanel getJPanelAllOrIndependant() {
		if (jPanelAllOrIndependant == null) {
			jPanelAllOrIndependant = new JPanel();
			jPanelAllOrIndependant.setName("jPanelAllOrIndependant");
			jPanelAllOrIndependant.setLayout(null);
			// jPanelAllOrIndependant.setSize( 110, 58 );
			jPanelAllOrIndependant.setBorder(new LineBorder(UIManager.getColor("List.dropLineColor"), 1, false));
			jPanelAllOrIndependant.setName("jPanelAllOrIndependant");
			initButtonGroupAllOrIndependent();
			jPanelAllOrIndependant.add(getJRadioButtonAll());
			jPanelAllOrIndependant.add(getJRadioButtonIndependent());
			jPanelAllOrIndependant.setEnabled(false);
		}
		return jPanelAllOrIndependant;
	}

	/**
	 * iniatilize the button group All or Independent
	 */
	private void initButtonGroupAllOrIndependent() {
		buttonGroupAllOrIndependent = new ButtonGroup();
		buttonGroupAllOrIndependent.add(getJRadioButtonAll());
		buttonGroupAllOrIndependent.add(getJRadioButtonIndependent());
	}

	/**
	 * @return the button for the All parameters to be selected
	 */
	protected JRadioButton getJRadioButtonAll() {
		if (jRadioButtonAll == null) {
			jRadioButtonAll = new JRadioButton();
			jRadioButtonAll.setName("jRadioButtonAll");
			jRadioButtonAll.setText("New JRadioButton");
			jRadioButtonAll.setBounds(1, 1, 170, 24);
			jRadioButtonAll.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonAll.Text"));
			// jRadioButtonAll.addItemListener( this.listener );
			jRadioButtonAll.setEnabled(false);
			jRadioButtonAll.setSelected(false);
		}
		return jRadioButtonAll;
	}

	/**
	 * @return the button for the Independent parameters to be selected
	 */
	protected JRadioButton getJRadioButtonIndependent() {
		if (jRadioButtonIndependent == null) {
			jRadioButtonIndependent = new JRadioButton();
			jRadioButtonIndependent.setName("jRadioButtonIndependent");
			jRadioButtonIndependent.setText("New JRadioButton");
			jRadioButtonIndependent.setBounds(1, 25, 170, 24);
			jRadioButtonIndependent
					.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jRadioButtonIndependant.Text"));
			// jRadioButtonIndependent.addItemListener( this.listener );
			jRadioButtonIndependent.setEnabled(false);
		}
		return jRadioButtonIndependent;
	}

	/**
	 * @return label for the node relation comment
	 */
	protected JLabel getJLabelNodeRelationComment() {
		if (jLabelNodeRelationComment == null) {
			jLabelNodeRelationComment = new JLabel();
			jLabelNodeRelationComment.setName("jLabelNodeRelationComment");
			jLabelNodeRelationComment.setText("a Label");
			jLabelNodeRelationComment
					.setText(stringDatabase.getString("NodeProbsValuesTablePanel.jLabelNodeRelationComment.Text"));
		}
		return jLabelNodeRelationComment;
	}

	/**
	 * Returns the comment pane, creating it on the first call. It is not added to this panel.
	 *
	 * @return the comment HTML scroll pane.
	 */
	protected CommentHTMLScrollPane getCommentHTMLScrollPaneNodeDefinitionComment() {
		if (commentHTMLScrollPaneNodeProbsComment == null) {
			commentHTMLScrollPaneNodeProbsComment = new CommentHTMLScrollPane();
			commentHTMLScrollPaneNodeProbsComment.setName("commentHTMLScrollPaneNodeProbsComment");
		}
		return commentHTMLScrollPaneNodeProbsComment;
	}

	protected int getPrevModelPolicySelected() {
		return prevModelPolicySelected;
	}

	protected void setPrevModelPolicySelected(int prevModelPolicySelected) {
		this.prevModelPolicySelected = prevModelPolicySelected;
	}

	/**
	 * Disables and deselects every option button, for a utility node.
	 */
	protected void hideElementsWhenIsUtilityNode() {
		// this.jLabelRelationType.setEnabled( false );
		// this.jRadioButtonOptimal.setEnabled( false );
		// this.jRadioButtonProbabilisticType.setEnabled( false );
		// this.jRadioButtonDeterministicType.setEnabled( false );
		hideAllOptionsPanels();
	}

	/**
	 * Disables and deselects every option button, for an optimal policy.
	 */
	protected void hideElementsWhenOptimalSelected() {
		// this.jLabelRelationType.setEnabled( false );
		// this.jRadioButtonProbabilisticType.setEnabled( false );
		// this.jRadioButtonDeterministicType.setEnabled( false );
		hideAllOptionsPanels();
	}

	protected void hideAllOptionsPanels() {
		this.jPanelTpcOrCanonical.setEnabled(false);
		this.jRadioButtonTPC.setEnabled(false);
		this.jRadioButtonTPC.setSelected(false);
		this.jRadioButtonCanonical.setEnabled(false);
		this.jRadioButtonCanonical.setSelected(false);
		this.jPanelNetoOrCompound.setEnabled(false);
		this.jRadioButtonNeto.setEnabled(false);
		this.jRadioButtonNeto.setSelected(false);
		this.jRadioButtonCompound.setEnabled(false);
		this.jRadioButtonCompound.setSelected(false);
		this.jPanelProbabilityOrValue.setEnabled(false);
		this.jRadioButtonProbabilities.setEnabled(false);
		this.jRadioButtonProbabilities.setSelected(false);
		this.jRadioButtonValues.setEnabled(false);
		this.jRadioButtonValues.setSelected(false);
		this.jPanelAllOrIndependant.setEnabled(false);
		this.jRadioButtonAll.setEnabled(false);
		this.jRadioButtonAll.setSelected(false);
		this.jRadioButtonIndependent.setEnabled(false);
		this.jRadioButtonIndependent.setSelected(false);
	}

	public boolean isNewNode() {
		return newNode;
	}

	public void setNewNode(boolean newNode) {
		this.newNode = newNode;
	}
}
