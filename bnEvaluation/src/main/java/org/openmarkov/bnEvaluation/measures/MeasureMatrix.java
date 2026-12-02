/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.bnEvaluation.measures;


import org.openmarkov.core.model.database.CaseDatabase;

/**
 * Confusion matrix of a classification variable: rows are the true states and columns the predicted
 * (most probable) states. It also holds the indicators computed from it and, when asked for, the
 * probabilities of the states for each case.
 *
 * @author evillar
 * @version 1.0
 */
public class MeasureMatrix extends Measure {
    
    private int[][] matrix;
    private int numStates;
    private String[] statesNames;
    private String varName;
    private MeasureMatrixIndicators indicators;
    private MeasureMatrixIndProb individualProb;
    private boolean showIndividualProb;
    
    /**
     * Creates a confusion matrix of zeros for the given classification variable.
     *
     * @param type        the measure type (should be {@link MeasureType#CONFUSIONMATRIX})
     * @param statesNames the names of the classification variable states
     * @param varName     the name of the classification variable
     */
    public MeasureMatrix(MeasureType type, String[] statesNames,
                         String varName) {
        super(type);
        this.statesNames = statesNames;
        numStates = statesNames.length;
        matrix = new int[numStates][numStates];
        for (int i = 0; i < numStates; i++) {
            for (int j = 0; j < numStates; j++) {
                matrix[i][j] = 0;
            }
        }
        this.varName = varName;
        indicators = null;
        individualProb = null;
        showIndividualProb = false;
    }
    
    //setters and getters
    public int[][] getMatrix() {
        return matrix;
    }
    
    public int getNumStates() {
        return numStates;
    }
    
    public String[] getStatesNames() {
        return statesNames;
    }
    
    public String getVarName() {
        return varName;
    }
    
    public boolean getShowIndividualProb() {
        return showIndividualProb;
    }
    
    /** Asks the evaluation to store also the probabilities of the states for each case. */
    public void setShowIndividualProb() {
        showIndividualProb = true;
    }
    
    /**
     * Sets the individual posterior probabilities for each case and the estimated states.
     *
     * @param caseDatabase    the case database used for evaluation
     * @param prob            posterior probability matrix (cases x states)
     * @param estimatedStates index of the most probable state for each case
     */
    public void setIndividualProb(CaseDatabase caseDatabase,
                                  double[][] prob,
                                  int[] estimatedStates) {
        
        String[] stateMaxProb = new String[caseDatabase.getNumCases()];
        for (int i = 0; i < caseDatabase.getNumCases(); i++) {
            stateMaxProb[i] = statesNames[estimatedStates[i]];
        }
        individualProb = new MeasureMatrixIndProb(caseDatabase, prob, stateMaxProb);
        
    }
    
    /**
     * Replaces the matrix with {@code matrix}, which is kept, not copied.
     *
     * @param matrix   the confusion matrix values
     * @param numCases the number of cases used to compute the matrix
     */
    public void setMatrix(int[][] matrix, int numCases) {
        this.matrix = matrix;
        super.setNumCases(numCases);
    }
    
    /** Computes and stores the confusion matrix indicators (TP, FP, precision, F-measure, accuracy). */
    public void setIndicators() {
        indicators = new MeasureMatrixIndicators(matrix, super.getNumCases());
    }
    
    
    /**
     * Adds the matrix and the number of cases of {@code measure}, which must be a
     * {@code MeasureMatrix} with the same states, to this one.
     *
     * @param measure the confusion matrix measure to add
     */
    @Override public void accumulate(Measure measure) {
        int[][] matrixToAdd = ((MeasureMatrix) measure).getMatrix();
        for (int i = 0; i < numStates; i++) {
            for (int j = 0; j < numStates; j++) {
                matrix[i][j] = matrix[i][j] + matrixToAdd[i][j];
            }
        }
        super.setNumCases(super.getNumCases() + measure.getNumCases());
    }
    
    /**
     * Indicators (TP/FP/precision/F-measure/accuracy) computed from the matrix, or {@code null}
     * before {@link #setIndicators()}.
     */
    public MeasureMatrixIndicators getIndicators() { return indicators; }

    /** Per-case posteriors and most-probable state, when enabled; otherwise {@code null}. */
    public MeasureMatrixIndProb getIndividualProb() { return individualProb; }

}
