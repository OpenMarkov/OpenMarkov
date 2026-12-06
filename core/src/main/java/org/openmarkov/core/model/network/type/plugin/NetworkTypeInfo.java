/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.type.plugin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Gives the names of a network type class. The annotation does not make the type known: its class must also be added
 * to the list {@link NetworkTypeUtils#NETWORK_TYPE_CLASSES}, the only place where the program looks.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface NetworkTypeInfo {
	/** Name that identifies the type in network files. */
	String name();
	
	/** Name shown to the user. */
	String visualName();
	/**
	 * Alternative serialization names, for files written before a type was
	 * renamed. The default is an empty array — "no alternative names".
	 */
	String[] alternativeNames() default {};
}