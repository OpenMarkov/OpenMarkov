/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.List;

/**
 * Gives the table of a utility the variables a caller reads it by.
 *
 * @author Manuel Arias
 */
final class UtilityTables {

    private UtilityTables() {
    }

    /**
     * Returns {@code utility} as a table over {@code variables}, in that order: it has the same value for every
     * state of a variable that it does not depend on.
     */
    static TablePotential over(List<Variable> variables, TablePotential utility) {
        TablePotential table = utility;
        for (Variable variable : variables) {
            if (!table.contains(variable)) {
                table = table.addVariable(variable);
            }
        }
        return table.reorder(variables);
    }
}
