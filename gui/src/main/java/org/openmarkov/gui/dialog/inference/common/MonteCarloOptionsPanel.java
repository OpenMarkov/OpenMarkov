/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.inference.common;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.component.NumericSpinner;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.nio.file.Path;

/**
 * Panel with the options/parameters for Monte Carlo Simulations.
 * There are three types of options: those which establish how the simulation is carried out and what is calculated,
 * those which determine how this simulation is logged (log options), and the input file of the simulation
 * @version 1.3
 */
public class MonteCarloOptionsPanel extends JPanel implements ActionListener {

	/**
	 * ProbNet to simulate
	 */
	private ProbNet probNet;

	/**
	 * Monte Carlo options to carry out the simualtion
	 */
	private MonteCarloOptions monteCarloOptions;

//	/**
//	 * JPanel when the Monte Carlo simulation options are depicted
//	 */
//	private JPanel monteCarloOptionsPanel;

	/**
	 * Label for number of series of simulations
	 */
	private JLabel numSeriesLabel;

	/**
	 * Number of series of simulations JTextField
	 */
	private JTextField numSeriesTextField;

	/**
	 * Label for number of simulations per series
	 */
	private JLabel numSimulationsLabel;

	/**
	 * JTextField for  number of simulations per series
	 */
	private JTextField numSimulationsTextField;

	/**
	 * JCheckBox for PSA; when checked, the series are the number of simulations for the PSA
	 */
	private JCheckBox psaCheckBox;

	private JCheckBox reproducibleCheckBox;

	private NumericSpinner<Long> seedSpinner;

//	/**
//	 * JCheckBox for PSA; when checked, the series are the number of simulations for the PSA
//	 */
//	private JLabel psaLabel;
//
	/**
	 * Panel for log options
	 */
	private JPanel desNetLogOptionsPanel;


	/**
	 * JCHeckBox for setting the "detailed textual log option"
	 */
	private JCheckBox textualLogCheckBox;


	//File Panel
	/**
	 * JPanel for setting the input file
	 */
	private JPanel inputFileJPanel = null;
	/**
	 * JButton for setting the input File
	 */
	private JButton addInputFileJButton = null;

	private JButton clearInputFileJButton = null;

	private Path inputFile = null;


	/**
	 * JTextField of the JButton for setting the input File
	 */
	private JTextField inputFileJTextField = null;


	/**
	 * Constructor of panel containing the monte carlo options. The panel works on a copy of the Monte Carlo options of
	 * the network.
	 *
	 * @param probNet probNet to be simulated
	 */
	public MonteCarloOptionsPanel(ProbNet probNet) {
		super();

		this.probNet = probNet;
		monteCarloOptions = probNet.getInferenceOptions().getMonteCarloOptions().clone();

		this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

		this.setBorder(new TitledBorder("Monte Carlo Options"));
		JPanel numSeriesPanel = new JPanel();
		numSeriesPanel.add(getJLabelNumSeries());
		numSeriesPanel.add(getNumSeriesTextField());
		JPanel numSimulationsPanel = new JPanel();
		numSimulationsPanel.add(getJLabelNumSimulations());
		numSimulationsPanel.add(getNumSimulationsTextField());
		JPanel firstLinePanel = new JPanel();
		firstLinePanel.setLayout(new BorderLayout());
		firstLinePanel.add(numSimulationsPanel,BorderLayout.WEST);
		firstLinePanel.add(numSeriesPanel,BorderLayout.EAST);
		this.add(firstLinePanel);
		JPanel secondLinePanel = new JPanel();
		secondLinePanel.add(getPsaCheckBox());
		secondLinePanel.add(Box.createRigidArea(new Dimension(20, 0)));
		secondLinePanel.add(getReproducibleCheckBox());
		secondLinePanel.add(new JLabel("Seed"));
		secondLinePanel.add(seedSpinner);
		this.add(secondLinePanel);


		this.add(Box.createRigidArea(new Dimension()));
		this.add(getDesNetLogOptionsPanel());
		this.add(Box.createRigidArea(new Dimension(0,10)));
		this.add(getInputFileJPanel());

	}


