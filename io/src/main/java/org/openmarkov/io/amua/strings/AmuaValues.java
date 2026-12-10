/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.amua.strings;

/**
 * The values of the files of Amua that the exporter writes as text and that Amua interprets.
 *
 * @author Manuel Arias
 */
public enum AmuaValues {
    /** The probability that completes the branches of a chance node up to one. */
    COMPLEMENT("C");

    private final String value;

    AmuaValues(String value) {
        this.value = value;
    }

    @Override public String toString() {
        return this.value;
    }
}
