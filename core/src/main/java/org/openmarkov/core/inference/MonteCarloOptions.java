package org.openmarkov.core.inference;

import java.nio.file.Path;

/**
 * The options of Monte Carlo simulations: the number of simulations and of series, whether a probabilistic
 * sensitivity analysis is done, whether a textual log is written, and a file with input values for the variables.
 *
 * @author cmyago
 * 04/10/2023 FIXME Merge with inference options
 * @version 1.3
 */
public class MonteCarloOptions implements Cloneable {

/*
 04/10/2023 FIXME Merge with inference options
 26/08/2023 FIXME Transform into register
 26/08/2023 FIXME why Cloneable interface?
*/

    //Simulation Options
    private int numSimulations = 1;
    private int numSeries = 1;

    //PSA Options
    /**
     * True if we are conducting a PSA analysis
     */
    private boolean psa = false;

    /** Seed of the random numbers, to get the same simulation again; null, a different one each time. */
    private Long seed = null;

    //Log options
    public static final String DESNET_RESULTS_DIRECTORY = "DESNetFiles";
    public static final String TEXTUAL_LOG_DIRECTORY = "TextualLog";
    public static final String EXPORT_DIRECTORY = "Export";


    /**
     * When true, a text log with any event and the assotiated changes is created
     */

    private boolean textualLog = false;


    /**
     * Input file with values for the variables
     */
    private Path inputFilePath = null;


    /**
     * Creates a new monteCarloOptions object
     */
    public MonteCarloOptions() {
    }

    /**
     * Creates a new monteCarloOptions object with the values of montecarloOptions
     */
    public MonteCarloOptions(MonteCarloOptions monteCarloOptions) {
        this.setNumSimulations(monteCarloOptions.numSimulations);
        this.setNumSeries(monteCarloOptions.numSeries);
        this.inputFilePath = monteCarloOptions.inputFilePath;
        this.psa = monteCarloOptions.isPsa();
        this.seed = monteCarloOptions.seed;
        this.textualLog = monteCarloOptions.isTextualLog();
    }

    /**
     * This method returns the number of simulations per serie
     *
     * @return the number of simulations per serie
     */
    public int getNumSimulations() {
        return numSimulations;
    }

    /**
     * This method sets the number of simulations per serie
     */
    public void setNumSimulations(int numSimulations) {
        this.numSimulations = numSimulations;
    }


    /**
     * This method returns the number of series of simulations
     *
     * @return the number of series of simulations
     */
    public int getNumSeries() {
        return numSeries;
    }

    /**
     * This method sets the number of series of simulations
     */
    public void setNumSeries(int numSeries) {
        this.numSeries = numSeries;
    }


    /**
     * When true, a text log with any event and the associated changes is created
     */
    public boolean isTextualLog() {
//		return false;
        return textualLog;
    }

    /**
     * Sets the textual log option. When true the detailed text log is created.
     *
     * @param textualLog - true if the detailed text log is created, false otherwise
     */
    public void setTextualLog(boolean textualLog) {
        this.textualLog = textualLog;
    }


    //Input File Options

    public void setInputFilePath(Path inputFilePath) {
        this.inputFilePath = inputFilePath;
    }




    /**
     * This method returns the path of the file with the input values for simulation
     *
     * @return the path of the file with the input values for simulation, or null if none is set
     */
    public Path getInputFilePath() {
        return inputFilePath;
    }



    /*
     * This method clones this monteCarloOptions object
     * @return a clon of this monteCarloOptions object
     */
    public MonteCarloOptions clone() {
        return new MonteCarloOptions(this);
    }

    public void setPSA(boolean selected) {
        psa = selected;
    }

    /**
     *
     * @return  true if we are conducting a PSA analysis, false otherwise
     */

    public boolean isPsa() {
        return psa;
    }

    /**
     * Sets psa
     * @param psa indicates whether to carry out PSA or not
     */
    public void setPsa(boolean psa) {
        this.psa = psa;
    }

    /** @return the seed of the random numbers, or null if each simulation is different */
    public Long getSeed() {
        return seed;
    }

    /** @param seed the seed of the random numbers, to get the same simulation again; null, a different one each time */
    public void setSeed(Long seed) {
        this.seed = seed;
    }
}
