package hogwarts.livingBeings.houses;

import hogwarts.livingBeings.House;
import hogwarts.livingBeings.masters.Master;
import hogwarts.livingBeings.masters.MasterRavenclaw;
import hogwarts.livingBeings.alliances.DarkAlliance;
import hogwarts.simulation.enums.Direction;
import hogwarts.environment.Map;

/** Ravenclaw student. Moves like a queen (any direction, 1-4 tiles). */
public class Ravenclaw extends DarkAlliance {

    /** Number of Ravenclaw instances created (the Master counts: it is a Ravenclaw too). */
    private static int count = 0;

    private static final Direction[] ALLOWED = Direction.values();
    private static final int MAX_STEPS = 4;

    public Ravenclaw(String name) {
        super(name);
        count++;
    }

    @Override
    public void move(Map map) {
        takeTurn(map, ALLOWED, MAX_STEPS);
    }

    @Override
    public House getHouse() {
        return House.RAVENCLAW;
    }

    @Override
    protected Master getMaster() {
        return MasterRavenclaw.getInstance();
    }

    public static int getCount() {
        return count;
    }

    /**
     * Resets the instance counter for a new game in the same JVM.
     *
     * @param survivors the number of instances that are still alive
     *                  (the Master, which is a singleton)
     */
    public static void resetCount(int survivors) {
        count = survivors;
    }
}
