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
 * Exception that stops the simulation because the relation of a node cannot give a value.
 *
 * @author Manuel Arias
 */
public class RelationFailedInTheSimulation extends OpenMarkovException {

    public final Node node;
    /** Why the relation cannot give a value */
    public final OpenMarkovException reason;

    public RelationFailedInTheSimulation(Node node, OpenMarkovException reason) {
        this.node = node;
        this.reason = reason;
    }
}
