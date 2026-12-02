/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.metric.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a subclass of {@link org.openmarkov.learning.metric.Metric} as a metric that {@link MetricManager} finds,
 * under the given name.
 *
 * @author Inigo
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface MetricType {
	String name();
	/** Whether the score is conditioned on a class variable; such metrics are listed apart. */
	boolean classConditionedMetric() default false;
}
