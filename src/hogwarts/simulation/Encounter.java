package hogwarts.simulation;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.masters.Master;
import hogwarts.simulation.EncounterEvent.Type;
import hogwarts.simulation.enums.DuelSpell;
import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * What happens when the path of an individual 'a' is stopped by another
 * individual 'b' (a "Meeting"). Called by LivingBeing.walk().
 *
 *   same house          -> union of all their spells (no duplicates)
 *   same alliance       -> each one copies a random number of the other's spells
 *   opposing alliances  -> duel; the winner TAKES random spells from the loser
 *   'b' is a Master     -> the Master collects the student's spells
 *
 * Utility class (static methods only): an encounter has no state of its own.
 * It also keeps a short text log of what happened, so the console display
 * can show the message transfers of each time step.
 */
public final class Encounter {

    /** Most spells copied in one friendly exchange (calibration). */
    public static final int MAX_EXCHANGE = 3;

    /** Most spells taken by the winner of a duel (calibration). */
    public static final int MAX_STOLEN = 3;

    // Statistics for the display (static: shared by the whole simulation).
    private static int unionCount = 0;
    private static int exchangeCount = 0;
    private static int duelCount = 0;

    /** Text of the encounters since the last clearLog(). */
    private static final List<String> log = new ArrayList<>();

    /** Structured events since the last clearLog() (for the GUI). */
    private static final List<EncounterEvent> events = new ArrayList<>();

    /** Spells of the last duel, remembered for the event of confront(). */
    private static DuelSpell lastSpellA;
    private static DuelSpell lastSpellB;

    private Encounter() {
    }

    // ------------------------------------------------------------------
    // Entry point
    // ------------------------------------------------------------------

    /** 'a' was walking and its path is stopped by 'b'. */
    public static void meet(LivingBeing a, LivingBeing b) {
        if (a == null || b == null || a == b || !a.isActive() || !b.isActive()) {
            return;
        }
        if (b instanceof Master master) {
            deliverToMaster(a, master);
        } else if (a instanceof Master master) {
            deliverToMaster(b, master);
        } else if (a.getHouse() == b.getHouse()) {
            shareEverything(a, b);
        } else if (a.isAllyOf(b)) {
            exchangeSome(a, b);
        } else {
            confront(a, b);
        }
    }

    // ------------------------------------------------------------------
    // The cases
    // ------------------------------------------------------------------

    /** Same house: both end up knowing the union of their spells. */
    private static void shareEverything(LivingBeing a, LivingBeing b) {
        int toA = a.getMessages().copyAllFrom(b.getMessages());
        int toB = b.getMessages().copyAllFrom(a.getMessages());
        unionCount++;
        events.add(event(Type.UNION, a, b, null, null, null));
        log.add(tag(a) + " <=> " + tag(b) + " union: +" + toA + " / +" + toB);
    }

    /** Same alliance, different houses: a friendly, partial exchange. */
    private static void exchangeSome(LivingBeing a, LivingBeing b) {
        String[] toA = a.getMessages().copyRandomFrom(b.getMessages(),
                RandomGenerator.between(1, MAX_EXCHANGE));
        String[] toB = b.getMessages().copyRandomFrom(a.getMessages(),
                RandomGenerator.between(1, MAX_EXCHANGE));
        exchangeCount++;
        events.add(event(Type.EXCHANGE, a, b, null, null, null));
        log.add(tag(a) + " <-> " + tag(b) + " exchange: " + a.getName() + " gets " + Arrays.toString(toA)
                + ", " + b.getName() + " gets " + Arrays.toString(toB));
    }

