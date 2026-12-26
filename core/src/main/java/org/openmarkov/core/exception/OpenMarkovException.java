/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.exception;

/**
 * Base class for all checked domain exceptions in OpenMarkov.
 * <p>
 * Catching this type allows callers to handle any expected domain-level failure
 * (e.g. parser errors, edit failures, incompatible evidence) without needing to
 * enumerate every concrete subtype.
 * <p>
 * The title and the message are provided by {@link IBundledOpenMarkovException}: the title
 * is made from the class name, and subclasses only need an entry for their full class name
 * in a class localization bundle to get a message.
 * <p>
 * {@link UnreachableException} does NOT extend this class — it represents a programming error, not a
 * domain error. Neither does {@link UnrecoverableException}, which carries another exception where it
 * cannot be declared: a domain error wrapped in it is still an expected one.
 *
 * @see IBundledOpenMarkovException
 */
public abstract class OpenMarkovException extends Exception implements IBundledOpenMarkovException {
    
    protected OpenMarkovException() {
    }
    
    @Override public String toString() {
        return this.localize();
    }
    
}
