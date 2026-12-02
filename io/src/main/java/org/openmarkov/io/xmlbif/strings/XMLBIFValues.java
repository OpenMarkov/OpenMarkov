/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.xmlbif.strings;

import org.openmarkov.java.enumUtils.EnumUtils;

import java.io.Serializable;

/**
 * Values of attributes of XMLBIF, written in camel case: {@code NATURE} is {@code nature}, the type of a chance
 * variable.
 */
public enum XMLBIFValues implements Serializable {
    NATURE;
    
    public String toString() {
        return EnumUtils.toCamelCase(this);
    }
}
