package hogwarts.livingBeings.houses;

import hogwarts.livingBeings.House;
import hogwarts.livingBeings.masters.Master;
import hogwarts.livingBeings.masters.MasterSlytherin;
import hogwarts.livingBeings.alliances.DarkAlliance;
import hogwarts.simulation.enums.Direction;
import hogwarts.environment.Map;

/** Slytherin student. Moves like a bishop (diagonals only, 1-5 tiles). */
public class Slytherin extends DarkAlliance {

    /** Number of Slytherin instances created (the Master counts: it is a Slytherin too). */
    private static int count = 0;

    private static final Direction[] ALLOWED = { Direction.NE, Direction.SE, Direction.SW, Direction.NW };
    private static final int MAX_STEPS = 5;

    public Slytherin(String name) {
        super(name);
        count++;
    }

    @Override
    public void move(Map map) {
        takeTurn(map, ALLOWED, MAX_STEPS);
    }

    @Override
    public House getHouse() {
        return House.SLYTHERIN;
    }

    @Override
    protected Master getMaster() {
        return MasterSlytherin.getInstance();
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
