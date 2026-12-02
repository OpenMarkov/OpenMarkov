/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog;

import org.openmarkov.core.exception.DoEditException;

/**
 * Listener notified when the user has changed the text of a comment, such as the comment of a node or of a network.
 */
public interface CommentListener {
    /**
     * Called when the comment text has changed, so that the listener can apply it to the model.
     *
     * @throws DoEditException if the edit cannot be executed
     */
    void commentHasChanged() throws DoEditException;
}
