/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.validator;

import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.model.network.Node;

/******
 * This class validates the necessary requirements of a node to allow absorbing intermediate parents.
 * Then returns true or false depending on the case. True means the menu item will be enabled and false that it
 * will be disabled.
 *
 * @author iagoparís - summer 2019
 *
 */
public class AbsorbParentsValidator {
	
    /**
     * Returns whether the node has parents and can absorb them all, as
     * {@link BasicOperations#haveParentsAndAreAllAbsorbable(Node)} decides.
     */
    public static boolean validate(Node node) {
    	return BasicOperations.haveParentsAndAreAllAbsorbable(node);
    }
}
