/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.util;

/**
 * This interface defines three sets of tokens: the properties of a network, the
 * properties of a node, and the actions on the states of a node.
 */
public interface PropertyNames {
    
    /**
     * Names of the properties of a network.
     */
    enum netPropertyNames {
        DEFAULT_STATES, COMMENT, NAME, TYPE, VARIABLES_CONSTRAINT, OTHER_PROPERTIES, DEFAULT_PARTITIONEDINTERVAL
    }
    
    /**
     * Names of the properties of a node.
     */
    enum nodePropertyNames {
        NAME, STATES, COMMENT, PRECISION, RELEVANCE, TYPE, PARTITIONEDINTERVAL, PURPOSE, MODEL_TYPE, RELATION_TYPE, CANONICAL_PARAMETERS, COMPOUSE_VALUES, AS_VALUES, ALL_PARAMETERS
    }
    
    /**
     * Actions on the list of states of a node.
     */
    enum stateActions {
        ADD, REMOVE, RENAME, UP, DOWN
    }
    
}
