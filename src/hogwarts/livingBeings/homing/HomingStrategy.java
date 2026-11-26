package hogwarts.livingBeings.homing;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.enums.Direction;

import java.util.List;

/**
 * Strategy design pattern (bonus: a second design pattern, and the
 * "decision-making policies behind a common interface" of the advanced
 * bonus).
 * <p>
 * A tired student (EP below 20%) asks its strategy for the way home. The
 * simulation engine and LivingBeing only know this interface, so a policy can
 * be swapped (Simulation.setHomingStrategy) without changing them:
 * <ul>
 *   <li>{@link DirectHoming}: the original rule, a straight line in the
 *       allowed direction closest to the SafeZone;</li>
 *   <li>{@link ShortestPathHoming}: a breadth-first search on the graph of
 *       the tiles, built with the moves of the student's house, which goes
 *       around the obstacles.</li>
 * </ul>
 */
public interface HomingStrategy {

    /**
     * Plans the moves of one turn toward the student's own SafeZone.
     *
     * @param being   the tired student
     * @param map     the map
     * @param allowed the directions the student's house may use
     * @param steps   the number of tiles drawn for this turn (at least 1)
     * @return one direction per tile to walk, at most {@code steps} long and
     *         never empty
     */
    List<Direction> planRoute(LivingBeing being, Map map, Direction[] allowed, int steps);

    /**
     * Short name shown in the console and in the statistics.
     *
     * @return the name of the strategy
     */
    String getName();
}