	/**
	 * This method delivers the monteCarloOptions set in this panel
	 * @return  the monteCarloOptions set in this panel
	 * @throws InvalidArgumentException if the number of individuals or of series is not an integer, 1 or more
	 */
	public MonteCarloOptions getMonteCarloOptions() {
		int numSeries = integerFromOneIn(numSeriesTextField, getJLabelNumSeries());
		int numSimulations = integerFromOneIn(numSimulationsTextField, getJLabelNumSimulations());
		this.monteCarloOptions.setNumSeries(numSeries);
		this.monteCarloOptions.setNumSimulations(numSimulations);
		this.monteCarloOptions.setPsa(getPsaCheckBox().isSelected());
		this.monteCarloOptions.setSeed(getReproducibleCheckBox().isSelected() ? seedSpinner.getCurrentValue() : null);
		this.monteCarloOptions.setTextualLog(textualLogCheckBox.isSelected());
		// set inputFile options
		this.monteCarloOptions.setInputFilePath(inputFile);
		return monteCarloOptions;
	}



	private static int integerFromOneIn(JTextField field, JLabel label) {
		String written = field.getText().strip();
		try {
			int number = Integer.parseInt(written);
			if (number >= 1) {
				return number;
			}
		} catch (NumberFormatException notAnInteger) {
			// rejected below
		}
		throw new InvalidArgumentException(written, label.getText(), "it must be a whole number, 1 or more");
	}

	/**
	 * This method returns the label for number of simulations
	 * @return the label for number of simulations
	 */
	private JLabel getJLabelNumSimulations() {
		if (numSimulationsLabel == null) {
			//TODO use stringDatabase
			numSimulationsLabel = new JLabel("Number of individuals");
		}
		return numSimulationsLabel;

	}


	/**
	 * This method returns the JTextField for number of simulations
	 * @return the JTextField for number of simulations
	 */
	private JTextField getNumSimulationsTextField() {

		if (numSimulationsTextField == null) {
			numSimulationsTextField = new JTextField();
			numSimulationsTextField.setText("" + this.monteCarloOptions.getNumSimulations());
			numSimulationsTextField.setColumns(10);
			numSimulationsTextField.setName("numSimulationsTextField");
		}
		return numSimulationsTextField;
	}


	/**
	 * This method returns the JLabel for number of series
	 * @return the label for number of series
	 */
	private JLabel getJLabelNumSeries() {
		if (numSeriesLabel == null) {
			//TODO use stringDatabase
			numSeriesLabel = new JLabel("Number of series");
		}
		return numSeriesLabel;

	}


	private JCheckBox getPsaCheckBox() {

		if (psaCheckBox == null) {
			psaCheckBox = new JCheckBox("Perform PSA", monteCarloOptions.isPsa());
			psaCheckBox.setName("psaCheckBox");
			psaCheckBox.setToolTipText("Probabilistic sensitivity analysis: each series takes its own values of the "
					+ "uncertain parameters");
		}
		return psaCheckBox;
	}

	/** The box that fixes the seed of the random numbers, which enables the field of the seed when it is ticked. */
	private JCheckBox getReproducibleCheckBox() {
		if (reproducibleCheckBox == null) {
			Long seed = monteCarloOptions.getSeed();
			seedSpinner = new NumericSpinner<>(Long.class);
			seedSpinner.setName("seedSpinner");
			seedSpinner.setValue(seed == null ? 0L : seed);
			seedSpinner.setEnabled(seed != null);
			reproducibleCheckBox = new JCheckBox("Reproducible", seed != null);
			reproducibleCheckBox.setName("reproducibleCheckBox");
			reproducibleCheckBox.setToolTipText("Use a fixed random seed so the simulation can be repeated exactly");
			reproducibleCheckBox.addActionListener(e -> seedSpinner.setEnabled(reproducibleCheckBox.isSelected()));
		}
		return reproducibleCheckBox;
	}

//	private JLabel getPsaLabel(){
//		if (psaLabel == null) {
//			//TODO use stringDatabase
//			psaLabel = new JLabel("Perform PSA");
//		}
//		return psaLabel;
//	}
//

	/**
	 * This method returns the JTextField for number of series
	 * @return the JTextField for number of series
	 */
	private JTextField getNumSeriesTextField() {

		if (numSeriesTextField == null) {
			numSeriesTextField = new JTextField();
			numSeriesTextField.setText("" + this.monteCarloOptions.getNumSeries());
			numSeriesTextField.setColumns(10);
			numSeriesTextField.setName("numSeriesTextField");
		}
		return numSeriesTextField;
	}

