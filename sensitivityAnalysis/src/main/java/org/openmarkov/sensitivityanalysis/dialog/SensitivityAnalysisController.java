/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.sensitivityanalysis.dialog;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.inference.CEPSAResults;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.gui.dialog.common.LongTask;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEPSA;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;
import org.openmarkov.sensitivityanalysis.exceptions.UncertainParameterException;
import org.openmarkov.sensitivityanalysis.model.AnalysisType;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisConfiguration;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisModel;

import javax.swing.JDialog;
import java.awt.Window;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller of the sensitivity analysis dialog: it holds the network of the current editor, its findings before the
 * resolution, its named uncertain parameters and the analysis model, and opens the dialogs with the results.
 *
 * @author jperez-martin
 */
public class SensitivityAnalysisController {

	/**
	 * Sensitivity analysis model
	 */
	private SensitivityAnalysisModel sensitivityAnalysisModel;

	/**
	 * Configuration of the selected analysis type
	 */
	private SensitivityAnalysisConfiguration configuration;

	/**
	 * Network
	 */
	private ProbNet probNet;

	/**
	 * Pre-resolution evidence in the network
	 */
	private EvidenceCase preResolutionEvidence;

	/**
	 * Uncertain parameters of the network
	 */
	private HashMap<String, UncertainParameter> uncertainParameters;

	/**
	 * Ordered names of uncertain parameters
	 */
	private List<String> orderedUncertainParametersKeys;

	/**
	 * Launched analysis dialogs
	 */
	private List<JDialog> sensitivityAnalysisPlots;

	/**
	 * Owner window
	 */
	private Window owner;

	/**
	 * Reads the network of the current editor, a copy of its findings before the resolution and its named uncertain
	 * parameters; without an open network they stay {@code null} or empty.
	 *
	 * @param owner window that owns the dialogs with the results
	 */
	public SensitivityAnalysisController(Window owner) {
		this.owner = owner;
		this.sensitivityAnalysisModel = new SensitivityAnalysisModel();
		this.configuration = new SensitivityAnalysisConfiguration();
		this.uncertainParameters = new HashMap<>();
		this.sensitivityAnalysisPlots = new ArrayList<>();
        
        boolean isOpenNet = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().getCurrentNetworkEditorPanel()
				!= null;
		if (isOpenNet) {
            this.probNet = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().getCurrentNetworkEditorPanel()
                                                     .getProbNet();
            this.preResolutionEvidence = new EvidenceCase(
                    MainGUI.INSTANCE.mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel().getEditorPanel()
                                              .getEvidenceManager().getPreResolutionEvidence());
            this.configuration.setIsUnicriterion(this.probNet.getInferenceOptions()
                                                             .getMultiCriteriaOptions()
                                                             .getMulticriteriaType() == MulticriteriaOptions.Type.UNICRITERION);

			// Get uncertain Parameters from the ProbNet
			List<UncertainParameter> listUncertainParameters = SystematicSampling
					.getUncertainParameters(this.probNet);
			// Gets the named uncertain parameters of the network
			LinkedHashMap<String, UncertainParameter> named = byLabel(listUncertainParameters);
			this.uncertainParameters.putAll(named);
			orderedUncertainParametersKeys = new ArrayList<>(named.keySet());
		}
	}

	/**
	 * The named parameters, in their order, by the name the analysis shows, which is also set as the label of each
	 * parameter. Two parameters with the same name, which a file can bring, are told apart by the name of the first
	 * variable of their potential, and by a number if that is not enough (error 308).
	 */
	public static LinkedHashMap<String, UncertainParameter> byLabel(List<UncertainParameter> parameters) {
		Map<String, Long> timesOfEachName = parameters.stream()
				.filter(UncertainParameter::hasName)
				.collect(Collectors.groupingBy(UncertainParameter::getName, Collectors.counting()));
		LinkedHashMap<String, UncertainParameter> byLabel = new LinkedHashMap<>();
		for (UncertainParameter parameter : parameters) {
			if (!parameter.hasName()) {
				continue;
			}
			String label = timesOfEachName.get(parameter.getName()) == 1
					? parameter.getName()
					: parameter.getName() + " [" + parameter.getPotential().getVariable(0).getName() + "]";
			// Still repeated within the same node
			String uniqueLabel = label;
			for (int copy = 2; byLabel.containsKey(uniqueLabel); copy++) {
				uniqueLabel = label + " (" + copy + ")";
			}
			parameter.setLabel(uniqueLabel);
			byLabel.put(uniqueLabel, parameter);
		}
		return byLabel;
	}

	public SensitivityAnalysisModel getSensitivityAnalysisModel() {
		return sensitivityAnalysisModel;
	}

	public SensitivityAnalysisConfiguration getConfiguration() {
		return configuration;
	}

	public void setConfiguration(SensitivityAnalysisConfiguration configuration) {
		this.configuration = configuration;
	}

	public ProbNet getProbNet() {
		return probNet;
	}

	public void setProbNet(ProbNet probNet) {
		this.probNet = probNet;
	}

	public HashMap<String, UncertainParameter> getUncertainParameters() {
		return uncertainParameters;
	}

