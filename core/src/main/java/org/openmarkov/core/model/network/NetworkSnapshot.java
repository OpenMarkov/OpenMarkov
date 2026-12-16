/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.inference.MonteCarloOptions;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.inference.TemporalOptions;
import org.openmarkov.core.model.graph.Graph;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.modelUncertainty.FamilyDistribution;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.Potential;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The state of a network at one moment: its nodes and links, their order, and the value of every field of the
 * network and of its graph, nodes, variables, states, links, criteria, options and relations. It puts the network
 * back in that state, on the same objects.
 * <p>
 * Every other object, such as a constraint, is kept by reference: the snapshot knows which ones the network had,
 * not what was inside them.
 *
 * @author Manuel Arias
 */
public final class NetworkSnapshot {

    /**
     * The classes whose fields are the state of a network, with their subclasses and nested classes. Every class
     * of the package of the relations, or of a package inside it, is one of them too.
     */
    private static final List<Class<?>> STATE_CLASSES = List.of(ProbNet.class, Graph.class, Link.class, Node.class,
            Variable.class, State.class, NodeTypeDepot.class, NetworkMetadata.class, Criterion.class,
            CycleLength.class, Properties.class, StringWithProperties.class, PartitionedInterval.class,
            InferenceOptions.class, MonteCarloOptions.class, MulticriteriaOptions.class, TemporalOptions.class,
            Potential.class, UncertainValue.class, ProbDensFunction.class, FamilyDistribution.class);

    private static final String PACKAGE_OF_THE_RELATIONS = Potential.class.getPackageName();

    private static final Field[] NOT_STATE = new Field[0];

    /** The fields of each class of the state, and {@link #NOT_STATE} for any other class. */
    private static final ClassValue<Field[]> FIELDS = new ClassValue<>() {
        @Override protected Field[] computeValue(Class<?> type) {
            return isStateClass(type) ? fieldsOf(type) : NOT_STATE;
        }
    };

    /** What an object had: the values of its fields and, for an array, a collection or a map, its elements. */
    private record Kept(Object[] fields, @Nullable Object elements) {
    }

    private final ProbNet probNet;
    private final IdentityHashMap<Object, Kept> kept = new IdentityHashMap<>();

    private NetworkSnapshot(ProbNet probNet, @Nullable NetworkSnapshot previous) {
        this.probNet = probNet;
        ArrayDeque<Object> pending = new ArrayDeque<>();
        pending.add(probNet);
        while (!pending.isEmpty()) {
            Object object = pending.poll();
            if (kept.containsKey(object)) {
                continue;
            }
            Kept now = keep(object, pending);
            Kept before = previous == null ? null : previous.kept.get(object);
            kept.put(object, before != null && same(before, now) ? before : now);
        }
    }

    /** The state the network has now. */
    public static NetworkSnapshot of(ProbNet probNet) {
        return new NetworkSnapshot(probNet, null);
    }

    /** The state the same network has now. What has not changed since this snapshot is shared with it. */
    public NetworkSnapshot takeAgain() {
        return new NetworkSnapshot(probNet, this);
    }

    /** Puts the network back as it was when this snapshot was taken. */
    public void restore() {
        putBack(kept);
    }

    /** What is different in this snapshot from an earlier one of the same network. */
    public Change changeSince(NetworkSnapshot earlier) {
        IdentityHashMap<Object, Kept> before = new IdentityHashMap<>();
        IdentityHashMap<Object, Kept> after = new IdentityHashMap<>();
        for (Map.Entry<Object, Kept> entry : kept.entrySet()) {
            Kept was = earlier.kept.get(entry.getKey());
            if (was == null) {
                after.put(entry.getKey(), entry.getValue());
            } else if (was != entry.getValue() && !same(was, entry.getValue())) {
                before.put(entry.getKey(), was);
                after.put(entry.getKey(), entry.getValue());
            }
        }
        for (Map.Entry<Object, Kept> entry : earlier.kept.entrySet()) {
            if (!kept.containsKey(entry.getKey())) {
                before.put(entry.getKey(), entry.getValue());
            }
        }
        Set<Object> changed = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        changed.addAll(before.keySet());
        changed.addAll(after.keySet());
        addSetsAndMapsThatHold(changed, earlier.kept, before);
        addSetsAndMapsThatHold(changed, kept, after);
        return new Change(before, after);
    }

    /**
     * The classes of the objects that this snapshot keeps by reference. An object of a class that can change
     * inside must not be among them: its class belongs in the list of classes of the state.
     */
    public Set<Class<?>> classesKeptByReference() {
        Set<Class<?>> classes = new LinkedHashSet<>();
        for (Kept each : kept.values()) {
            for (Object value : each.fields()) {
                addClassIfByReference(value, classes);
            }
            if (each.elements() instanceof Object[] elements) {
                for (Object element : elements) {
                    addClassIfByReference(element, classes);
                }
            }
        }
        return classes;
    }

