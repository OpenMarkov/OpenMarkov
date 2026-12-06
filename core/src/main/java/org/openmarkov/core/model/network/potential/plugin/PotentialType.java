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
 * Gives the names by which a potential class is known. The first name is the main one, which is written to network
 * files; any of them identifies the class when a network is read. The annotation does not make the class known: it
 * must also be added to the list {@link PotentialUtils#POTENTIAL_CLASSES}, the only place where the program looks.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface PotentialType {
    String[] names();
}
