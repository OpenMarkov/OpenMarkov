package org.openmarkov.java.collectionsUtils.arrayUtils;

import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Array;
import java.util.Collection;

/**
 * A range of an array, from {@code start} (included) to {@code end} (excluded), whose elements are copied into an
 * array of its own the first time they are asked for.
 */
public class Slice<T> {
    
    private final Class<T> elementsClass;
    private final T[] elements;
    private final int start;
    private final int end;
    private final T[] solved;
    private boolean isSolved = false;
    
    /**
     * Creates the slice of {@code elements} from {@code start} (included) to {@code end} (excluded).
     *
     * @throws IllegalArgumentException  if {@code end} is less than {@code start}.
     * @throws IndexOutOfBoundsException if {@code start} or {@code end} falls outside the array.
     */
    public Slice(Class<T> elementsClass, T[] elements, int start, int end) {
        if (end < start) {
            throw new IllegalArgumentException("End must be greater than or equal to start");
        }
        if (start < 0) {
            throw new IndexOutOfBoundsException("Start must be greater than or equal to 0");
        }
        if (end < 0) {
            throw new IndexOutOfBoundsException("End must be greater than or equal to 0");
        }
        if (start > elements.length) {
            throw new IndexOutOfBoundsException("Start must not exceed the length of the array");
        }
        if (end > elements.length) {
            throw new IndexOutOfBoundsException("End must not exceed the length of the array");
        }
        this.elementsClass = elementsClass;
        this.solved = (T[]) Array.newInstance(this.elementsClass, end - start);
        this.elements = elements;
        this.start = start;
        this.end = end;
    }

    /**
     * A slice spanning the whole array. Same guarantee as the range constructor, through it:
     * the slice hands out its own copy, never the array of the caller.
     */
    public Slice(Class<T> elementsClass, T[] elements) {
        this(elementsClass, elements, 0, elements.length);
    }
    
    private void solve() {
        if (isSolved) {
            return;
        }
        for (int i = start; i < end; i++) {
            solved[i - start] = elements[i];
        }
        isSolved = true;
    }
    
    /**
     * Returns the elements of the slice in an array of its own, copied from the array of the caller on the first call
     * and returned again, the same array, on the following ones.
     */
    public T[] array() {
        this.solve();
        return solved;
    }
    
    /**
     * Returns the elements of all the slices, one slice after another, or {@code null} if there are no slices. With a
     * single slice, the result is the array of that slice, not a new one.
     */
    public static <T> T @Nullable [] slicesToArray(Collection<Slice<T>> slices) {
        if (slices.isEmpty()) {
            // An empty array of the right type cannot be built here: the class of the elements
            // travels inside the slices, and an empty collection carries none. Hence the null.
            return null;
        }
        if (slices.size() == 1) {
            return slices.iterator().next().array();
        }
        var size = 0;
        var slicesIterator = slices.iterator();
        while (slicesIterator.hasNext()) {
            size += slicesIterator.next().array().length;
        }
        var array = (T[]) Array.newInstance(slices.iterator().next().elementsClass, size);
        slicesIterator = slices.iterator();
        var index = 0;
        while (slicesIterator.hasNext()) {
            var slice = slicesIterator.next();
            System.arraycopy(slice.array(), 0, array, index, slice.array().length);
            index += slice.array().length;
        }
        return array;
        
    }
    
}
