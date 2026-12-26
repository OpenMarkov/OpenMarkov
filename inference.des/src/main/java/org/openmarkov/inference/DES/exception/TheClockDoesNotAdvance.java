/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.DES.exception;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Node;

/**
 * Exception that stops the simulation because events happen without end at the same instant.
 *
 * @author Manuel Arias
 */
public class TheClockDoesNotAdvance extends OpenMarkovException {

    /** The last event that happened */
    public final Node event;
    public final double time;

    public TheClockDoesNotAdvance(Node event, double time) {
        this.event = event;
        this.time = time;
    }
}
