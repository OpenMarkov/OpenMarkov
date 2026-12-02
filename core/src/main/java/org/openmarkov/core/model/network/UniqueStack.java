/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;

/**
 * A collection that holds each element only once at a time. Despite its name, {@link #pop()} returns the elements
 * in the order they were pushed: first in, first out.
 *
 * @author Manuel Arias
 */
public class UniqueStack<T> {
	private final Deque<T> stack = new ArrayDeque<>();
	private final HashSet<T> set = new HashSet<>();

	/**
	 * Adds {@code t} unless it is already in the collection.
	 *
	 * @return always {@code true}, even when {@code t} was already there
	 */
	public boolean push(T t) {
		// Only add element to stack if the set does not contain the specified element.
		if (set.add(t)) {
			stack.add(t);
		}
		return true;
	}

	/**
	 * Removes and returns the element that was pushed first.
	 *
	 * @throws java.util.NoSuchElementException if the collection is empty
	 */
	public T pop() {
		T ret = stack.pop();
		set.remove(ret);
		return ret;
	}

	public boolean empty() {
		return set.isEmpty();
	}

	/**
	 * @return the elements, from the first pushed to the last
	 */
	public List<T> list() {
		return new ArrayList<>(stack);
	}
}

