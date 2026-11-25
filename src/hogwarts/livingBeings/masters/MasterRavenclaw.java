package hogwarts.livingBeings.masters;

import hogwarts.environment.Map;
import hogwarts.livingBeings.houses.Ravenclaw;

/**
 * Singleton (lab requirement): the one and only Master of Ravenclaw.
 * Stationary: it never moves, it only stores spells in its SafeZone.
 */
public final class MasterRavenclaw extends Ravenclaw implements Master {

    private static MasterRavenclaw instance;

    private MasterRavenclaw() {
        super("Filius Flitwick");
    }

    public static MasterRavenclaw getInstance() {
        if (instance == null) {
            instance = new MasterRavenclaw();
        }
        return instance;
    }

    /** A Master is stationary: nothing to do. */
    @Override
    public void move(Map map) {
        // intentionally empty
    }
}
