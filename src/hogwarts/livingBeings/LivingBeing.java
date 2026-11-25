
package hogwarts.livingBeings;

import hogwarts.environment.Map;
import hogwarts.environment.Tile;
import hogwarts.livingBeings.masters.Master;
import hogwarts.simulation.enums.Direction;
import hogwarts.simulation.Encounter;
import hogwarts.simulation.SpellBook;
import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Root of the living part of the simulation (students and Masters).
 * <p>
 * Lab requirements carried by this class: the common attributes (an array
 * of messages without duplicates, the last direction taken, the energy
 * points), the energy rules, the walk with obstacles, and the static
 * instance counter (see getTotalCount()).
 * <p>
 * move(), isAllyOf(), getHouse() and getMaster() are polymorphic: every
 * subclass answers them in its own way. Common behaviour such as energy,
 * walking, resting, delivering spells and movement tracking lives here.
 */
public abstract class LivingBeing {

    // ------------------------------------------------------------------
    // Static members
    // ------------------------------------------------------------------

    /** Number of living beings created (static counter shown by the console). */
    private static int totalCount = 0;

    // Energy rules.
    private static final int MAX_ENERGY = 100;
    private static final int RECOVERY_PER_ACTION = 25;
    private static final int COST_PER_TILE = 1;
    private static final double TIRED_RATIO = 0.20;

    // ------------------------------------------------------------------
    // Attributes
    // ------------------------------------------------------------------

    private final String name;
    private Tile tile;
    private final SpellBook messages = new SpellBook();
    private int energyPoints;
    private final int maxEnergyPoints = MAX_ENERGY;
    private Direction lastDirection;
    private boolean lastMoveBlocked;
    private AgentState state = AgentState.RESTING;

    // Movement report for the most recent turn
    private String lastTurnReason = "Turn has not started.";
    private int lastTurnTilesMoved;

    /** Tiles walked during the most recent turn, start tile first. */
    private final List<Tile> lastPath = new ArrayList<>();

    // ------------------------------------------------------------------
    // Constructor
    // ------------------------------------------------------------------

    protected LivingBeing(String name) {
        this.name = name;
        this.energyPoints = MAX_ENERGY;
        totalCount++;
    }

    // ------------------------------------------------------------------
    // Polymorphic methods
    // ------------------------------------------------------------------

    /**
     * One turn of this being (polymorphic: each population moves in its own
     * way, and a Master does not move at all).
     */
    public abstract void move(Map map);

    /**
     * True if other belongs to the same alliance.
     */
    public abstract boolean isAllyOf(LivingBeing other);

    /** The house (population) of this being. */
    public abstract House getHouse();

    /**
     * The singleton Master of this being's house.
     */
    protected abstract Master getMaster();

    // ------------------------------------------------------------------
    // Turn logic
    // ------------------------------------------------------------------

    /**
     * Executes one turn using the movement rules supplied by the subclass:
     * the directions it may use and the most tiles it may walk.
     */
    protected void takeTurn(Map map, Direction[] allowed, int maxSteps) {
        lastTurnTilesMoved = 0;
        lastTurnReason = "No movement occurred.";
        startPath();

        if (!isActive()) {
            lastTurnReason = "Cannot act because this individual is petrified.";
            return;
        }

        // In its own SafeZone, deliver spells and recover energy if necessary.
        if (isInOwnSafeZone()) {
            deliverToMaster();

            if (energyPoints < maxEnergyPoints) {
                int energyBefore = energyPoints;
                rest();

                lastTurnReason = "Rested in the home SafeZone and recovered "
                        + (energyPoints - energyBefore) + " energy point(s).";
                return;
            }
        }

        // Choose the number of steps for this turn.
        int steps = RandomGenerator.between(1, maxSteps);

        if (isTired()) {
            state = AgentState.GOING_HOME;

            Direction wanted = map.directionToSafeZone(this);
            Direction chosen = closestAllowed(wanted, allowed);

            lastTurnReason = "Tried to return home toward " + chosen
                    + " (planned steps: " + steps + ").";

            walk(map, chosen, steps);
        } else {
            state = AgentState.EXPLORING;

            Direction chosen = randomAllowed(allowed);

            lastTurnReason = "Explored toward " + chosen
                    + " (planned steps: " + steps + ").";

            walk(map, chosen, steps);
        }
    }

    // ------------------------------------------------------------------
    // Walking and movement explanations
    // ------------------------------------------------------------------

