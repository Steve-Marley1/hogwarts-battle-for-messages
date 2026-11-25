package hogwarts.livingBeings.masters;

import hogwarts.environment.Map;
import hogwarts.livingBeings.houses.Slytherin;

/**
 * Singleton (lab requirement): the one and only Master of Slytherin.
 * Stationary: it never moves, it only stores spells in its SafeZone.
 */
public final class MasterSlytherin extends Slytherin implements Master {

    private static MasterSlytherin instance;

    private MasterSlytherin() {
        super("Severus Snape");
    }

    public static MasterSlytherin getInstance() {
        if (instance == null) {
            instance = new MasterSlytherin();
        }
        return instance;
    }

    /** A Master is stationary: nothing to do. */
    @Override
    public void move(Map map) {
        // intentionally empty
    }
}
