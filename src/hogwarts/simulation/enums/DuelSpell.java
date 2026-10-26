package hogwarts.simulation.enums;

/**
 * The three duel spells, a wizard version of rock-paper-scissors:
 *
 *   PROTEGO      (shield)  blocks    STUPEFY
 *   STUPEFY      (stun)    beats     EXPELLIARMUS
 *   EXPELLIARMUS (disarm)  breaks    PROTEGO
 */
public enum DuelSpell {
    PROTEGO, STUPEFY, EXPELLIARMUS;

    /** True if this spell wins against 'other' (false for the same spell). */
    public boolean beats(DuelSpell other) {
        return switch (this) {
            case PROTEGO -> other == STUPEFY;
            case STUPEFY -> other == EXPELLIARMUS;
            case EXPELLIARMUS -> other == PROTEGO;
        };
    }
}
