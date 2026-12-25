/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.configuration;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A value kept in the preferences of Java is no longer there once it is cleared.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class APreferenceThatIsClearedIsNoLongerKeptTest {

    private static final List<String> PATH = List.of("test.cleared", "currency");

    @Test void theBackingStoreForgetsAClearedValue() throws BackingStoreException {
        UserPreferenceResolveStrategy store = UserPreferenceResolveStrategy.BACKING_STORE;
        try {
            assertTrue(store.put(PATH, "EUR"));
            assertEquals("EUR", store.get(PATH));

            assertTrue(store.clear(PATH));

            assertFalse(store.isSet(PATH));
            assertNull(store.get(PATH));
        } finally {
            Preferences.userRoot().node("OPENMARKOV").node(PATH.getFirst()).removeNode();
        }
    }
}
