package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.EveryCycleHasAnEvent;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.DESSimulablePotential;
import org.openmarkov.core.model.network.potential.DistributionTablePotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TransitionTablePotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.gui.dialog.costeffectiveness.CEProbabilisticPanel;
import org.openmarkov.gui.dialog.node.PotentialEditPanel;
import org.openmarkov.inference.DES.DESRandomProvider;
import org.openmarkov.inference.DES.DESRecord;
import org.openmarkov.inference.DES.exception.ChanceNodeCannotBeDiscretized;
import org.openmarkov.inference.DES.exception.NodesCannotBeSimulated;
import org.openmarkov.inference.DES.exception.OnlyDESNetsAllowedException;
import org.openmarkov.inference.DES.exception.RelationCannotBeSimulated;
import org.openmarkov.inference.DES.exception.RelationDoesNotTakeEventsIntoAccount;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.ProgressMonitor;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Discrete-event simulation (DES) of a DES network: for each series, each individual and each option of the decision,
 * it runs the events until a terminal one or the time horizon, accrues the utilities of each criterion, and at the
 * end shows the results window.
 *
 * @author cmyago
 * @version 5.2
 */
public class DESInference {
    
    /**
     * Name of the only option of the decision variable created when the network has no decision node.
     */
    static String NODEC = "No Decision";
    /**
     * Network simulated.
     */
    private ProbNet probNet;
    /**
     * Inference and log options
     */
    private MonteCarloOptions monteCarloOptions;
    
    /**
     * Manages the external data (from an input file) to carry out the simulation
     */
    private DataFromFile dataFromFile;
    
    /**
     * Decision criteria
     */
    private List<EqualCriterion> criteria;
    //Time
    private double timeHorizon;
    /**
     * References to all DESRecords in the DESnet
     */
    private final List<DESRecord> desRecords = new ArrayList<>();
    /**
     * Results for every criterion in every simulation
     */
    SimulationSummaryResults simulationSummaryResults = null;

//Results
    /**
     * List of Decision Nodes
     */
    List<Node> lDecision = null;

//Logs
    /**
     * Currently only one decision node is considered
     */
    Node decisionNode = null;

//Decision - Currently there is only one decision although the algorithm may accept several decisions in the future.
//What about simulating several decisions at the same time by sampling them??
    /**
     * Variable of the Decision Node of the model
     */
    Variable decisionVariable = null;
    //Events
    private EventEvaluation eventEvaluation = null;
    //Chance
    private ChanceEvaluation chanceEvaluation = null;
    //Utility
    private UtilityEvaluation utilityEvaluation = null;
    //FIXME merge with OM Log;
    private DESLogTextWriter desLogTextWriter;
    
    private int progress;
    
    List<TablePotential> tablePotentials = null;
    
