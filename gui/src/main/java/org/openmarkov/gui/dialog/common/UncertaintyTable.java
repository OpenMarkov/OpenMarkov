/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.model.network.potential.GLMPotential.MatrixType;

import javax.swing.table.DefaultTableModel;

/**
 * Keeps the table of the uncertainty of the coefficients of a regression in step with its covariates. The table has the
 * covariates in its first row and its first column, and the lower triangle of the matrix in the other cells.
 *
 * @author Manuel Arias
 */
final class UncertaintyTable {

    private UncertaintyTable() {
    }

    /**
     * Gives each covariate the row and the column that it had in the matrix, and zeros to a new one.
     *
     * @param covariates   the covariates, in their new order
     * @param previousRows for each covariate, its position before the change, or -1 if it is new
     */
    static void follow(DefaultTableModel table, Object[] covariates, int[] previousRows, MatrixType type) {
        double[][] before = read(table);
        double[][] after = type == MatrixType.COVARIANCE
                ? covariancesOf(before, previousRows)
                : decompositionOf(before, previousRows);
        table.setRowCount(covariates.length + 1);
        table.setColumnCount(covariates.length + 1);
        for (int i = 0; i < covariates.length; i++) {
            table.setValueAt(covariates[i], i + 1, 0);
            table.setValueAt(covariates[i], 0, i + 1);
            for (int j = 0; j < covariates.length; j++) {
                table.setValueAt(j <= i ? after[i][j] : null, i + 1, j + 1);
            }
        }
    }

    /** Reads the lower triangle of the matrix; a cell that the user has emptied counts as zero. */
    private static double[][] read(DefaultTableModel table) {
        int order = table.getRowCount() - 1;
        double[][] matrix = new double[order][order];
        for (int i = 0; i < order; i++) {
            for (int j = 0; j <= i; j++) {
                matrix[i][j] = table.getValueAt(i + 1, j + 1) instanceof Double number ? number : 0.0;
            }
        }
        return matrix;
    }

    private static double[][] covariancesOf(double[][] before, int[] previousRows) {
        int order = previousRows.length;
        double[][] after = new double[order][order];
        for (int i = 0; i < order; i++) {
            for (int j = 0; j <= i; j++) {
                int row = Math.max(previousRows[i], previousRows[j]);
                int column = Math.min(previousRows[i], previousRows[j]);
                after[i][j] = column < 0 ? 0.0 : before[row][column];
            }
        }
        return after;
    }

    /**
     * Returns the Cholesky decomposition of the covariance matrix that {@code before} decomposes, once its rows and
     * columns follow the covariates. The rows of {@code before} in their new order give that covariance matrix, but may
     * not be a lower triangle; rotating pairs of columns makes them one, and changing the sign of a column makes its
     * diagonal positive, without changing the covariances.
     */
    private static double[][] decompositionOf(double[][] before, int[] previousRows) {
        int order = previousRows.length;
        int width = Math.max(order, before.length);
        double[][] after = new double[order][width];
        for (int i = 0; i < order; i++) {
            if (previousRows[i] >= 0) {
                System.arraycopy(before[previousRows[i]], 0, after[i], 0, before.length);
            }
        }
        for (int i = 0; i < order; i++) {
            for (int j = i + 1; j < width; j++) {
                if (after[i][j] != 0) {
                    rotateColumns(after, i, j);
                }
            }
            if (after[i][i] < 0) {
                for (int row = i; row < order; row++) {
                    after[row][i] = -after[row][i];
                }
            }
        }
        return after;
    }

    /** Rotates the columns {@code i} and {@code j} so that the row {@code i} has a zero in the column {@code j}. */
    private static void rotateColumns(double[][] matrix, int i, int j) {
        double length = Math.hypot(matrix[i][i], matrix[i][j]);
        double cosine = matrix[i][i] / length;
        double sine = matrix[i][j] / length;
        for (int row = i; row < matrix.length; row++) {
            double first = matrix[row][i];
            double second = matrix[row][j];
            matrix[row][i] = cosine * first + sine * second;
            matrix[row][j] = cosine * second - sine * first;
        }
        matrix[i][j] = 0.0;
    }
}
