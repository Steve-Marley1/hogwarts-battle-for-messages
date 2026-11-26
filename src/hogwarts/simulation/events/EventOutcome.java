package hogwarts.simulation.events;

import hogwarts.environment.Tile;
import hogwarts.livingBeings.LivingBeing;

/**
 * What a random event did at one step, so that the console can print it
 * and the window can animate it.
 *
 * @param kind        the kind of event
 * @param tile        the tile that was hit
 * @param victim      the petrified student, or null if nobody was hit
 * @param newObstacle true if the event left a new obstacle on the tile
 * @param description the text printed in the console
 */
public record EventOutcome(Kind kind, Tile tile, LivingBeing victim,
                           boolean newObstacle, String description) {

    /** The kinds of random events. */
    public enum Kind {
        METEOR, VIRUS
    }

    @Override
    public String toString() {
        return description;
    }
}
