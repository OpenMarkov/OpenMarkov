/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.plugin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation that makes a potential class known as a plugin and gives the names by which it is known.
 * The first name is the main one, which is written to network files; any of them identifies the class
 * when a network is read.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface PotentialType {
    String[] names();
}
