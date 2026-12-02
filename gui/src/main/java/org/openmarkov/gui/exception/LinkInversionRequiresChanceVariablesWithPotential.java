package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Node;

/**
 * Exception thrown when a link cannot be inverted because one of its nodes is not a chance node or has no potential
 * that can be turned into a table.
 */
public class LinkInversionRequiresChanceVariablesWithPotential extends OpenMarkovException {
    
    public final Node wrongNode;
    
    public LinkInversionRequiresChanceVariablesWithPotential(Node wrongNode) {
        super();
        this.wrongNode = wrongNode;
    }
}