    //Constructor
    /**
     * Simulates {@code probNet} with the Monte Carlo options of its inference options and shows the results window,
     * which also has a cost-effectiveness plane when the options ask for a probabilistic sensitivity analysis or when
     * there are a criterion of cost and one of effectiveness. If the network cannot be simulated, a message tells the user why and nothing is
     * simulated.
     */
    public DESInference(ProbNet probNet, ProgressMonitor simulationProgressMonitor) throws OpenMarkovException, IOException {
        long start = System.currentTimeMillis();
        try {
            if (!initialize(probNet))
                return;
        } catch (OpenMarkovException e) {
            // Its text, which getMessage does not give
            JOptionPane.showMessageDialog(null, e.toString(), "Cannot simulate", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (monteCarloOptions.isPsa()) {
            
            ProbNet psaProbNet = probNet.copy();
            psaProbNet.getNodes(NodeType.EVENT);
            List<Node> eventNodes = psaProbNet.getNodes(NodeType.EVENT);
            
            //TablePotentials for DistributionTablePotentials
//                List<TablePotential>
            tablePotentials = psaProbNet.getPotentials()
                                        .stream()
                                        .filter(potential -> (potential instanceof DistributionTablePotential))
                                        .map(potential -> (DistributionTablePotential) potential)
                                        .map(DistributionTablePotential::getTablePotential)
                                        .collect(Collectors.toList());
            
            //TablePotentials for TransitionTablePotentials
            tablePotentials.addAll(
                    psaProbNet.getPotentials()
                              .stream()
                              .filter(potential -> (potential instanceof TransitionTablePotential))
                              .map(potential -> (TransitionTablePotential) potential)
                              .map(TransitionTablePotential::getTablePotential)
                              .collect(Collectors.toList())
            );
            
            //TablePotentials  ExactDistrPotential
            tablePotentials.addAll(
                    psaProbNet.getPotentials()
                              .stream()
                              .filter(potential -> (potential instanceof ExactDistrPotential))
                              .map(potential -> (ExactDistrPotential) potential)
                              .map(ExactDistrPotential::getTablePotential)
                              .collect(Collectors.toList())
            
            );
        }
        simulationProgressMonitor.setMaximum(monteCarloOptions.getNumSeries() * decisionVariable.getStates().length * monteCarloOptions.getNumSimulations());
        progress = 0;
        for (int series = 0; series < monteCarloOptions.getNumSeries(); series++) {
            if (monteCarloOptions.isPsa()) {
                tablePotentials.forEach(tablePotential -> samplePSATablePotential(tablePotential, ThreadLocalRandom.current()));
            }
            simulationSummaryResults.addEmptySeries();
            if (!simulateOneSeries(simulationProgressMonitor, series))
                return;
        }
        
        simulationSummaryResults.calculateStatisticalProperties();
        // Time after simulation
        double endSimulation = System.currentTimeMillis();
        desLogTextWriter.endLog();
        double elapsedTime = ((endSimulation - start) / 1000.0);
        
        //Simulation Time
        /*JOptionPane.showMessageDialog(null,
                "The simulation has ended. Simulation took " + ((endSimulation - start) / 1000) + " seconds.\n",
                "DES simulation",
                JOptionPane.INFORMATION_MESSAGE
        );*/
        //Showing results in a Window.
        String planeTitle = planeTabTitle(monteCarloOptions.isPsa(), simulationSummaryResults);
        showResultsWindow(elapsedTime, planeTitle, planeTitle == null ? null : costEffectivenessPanel());
        
        
    }
    
    /**
     * The title of the tab with the cost-effectiveness plane, or null for none: with PSA there is always one; without
     * it, when there are a criterion of cost and one of effectiveness.
     */
    static String planeTabTitle(boolean psa, SimulationSummaryResults results) {
        if (psa) {
            return "Probabilistic Sensitivity Analysis";
        }
        if (results.hasCostAndEffectiveness()) {
            return "Cost-effectiveness plane";
        }
        return null;
    }
    
    /**
     * The cost-effectiveness plane of the series, which can also show the individuals when there is only one, or a message when no criterion has the role of cost or none that of
     * effectiveness.
     */
    private JPanel costEffectivenessPanel() {
        if (simulationSummaryResults.hasCostAndEffectiveness()) {
            return simulationSummaryResults.getSeriesList().size() == 1
                    ? CEProbabilisticPanel.ofOneSeries(simulationSummaryResults.toCEPSAResults(),
                                                       simulationSummaryResults.individualsOfTheFirstSeries())
                    : new CEProbabilisticPanel(simulationSummaryResults.toCEPSAResults());
        }
        JPanel message = new JPanel(new BorderLayout());
        message.add(new JLabel("The cost-effectiveness plane needs a criterion whose role is cost and another whose "
                               + "role is effectiveness.", SwingConstants.CENTER), BorderLayout.CENTER);
        return message;
    }

    /**
     * Replaces each uncertain value of {@code tablePotential} with a fixed value sampled from it.
     */
    private void samplePSATablePotential(TablePotential tablePotential, Random random) {
        if (tablePotential.getUncertainValues() != null) {
            for (int i = 0; i < tablePotential.getUncertainValues().length; i++) {
                if (tablePotential.getUncertainValues()[i] != null) {
                    tablePotential.getUncertainValues()[i] = new UncertainValue(tablePotential.getUncertainValues()[i].getSample(random));
                }
            }
        }
        
    }
    
    
    //Constructor
    
    /**
     * Simulates the probNet using a DES algorithm and shows the results window. Takes the simulation parameters from
     * the Monte Carlo options of the inference options of probNet. If the network cannot be simulated, a message tells
     * the user why and nothing is simulated.
     *
     * @param probNet network to be simulated
     * @param psa     not used
     */
    public DESInference(ProbNet probNet, ProgressMonitor simulationProgressMonitor, boolean psa) throws IOException, OpenMarkovException {


//      System.out.println("Calling " + DistributionTablePotential.calling);
        long start = System.currentTimeMillis();
        
        try {
            if (!initialize(probNet))
                return;
        } catch (OpenMarkovException e) {
            // Its text, which getMessage does not give
            JOptionPane.showMessageDialog(null, e.toString(), "Cannot simulate", JOptionPane.ERROR_MESSAGE);
            return;
        }
        // Create list with the results of the criteria
        
        simulationProgressMonitor.setMaximum(monteCarloOptions.getNumSeries() * decisionVariable.getStates().length * monteCarloOptions.getNumSimulations());
        progress = 0;
        for (int series = 0; series < monteCarloOptions.getNumSeries(); series++) {
            simulationSummaryResults.addEmptySeries();
            simulationProgressMonitor.setNote(String.format("Doing series %d of %d...", series + 1, monteCarloOptions.getNumSeries()));
            if (!simulateOneSeries(simulationProgressMonitor, series))
                return;
        }
        //Parameters hardcoded
//        simulationSummaryResults.calculateStatisticalProperties(criteria.get(0), criteria.get(1), decisionVariable.getStateName(0), decisionVariable.getStateName(1));
        simulationSummaryResults.calculateStatisticalProperties();
        // Time after simulation
        double endSimulation = System.currentTimeMillis();
        desLogTextWriter.endLog();
        double elapsedTime = ((endSimulation - start) / 1000.0);
        
        //Simulation Time
        /*JOptionPane.showMessageDialog(null,
                "The simulation has ended. Simulation took " + ((endSimulation - start) / 1000) + " seconds.\n",
                "DES simulation",
                JOptionPane.INFORMATION_MESSAGE
        );*/
        //Showing results in a Window.
        
        showResultsWindow(elapsedTime, null, null);
        
    }
    
    /**
     * Simulates every individual of a series with each option of the decision and stores the values of the criteria.
     *
     * @param simulationProgressMonitor progress monitor
     * @param series                    number of the series
     *
     * @return false if the user cancelled the simulation, true otherwise
     */
    private boolean simulateOneSeries(ProgressMonitor simulationProgressMonitor, int series) throws OpenMarkovException {
        forAllRandomProviders(DESRandomProvider::setRandomGenerator);
        dataFromFile.resetData();
        for (int individual = 0; individual < monteCarloOptions.getNumSimulations(); individual++) {
            forAllRandomProviders(DESRandomProvider::nextIndividual);
            int dataIndex = dataFromFile.nextDataIndex();
            for (State decisionState : decisionVariable.getStates()) {
                //All the interventions begin with the same index in the nodes' random sequences
                forAllRandomProviders(DESRandomProvider::resetIndex);
                desRecords.forEach(record -> record.getRecordPotential().resetSimulation());
                
                if (simulationProgressMonitor.isCanceled()) {
                    return false;
                }
                simulationProgressMonitor.setProgress(++progress);
                
                desLogTextWriter.newSimulation(series, individual, decisionVariable.getName(), decisionState.getName());
                Finding decisionFinding = new Finding(decisionVariable, decisionState);
                //The nodes in the DESnet have the random generator with the sequence established and the index of the sequence (@see DESRecord)
                CriteriaValues simulationValues = evaluateIndividual(decisionFinding, dataIndex);
                
                desLogTextWriter.logOneSimulationResults(simulationValues);
                simulationSummaryResults.addCriteriaValues(series, decisionState, individual, simulationValues);
            }
        }
        return true;
    }
    
    
    /**
     * Refuses, naming at once every chance node, event or utility that the simulation cannot use: one without a
     * relation; a chance node divided into intervals (error 106); a relation of a kind that cannot be simulated, such
     * as the uniform one; and a relation that has an event among its parents but does not take events into account,
     * such as a table, which the simulation would read out of when the event happens (error 98). Whether a relation
     * takes them into account is what the editor asks to offer it. A single node is refused with its own reason.
     */
    static void checkThatEveryNodeCanBeSimulated(ProbNet probNet) throws OpenMarkovException {
        List<OpenMarkovException> reasons = new ArrayList<>();
        for (Node node : probNet.getNodes()) {
            OpenMarkovException reason = whyItCannotBeSimulated(node, probNet);
            if (reason != null) {
                reasons.add(reason);
            }
        }
        if (reasons.size() == 1) {
            throw reasons.getFirst();
        }
        if (reasons.size() > 1) {
            throw new NodesCannotBeSimulated(reasons);
        }
    }

    /** Why the simulation cannot use {@code node}, as {@link #checkThatEveryNodeCanBeSimulated} says; null if it can. */
    private static OpenMarkovException whyItCannotBeSimulated(Node node, ProbNet probNet) {
        NodeType nodeType = node.getNodeType();
        if (nodeType != NodeType.CHANCE && nodeType != NodeType.EVENT && nodeType != NodeType.UTILITY) {
            return null;
        }
        if (node.getPotentials().isEmpty()) {
            return new ThereIsNoPotentialInNodeException(node.getName());
        }
        if (nodeType == NodeType.CHANCE && node.getVariable().getVariableType() == VariableType.DISCRETIZED) {
            return new ChanceNodeCannotBeDiscretized(node);
        }
        Potential relation = node.getPotentials().getFirst();
        String relationName = PotentialEditPanel.relationTypeName(relation.getClass(), node);
        if (!(relation instanceof DESSimulablePotential)) {
            return new RelationCannotBeSimulated(node, relationName);
        }
        for (Variable variable : relation.getVariables()) {
            if (variable != node.getVariable() && variable.getVariableType() == VariableType.EVENT
                    && !takesEventsIntoAccount(node, relation)) {
                return new RelationDoesNotTakeEventsIntoAccount(node, relationName, probNet.getNode(variable));
            }
        }
        return null;
    }

    /** @return whether the kind of {@code relation} admits its variables in {@code node}, as the editor asks it */
    private static boolean takesEventsIntoAccount(Node node, Potential relation) {
        try {
            return (Boolean) relation.getClass().getMethod("validate", Node.class, List.class, PotentialRole.class)
                                     .invoke(null, node, relation.getVariables(), relation.getPotentialRole());
        } catch (ReflectiveOperationException e) {
            throw new UnreachableException(e);
        }
    }

    /** Prepares the simulation of {@code probNet} without running it, to simulate one individual at a time. */
    DESInference(ProbNet probNet) throws OpenMarkovException, IOException {
        initialize(probNet);
    }

    /** Simulates one individual with the option {@code decisionState} of the decision, as a series does. */
    CriteriaValues simulateOneIndividual(State decisionState) throws OpenMarkovException {
        forAllRandomProviders(DESRandomProvider::setRandomGenerator);
        forAllRandomProviders(DESRandomProvider::nextIndividual);
        forAllRandomProviders(DESRandomProvider::resetIndex);
        desRecords.forEach(record -> record.getRecordPotential().resetSimulation());
        desLogTextWriter.newSimulation(0, 0, decisionVariable.getName(), decisionState.getName());
        return evaluateIndividual(new Finding(decisionVariable, decisionState), -1);
    }

    /**
     * Applies the given action to the random providers of all the DES records.
     */
    private void forAllRandomProviders(Consumer<DESRandomProvider> action) {
        desRecords.forEach(desRecord -> action.accept(desRecord.desRandomProvider));
    }
    
    /**
     * Performs one simulation for a certain decision given by decisionFinding
     * TODO Store all results in only one CriteriaValues object
     *
     * @param decisionFinding decision for which the simulation is performed
     * @param dataIndex       row of the data file for this individual, or -1 for none
     *
     * @return the simulation results
     */
    private CriteriaValues evaluateIndividual(Finding decisionFinding, int dataIndex) throws OpenMarkovException {
//

//Result of the simulation
        CriteriaValues criteriaResults;
//Starting time
        double clock = 0;

//Restarting simulation structure (clearing records and scheduled event list)
//1. Set up the simulation.
        // It is necessary to compute orphan nodes first because they can affect the "constant" events
//1.1 Compute orphan nodes value
        chanceEvaluation.startSimulation(decisionFinding, dataIndex);
        //Queue initialised with orphanEvents (v2)
//1.2 Enqueue orphan events
        eventEvaluation.startSimulation(decisionFinding);
//1.3 Compute utility nodes value
        utilityEvaluation.startSimulation(decisionFinding);
        
        EventRecord eventHappened = null;
//2 Loop performing the simulation
        while (eventEvaluation.isEventInQueue()) {

//2.1 Get event from scheduledEventList (queue)
            eventHappened = eventEvaluation.getNextEvent();

//2.2 Advancing time
            clock = eventHappened.getTimeOfOccurrence();
//2.3 Accrue cumulative utilities
            try {
                utilityEvaluation.accrueCumulativeUtility(clock);
            } catch (OpenMarkovException e) {
                e.printStackTrace();
            }
//2.4 Update value of Chance and Utility Variables
            chanceEvaluation.update(eventHappened);
            utilityEvaluation.update(eventHappened);

//2.5 Accrue immediate utilities
            utilityEvaluation.accrueImmediateUtility(eventHappened);

//2.6 Is nextEvent terminal?
            if (eventHappened.isTerminal()) {
                eventEvaluation.emptyEventQueue();
            } else {
//                utilityEvaluation.finishUpdate(desLogTextWriter::logUtilityUpdate);
                eventEvaluation.update(eventHappened);
            }
//2.7 Update queue; the restriction that a terminal node cannot have chidren isn't set. FIXME I'm not setting it until debug is finished; therefore this sentence is into the if

//            eventEvaluation.update(eventHappened);
        }
//3. Compute criteria results.Out of the loop because scheduledEventList if empty.
//There is no necessity of an event;
        if ((eventHappened == null) || (!eventHappened.isTerminal()))
            try {
                desLogTextWriter.logTimeHorizon(timeHorizon);
                utilityEvaluation.accrueCumulativeUtility(timeHorizon);
            } catch (OpenMarkovException e) {
                e.printStackTrace();
            }
        criteriaResults = utilityEvaluation.computeCriteriaResults();
        
        return criteriaResults;
    }
    
    /**
     * Shows the results window, with {@code planePanel} in a second tab titled {@code planeTitle} if it is not null.
     */
    private void showResultsWindow(double simulationTime, String planeTitle, JPanel planePanel) {
        boolean[] usingDiscount = new boolean[criteria.size()];
        for (int criterionNum = 0; criterionNum < criteria.size(); criterionNum++) {
            usingDiscount[criterionNum] = criteria.get(criterionNum).getDiscount() > 0;
        }
        
        DESResultsWindow.presentResults(
                simulationTime,
                simulationSummaryResults,
                usingDiscount,
                planeTitle,
                planePanel
        );
    }
    
    
    /**
     * Prepares the records and the results of the simulation of {@code probNet}.
     *
     * @return false, after telling the user why, if a cycle has no event, the network has fewer than two decision
     * criteria or more than one decision node
     * @throws OpenMarkovException if the network is not a DES network or a node cannot be simulated
     * @throws IOException         if the data file cannot be read
     */
    protected boolean initialize(ProbNet probNet) throws OpenMarkovException, IOException {
        
        if (!(probNet.getNetworkType() instanceof DESNetworkType)) throw new OnlyDESNetsAllowedException(probNet);
        
        this.probNet = probNet;
        //Inference options for montecarlo
        monteCarloOptions = probNet.getInferenceOptions().getMonteCarloOptions();
        //Time
        this.timeHorizon = probNet.getInferenceOptions().getTemporalOptions().getHorizon();
        
        //Data from file
        
        dataFromFile = new DataFromFile(monteCarloOptions.getInputFilePath());
        
        
        for (Node parent : probNet.getNodes()) {
            for (Node child : parent.getChildren()) {
                if (EveryCycleHasAnEvent.closesACycleWithoutEvents(probNet, parent, child, null, null)) {
                    JOptionPane.showMessageDialog(null, new ConstraintViolatedException.CycleWithoutAnEvent(
                            new EveryCycleHasAnEvent(), parent, child).getExceptionMessage(), "Cannot simulate", JOptionPane.WARNING_MESSAGE);
                    return false;
                }
            }
        }
        
        //Decision criteria
        this.criteria = new ArrayList<>();
        //FIXME Currently cannot perform evaluation if there are not at least two decision Criteria
        if (probNet.getDecisionCriteria().size() < 2) {
            
            JOptionPane.showMessageDialog(null, "For simulating the network at least two decision criteria are needed", "Cannot simulate", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        //FIXME Currently only one decision node is supported
        if (probNet.getNodes(NodeType.DECISION).size() > 1) {
            
            JOptionPane.showMessageDialog(null, "Current implementation only supports one decision node", "Cannot simulate", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        
        
        for (Criterion standardCriterion : probNet.getDecisionCriteria()) {
            this.criteria.add(new EqualCriterion(standardCriterion));
        }
        checkThatEveryNodeCanBeSimulated(probNet);


// Individual text log.
/*
Null Pointer thrown   UchanceSimulation.finishUpdate(desLogTextWriter::logChanceChange); UtilityEvaluation 111
and others. Always created until this problem would be solved
 */
        desLogTextWriter = new DESLogTextWriter(probNet);

//        try {
        //Chance
        chanceEvaluation = new ChanceEvaluation(probNet, this);
        //Utility
        utilityEvaluation = new UtilityEvaluation(probNet, criteria, desLogTextWriter, this);
        //Events
        eventEvaluation = new EventEvaluation(probNet, this);
        eventEvaluation.findDescendants();
        
        desRecords.addAll(chanceEvaluation.getDesRecordHashMap().values());
        desRecords.addAll(utilityEvaluation.getDesRecordHashMap().values());
        desRecords.addAll(eventEvaluation.getDesRecordHashMap().values());
/*
        } catch (OpenMarkovException e) {
            e.printStackTrace();
        }*/
        
        
        //Decision
        lDecision = probNet.getNodes(NodeType.DECISION);
        
        if (!lDecision.isEmpty()) {
            decisionNode = lDecision.get(0);
            decisionVariable = decisionNode.getVariable();
        } else {
            State noDecision = new State(NODEC);
            State[] noDecisionArray = new State[1];
            noDecisionArray[0] = noDecision;
            decisionVariable = new Variable("decisionVariable", noDecisionArray);
        }
        
        //Results
        simulationSummaryResults = new SimulationSummaryResults(probNet.getInferenceOptions(), decisionVariable, criteria);
        return true;
    }
    
    /**
     * Inference and log options
     */
    public MonteCarloOptions getMonteCarloOptions() {
        return monteCarloOptions;
    }
    
    /**
     * Decision criteria
     */
    public List<EqualCriterion> getCriteria() {
        return criteria;
    }
    
    
    /**
     * Text log to track individual simulations
     */
    public DESLogTextWriter getDesLogTextWriter() {
        return desLogTextWriter;
    }
    
    /**
     * Simulates Chance Nodes
     */
    public ChanceEvaluation getChanceEvaluation() {
        return chanceEvaluation;
    }
    
    /**
     * Simulates Utility Nodes
     */
    public UtilityEvaluation getUtilityEvaluation() {
        return utilityEvaluation;
    }
    
    public EventEvaluation getEventEvaluation() {
        return eventEvaluation;
    }
    
    public double getTimeHorizon() {
        return timeHorizon;
    }
    
    /**
     * Manages the external data (from an input file) to carry out the simulation
     */
    public DataFromFile getDataFromFile() {
        return dataFromFile;
    }
}