	/**
	 * Runs the analysis with the model parameters and {@code evidence} as the findings before the resolution, and
	 * shows the results in a dialog
	 *
	 * @throws IncompatibleEvidenceException if the findings of {@code evidence} are impossible
	 * @throws UncertainParameterException.ProbabilityAboveOne if the interval of a probability parameter goes above 1
	 */
    public void runAnalysis(EvidenceCase evidence) throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, NotSupportedOperationException, ConstraintViolatedException, UncertainParameterException.ProbabilityAboveOne {
		VEPropagation.refuseImpossibleFindings(probNet, evidence);
		JDialog sensitivityAnalysisResultsDialog = null;
		AnalysisType sensitivityAnalysisType = sensitivityAnalysisModel.getAnalysisType();
		if (sensitivityAnalysisType != AnalysisType.CEPLANE) {
			refuseProbabilitiesAboveOne(sensitivityAnalysisModel.getSelectedUncertainParametersXAxis(),
										sensitivityAnalysisModel.getHorizontalAxisVariation());
		}
		if (sensitivityAnalysisType == AnalysisType.MAP) {
			refuseProbabilitiesAboveOne(sensitivityAnalysisModel.getSelectedUncertainParametersYAxis(),
										sensitivityAnalysisModel.getVerticalAxisVariation());
		}
        if (sensitivityAnalysisType == AnalysisType.TORNADO_SPIDER) {
			sensitivityAnalysisResultsDialog = new TornadoSpiderDialog(owner, probNet, evidence,
					sensitivityAnalysisModel);
        } else if (sensitivityAnalysisType == AnalysisType.PLOT) {
			sensitivityAnalysisResultsDialog = new PlotDialog(owner, probNet, evidence,
					sensitivityAnalysisModel);
        } else if (sensitivityAnalysisType == AnalysisType.MAP) {
			sensitivityAnalysisResultsDialog = new MapDialog(owner, probNet, evidence,
					sensitivityAnalysisModel);
        } else if (sensitivityAnalysisType == AnalysisType.CEPLANE) {
			sensitivityAnalysisResultsDialog = new CEProbabilisticDialog(owner,
					"OpenMarkov - " + StringDatabase.getUniqueInstance().getString("SensitivityAnalysis.Title")
							+ " - " + probNet.getName(),
					probabilisticCEAnalysis(owner, probNet, evidence, sensitivityAnalysisModel));
        } else if (sensitivityAnalysisType == AnalysisType.SPIDER_CE) {
			sensitivityAnalysisResultsDialog = new CESpiderDialog(owner, probNet, evidence,
					sensitivityAnalysisModel);
		}
		this.sensitivityAnalysisPlots.add(sensitivityAnalysisResultsDialog);
	}

	/**
	 * @throws UncertainParameterException.ProbabilityAboveOne for the first probability among {@code parameters} whose
	 *                                                         interval with {@code variation} goes above 1
	 */
	static void refuseProbabilitiesAboveOne(List<UncertainParameter> parameters, AxisVariation variation)
			throws UncertainParameterException.ProbabilityAboveOne {
		for (UncertainParameter parameter : parameters) {
			double maximum = variation.getMaxValue(parameter);
			if (parameter.isProbabilityParameter() && maximum > 1) {
				throw new UncertainParameterException.ProbabilityAboveOne(parameter.getLabel(), maximum);
			}
		}
	}

	/**
	 * Runs the probabilistic cost-effectiveness analysis of the decision of {@code model}, with its number of
	 * simulations, its seed and, if it asks for them, several threads. It runs as a {@link LongTask}: when it takes
	 * long, the user sees how many simulations are done and can stop it.
	 *
	 * @param owner window that owns the dialog with the progress
	 */
	public static CEPSAResults probabilisticCEAnalysis(Window owner, ProbNet probNet,
														EvidenceCase preResolutionEvidence, SensitivityAnalysisModel model)
			throws NonProjectablePotentialException, IncompatibleEvidenceException,
			NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		VECEPSA analysis = new VECEPSA(probNet);
		analysis.setPreResolutionEvidence(preResolutionEvidence);
		analysis.setDecisionVariable(model.getDecisionVariable());
		analysis.setNumSimulations(model.getNumberOfIterationsSimulations());
		analysis.setUseMultithreading(model.isMultithreading());
		analysis.setSeed(model.getSeed());
		try {
			return LongTask.run(owner, StringDatabase.getUniqueInstance().getString("SensitivityAnalysis.Title"),
								analysis.getProgress(),
								() -> CEPSAResults.fromPotentials(model.getDecisionVariable(),
																  analysis.getCEPPotentials()));
		} catch (NonProjectablePotentialException | IncompatibleEvidenceException
				 | NotEvaluableNetworkException.NotApplicableNetwork | ConstraintViolatedException
				 | RuntimeException failure) {
			throw failure;
		} catch (Exception failure) {
			throw new IllegalStateException(failure);
		}
	}

	/** Reads again the pre-resolution evidence that the network of the window has now. */
	public void readPreResolutionEvidenceFromNetwork() {
		this.preResolutionEvidence = new EvidenceCase(
				MainGUI.INSTANCE.mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel().
						getEditorPanel().getEvidenceManager().getPreResolutionEvidence());
	}

	public EvidenceCase getPreResolutionEvidence() {
		return this.preResolutionEvidence;
	}

	public void setPreResolutionEvidence(EvidenceCase preResolutionEvidence) {
		this.preResolutionEvidence = preResolutionEvidence;
	}

	/**
	 * Closes all the dialogs with results that this controller has opened.
	 */
	public void closeAllPlots() {
		for (JDialog sensitivityAnalysisPlot : sensitivityAnalysisPlots) {
			sensitivityAnalysisPlot.dispose();
		}
	}

	public List<String> getOrderedUncertainParametersKeys() {
		return orderedUncertainParametersKeys;
	}
}
