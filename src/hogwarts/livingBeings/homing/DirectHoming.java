package hogwarts.livingBeings.homing;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.enums.Direction;

import java.util.Collections;
import java.util.List;

/**
 * The original way home: the student walks in a straight line, in the
 * allowed direction closest to the direction of its SafeZone. It stops in
 * front of an obstacle and tries another direction on the next turn.
 */
public class DirectHoming implements HomingStrategy {

    @Override
    public List<Direction> planRoute(LivingBeing being, Map map, Direction[] allowed, int steps) {
        Direction wanted = map.directionToSafeZone(being);
        Direction best = null;
        int bestDistance = Integer.MAX_VALUE;

        for (Direction d : being.candidateDirections(allowed)) {
            int diff = Math.abs(d.ordinal() - wanted.ordinal());
            int distance = Math.min(diff, Direction.values().length - diff);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = d;
            }
        }

        return Collections.nCopies(steps, best);
    }

    @Override
    public String getName() {
        return "direct";
    }
}
