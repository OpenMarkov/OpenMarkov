/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.configuration;

/**
 * The configuration of one OpenMarkov component: a set of named properties that can take default values.
 */
public interface Configuration extends DefaultConfiguration {

	String getComponentName();

	/**
	 * Returns the value of the property {@code name}, or {@code null} if the configuration does not have it.
	 */
	Object getProperty(String name);

	/**
	 * Creates or modifies a property.
	 */
	void setProperty(String name, Object value);

}
