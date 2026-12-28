package org.openmarkov.learning.gui;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.gui.graphic.VisualNode;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.exception.CasesWithZeroProbabilityException;
import org.openmarkov.learning.core.exception.EmptyModelNetException;
import org.openmarkov.learning.core.exception.NodesWithoutProbabilityException;
import org.openmarkov.learning.core.exception.StatesNotInModelNetException;
import org.openmarkov.learning.core.exception.UnobservedVariablesException;
import org.openmarkov.learning.core.exception.ValuesOutsideTheIntervalsException;
import org.openmarkov.learning.core.preprocess.Discretization;
import org.openmarkov.learning.core.preprocess.FilterDatabase;
import org.openmarkov.learning.core.preprocess.MissingValues;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Handles the business logic of the learning workflow, separated from the
 * {@link LearningDialog} UI layer.
 */
public class LearningController {

    private LearningController() {
    }

    /**
     * Applies the preprocessing pipeline (variable filtering, missing-value
     * handling, discretization) to the raw case database.
     *
     * @param database            raw case database loaded from disk
     * @param selectedVariables   variables the user chose to include
     * @param missingValuesOptions per-variable missing-value strategy
     * @param discretizeOptions   per-variable discretization strategy
     * @param numIntervals        per-variable number of intervals (for discretization)
     * @param modelNet            optional model network (may be null)
     * @return the preprocessed, discretized {@link CaseDatabase}, which shares no variable with {@code database} nor
     * with {@code modelNet}
     * @throws ValuesOutsideTheIntervalsException if some value is outside the intervals of the model network
     */
    public static CaseDatabase preprocessDatabase(
            CaseDatabase database,
            List<Variable> selectedVariables,
            Map<String, MissingValues.Option> missingValuesOptions,
            Map<String, Discretization.Option> discretizeOptions,
            Map<String, Integer> numIntervals,
            ProbNet modelNet) throws ValuesOutsideTheIntervalsException {
        CaseDatabase preprocessed = FilterDatabase.filter(database, selectedVariables);
        preprocessed = MissingValues.process(preprocessed, missingValuesOptions);
        preprocessed = Discretization.process(preprocessed, discretizeOptions, numIntervals, modelNet);
        // The learned network takes its variables from here, and no other network can have the same ones
        List<Variable> variables = preprocessed.getVariables();
        for (int column = 0; column < variables.size(); column++) {
            preprocessed.setVariable(column, new Variable(variables.get(column)));
        }
        return preprocessed;
    }

    /**
     * Creates the learning algorithm with its parameters and initialises the {@link LearningManager} so it is ready
     * to call {@code learn()}.
     *
     * @param preprocessedDb preprocessed case database (from {@link #preprocessDatabase})
     * @param algorithm      the algorithm, with the parameters chosen by the user
     * @param modelNet       optional model network (may be null)
     * @param modelNetUse    how the model network should be used (may be null)
     * @param classVariable  class variable name for discriminative algorithms (may be null or empty)
     * @param progress       where the learning reads a request to stop
     * @return initialised {@link LearningManager}, ready to run
     */
    public static LearningManager initLearning(
            CaseDatabase preprocessedDb,
            ConfiguredLearningAlgorithm<?> algorithm,
            ProbNet modelNet,
            ModelNetUse modelNetUse,
            String classVariable,
            InferenceProgress progress) throws EmptyModelNetException, UnobservedVariablesException,
            NodesWithoutProbabilityException, StatesNotInModelNetException, CasesWithZeroProbabilityException,
            NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException,
            IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        LearningManager learningManager = new LearningManager(preprocessedDb, algorithm.description(), modelNet,
                                                              modelNetUse);
        LearningAlgorithm learningAlgorithm = algorithm.create(learningManager.getLearnedNet(), preprocessedDb);
        learningAlgorithm.setProgress(progress);
        if (classVariable != null && !classVariable.isEmpty()) {
            learningAlgorithm.setClassVariableName(classVariable);
        }
        learningManager.init(learningAlgorithm);
        return learningManager;
    }

    /** @return whether the model network has this variable and discretizes it */
    public static boolean isDiscretizedInModelNet(ProbNet modelNet, Variable variable) {
        Node modelNode = modelNet.getNode(variable.getName());
        return modelNode != null && modelNode.getVariable().getVariableType() == VariableType.DISCRETIZED;
    }

    /**
     * Arranges all nodes of {@code networkEditorPanel} in a circle, placing
     * {@code classVariable} first (at the top) when it is present.
     *
     * @param networkEditorPanel       the learned network whose nodes are to be positioned
     * @param classVariable class-variable name, or empty/null for generative models
     */
    public static void placeNodesInCircle(NetworkEditorPanel networkEditorPanel, String classVariable) {
        List<VisualNode> nodes = new ArrayList<>();
        if (classVariable != null && !classVariable.isEmpty()) {
            nodes.add(networkEditorPanel.getVisualNetwork()
                                        .getVisualNodeOf(networkEditorPanel.getProbNet().getNode(classVariable)));
        }
        nodes.addAll(networkEditorPanel.getVisualNetwork().getAllNodes()
                            .stream()
                                       .filter(node -> !node.getNode().getName().equals(classVariable))
                            .toList());

        double radius = 250 + nodes.size() * 2;
        double margin = 100;
        Point2D center = new Point2D.Double(radius + margin, radius + margin);
        for (int i = 0; i < nodes.size(); ++i) {
            double rad = 2 * Math.PI * i / nodes.size();
            VisualNode visualNode = nodes.get(i);
            if (visualNode != null) {
                double posY = center.getY() - Math.cos(rad) * radius;
                double posX = center.getX() + Math.sin(rad) * radius;
                visualNode.setTemporalCoordinateX(posX);
                visualNode.setTemporalCoordinateY(posY);
                visualNode.getNode().setCoordinateX(posX);
                visualNode.getNode().setCoordinateY(posY);
            }
        }
    }

    /**
     * Formats an elapsed time as minutes, seconds and milliseconds, for example {@code 1' 5" 300 ms.}
     *
     * @param elapsedTimeMillis elapsed time in milliseconds
     * @return human-readable elapsed-time string
     */
    public static String formatElapsedTime(long elapsedTimeMillis) {
        int minutes = (int) (elapsedTimeMillis / 60000);
        elapsedTimeMillis -= minutes * 60000L;
        int seconds = (int) (elapsedTimeMillis / 1000);
        elapsedTimeMillis -= seconds * 1000L;
        return minutes + "' " + seconds + "\" " + elapsedTimeMillis + " ms.";
    }
}
