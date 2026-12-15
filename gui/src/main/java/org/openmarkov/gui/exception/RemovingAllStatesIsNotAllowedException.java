package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;

/**
 * Exception thrown when the user chooses to take all the states out of a branch of a tree, which must keep at least
 * one.
 */
public class RemovingAllStatesIsNotAllowedException extends OpenMarkovException {
    
    public RemovingAllStatesIsNotAllowedException(TreeADDQuestion parentQuestion) {
        this.parentQuestion = parentQuestion;
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
    public final TreeADDQuestion parentQuestion;
}
