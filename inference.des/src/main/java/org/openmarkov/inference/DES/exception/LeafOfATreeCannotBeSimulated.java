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
 * Exception saying that a branch of the tree of a node ends in a relation that the simulation cannot use for that node.
 *
 * @author Manuel Arias
 */
public class LeafOfATreeCannotBeSimulated extends OpenMarkovException {

    public final Node node;
    /** The name of the kind of relation of the leaf, as the editor shows it */
    public final String relation;

    public LeafOfATreeCannotBeSimulated(Node node, String relation) {
        this.node = node;
        this.relation = relation;
    }
}
