/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

/**
 * Is told when the user adds, removes or moves a covariate in a {@link GLMPanel}.
 *
 * @author Manuel Arias
 */
@FunctionalInterface
public interface CovariatesListener {

    /**
     * @param previousRows for each row of the table of covariates, the row that its covariate had before the change, or
     *                     -1 if the covariate is new
     */
    void covariatesChanged(int[] previousRows);
}
