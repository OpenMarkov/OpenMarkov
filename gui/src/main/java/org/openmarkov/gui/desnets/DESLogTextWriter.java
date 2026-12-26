package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.openmarkov.core.inference.MonteCarloOptions.DESNET_RESULTS_DIRECTORY;
import static org.openmarkov.core.inference.MonteCarloOptions.TEXTUAL_LOG_DIRECTORY;

/**
 * Write a log of the Monte Carlo simulations in a text file. That is a
 * text log to track individual simulations. When the Monte Carlo options do not ask for a textual log, its methods do
 * nothing.
 *
 * @author cmyago
 * @version 3
 */
class DESLogTextWriter {
    //Constants
    private static final String CLOCK="clock";
    private static final String UTILITYCAPS="Utility/Payoff";
    private static final String UTILITY="utility/payoff";

    /**
     * Represents US notation dut to it is the notation used
     */
    private static final DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
    /**
     * Numbers are printed with at most 3 decimals
     */
    private static final DecimalFormat decimalFormat = new DecimalFormat("#.###", symbols);
    private MonteCarloOptions monteCarloOptions = null;
    private final Variable decisionVariable = null;
    private PrintWriter printWriter;

    /**
     * Opens the log file, named after the network and the current date and time, if the Monte Carlo options of
     * {@code probNet} ask for a textual log.
     *
     * @throws UnrecoverableException if the file cannot be created; its cause says it to the user
     */
    @SuppressWarnings("ThrowInsideCatchBlockWhichIgnoresCaughtException")
    DESLogTextWriter(ProbNet probNet) {
        monteCarloOptions = probNet.getInferenceOptions().getMonteCarloOptions();
        if (!monteCarloOptions.isTextualLog()) return;
        File file = createFilename(probNet.getName());
        try {
            printWriter = new PrintWriter(file);
        } catch (FileNotFoundException e) {
            throw new UnrecoverableException(new InvalidArgumentException(
                    "The file of the trace of the simulation, " + file.getAbsolutePath() + ", cannot be created."));
        }
    }

    /**
     * Logs the starting of a new simulation whose number is simulationNumber in seriesNumber and the Decision variable has the value decisionValue
     *
     * @param seriesNumber     - series number
     * @param simulationNumber - simulation number
     * @param decisionValue    - value of the decision variable
     */
    public void newSimulation(int seriesNumber, int simulationNumber, String decisionName,String decisionValue) {
        if (!monteCarloOptions.isTextualLog()) return;
        printWriter.println("");
        printWriter.println("Series: " + (seriesNumber + 1) + ". Simulation: " + (simulationNumber + 1) + ". " + decisionName +": " + decisionValue);
        printWriter.println("================================================");
    }

    /**
     * Logs the list of scheduled events (the "resulting queue")
     *
     * @param scheduledEventList - list of scheduled events
     */
    void logScheduledEventList(List<EventEvaluation.ScheduledEvent> scheduledEventList) {
        if (!monteCarloOptions.isTextualLog()) return;
        printWriter.println();
        String empty = scheduledEventList.isEmpty()?" empty":"";
        printWriter.println("Resulting queue:"+empty);
        for (EventEvaluation.ScheduledEvent scheduled : scheduledEventList) {
            printWriter.println("\tEvent scheduled: " + scheduled.event().getRecordNode().getName());
            printWriter.println("\t\tTime to occur: " + decimalFormat.format(scheduled.time()));
        }
    }


    /**
     * Logs the scheduling of an event
     *
     * @param eventRecord scheduled event to be logged
     */
    public void logScheduledEvent(EventRecord eventRecord) {
        if (!monteCarloOptions.isTextualLog()) return;
        printWriter.println("\tEvent scheduled: " + eventRecord.getRecordNode().getName());
        printWriter.println("\t\tTime to occur: " + decimalFormat.format(eventRecord.getTimeOfOccurrence()));
    }

    /**
     * Log a happened event
     *
     * @param eventRecord - event data
     */
    public void logEvent(EventRecord eventRecord) {
        if (!monteCarloOptions.isTextualLog()) return;

        String eventName = eventRecord.getRecordNode().getName();
        if (eventRecord.isTerminal()) {
            eventName += " → terminal event;";
        } else {
            eventName += ";";
        }
        printWriter.println();
        printWriter.println("Event triggered: " + eventName + " "+ CLOCK + ": " + decimalFormat.format(eventRecord.getTimeOfOccurrence()));

    }

    /**
     * Logs a change in the variable stored in chanceRecord
     *
     * @param chanceRecords - contains the variable and the logging data
     */
    public void logChanceChange(Collection<ChanceRecord> chanceRecords) {
        if (!monteCarloOptions.isTextualLog()) return;
        if (chanceRecords.isEmpty()) return;
        printWriter.println("\tUpdate chance variables");

        chanceRecords.forEach(chanceRecord -> {
        String variableValue="";
        if (chanceRecord.getRecordVariable().getVariableType() == VariableType.FINITE_STATES){
            variableValue= chanceRecord.getRecordVariable().getStateName((int)chanceRecord.getVariableValue());
        } else {
            variableValue+= chanceRecord.getVariableValue();
        }
            printWriter.println("\t\t"+chanceRecord.getRecordVariable().getName()+ ": " + variableValue);
        });

//        printWriter.println("\t\tChance Variable affected: " + chanceRecord.getRecordVariable().getName());
//        if (chanceRecord.getRecordVariable().getVariableType() == VariableType.FINITE_STATES){
//            printWriter.println("\t\tOld value: " +chanceRecord.getPreviousStateValue());
//        } else {
//            printWriter.println("\t\tOld value: " + chanceRecord.getPreviousVariableValue());
//        }
//        printWriter.println("\t\t\tsince: "+decimalFormat.format(chanceRecord.getPreviousChangeClock()));
//        printWriter.println("\t\t\ttime spent in value: " + decimalFormat.format(chanceRecord.getClock()-chanceRecord.getPreviousChangeClock()));

    }


