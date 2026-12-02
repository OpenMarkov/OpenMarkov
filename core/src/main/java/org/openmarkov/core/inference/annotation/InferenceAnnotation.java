/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.inference.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks an inference algorithm so that the {@link InferenceManager} finds it and offers it under the given name.
 * @author myebra
 * @author mpalacios
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface InferenceAnnotation {
	/**
	 * @return The name under which the inference algorithm is registered
	 */
	String name();
}