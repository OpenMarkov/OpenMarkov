package org.openmarkov.java.initialization;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.UnrecoverableException;

/**
 * A value computed by its initializer the first time it is asked for, and kept until {@link #reset()}. Several
 * threads asking for it at the same time get a single computation.
 */
public class Lazy<T> {

    /**
     * The computed value, boxed, so that the fact of being computed and the value itself travel
     * in a single reference: a reader sees both or neither, and a {@link #reset()} cannot leave
     * it with the flag of one state and the value of another.
     */
    private static final class Computed<T> {
        private final @Nullable T value;

        private Computed(@Nullable T value) {
            this.value = value;
        }
    }

    private volatile @Nullable Computed<T> computed;
    private final @NotNull ThrowingSupplier<? extends T, Exception> initializer;
    /**
     * Raised while the initializer runs; guarded by the monitor. Its only job is to refuse, by
     * name, an initializer that asks this same Lazy for its own value.
     */
    private boolean initializing;

    public Lazy(@NotNull ThrowingSupplier<? extends T, Exception> initializer) {
        this.initializer = initializer;
    }

    public static <T> Lazy<T> of(@NotNull ThrowingSupplier<? extends T, Exception> initializer) {
        return new Lazy<>(initializer);
    }

    /**
     * Returns the value, running the initializer if it has not been computed yet. An exception of the initializer
     * reaches the caller, wrapped in an {@link UnrecoverableException} if it is a checked one, and the value stays
     * not computed.
     *
     * @throws IllegalStateException if the initializer asks this same Lazy for its value.
     */
    public T get() {
        Computed<T> snapshot = this.computed;
        if (snapshot != null) {
            return snapshot.value;
        }
        synchronized (this) {
            snapshot = this.computed;
            if (snapshot == null) {
                // The monitor lets its own thread back in: an initializer that asks this same
                // Lazy for its value would run itself again, and again, until the stack
                // overflowed with an error that names nothing. Refused by name instead.
                if (this.initializing) {
                    throw new IllegalStateException(
                            "the initializer of this Lazy asks this same Lazy for its value");
                }
                this.initializing = true;
                try {
                    snapshot = new Computed<>(this.initializer.get());
                } catch (RuntimeException e) {
                    throw e;
                } catch (Exception e) {
                    throw new UnrecoverableException(e);
                } finally {
                    this.initializing = false;
                }
                this.computed = snapshot;
            }
            return snapshot.value;
        }
    }

    /**
     * Whether the value has been computed. Reads the volatile reference without
     * taking the monitor, so it never waits for a computation in progress, during
     * which it answers false.
     */
    public boolean isInitialized() {
        return this.computed != null;
    }

    /**
     * Forgets the value; the next {@link #get()} computes it again. Taking the monitor makes a
     * reset called during a computation wait for it and then forget it, instead of being
     * silently overwritten by it.
     */
    public void reset() {
        synchronized (this) {
            this.computed = null;
        }
    }

    /**
     * A supplier whose {@code get} may throw a checked exception of type {@code E}.
     */
    @FunctionalInterface
    public interface ThrowingSupplier<T, E extends Exception> {
        T get() throws E;
    }

}