    private void addClassIfByReference(@Nullable Object object, Set<Class<?>> classes) {
        if (object != null && !kept.containsKey(object)) {
            classes.add(object.getClass());
        }
    }

    /** How many objects have in this snapshot the very record another snapshot has. */
    int recordsSharedWith(NetworkSnapshot other) {
        int shared = 0;
        for (Map.Entry<Object, Kept> entry : kept.entrySet()) {
            if (other.kept.get(entry.getKey()) == entry.getValue()) {
                shared++;
            }
        }
        return shared;
    }

    /** How many objects this snapshot keeps the state of. */
    int numberOfRecords() {
        return kept.size();
    }

    /**
     * The difference between two snapshots of a network: for each object whose state is not the same in both,
     * what it had in the earlier one and what it had in the later one.
     */
    public static final class Change {

        private final IdentityHashMap<Object, Kept> before;
        private final IdentityHashMap<Object, Kept> after;

        private Change(IdentityHashMap<Object, Kept> before, IdentityHashMap<Object, Kept> after) {
            this.before = before;
            this.after = after;
        }

        public boolean isEmpty() {
            return before.isEmpty() && after.isEmpty();
        }

        /** Puts the network, which must be as in the later snapshot, back as in the earlier one. */
        public void undo() {
            putBack(before);
        }

        /** Puts the network, which must be as in the earlier snapshot, back as in the later one. */
        public void redo() {
            putBack(after);
        }

        /** This change followed by a later one, as a single change. */
        public Change then(Change later) {
            IdentityHashMap<Object, Kept> joinedBefore = new IdentityHashMap<>(later.before);
            joinedBefore.putAll(before);
            IdentityHashMap<Object, Kept> joinedAfter = new IdentityHashMap<>(after);
            joinedAfter.putAll(later.after);
            return new Change(joinedBefore, joinedAfter);
        }

        /** This change the other way round: from the later snapshot to the earlier one. */
        public Change reversed() {
            return new Change(after, before);
        }

        /** How many objects have a state to put back, in either direction. */
        int numberOfRecords() {
            return before.size() + after.size();
        }
    }

