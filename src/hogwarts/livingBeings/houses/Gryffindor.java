package hogwarts.livingBeings.houses;

import hogwarts.livingBeings.House;
import hogwarts.livingBeings.masters.Master;
import hogwarts.livingBeings.masters.MasterGryffindor;
import hogwarts.livingBeings.alliances.OrderOfThePhoenix;
import hogwarts.simulation.enums.Direction;
import hogwarts.environment.Map;

/** Gryffindor student. Moves like a rook (straight lines, 1-5 tiles). */
public class Gryffindor extends OrderOfThePhoenix {

    /** Number of Gryffindor instances created (the Master counts: it is a Gryffindor too). */
    private static int count = 0;

    private static final Direction[] ALLOWED = { Direction.N, Direction.E, Direction.S, Direction.W };
    private static final int MAX_STEPS = 5;

    public Gryffindor(String name) {
        super(name);
        count++;
    }

    @Override
    public void move(Map map) {
        takeTurn(map, ALLOWED, MAX_STEPS);
    }

    @Override
    public House getHouse() {
        return House.GRYFFINDOR;
    }

    @Override
    protected Master getMaster() {
        return MasterGryffindor.getInstance();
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
