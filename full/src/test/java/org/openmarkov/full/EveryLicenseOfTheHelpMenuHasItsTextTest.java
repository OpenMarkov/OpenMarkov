/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.full;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.license.License;
import org.openmarkov.gui.license.LicenseHolder;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Every license listed under Help &gt; Third-party licenses has a text file that the license dialog can read, and the
 * library it is listed under.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryLicenseOfTheHelpMenuHasItsTextTest {

    @Test
    void everyLicenseHasItsText() {
        List<License> licenses = LicenseHolder.LICENSE_HOLDERS.stream()
                                                              .flatMap(holder -> holder.licenses().stream())
                                                              .toList();
        assertFalse(licenses.isEmpty(), "The list of third-party licenses could not be read");

        List<String> withoutText = licenses.stream()
                                           .filter(license -> !hasText(license))
                                           .map(license -> license.holder().descriptor() + ": " + license.resource)
                                           .toList();
        assertEquals(List.of(), withoutText);
    }

    @Test
    void everyLicenseNamesTheLibraryThatListsIt() {
        assertAll(LicenseHolder.LICENSE_HOLDERS.stream()
                                               .flatMap(holder -> holder.licenses().stream()
                                                                        .map(license -> () -> assertSame(holder, license.holder()))));
    }

    private static boolean hasText(License license) {
        if (license.resource == null) {
            return false;
        }
        try (InputStream text = LicenseHolder.RESOURCE_RESOLVER.getResourceAsStream(license.resource)) {
            return text != null && text.readAllBytes().length > 0;
        } catch (IOException e) {
            return false;
        }
    }
}
