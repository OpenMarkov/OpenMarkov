/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.localize;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * This interface represents an abstraction of {@link ResourceBundle} limiting it to two functions, one for getting
 * all the possible keys in the bundle ({@link StringBundle#getKeys()}) and another to return the value of a key
 * ({@link StringBundle#getString(String)}).
 *
 * @author jrico
 */
public interface StringBundle {
	
	/**
	 * Returns the string associated with {@code key}, or {@code null} if the bundle does not hold that key.
	 */
	@Nullable String getString(String key);
	
	/**
	 * Returns all the keys of the bundle.
	 * @return all the keys of the bundle.
	 */
	@NotNull Set<String> getKeys();
	
}
