package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.OpenMarkovException;

/**
 * Exception thrown when the user renames an agent of a network with the name of another of its agents.
 */
public class AlreadyExistingAgentException extends OpenMarkovException {
    
    public final String agentName;
    
    public AlreadyExistingAgentException(String agentName) {
        this.agentName = agentName;
    }
    
}
