package org.openmarkov.io.amua.model;

/**
 * Enumeration of the types of AMUA models.
 * UNICRITERIA_DT: single-criteria decision tree.
 * COST_EFFECTIVENESS_DT: cost-effectiveness decision tree.
 * MARKOV_MODEL: Markov model, which the export to Amua does not support.
 *
 * @author Hugo Manuel
 * @version 2.0
 */

public enum AmuaModel {
    UNICRITERIA_DT,
    COST_EFFECTIVENESS_DT,
    MARKOV_MODEL
}