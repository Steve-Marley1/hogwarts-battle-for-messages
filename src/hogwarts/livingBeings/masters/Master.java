package hogwarts.livingBeings.masters;

import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.House;
import hogwarts.simulation.SpellBook;

/**
 * Contract of a house Master: stationary, lives in its SafeZone, and its
 * score is the number of DISTINCT spells (messages) it stores.
 *
 * getHouse() and getMessages() are already provided by LivingBeing / the
 * house classes, so the four Master classes only add the singleton code.
 * The other methods have a default implementation shared by the 4 Masters.
 */
public interface Master {

    House getHouse();

    SpellBook getMessages();

    /** A student hands over everything it knows (duplicates are ignored). */
    default void collectMessages(LivingBeing student) {
        getMessages().copyAllFrom(student.getMessages());
    }

    /** Score = number of distinct spells stored by the Master. */
    default int getScore() {
        return getMessages().size();
    }

    /** True when the Master knows every distinct spell of the game. */
    default boolean hasAllMessages(int total) {
        return getScore() >= total;
    }
}