    /**
     * Opposing alliances: duel, then the winner takes spells from the loser.
     * "Strictly no confrontation can take place in a SafeZone": if one of the
     * two stands in a SafeZone (e.g. a student stepping out of its own zone
     * onto an enemy waiting at the edge), nothing happens.
     */
    private static void confront(LivingBeing a, LivingBeing b) {
        if (isInAnySafeZone(a) || isInAnySafeZone(b)) {
            log.add(tag(a) + " x " + tag(b) + " no duel: one of them is in a SafeZone");
            events.add(event(Type.NO_DUEL_SAFEZONE, a, b, null, null, null));
            return;
        }
        LivingBeing winner = duel(a, b);
        LivingBeing loser = (winner == a) ? b : a;
        String[] taken = winner.getMessages().stealRandomFrom(loser.getMessages(),
                RandomGenerator.between(1, MAX_STOLEN));
        duelCount++;
        events.add(event(Type.DUEL, a, b, winner, lastSpellA, lastSpellB));
        log.add("   " + winner.getName() + " wins and takes " + Arrays.toString(taken)
                + " from " + loser.getName());
    }

    /**
     * Rock-paper-scissors with DuelSpell: each wizard casts a random spell,
     * a draw is cast again. Returns the winner.
     */
    private static LivingBeing duel(LivingBeing a, LivingBeing b) {
        List<DuelSpell> spells = List.of(DuelSpell.values());
        DuelSpell spellA;
        DuelSpell spellB;
        do {
            spellA = RandomGenerator.pick(spells);
            spellB = RandomGenerator.pick(spells);
        } while (spellA == spellB);
        log.add(tag(a) + " vs " + tag(b) + " duel: " + spellA + " vs " + spellB);
        lastSpellA = spellA;
        lastSpellB = spellB;
        return spellA.beats(spellB) ? a : b;
    }

    /** A student hands its spells to its own Master; new spells are logged. */
    public static void deliverToMaster(LivingBeing student, Master master) {
        if (student.getHouse() != master.getHouse()) {
            return; // cannot happen: strangers cannot enter a SafeZone
        }
        int before = master.getScore();
        master.collectMessages(student);
        int gained = master.getScore() - before;
        if (gained > 0) {
            log.add(tag(student) + " -> Master " + Map.letterOf(master.getHouse())
                    + " delivers +" + gained + " at " + student.getTile()
                    + " in the SafeZone (score " + master.getScore() + ")");
            events.add(event(Type.DELIVERY, student,
                    master instanceof LivingBeing being ? being : null, null, null, null));
        }
    }

    // ------------------------------------------------------------------
    // Log and statistics
    // ------------------------------------------------------------------

    /**
     * Builds an event for the walker a, remembering the tile where it stands
     * and the index of that tile in its path for this turn.
     */
    private static EncounterEvent event(Type type, LivingBeing a, LivingBeing b,
                                        LivingBeing winner, DuelSpell spellA,
                                        DuelSpell spellB) {
        int index = Math.max(0, a.getLastPath().size() - 1);
        return new EncounterEvent(type, a, b, winner, spellA, spellB,
                a.getTile(), index);
    }

    /** True if the being stands on a tile that belongs to a SafeZone (any house). */
    private static boolean isInAnySafeZone(LivingBeing being) {
        return being.getTile() != null && being.getTile().isInSafeZone();
    }

    /** Short label such as "[g] Harry". */
    private static String tag(LivingBeing being) {
        return "[" + Character.toLowerCase(Map.letterOf(being.getHouse())) + "] " + being.getName();
    }

    /** What happened since the last clearLog() (read-only). */
    public static List<String> getLog() {
        return Collections.unmodifiableList(new ArrayList<>(log));
    }

    /** The structured events since the last clearLog() (read-only). */
    public static List<EncounterEvent> getEvents() {
        return Collections.unmodifiableList(new ArrayList<>(events));
    }

    /** To call at the start of each time step. */
    public static void clearLog() {
        log.clear();
        events.clear();
    }

    /**
     * Starts from a clean state for a new game in the same JVM: empties the
     * log and the events and sets the statistics back to zero.
     */
    public static void resetStatistics() {
        clearLog();
        unionCount = 0;
        exchangeCount = 0;
        duelCount = 0;
    }

    public static int getUnionCount() { return unionCount; }
    public static int getExchangeCount() { return exchangeCount; }
    public static int getDuelCount() { return duelCount; }
}
