/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;

/**
 * The texts the windows show for the distributions and their parametrizations, from the blocks
 * {@code distribution} and {@code tableDistribution} of the selectables, where each distribution has its
 * {@code Text} and its {@code Parametrization}. The windows keep the names that the files have, and show these texts.
 *
 * @author Manuel Arias
 */
public final class DistributionTexts {

    private DistributionTexts() {
    }

    /**
     * The text of the distribution named {@code name}. A univariate distribution is shown by the text of the
     * distribution that has its name.
     */
    public static String ofDistribution(String name) {
        return text("distribution", ProbDensFunctionManager.getUniqueInstance().getProbDensFunctionClass(name), "Text");
    }

    /** The text of the parametrization {@code parametrization} of the univariate distribution {@code univariateName}. */
    public static String ofParametrization(String univariateName, String parametrization) {
        return text("distribution", ProbDensFunctionManager.getUniqueInstance()
                                                           .getProbDensFunctionClass(univariateName, parametrization),
                    "Parametrization");
    }

    /** The text of the distribution {@code distributionName} of a table of distributions. */
    public static String ofTableDistribution(String distributionName) {
        ParametrizedFunctionManager distributions = ParametrizedFunctionManager.getUniqueInstance();
        String parametrization = distributions.getDistributionsMap().get(distributionName).getFirst();
        return text("tableDistribution", distributions.getParametrizedClass(distributionName, parametrization), "Text");
    }

    /** The text of the parametrization {@code parametrization} of the distribution {@code distributionName} of a table. */
    public static String ofTableParametrization(String distributionName, String parametrization) {
        return text("tableDistribution", ParametrizedFunctionManager.getUniqueInstance()
                                                                    .getParametrizedClass(distributionName, parametrization),
                    "Parametrization");
    }

    private static String text(String block, Class<?> distribution, String entry) {
        return StringDatabase.getUniqueInstance().getString(block + "." + distribution.getSimpleName() + "." + entry);
    }
}
