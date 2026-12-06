/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint.annotation;

import org.openmarkov.core.model.network.constraint.ConstraintBehavior;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Gives the default behavior of a subclass of {@link org.openmarkov.core.model.network.constraint.PNConstraint}. The
 * annotation does not make the constraint known: its class must also be added to the list {@code CONSTRAINTS} of
 * {@link org.openmarkov.core.model.network.constraint.ConstraintManager}, the only place where the program looks.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface Constraint {
	String name();

	/**
	 * How a network type treats the constraint when the type does not override it.
	 */
	ConstraintBehavior defaultBehavior();
}
