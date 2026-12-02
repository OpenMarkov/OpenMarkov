package org.openmarkov.inference.DES;

import umontreal.ssj.rng.RandomStream;

/**
 * Test class for nuisance variance. Provides a deterministic stream: {@link #nextDouble()} returns 0.00002,
 * 0.00003, and so on, adding 0.00001 at each call; most of the other methods do nothing.
 */
public class NotRandomStream implements RandomStream {
    private double sequence = 0.00001;

    /**
     * Restarts the sequence: the next call to {@link #nextDouble()} returns 0.00002.
     */
    @Override
    public void resetStartStream() {
        sequence = 0.00001;

    }

    /**
     * Does nothing.
     */
    @Override
    public void resetStartSubstream() {

    }

    /**
     * Does nothing.
     */
    @Override
    public void resetNextSubstream() {

    }

    /**
     * Returns {@code null}.
     */
    @Override
    public String toString() {
        return null;
    }

    /**
     * Returns the previous value plus 0.00001; the first call, and the first after {@link #resetStartStream()},
     * return 0.00002. The values keep growing past 1.
     */
    @Override
    public double nextDouble() {
        sequence += 0.00001;
        return sequence;
    }

    /**
     * Stores {@code n} successive values of {@link #nextDouble()} into the array {@code u} starting at index
     * {@code start}.
     *
     * @param u     array that will contain the values
     * @param start starting index, in the array {@code u}, to write
     *              values from
     * @param n     number of values to generate
     */
    @Override
    public void nextArrayOfDouble(double[] u, int start, int n) {

        for (int i = 0; i < n; i++) {
            u[i + start] = nextDouble();

        }
    }

    /**
     * Returns {@code i}, whatever {@code j} is.
     */
    @Override
    public int nextInt(int i, int j) {
        return i;
    }

    /**
     * Does nothing: {@code u} is left unchanged.
     */
    @Override
    public void nextArrayOfInt(int i, int j, int[] u, int start, int n) {

    }
}
