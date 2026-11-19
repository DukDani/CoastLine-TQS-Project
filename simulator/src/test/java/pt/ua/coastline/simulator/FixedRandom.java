package pt.ua.coastline.simulator;

import java.util.random.RandomGenerator;

/** Deterministic RandomGenerator: nextDouble() always returns the given value, nextLong() returns 0. */
final class FixedRandom implements RandomGenerator {

    private final double value;

    FixedRandom(double value) {
        this.value = value;
    }

    @Override
    public long nextLong() {
        return 0L;
    }

    @Override
    public double nextDouble() {
        return value;
    }
}
