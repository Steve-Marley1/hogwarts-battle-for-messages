package hogwarts.livingBeings.masters;

import hogwarts.environment.Map;
import hogwarts.livingBeings.houses.Hufflepuff;

/**
 * Singleton (lab requirement): the one and only Master of Hufflepuff.
 * Stationary: it never moves, it only stores spells in its SafeZone.
 */
public final class MasterHufflepuff extends Hufflepuff implements Master {

    private static MasterHufflepuff instance;

    private MasterHufflepuff() {
        super("Pomona Sprout");
    }

    public static MasterHufflepuff getInstance() {
        if (instance == null) {
            instance = new MasterHufflepuff();
        }
        return instance;
    }

    /** A Master is stationary: nothing to do. */
    @Override
    public void move(Map map) {
        // intentionally empty
    }
}
