package hogwarts.livingBeings.houses;

import hogwarts.livingBeings.House;
import hogwarts.livingBeings.masters.Master;
import hogwarts.livingBeings.masters.MasterHufflepuff;
import hogwarts.livingBeings.alliances.OrderOfThePhoenix;
import hogwarts.simulation.enums.Direction;
import hogwarts.environment.Map;

/** Hufflepuff student. Moves like a king (any direction, 1-3 tiles). */
public class Hufflepuff extends OrderOfThePhoenix {

    /** Number of Hufflepuff instances created (the Master counts: it is a Hufflepuff too). */
    private static int count = 0;

    private static final Direction[] ALLOWED = Direction.values();
    private static final int MAX_STEPS = 3;

    public Hufflepuff(String name) {
        super(name);
        count++;
    }

    @Override
    public void move(Map map) {
        takeTurn(map, ALLOWED, MAX_STEPS);
    }

    @Override
    public House getHouse() {
        return House.HUFFLEPUFF;
    }

    @Override
    protected Master getMaster() {
        return MasterHufflepuff.getInstance();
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
