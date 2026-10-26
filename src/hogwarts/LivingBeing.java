package hogwarts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Root of the living part of the simulation (students and Masters).
 *
 * move(), isAllyOf(), getHouse() and getMaster() are polymorphic: every
 * subclass answers them in its own way. All the common behaviour (energy,
 * walking, resting, delivering spells) lives here so the houses stay tiny.
 */
public abstract class LivingBeing {

    // ------------------------------------------------------------------
    // Static members
    // ------------------------------------------------------------------
    private static int totalCount = 0;

    /** Energy rules (see the state diagram). */
    public static final int MAX_ENERGY = 100;
    public static final int RECOVERY_PER_ACTION = 25;
    public static final int COST_PER_TILE = 1;
    public static final double TIRED_RATIO = 0.20; // below 20% -> go home

    // ------------------------------------------------------------------
    // Attributes
    // ------------------------------------------------------------------
    protected String name;
    protected Tile tile;
    protected SpellBook messages;
    protected int energyPoints;
    protected int maxEnergyPoints;
    protected Direction lastDirection;
    protected boolean lastMoveBlocked;
    protected AgentState state;

    // ------------------------------------------------------------------
    // Constructor
    // ------------------------------------------------------------------
    protected LivingBeing(String name) {
        this.name = name;
        this.maxEnergyPoints = MAX_ENERGY;
        this.energyPoints = MAX_ENERGY;
        this.messages = new SpellBook();
        this.state = AgentState.RESTING; // everybody starts in its SafeZone
        this.lastDirection = null;
        this.lastMoveBlocked = false;
        totalCount++;
    }

    // ------------------------------------------------------------------
    // Polymorphic methods (implemented by subclasses)
    // ------------------------------------------------------------------

    /** One turn of this being. Called once per time step by the Simulation. */
    public abstract void move(Map map);

    /** True if 'other' belongs to the same alliance. */
    public abstract boolean isAllyOf(LivingBeing other);

    public abstract House getHouse();

    /** The (singleton) Master of this being's house. */
    protected abstract Master getMaster();

    // ------------------------------------------------------------------
    // Turn logic shared by all houses (Template Method)
    // ------------------------------------------------------------------

    /**
     * One full turn. Each house calls this from move() with its own
     * movement rule (allowed directions + maximum number of tiles).
     */
    protected void takeTurn(Map map, Direction[] allowed, int maxSteps) {
        if (!isActive()) {
            return; // an obstacle does not act
        }

        // 1. In own SafeZone: hand spells to the Master, recover until full.
        if (isInOwnSafeZone()) {
            deliverToMaster();
            if (energyPoints < maxEnergyPoints) {
                rest(map);
                return;
            }
            // energy full -> leave the SafeZone (falls through to moving)
        }

        // 2. Outside (or leaving): move.
        int steps = RandomGenerator.between(1, maxSteps);
        if (isTired()) {
            state = AgentState.GOING_HOME;
            Direction wanted = map.directionToSafeZone(this);
            walk(map, closestAllowed(wanted, allowed), steps);
        } else {
            state = AgentState.EXPLORING;
            walk(map, randomAllowed(allowed), steps);
        }
    }

    /**
     * Walk up to 'steps' tiles in direction d, applying every effect
     * immediately (energy, obstacles, meetings, SafeZone).
     */
    protected void walk(Map map, Direction d, int steps) {
        lastDirection = d;
        lastMoveBlocked = false;

        for (int i = 0; i < steps; i++) {
            Tile next = map.getNextTile(tile, d);

            // Border of the map, obstacle, petrified being, a Master or a foreign
            // SafeZone: stop in front of it and lose as many EP as there were
            // tiles left (only outside the own SafeZone: EP is never spent at home).
            if (next == null || next.isBlocked() || next.getOccupant() instanceof Master
                    || !map.canEnter(this, next)) {
                lastMoveBlocked = true;
                if (!isInOwnSafeZone()) {
                    consumeEnergy(steps - i);
                }
                return;
            }

            // Another individual is on the path: stop in front of it, MEETING.
            if (next.getOccupant() != null) {
                lastMoveBlocked = true;
                Encounter.meet(this, next.getOccupant());
                return;
            }

            // Free tile: step on it.
            map.moveBeing(this, next);
            if (!isInOwnSafeZone()) {
                consumeEnergy(COST_PER_TILE); // moving inside own SafeZone is free
            } else {
                deliverToMaster(); // hand the spells in as soon as it is home
            }
            if (!isActive()) {
                return; // ran out of energy on this tile
            }
        }
    }

    /** Inside the SafeZone: recover energy and stay put. */
    protected void rest(Map map) {
        state = AgentState.RESTING;
        recoverEnergy(RECOVERY_PER_ACTION);
    }

    protected boolean isInOwnSafeZone() {
        return tile != null
                && tile.getSafeZone() != null
                && tile.getSafeZone().getOwner() == getHouse();
    }

    /** The Master copies all our spells (we keep them too). */
    protected void deliverToMaster() {
        getMaster().collectMessages(this);
    }

    // ------------------------------------------------------------------
    // Direction helpers
    // ------------------------------------------------------------------

    /** Random allowed direction; avoids the one that just got us blocked. */
    private Direction randomAllowed(Direction[] allowed) {
        return RandomGenerator.pick(candidates(allowed));
    }

    /**
     * Allowed direction closest to 'wanted' (compass distance), so a rook
     * going home still only moves in straight lines, a bishop only diagonally.
     */
    private Direction closestAllowed(Direction wanted, Direction[] allowed) {
        List<Direction> options = candidates(allowed);
        Direction best = options.get(0);
        int bestDistance = Integer.MAX_VALUE;
        for (Direction d : options) {
            int diff = Math.abs(d.ordinal() - wanted.ordinal());
            int distance = Math.min(diff, Direction.values().length - diff);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = d;
            }
        }
        return best;
    }

    /** Allowed directions, minus the last one if it was blocked. */
    private List<Direction> candidates(Direction[] allowed) {
        List<Direction> options = new ArrayList<>(Arrays.asList(allowed));
        if (lastMoveBlocked && lastDirection != null && options.size() > 1) {
            options.remove(lastDirection);
        }
        return options;
    }

    // ------------------------------------------------------------------
    // Energy handling
    // ------------------------------------------------------------------
    protected void consumeEnergy(int amount) {
        energyPoints = Math.max(0, energyPoints - amount);
        if (energyPoints == 0) {
            becomeObstacle();
        }
    }

    protected void recoverEnergy(int amount) {
        energyPoints = Math.min(maxEnergyPoints, energyPoints + amount);
    }

    protected boolean isTired() {
        return energyPoints < TIRED_RATIO * maxEnergyPoints;
    }

    /** EP == 0: the being freezes where it stands and loses all its spells. */
    protected void becomeObstacle() {
        state = AgentState.PETRIFIED;
        messages.clear();
    }

    // ------------------------------------------------------------------
    // Getters / setters / display
    // ------------------------------------------------------------------
    public boolean isActive() { return state != AgentState.PETRIFIED; }
    public SpellBook getMessages() { return messages; }
    public Tile getTile() { return tile; }
    public void setTile(Tile tile) { this.tile = tile; }
    public String getName() { return name; }
    public int getEnergyPoints() { return energyPoints; }
    public int getMaxEnergyPoints() { return maxEnergyPoints; }
    public AgentState getState() { return state; }
    public Direction getLastDirection() { return lastDirection; }

    public String describe() {
        return name + " [" + getHouse() + "] EP=" + energyPoints
                + " spells=" + messages.size() + " state=" + state;
    }

    public static int getTotalCount() { return totalCount; }
}
