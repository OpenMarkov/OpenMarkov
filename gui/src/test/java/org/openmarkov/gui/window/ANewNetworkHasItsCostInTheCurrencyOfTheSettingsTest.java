/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.configuration.UserPreferences;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A new network has the criteria «Cost», in the currency chosen in the settings, and «Effectiveness».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANewNetworkHasItsCostInTheCurrencyOfTheSettingsTest {

    private boolean ignoreStorage;
    private String chosenBefore;

    @BeforeEach void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        chosenBefore = UserPreferences.NEW_NETWORKS_CURRENCY.get();
    }

    @AfterEach void restoreThePreferences() {
        UserPreferences.NEW_NETWORKS_CURRENCY.set(chosenBefore);
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void inPoundsWhenTheyAreChosen() {
        UserPreferences.NEW_NETWORKS_CURRENCY.set("GBP");

        ProbNet network = NetworkFileHandler.aNewNetwork();

        List<Criterion> criteria = network.getDecisionCriteria();
        assertEquals(List.of("Cost", "Effectiveness"), criteria.stream().map(Criterion::getCriterionName).toList());
        assertEquals(List.of("£", "QALY"), criteria.stream().map(Criterion::getCriterionUnit).toList());
    }
}