    /** Whether the fields of {@code type} are kept; those of a record are walked but, being final, never put back. */
    private static boolean isStateClass(Class<?> type) {
        if (type.isEnum() || type.isArray()) {
            return false;
        }
        String packageName = type.getPackageName();
        if (packageName.equals(PACKAGE_OF_THE_RELATIONS) || packageName.startsWith(PACKAGE_OF_THE_RELATIONS + ".")) {
            return true;
        }
        for (Class<?> each = type; each != null; each = each.getEnclosingClass()) {
            for (Class<?> stateClass : STATE_CLASSES) {
                if (stateClass.isAssignableFrom(each)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Field[] fieldsOf(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> each = type; each != null; each = each.getSuperclass()) {
            if (each.getName().startsWith("java.")) {
                continue;
            }
            for (Field field : each.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    fields.add(field);
                }
            }
        }
        return fields.toArray(new Field[0]);
    }

    /** Whether the state of this object is kept, instead of only a reference to it. */
    private boolean hasState(@Nullable Object object) {
        if (object == null || object instanceof ProbNet && object != probNet) {
            return false;
        }
        return object.getClass().isArray() || object instanceof Collection || object instanceof Map
               || FIELDS.get(object.getClass()) != NOT_STATE;
    }

    private void addIfItHasState(@Nullable Object object, ArrayDeque<Object> pending) {
        if (hasState(object) && !kept.containsKey(object)) {
            pending.add(object);
        }
    }

    private Kept keep(Object object, ArrayDeque<Object> pending) {
        Class<?> type = object.getClass();
        if (type.isArray()) {
            int length = Array.getLength(object);
            Object copy = Array.newInstance(type.getComponentType(), length);
            System.arraycopy(object, 0, copy, 0, length);
            if (copy instanceof Object[] elements) {
                for (Object element : elements) {
                    addIfItHasState(element, pending);
                }
            }
            return new Kept(NOT_STATE_VALUES, copy);
        }
        Field[] fields = FIELDS.get(type);
        Object[] values = fields.length == 0 ? NOT_STATE_VALUES : new Object[fields.length];
        try {
            for (int i = 0; i < fields.length; i++) {
                values[i] = fields[i].get(object);
                if (!fields[i].getType().isPrimitive()) {
                    addIfItHasState(values[i], pending);
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        Object[] elements = null;
        if (object instanceof Collection<?> collection) {
            elements = collection.toArray();
        } else if (object instanceof Map<?, ?> map) {
            elements = new Object[2 * map.size()];
            int i = 0;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                elements[i++] = entry.getKey();
                elements[i++] = entry.getValue();
            }
        }
        if (elements != null) {
            for (Object element : elements) {
                addIfItHasState(element, pending);
            }
        }
        return new Kept(values, elements);
    }

    private static final Object[] NOT_STATE_VALUES = new Object[0];

    private static boolean same(Kept one, Kept other) {
        if (!sameValues(one.fields(), other.fields())) {
            return false;
        }
        if (one.elements() instanceof Object[] elements) {
            return other.elements() instanceof Object[] otherElements && sameValues(elements, otherElements);
        }
        return Objects.deepEquals(one.elements(), other.elements());
    }

    private static boolean sameValues(Object[] one, Object[] other) {
        if (one.length != other.length) {
            return false;
        }
        for (int i = 0; i < one.length; i++) {
            if (!sameValue(one[i], other[i])) {
                return false;
            }
        }
        return true;
    }

    /** The same object, or the same number, text, character or truth value. */
    private static boolean sameValue(@Nullable Object one, @Nullable Object other) {
        return one == other || (one instanceof String || one instanceof Number || one instanceof Boolean
                                || one instanceof Character) && one.equals(other);
    }

    /**
     * Adds the sets and maps that hold one of the objects whose state changed: the place of an object in a set
     * or a map can depend on its state, so they are filled again when that state is put back.
     */
    private static void addSetsAndMapsThatHold(Set<Object> changed, IdentityHashMap<Object, Kept> all,
                                               IdentityHashMap<Object, Kept> target) {
        for (Map.Entry<Object, Kept> entry : all.entrySet()) {
            Object object = entry.getKey();
            if (!(object instanceof Set || object instanceof Map) || target.containsKey(object)) {
                continue;
            }
            for (Object element : (Object[]) entry.getValue().elements()) {
                if (element != null && changed.contains(element)) {
                    target.put(object, entry.getValue());
                    break;
                }
            }
        }
    }

    /** Gives each object the state kept for it: first the fields and arrays, then the collections and maps. */
    private static void putBack(IdentityHashMap<Object, Kept> kept) {
        try {
            for (Map.Entry<Object, Kept> entry : kept.entrySet()) {
                Object object = entry.getKey();
                if (object.getClass().isArray()) {
                    System.arraycopy(entry.getValue().elements(), 0, object, 0, Array.getLength(object));
                    continue;
                }
                Field[] fields = FIELDS.get(object.getClass());
                Object[] values = entry.getValue().fields();
                for (int i = 0; i < fields.length; i++) {
                    if (!Modifier.isFinal(fields[i].getModifiers())) {
                        fields[i].set(object, values[i]);
                    }
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        for (Map.Entry<Object, Kept> entry : kept.entrySet()) {
            if (entry.getKey() instanceof Collection<?> collection) {
                fill(collection, (Object[]) entry.getValue().elements());
            } else if (entry.getKey() instanceof Map<?, ?> map) {
                fill(map, (Object[]) entry.getValue().elements());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void fill(Collection<?> collection, Object[] elements) {
        if (collection instanceof List && hasExactly(collection, elements)) {
            return;
        }
        try {
            collection.clear();
            ((Collection<Object>) collection).addAll(Arrays.asList(elements));
        } catch (UnsupportedOperationException e) {
            if (!hasExactly(collection, elements)) {
                throw new IllegalStateException("A snapshot cannot put back the elements of a collection of class "
                                                + collection.getClass().getName(), e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void fill(Map<?, ?> map, Object[] keysAndValues) {
        try {
            map.clear();
            for (int i = 0; i < keysAndValues.length; i += 2) {
                ((Map<Object, Object>) map).put(keysAndValues[i], keysAndValues[i + 1]);
            }
        } catch (UnsupportedOperationException e) {
            if (!hasExactly(map, keysAndValues)) {
                throw new IllegalStateException("A snapshot cannot put back the entries of a map of class "
                                                + map.getClass().getName(), e);
            }
        }
    }

    private static boolean hasExactly(Map<?, ?> map, Object[] keysAndValues) {
        if (2 * map.size() != keysAndValues.length) {
            return false;
        }
        int i = 0;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() != keysAndValues[i++] || entry.getValue() != keysAndValues[i++]) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasExactly(Collection<?> collection, Object[] elements) {
        if (collection.size() != elements.length) {
            return false;
        }
        Iterator<?> iterator = collection.iterator();
        for (Object element : elements) {
            if (iterator.next() != element) {
                return false;
            }
        }
        return true;
    }
}
