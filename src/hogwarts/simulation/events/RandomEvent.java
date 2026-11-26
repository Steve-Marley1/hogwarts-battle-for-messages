package hogwarts.simulation.events;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.utils.RandomGenerator;

import java.util.List;

/**
 * A random event that may happen at the end of each time step (bonus).
 * <p>
 * The chance of the event is common to every kind of event and handled here;
 * what the event does is polymorphic: each subclass implements
 * {@link #happen(Map, List)} in its own way.
 */
public abstract class RandomEvent {

    private final double probability;

    /**
     * @param probability the chance, between 0 and 1, that the event happens
     *                    at a given step
     */
    protected RandomEvent(double probability) {
        if (probability < 0 || probability > 1) {
            throw new IllegalArgumentException("probability must be in [0, 1]");
        }
        this.probability = probability;
    }

    /**
     * Draws whether the event happens at this step, and applies it if so.
     *
     * @param map      the map
     * @param students the mobile students
     * @return what happened, or null if nothing happened
     */
    public EventOutcome tryToHappen(Map map, List<LivingBeing> students) {
        if (!RandomGenerator.chance(probability)) {
            return null;
        }
        return happen(map, students);
    }

    /**
     * Applies the event (polymorphic).
     *
     * @param map      the map
     * @param students the mobile students
     * @return what happened, or null if the event found nothing to hit
     */
    protected abstract EventOutcome happen(Map map, List<LivingBeing> students);

    /** The chance that the event happens at a given step. */
    public double getProbability() {
        return probability;
    }
}
