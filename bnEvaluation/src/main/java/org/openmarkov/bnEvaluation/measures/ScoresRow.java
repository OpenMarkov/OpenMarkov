/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.bnEvaluation.measures;

/**
 * Single row in the structured Scores view of a {@link MeasuresSet}: either a section title or a
 * measure with its value.
 */
public sealed interface ScoresRow {

    /** Section heading that introduces the rows that follow. */
    record Section(String title) implements ScoresRow {}

    /** Numeric data row: a labelled measure with its scalar value. */
    record Data(String label, double value) implements ScoresRow {}
}
