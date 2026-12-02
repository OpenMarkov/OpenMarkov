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
 * Marks a subclass of {@link org.openmarkov.core.model.network.constraint.PNConstraint} so that
 * {@link org.openmarkov.core.model.network.constraint.ConstraintManager} finds it on the classpath.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface Constraint {
	String name();

	/**
	 * How a network type treats the constraint when the type does not override it.
	 */
	ConstraintBehavior defaultBehavior();
}
