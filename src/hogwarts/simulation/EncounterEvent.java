package hogwarts.simulation;

import hogwarts.environment.Tile;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.enums.DuelSpell;

/**
 * Structured description of one encounter, next to the text log of
 * {@link Encounter}. The GUI reads these events to animate a time step.
 *
 * @param type   what kind of encounter it was
 * @param a      the individual whose path was stopped (for a delivery,
 *               the student)
 * @param b      the individual that stopped it (for a delivery, the Master)
 * @param winner the duel winner, or null when the type is not DUEL
 * @param spellA the spell cast by a in a duel, or null
 * @param spellB the spell cast by b in a duel, or null
 * @param at     the tile where a stood when it happened (for a delivery,
 *               inside the student's own SafeZone)
 * @param pathIndex the position of that tile in a's lastPath for the turn
 *               (0 is the start tile). The GUI uses it to play the event
 *               at the right moment of the walk, not after it.
 */
public record EncounterEvent(
        Type type,
        LivingBeing a,
        LivingBeing b,
        LivingBeing winner,
        DuelSpell spellA,
        DuelSpell spellB,
        Tile at,
        int pathIndex) {

    /** The kinds of encounter. */
    public enum Type {
        /** Same house: union of all messages. */
        UNION,
        /** Same alliance: partial exchange. */
        EXCHANGE,
        /** Opposing alliances: duel, the winner takes messages. */
        DUEL,
        /** Opposing alliances, but one of them is in a SafeZone. */
        NO_DUEL_SAFEZONE,
        /** A student hands new messages to its Master. */
        DELIVERY
    }

    /** The duel loser, or null when this is not a duel. */
    public LivingBeing loser() {
        if (winner == null) {
            return null;
        }
        return winner == a ? b : a;
    }
}
