package hogwarts.simulation.events;

import hogwarts.environment.Map;
import hogwarts.environment.Tile;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.masters.Master;
import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * A meteorite falls on a random tile of the open field (never in a
 * SafeZone). On an empty tile it leaves a new obstacle until the end of the
 * game; on an active student it petrifies the student.
 */
public class Meteor extends RandomEvent {

    /** Chance of a meteorite at each step. */
    public static final double DEFAULT_PROBABILITY = 0.05;

    public Meteor() {
        super(DEFAULT_PROBABILITY);
    }

    @Override
    protected EventOutcome happen(Map map, List<LivingBeing> students) {
        List<Tile> targets = new ArrayList<>();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Tile tile = map.getTile(x, y);
                LivingBeing occupant = tile.getOccupant();
                boolean hitsStudent = occupant != null && occupant.isActive()
                        && !(occupant instanceof Master);
                if (!tile.isInSafeZone() && (tile.isFree() || hitsStudent)) {
                    targets.add(tile);
                }
            }
        }
        if (targets.isEmpty()) {
            return null;
        }

        Tile target = RandomGenerator.pick(targets);
        LivingBeing occupant = target.getOccupant();
        if (occupant != null) {
            occupant.strike();
            return new EventOutcome(EventOutcome.Kind.METEOR, target, occupant, false,
                    "Meteorite hits " + occupant.getName() + " at " + target
                            + ": petrified, all messages lost");
        }
        if (map.addObstacle(target)) {
            return new EventOutcome(EventOutcome.Kind.METEOR, target, null, true,
                    "Meteorite falls at " + target + ": new obstacle");
        }
        return new EventOutcome(EventOutcome.Kind.METEOR, target, null, false,
                "Meteorite falls at " + target + " (too close to a SafeZone, no crater)");
    }
}
