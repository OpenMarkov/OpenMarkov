/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.localize;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.MissingResourceException;
import java.util.Set;

/**
 * A {@link StringBundle} that reads its texts from an {@link XMLResourceBundle}. {@link #getString(String)} returns
 * {@code null} for a key the bundle does not hold.
 *
 * @author jmendoza 1.0
 * @author jlgozalo 1.1
 * @author jlgozalo jrico 1.2
 * @version 1.2
 */
public class XMLStringBundle implements StringBundle {
    
    /**
     * Underlying resource.
     */
    private final XMLResourceBundle resourceBundle;
    
    /**
     * Default constructor. It saves the reference to a resource bundle.
     *
     * @param newResourceBundle underlying resource bundle.
     */
    public XMLStringBundle(XMLResourceBundle newResourceBundle) {
        this.resourceBundle = newResourceBundle;
    }
    
    @Override public @Nullable String getString(String key) {
        return this.resourceBundle.containsKey(key)?this.resourceBundle.getString(key):null;
    }
    
    @Override public @NotNull Set<String> getKeys() {
        return this.resourceBundle.getStringKeys();
    }
    
    @Override public String toString() {
        
        return "["
                + this.getClass().getName()
                + ":\nResourcebundle ="
                + this.resourceBundle.toString() +
                "]";
    }
    
}
