package hogwarts.simulation;

import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The messages ("spells") known by an individual or stored by a Master.
 *
 * The assignment asks for "an array of strings", so the spells are kept in
 * a String[] that grows when it is full. The book never holds the same
 * spell twice: every add checks for duplicates first.
 */
public class SpellBook {

    private static final int INITIAL_CAPACITY = 8;

    private String[] spells;
    private int size;

    public SpellBook() {
        this.spells = new String[INITIAL_CAPACITY];
        this.size = 0;
    }

    // ------------------------------------------------------------------
    // Basic operations
    // ------------------------------------------------------------------

    /** Adds the spell if it is new. Returns false for a duplicate or null. */
    public boolean add(String spell) {
        if (spell == null || contains(spell)) {
            return false;
        }
        if (size == spells.length) {
            spells = Arrays.copyOf(spells, spells.length * 2);
        }
        spells[size] = spell;
        size++;
        return true;
    }

    public boolean contains(String spell) {
        for (int i = 0; i < size; i++) {
            if (spells[i].equals(spell)) {
                return true;
            }
        }
        return false;
    }

    /** Number of distinct spells (this is a Master's score). */
    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** Forgets everything (an individual who becomes an obstacle). */
    public void clear() {
        Arrays.fill(spells, 0, size, null);
        size = 0;
    }

    /** A copy of the spells, so the inner array cannot be changed from outside. */
    public String[] toArray() {
        return Arrays.copyOf(spells, size);
    }

    // ------------------------------------------------------------------
    // Transfers between two books (used by Encounter and Master)
    // ------------------------------------------------------------------

    /**
     * Union: copies every spell of 'other' that this book does not have yet.
     * @return the number of new spells
     */
    public int copyAllFrom(SpellBook other) {
        int added = 0;
        for (int i = 0; i < other.size; i++) {
            if (add(other.spells[i])) {
                added++;
            }
        }
        return added;
    }

    /**
     * Friendly exchange: copies up to n random spells of 'other' that this
     * book does not have. 'other' keeps them.
     * @return the spells received (empty array if none)
     */
    public String[] copyRandomFrom(SpellBook other, int n) {
        List<String> chosen = pickMissing(other, n);
        for (String spell : chosen) {
            add(spell);
        }
        return chosen.toArray(new String[0]);
    }

    /**
     * Confrontation: takes up to n random spells of 'loser' that this book
     * does not have. They are TRANSFERRED: the loser forgets them.
     * @return the spells taken (empty array if none)
     */
    public String[] stealRandomFrom(SpellBook loser, int n) {
        List<String> chosen = pickMissing(loser, n);
        for (String spell : chosen) {
            add(spell);
            loser.remove(spell);
        }
        return chosen.toArray(new String[0]);
    }

    /** Up to n random spells of 'other' that this book does not contain. */
    private List<String> pickMissing(SpellBook other, int n) {
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < other.size; i++) {
            if (!contains(other.spells[i])) {
                missing.add(other.spells[i]);
            }
        }
        RandomGenerator.shuffle(missing);
        return missing.subList(0, Math.max(0, Math.min(n, missing.size())));
    }

    /** Removes a spell (order is not kept: the last one fills the hole). */
    private boolean remove(String spell) {
        for (int i = 0; i < size; i++) {
            if (spells[i].equals(spell)) {
                spells[i] = spells[size - 1];
                spells[size - 1] = null;
                size--;
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return Arrays.toString(toArray());
    }
}
