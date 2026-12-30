/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Looks for the variables that an object keeps, wherever it keeps them: in its fields, in those of the objects of
 * OpenMarkov it refers to, and in collections, maps and arrays, at any depth. Networks and nodes are not entered.
 *
 * @author Manuel Arias
 */
final class VariablesInside {

    private VariablesInside() {
    }

    /** Where each variable accepted by {@code wanted} is kept inside {@code root}, with its name. */
    static List<String> pathsTo(Object root, Predicate<Variable> wanted) throws IllegalAccessException {
        List<String> found = new ArrayList<>();
        collect(root, root.getClass().getSimpleName(), wanted, found,
                Collections.newSetFromMap(new IdentityHashMap<>()));
        return found;
    }

    private static void collect(Object object, String path, Predicate<Variable> wanted, List<String> found,
                                Set<Object> visited) throws IllegalAccessException {
        if (object == null || object instanceof ProbNet || object instanceof Node || !visited.add(object)) {
            return;
        }
        if (object instanceof Variable variable) {
            if (wanted.test(variable)) {
                found.add(path + " -> " + variable.getName());
            }
        } else if (object instanceof Collection<?> collection) {
            for (Object element : collection) {
                collect(element, path + "[]", wanted, found, visited);
            }
        } else if (object instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                collect(entry.getKey(), path + "{key}", wanted, found, visited);
                collect(entry.getValue(), path + "{value}", wanted, found, visited);
            }
        } else if (object.getClass().isArray()) {
            if (!object.getClass().getComponentType().isPrimitive()) {
                for (int i = 0; i < Array.getLength(object); i++) {
                    collect(Array.get(object, i), path + "[]", wanted, found, visited);
                }
            }
        } else if (!(object instanceof Enum<?>) && object.getClass().getName().startsWith("org.openmarkov")) {
            for (Class<?> type = object.getClass(); type.getName().startsWith("org.openmarkov");
                 type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers()) && !field.getType().isPrimitive()) {
                        field.setAccessible(true);
                        collect(field.get(object), path + "." + field.getName(), wanted, found, visited);
                    }
                }
            }
        }
    }
}
