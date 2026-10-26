package hogwarts.utils;

import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The single source of pseudo-random numbers for the whole simulation
 * (required by the assignment: "a specific class generating pseudo-random
 * numbers for all the needs in the code").
 *
 * Utility class: only static members, private constructor. It owns ONE
 * java.util.Random object, so every random draw of the program (obstacles,
 * moves, shuffles, encounters, duels) comes from the same generator.
 * Calling setSeed() once at start-up makes a whole run reproducible.
 */
public final class RandomGenerator {

    /** The one and only generator of the program. */
    private static final Random random = new Random();

    /** Utility class: no instance. */
    private RandomGenerator() {
    }

    /**
     * Fixes the seed so that a run can be replayed exactly.
     * The generator is re-seeded, never replaced, so repeated runs in the
     * same program keep using the same object (bonus: statistics over
     * several runs must not reset the generator to the same seed).
     */
    public static void setSeed(long seed) {
        random.setSeed(seed);
    }

    /** Random integer between min and max, both included. */
    public static int between(int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException("min (" + min + ") > max (" + max + ")");
        }
        return min + random.nextInt(max - min + 1);
    }

    /** Random real number in [min, max). */
    public static double between(double min, double max) {
        if (min > max) {
            throw new IllegalArgumentException("min (" + min + ") > max (" + max + ")");
        }
        return min + (max - min) * random.nextDouble();
    }

    /** True with probability p (0 = never, 1 = always). */
    public static boolean chance(double p) {
        return random.nextDouble() < p;
    }

    /** One element of the list, chosen uniformly. */
    public static <T> T pick(List<T> options) {
        if (options == null || options.isEmpty()) {
            throw new IllegalArgumentException("cannot pick from an empty list");
        }
        return options.get(random.nextInt(options.size()));
    }

    /** Shuffles the list in place (used for the agents at every time step). */
    public static <T> void shuffle(List<T> list) {
        Collections.shuffle(list, random);
    }
}
