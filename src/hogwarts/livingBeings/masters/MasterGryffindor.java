package hogwarts.livingBeings.masters;

import hogwarts.environment.Map;
import hogwarts.livingBeings.houses.Gryffindor;

/**
 * Singleton (lab requirement): the one and only Master of Gryffindor.
 * Stationary: it never moves, it only stores spells in its SafeZone.
 */
public final class MasterGryffindor extends Gryffindor implements Master {

    private static MasterGryffindor instance;

    private MasterGryffindor() {
        super("Minerva McGonagall");
    }

    public static MasterGryffindor getInstance() {
        if (instance == null) {
            instance = new MasterGryffindor();
        }
        return instance;
    }

    /** A Master is stationary: nothing to do. */
    @Override
    public void move(Map map) {
        // intentionally empty
    }
}
