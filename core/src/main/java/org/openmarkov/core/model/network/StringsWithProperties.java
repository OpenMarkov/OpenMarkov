/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Set;

/**
 * An ordered collection of strings, each with its own {@link Properties}, which can be {@code null}.
 *
 * @author Manuel Arias
 */
public class StringsWithProperties {

	// Attributes
	private final LinkedHashMap<String, Properties> stringsWithProperties;

	// Constructors
	public StringsWithProperties() {
		stringsWithProperties = new LinkedHashMap<>();
	}

	/**
	 * Constructor that receives a collection of strings (without properties)
	 *
	 * @param strings {@code Collection} of {@code String}s
	 */
	public StringsWithProperties(Collection<String> strings) {
		stringsWithProperties = new LinkedHashMap<>();
		for (String string : strings) {
			stringsWithProperties.put(string, null);
		}
	}

	/**
	 * Constructor based in a previous LinkedHashMap. The map is copied, but its {@code Properties} objects are
	 * shared.
	 *
	 * @param stringsWithProperties LinkedHashMap with key type = String and
	 *                              value type = Properties
	 */
	public StringsWithProperties(LinkedHashMap<String, Properties> stringsWithProperties) {
		LinkedHashMap<String, Properties> stringsWithPropertiesCopied = new LinkedHashMap<>();
		Set<String> keys = stringsWithProperties.keySet();
		for (String key : keys) {
			stringsWithPropertiesCopied.put(key, stringsWithProperties.get(key));
		}
		this.stringsWithProperties = stringsWithPropertiesCopied;
	}

	// Methods

	/**
	 * @param propertyName Property name
	 * @param string the string whose property is wanted
	 * @return A string property if it exists or {@code null} otherwise.
	 */
	public Object get(String string, String propertyName) {
		Object propertyValue = null;
		Properties properties = stringsWithProperties.get(string);
		if (properties != null) {
			propertyValue = properties.get(propertyName);
		}
		return propertyValue;
	}

	/**
	 * @return All the strings in a {@code Set} of {@code String}.
	 */
	public Set<String> getNames() {
		return stringsWithProperties.keySet();
	}

	/**
	 * @return All the properties of a given {@code String}, or {@code null}
	 * if the string does not exist or has no properties.
	 */
	public Properties getProperties(String string) {
		return stringsWithProperties.get(string);
	}

	/**
	 * Adds {@code key} with no properties; a key that is already there keeps its properties.
	 */
	public void put(String key) {
		Properties properties = stringsWithProperties.get(key);
        stringsWithProperties.put(key, properties);
    }

	/**
	 * Sets the property {@code propertyName} of {@code key}, adding the key if it is not there yet.
	 */
	public void put(String key, String propertyName, String propertyValue) {
		Properties properties = stringsWithProperties.get(key);
		if (properties == null) {
			properties = new Properties();
			stringsWithProperties.put(key, properties);
		}
		properties.put(propertyName, propertyValue);
	}

	/**
	 * Gives {@code key} the properties {@code properties}, or empty properties if it is {@code null}, replacing the
	 * ones it had.
	 */
	public void put(String key, Properties properties) {
		if (properties == null) {
			properties = new Properties();
			stringsWithProperties.put(key, properties);
		} else {
			stringsWithProperties.put(key, properties);
		}
	}

	/**
	 * Removes the key and all its properties.
	 */
	public void remove(String key) {
		stringsWithProperties.remove(key);
		/*Properties properties = stringsWithProperties.get(key);
		if (properties != null) {
			stringsWithProperties.remove(key);
		}*/
	}

	/**
	 * Removes the property {@code propertyName} of {@code key}.
	 *
	 * @return the value of the property removed, or {@code null} if there was none.
	 */
	public Object remove(String key, String propertyName) {
		Object removedObject = null;
		Properties properties = stringsWithProperties.get(key);
		if (properties != null) {
			removedObject = properties.remove(propertyName);
		}
		return removedObject;
	}

	/**
	 * Renames the key entry, which moves to the end of the order.
	 */
	public void rename(String key, String newKey) {
		Properties properties = stringsWithProperties.get(key);
		stringsWithProperties.remove(key);
        stringsWithProperties.put(newKey, properties);
	}

	public boolean isEmpty() {
		return stringsWithProperties.isEmpty();
	}

	/**
	 * @return a copy that has its own map but shares the {@code Properties} objects with this one.
	 */
	public StringsWithProperties copy() {
		return new StringsWithProperties(stringsWithProperties);
	}

	public String toString() {
        String out = "";
		Set<String> strings = stringsWithProperties.keySet();
		for (String stringWithProperties : strings) {
            out += stringWithProperties;
			Properties properties = stringsWithProperties.get(stringWithProperties);
			if (properties != null && properties.size() > 0) {
                out += ":\n";
				Set<String> keysProperties = properties.getKeySet();
				for (String keyProperty : keysProperties) {
                    out += "    " + properties.get(keyProperty) + "\n";
				}
			}
            out += "\n";
		}
        return out;
	}

}
