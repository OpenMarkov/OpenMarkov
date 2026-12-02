/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.bnEvaluation.measures;

import java.util.ArrayList;
import java.util.List;

import static org.openmarkov.bnEvaluation.measures.MeasureType.LOGLIKELIHOOD;

/**
 * The measures of an evaluation, with its title: an optional confusion matrix and a list of scalar
 * measures. It holds either the evaluation of one network (one iteration) or the measures of a
 * learning algorithm accumulated over several iterations.
 *
 * @author evillar
 * @version 1.0
 */
public class MeasuresSet {
    
    private MeasureMatrix matrix;
    private ArrayList<MeasureValue> measures;
    
    private int numIterations;
    //private int numCases;
    private boolean allVariablesAreUsed;
    private String measureTitle;
    
    
    /** Creates an empty set of measures with the given title and one iteration. */
    public MeasuresSet(String measureTitle) {
        matrix = null;
        measures = new ArrayList<>();
        numIterations = 1;
        allVariablesAreUsed = true;
        this.measureTitle = measureTitle;
    }
    
    /**
     * Creates a set with the same measures, classification variable and title as {@code measuresSet},
     * but with no values and no iterations, ready to accumulate iterations. Neither the request for
     * individual probabilities nor the note on unused variables is copied.
     *
     * @param measuresSet the template to copy structure from
     */
    public MeasuresSet(MeasuresSet measuresSet) {
        MeasureMatrix matrixToCopy = measuresSet.getMeasureMatrix();
        if (matrixToCopy != null) {
            matrix = new MeasureMatrix(MeasureType.CONFUSIONMATRIX,
                                       matrixToCopy.getStatesNames(),
                                       matrixToCopy.getVarName());
        } else {
            matrix = null;
        }
        measures = new ArrayList<>();
        for (MeasureValue measure : measuresSet.getMeasures()) {
            measures.add(new MeasureValue(measure.getMeasureType()));
        }
        numIterations = 0;
        allVariablesAreUsed = true;
        measureTitle = measuresSet.getMeasureTitle();
    }
    
    // getters
    public MeasureMatrix getMeasureMatrix() {
        return matrix;
    }
    
    public ArrayList<MeasureValue> getMeasures() {
        return measures;
    }
    
    public String getMeasureTitle() {
        return measureTitle;
    }
    
    public int getNumMeasuresValue() {
        return measures.size();
    }
    
    /**
     * Records that some network variables were not in the database, so the probabilities were
     * computed without evidence on them; {@link #getMeasureInformation()} then says so.
     */
    public void setNotAllVariablesAreUsed() {
        allVariablesAreUsed = false;
    }
    
    /**
     * Adds a scalar measure at the end of the list; the Scores view shows them in this order.
     *
     * @param measure the scalar measure to add
     */
    public void addMeasureValue(MeasureValue measure) {
        measures.add(measure);
    }
    
    /**
     * Sets the confusion matrix of this set, replacing any previous one.
     *
     * @param measure the confusion matrix measure to set
     */
    public void addMeasureMatrix(MeasureMatrix measure) {
        matrix = measure;
    }
    
    /**
     * Adds the values and the numbers of cases of {@code measureSetToAdd}, which must have the same
     * measures in the same order, to this set, and counts one more iteration.
     *
     * @param measureSetToAdd the measure set from one iteration to accumulate
     */
    public void accumulateMeasureSet(MeasuresSet measureSetToAdd) {
        // the sets to accumulate are similar, if matrix is not null, then getMeasureMatrix is also not null
        if (matrix != null) {
            matrix.accumulate(measureSetToAdd.getMeasureMatrix());
        }
        ArrayList<MeasureValue> measuresValue = measureSetToAdd.getMeasures();
        for (int i = 0; i < measures.size(); i++) {
            measures.get(i).accumulate(measuresValue.get(i));
        }
        numIterations = numIterations + 1;
    }
    
    /**
     * Divides each accumulated scalar value by the number of iterations, and computes the indicators
     * of the accumulated confusion matrix, which keeps the sum of all the iterations.
     */
    public void setAveraged() {
        // the indicators are calculated with the total of cases
        if (matrix != null) {
            matrix.setIndicators();
        }
        // the value-measures are divided by the number of iterations
        for (MeasureValue measure : measures) {
            measure.averageValue(numIterations);
        }
    }
    
    /**
     * Returns the text shown above the results: the title, the number of cases of the confusion
     * matrix and of the scores, and a note when not all the variables had evidence, one sentence per
     * line.
     */
    public String getMeasureInformation() {
        String information = measureTitle + "\n";
        if (matrix != null) {
            information = information +
                    "Confusion matrix are calculated with " + matrix.getNumCases() + " cases.\n";
        }
        if (measures.size() > 0) {
            information = information + getScoresCasesNote() + ".\n ";
        }
        if (!allVariablesAreUsed) {
            information = information +
                    "The probabilities were calculated without evidence in all the variables.\n";
        }
        return information;
    }
    
    /**
     * Returns a sentence, without the final period, that tells how many cases the scores were
     * calculated with and, when there are several iterations, that the scores are their average. The
     * set must have at least one scalar measure.
     */
    public String getScoresCasesNote() {
        int numCasesScores = measures.get(0).getNumCases();
        return numIterations > 1 ?
                "Scores are averages of " + numIterations + " iterations, with " + numCasesScores + " cases in all" :
                "Scores are calculated with " + numCasesScores + " cases";
    }
    
    /**
     * Builds the typed list of rows that make up the structured Scores view.
     * Each entry is either a {@link ScoresRow.Section} title or a
     * {@link ScoresRow.Data} measure value, in display order.
     */
    public List<ScoresRow> buildScoresRows() {
        List<ScoresRow> rows = new ArrayList<>();
        if (measures.isEmpty()) {
            return rows;
        }
        boolean logIncluded = measures.get(0).getMeasureType() == LOGLIKELIHOOD;
        rows.add(new ScoresRow.Section(
                logIncluded ? "Goodness of fit Log-likelihood measures" : "Score measures"));
        for (MeasureValue measure : measures) {
            rows.add(new ScoresRow.Data(measure.getMeasureType() + " score", measure.getValue()));
            if (measure.getMeasureType() == LOGLIKELIHOOD) {
                double loss = measure.getLossPerCase();
                rows.add(new ScoresRow.Data(measure.getMeasureType() + " Loss", loss));
                if (measures.size() > 1) {
                    rows.add(new ScoresRow.Section("Score measures"));
                }
            }
        }
        return rows;
    }

    // Read-only accessors for the export module.

    /**
     * Number of evaluation iterations accumulated in this set: 1 for the evaluation of one network, 0
     * for a copy that has not accumulated any iteration yet.
     */
    public int getNumIterations() { return numIterations; }

    /**
     * Whether every network variable was in the database, and so had evidence during the
     * evaluation; see {@link #setNotAllVariablesAreUsed()}.
     */
    public boolean isAllVariablesAreUsed() { return allVariablesAreUsed; }

}