    /**
     * Logs a change in the variable stored in utilityRecord
     *
     * @param utilityRecords - updated utilities to be logged
     */
    public void logUtilityUpdate(Collection<UtilityRecord> utilityRecords) {
        if (!monteCarloOptions.isTextualLog()) return;
        if (utilityRecords.isEmpty()) return;
        printWriter.println("\tUpdate instantaneous value of utilities/payoffs");
        utilityRecords.forEach(utilityRecord -> {
                String utilityType = utilityRecord.isCumulative()?" (cumulative)":" (immediate)";
                printWriter.println("\t\t"+utilityRecord.getRecordVariable().getName() + utilityType + ": " + utilityRecord.getVariableValue());
        });

    }

    /**
     * Logs the value and the accrued utilities of each of {@code utilityRecords} after an immediate accrual.
     *
     * @param utilityRecords - contains the variable and the logging data
     */
    public void logImmediateUtilityAccrual(Collection<UtilityRecord> utilityRecords) {
        if (!monteCarloOptions.isTextualLog()) return;
        if (utilityRecords.isEmpty()) return;
        printWriter.println("\tAccrue immediate utilities/payoffs");
        utilityRecords.forEach(utilityRecord -> {
            printWriter.println("\t\t"+utilityRecord.getRecordVariable().getName());
            printWriter.println("\t\t\tInstantaneous value: " + utilityRecord.getVariableValue());
            printWriter.println("\t\t\tValue accrued (total): "+decimalFormat.format(utilityRecord.getAccruedUtility()) );
            printWriter.println("\t\t\tDiscounted accrued value (total): "+decimalFormat.format(utilityRecord.getAccruedDiscountedUtility()) );
        });
    }
    /**
     * Logs the cumulative accrual of {@code utilityRecords} from {@code previousEvaluationTime} to {@code clock};
     * nothing if both times are equal.
     */
    public void logCumulativeUtilityAccrual(Collection<UtilityRecord> utilityRecords, double previousEvaluationTime, double clock){
        if (!monteCarloOptions.isTextualLog()) return;
        if (utilityRecords.isEmpty()) return;
        //FIXME Careful comparing two doubles; here we are comparing when previousEvaluationTime has been asigned from clock
        if (clock == previousEvaluationTime) return;
        printWriter.println("\tAccrue cumulative utilities/payoffs from "+CLOCK+"="+decimalFormat.format(previousEvaluationTime)
                + " to "+ CLOCK +"="+decimalFormat.format(clock) +" (interval length "+ decimalFormat.format(clock - previousEvaluationTime)+")");
        utilityRecords.forEach(utilityRecord -> {
            printWriter.println("\t\t"+utilityRecord.getRecordVariable().getName());
            printWriter.println("\t\t\tInstantaneous value in the interval: " + utilityRecord.getVariableValue());
            printWriter.println("\t\t\tValue accrued (total): "+decimalFormat.format(utilityRecord.getAccruedUtility()) );
            printWriter.println("\t\t\tDiscounted accrued value (total): "+decimalFormat.format(utilityRecord.getAccruedDiscountedUtility()) );
        });

    }



    /**
     * Ends textual log
     */
    public void endLog() {
        if (!monteCarloOptions.isTextualLog()) return;
        printWriter.close();
    }


    /**
     * @return the name of the network without its extension, if it has one: a new network, not saved yet, has none, and
     * a name such as «model.v2.pgmx» keeps its other dots
     */
    static String withoutExtension(String probNetName) {
        int dot = probNetName.lastIndexOf('.');
        return dot > 0 ? probNetName.substring(0, dot) : probNetName;
    }

    /**
     * Returns the file of the textual log, named after the network and the current date and time, in the folder of
     * textual logs, which it creates if needed.
     */
    private File createFilename(String probNetName) {

        String filename = withoutExtension(probNetName);
        filename += "-";
        filename += new SimpleDateFormat("yyyy-MM-dd-HH-mm").format(new Date());
        filename += ".log";

        File resultsDirectory = new File(DESNET_RESULTS_DIRECTORY);
        if (!resultsDirectory.exists()) {
            resultsDirectory.mkdir();
        }
        File logDirectory = new File(resultsDirectory, TEXTUAL_LOG_DIRECTORY);
        if (!logDirectory.exists()) {
            logDirectory.mkdir();
        }

        return new File(logDirectory, filename);
    }

    /**
     * Logs the time horizon of the simulation
     *
     * @param timeHorizon time horizon of the simulation
     */
    public void logTimeHorizon(double timeHorizon) {
        if (!monteCarloOptions.isTextualLog()) return;
        printWriter.println("Time horizon: " + timeHorizon);
    }

    /**
     * Writes only the heading {@code Summary}; the values of {@code criteriaResults} are not written.
     */
    public void logOneSimulationResults(CriteriaValues criteriaResults) {
        if (!monteCarloOptions.isTextualLog()) return;
        printWriter.println("Summary");
//        printWriter.println(criteriaResults.toString());

    }


}