    /**
     * Walks up to the requested number of tiles.
     * The reason records the actual outcome, including partial movement
     * followed by a blocked tile or an encounter.
     */
    private void walk(Map map, Direction d, int steps) {
        lastDirection = d;
        lastMoveBlocked = false;

        for (int i = 0; i < steps; i++) {
            Tile next = map.getNextTile(tile, d);
            int remainingSteps = steps - i;

            if (next == null) {
                stopWalking("Stopped because the map boundary was reached.", remainingSteps);
                return;
            }

            if (next.isBlocked()) {
                String reason;

                if (next.hasObstacle()) {
                    reason = "Stopped because an obstacle blocked the next tile.";
                } else if (next.getOccupant() != null
                        && !next.getOccupant().isActive()) {
                    reason = "Stopped because a petrified individual blocked the next tile.";
                } else {
                    reason = "Stopped because the next tile was blocked.";
                }

                stopWalking(reason, remainingSteps);
                return;
            }

            if (next.getOccupant() instanceof Master) {
                stopWalking("Stopped because a Master occupied the next tile.", remainingSteps);
                return;
            }

            if (!map.canEnter(this, next)) {
                stopWalking("Stopped because the next tile is in an inaccessible SafeZone.", remainingSteps);
                return;
            }

            // An encounter stops the walk; no tile was covered, so it costs nothing.
            if (next.getOccupant() != null) {
                LivingBeing other = next.getOccupant();

                lastMoveBlocked = true;
                lastTurnReason = "Stopped to meet " + other.getName()
                        + " on the next tile.";

                Encounter.meet(this, other);
                return;
            }

            // A successful step: free when it ends in the home SafeZone.
            map.moveBeing(this, next);
            lastTurnTilesMoved++;
            lastPath.add(tile);

            if (isInOwnSafeZone()) {
                deliverToMaster();

                // A tired individual stops here to rest instead of walking out.
                if (state == AgentState.GOING_HOME) {
                    lastTurnReason = "Reached the home SafeZone after moving "
                            + lastTurnTilesMoved + " tile(s).";
                    return;
                }
            } else {
                consumeEnergy(COST_PER_TILE);
            }

            if (!isActive()) {
                lastTurnReason = "Became petrified after running out of energy.";
                return;
            }
        }

        lastTurnReason = "Completed the planned walk toward " + d
                + ", moving " + lastTurnTilesMoved + " tile(s).";
    }

    /**
     * Starts a new path record: only the current tile (the start tile).
     */
    private void startPath() {
        lastPath.clear();
        if (tile != null) {
            lastPath.add(tile);
        }
    }

    /**
     * Records a blocked movement and applies the energy rule of the assignment:
     * outside its own SafeZone, the individual loses as many energy points as
     * it had tiles left to walk.
     */
    private void stopWalking(String reason, int remainingSteps) {
        lastMoveBlocked = true;
        lastTurnReason = reason;

        if (!isInOwnSafeZone()) {
            consumeEnergy(remainingSteps * COST_PER_TILE);
        }

        if (!isActive()) {
            lastTurnReason += " The individual became petrified.";
        }
    }

    /**
     * Recovers energy while inside the SafeZone.
     */
    private void rest() {
        state = AgentState.RESTING;
        recoverEnergy(RECOVERY_PER_ACTION);
    }

    private boolean isInOwnSafeZone() {
        return tile != null
                && tile.getSafeZone() != null
                && tile.getSafeZone().getOwner() == getHouse();
    }

    /**
     * The Master copies our spells; the student retains their own copies.
     */
    private void deliverToMaster() {
        Encounter.deliverToMaster(this, getMaster());
    }

    // ------------------------------------------------------------------
    // Direction helpers
    // ------------------------------------------------------------------

    /**
     * Chooses a random allowed direction.
     */
    private Direction randomAllowed(Direction[] allowed) {
        return RandomGenerator.pick(candidates(allowed));
    }

    /**
     * Chooses the allowed direction closest to the desired direction.
     */
    private Direction closestAllowed(Direction wanted, Direction[] allowed) {
        List<Direction> options = candidates(allowed);
        Direction best = options.get(0);
        int bestDistance = Integer.MAX_VALUE;

        for (Direction d : options) {
            int diff = Math.abs(d.ordinal() - wanted.ordinal());
            int distance = Math.min(
                    diff, Direction.values().length - diff);

            if (distance < bestDistance) {
                bestDistance = distance;
                best = d;
            }
        }

        return best;
    }

    /**
     * Returns allowed directions, excluding the last blocked direction.
     */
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

    private void consumeEnergy(int amount) {
        energyPoints = Math.max(0, energyPoints - amount);

        if (energyPoints == 0) {
            becomeObstacle();
        }
    }

    private void recoverEnergy(int amount) {
        energyPoints = Math.min(maxEnergyPoints, energyPoints + amount);
    }

    private boolean isTired() {
        return energyPoints < TIRED_RATIO * maxEnergyPoints;
    }

    /**
     * At zero energy, the individual becomes petrified and loses its spells.
     */
    private void becomeObstacle() {
        state = AgentState.PETRIFIED;
        messages.clear();
    }

    // ------------------------------------------------------------------
    // Getters / setters / display
    // ------------------------------------------------------------------

    public boolean isActive() {
        return state != AgentState.PETRIFIED;
    }

    public SpellBook getMessages() {
        return messages;
    }

    public Tile getTile() {
        return tile;
    }

    public void setTile(Tile tile) {
        this.tile = tile;
    }

    public String getName() {
        return name;
    }

    public int getEnergyPoints() {
        return energyPoints;
    }

    public int getMaxEnergyPoints() {
        return maxEnergyPoints;
    }

    public AgentState getState() {
        return state;
    }

    public Direction getLastDirection() {
        return lastDirection;
    }

    public String getLastTurnReason() {
        return lastTurnReason;
    }

    public int getLastTurnTilesMoved() {
        return lastTurnTilesMoved;
    }

    /**
     * The tiles walked during the most recent turn, start tile first.
     * Used by the GUI to animate the turn. Returns a read-only copy.
     */
    public List<Tile> getLastPath() {
        return Collections.unmodifiableList(new ArrayList<>(lastPath));
    }

    public String describe() {
        return name + " [" + getHouse() + "] EP=" + energyPoints
                + " spells=" + messages.size() + " state=" + state;
    }

    public static int getTotalCount() {
        return totalCount;
    }

    /**
     * Resets the instance counter for a new game in the same JVM.
     *
     * @param survivors the number of instances that are still alive
     *                  (the four Masters, which are singletons)
     */
    public static void resetTotalCount(int survivors) {
        totalCount = survivors;
    }
}
