/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.DES.exception;

import org.openmarkov.core.exception.OpenMarkovException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Exception naming at once every node that the simulation cannot use, each with its reason.
 *
 * @author Manuel Arias
 */
public class NodesCannotBeSimulated extends OpenMarkovException {

    /** The reason for each node, one per line */
    public final String reasons;

    public NodesCannotBeSimulated(List<OpenMarkovException> reasons) {
        this.reasons = reasons.stream().map(OpenMarkovException::toString).collect(Collectors.joining("\n"));
    }
}
