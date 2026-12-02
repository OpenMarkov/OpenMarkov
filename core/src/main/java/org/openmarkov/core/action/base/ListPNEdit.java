/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.openmarkov.core.model.network.ProbNet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * A {@link MultiEdit} whose sub-edits are a list given when it is created.
 */
@SuppressWarnings("serial") public non-sealed class ListPNEdit extends MultiEdit {
    
    private final List<PNEdit> edits;
    
    /**
     * Creates the edit from the given edits, marking each one as part of a compound edit so that it is not
     * recorded on its own in the undo history.
     */
    public ListPNEdit(ProbNet probNet, List<PNEdit> doneEdits) {
        super(probNet);
        this.edits = Collections.unmodifiableList(doneEdits);
        this.edits.forEach(PNEdit::markItBelongsToACompoundEdit);
    }
    
    @Override public Stream<PNEdit> getEdits() {
        return this.edits.stream();
    }
}