	/**
	 * This method returns panel for DesNet Log Options
	 * @return the panel for DesNet Log Options
	 */
	private JPanel getDesNetLogOptionsPanel() {
		if (desNetLogOptionsPanel == null) {
			desNetLogOptionsPanel = new JPanel();
			desNetLogOptionsPanel.setBorder( new TitledBorder("DES Inference Log Options"));
			desNetLogOptionsPanel.add(getTextualLogCheckBox());
		}
		return desNetLogOptionsPanel;
	}



	/**
	 * Returns the JCheckBox for the textual log, labelled "Generate evaluation algorithm trace"
	 * @return the JCheckBox for the textual log
	 */
	private JCheckBox getTextualLogCheckBox() {
		if (textualLogCheckBox == null) {
			//TODO use stringDatabase
			textualLogCheckBox = new JCheckBox("Generate evaluation algorithm trace", monteCarloOptions.isTextualLog());
		}

		return textualLogCheckBox;
	}


	/**
	 * This method returns the JPanel for the simulation input file
	 * @return the JPanel for the simulation input file
	 */
	private JPanel getInputFileJPanel(){
		if (inputFileJPanel == null) {
			inputFile = monteCarloOptions.getInputFilePath();
			inputFileJPanel = new JPanel();
			inputFileJPanel.setBorder( new TitledBorder("DES Input File"));
			inputFileJPanel.setLayout(new BorderLayout(0,5));
			inputFileJPanel.add(getJButtonAddInputFile(), BorderLayout.NORTH);
			inputFileJPanel.add(getJTextFieldInputFile(), BorderLayout.EAST);
			inputFileJPanel.add(getJButtonClearInputFile(), BorderLayout.WEST);

		}
		return inputFileJPanel;
	}

	/**
	 * This method returns the JButton for selecting the simulation input file
	 * @return the JButton to select the simulation input file
	 */
	private JButton getJButtonAddInputFile() {
		if (addInputFileJButton ==null) {
			addInputFileJButton = new JButton("Add Input File");
			addInputFileJButton.setActionCommand("AddInputFile");
			addInputFileJButton.addActionListener(this);
		}
		return addInputFileJButton;
	}


	/**
	 * This method returns the JButton for clearing the JText with the input data file
	 * @return the JButton to clear input file name
	 */
	private JButton getJButtonClearInputFile() {
		if (clearInputFileJButton  ==null) {
			clearInputFileJButton = new JButton("Clear");
			clearInputFileJButton.setActionCommand("ClearInputFile");
			clearInputFileJButton.addActionListener(this);
			if (inputFile == null) clearInputFileJButton.setEnabled(false);
		}
		return clearInputFileJButton;
	}




	/**
	 * This method returns the JTextField for selecting the simulation input file
	 * @return the JTextField to select the simulation input file
	 */
	private JTextField getJTextFieldInputFile() {
		if (inputFileJTextField ==null){
			inputFileJTextField = new JTextField();
//			inputFileJTextField.setVisible(false);
			inputFileJTextField.setEnabled(false);
			if (inputFile == null){
				inputFileJTextField.setText("");
			} else {
				inputFileJTextField.setText(inputFile.toString());
			}

		}
		return inputFileJTextField;
	}

	/**
	 * Action for the input file buttons. "Add Input File" lets the user choose a CSV file and writes its path in the
	 * panel; "Clear" removes it. The file is passed to the Monte Carlo options by {@link #getMonteCarloOptions()}.
	 * @param e actionEvent of the button
	 */
	public void actionPerformed(ActionEvent e) {

		JFileChooser fileChooser = new JFileChooser(".\\DESNetFiles\\InputFile") ;

		FileNameExtensionFilter filter = new FileNameExtensionFilter("*.csv", "csv");
		fileChooser.setFileFilter(filter);

		//Handle open button action.
		if (e.getActionCommand() == "AddInputFile") {
			int returnVal = fileChooser.showOpenDialog(MonteCarloOptionsPanel.this);
			if (returnVal == JFileChooser.APPROVE_OPTION) {
				inputFile= fileChooser.getSelectedFile().toPath();
				inputFileJTextField.setText(inputFile.toString());
				clearInputFileJButton.setEnabled(true);

			}
		}

		if (e.getActionCommand() == "ClearInputFile") {
			inputFile = null;
			inputFileJTextField.setText("");
			clearInputFileJButton.setEnabled(false);

		}
	}


}
