
package hogwarts.livingBeings;

import hogwarts.environment.Map;
import hogwarts.environment.Tile;
import hogwarts.livingBeings.homing.HomingStrategy;
import hogwarts.livingBeings.homing.DirectHoming;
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

    /** How this being finds its way home when tired (Strategy pattern). */
    private HomingStrategy homingStrategy = new DirectHoming();

    /** The directions of the being's house, known after its first turn. */
    private Direction[] movementDirections;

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
        movementDirections = allowed;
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

            // The strategy (direct line or shortest path) plans the way home.
            List<Direction> route = homingStrategy.planRoute(this, map, allowed, steps);

            lastTurnReason = "Tried to return home by the " + homingStrategy.getName()
                    + " (planned steps: " + route.size() + ").";

            walk(map, route);
            noteStairs();
        } else {
            state = AgentState.EXPLORING;

            Direction chosen = randomAllowed(allowed);

            lastTurnReason = "Explored toward " + chosen
                    + " (planned steps: " + steps + ").";

            walk(map, Collections.nCopies(steps, chosen));
            noteStairs();
        }
    }

    /** Adds the stairs taken during the turn to the movement report (bonus: 3D world). */
    private void noteStairs() {
        for (int i = 1; i < lastPath.size(); i++) {
            int from = lastPath.get(i - 1).getLevel();
            int to = lastPath.get(i).getLevel();
            if (from != to) {
                lastTurnReason += " Took the stairs " + (to > from ? "up" : "down")
                        + " to " + (to == 0 ? "the ground floor" : "floor " + to) + ".";
            }
        }
    }

    // ------------------------------------------------------------------
    // Walking and movement explanations
    // ------------------------------------------------------------------

    /**
     * Walks the route, one direction per tile (a straight line when
     * exploring, possibly a turning path when going home).
     * The reason records the actual outcome, including partial movement
     * followed by a blocked tile or an encounter.
     */
    private void walk(Map map, List<Direction> route) {
        lastMoveBlocked = false;

        for (int i = 0; i < route.size(); i++) {
            Direction d = route.get(i);
            lastDirection = d;
            Tile next = map.getNextTile(tile, d);
            int remainingSteps = route.size() - i;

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

            // Bonus (3D world): stairs take the walker to the other floor,
            // if nobody stands at the other end. It is part of the same step.
            // If an ACTIVE student stands there, the walker stays on the
            // stairs tile and meets that student (see below). A petrified
            // student blocks the landing like an obstacle: the walker stays
            // on the stairs tile and walks on from it, which is also what
            // ShortestPathHoming plans in that case.
            Tile otherEnd = tile.getStairs();
            LivingBeing atLanding = null;
            if (otherEnd != null && otherEnd.isFree()) {
                map.moveBeing(this, otherEnd);
                lastPath.add(tile);
            } else if (otherEnd != null && otherEnd.getOccupant() != null
                    && otherEnd.getOccupant().isActive()) {
                atLanding = otherEnd.getOccupant();
            }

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

            // The landing tile belongs to the stairs move, so it is on the
            // planned path and meeting its occupant is a normal encounter.
            // The remaining directions would start from the wrong tile, so
            // the walk ends here. Like any encounter it costs no more energy
            // (the stairs tile itself was paid for above).
            if (atLanding != null) {
                lastMoveBlocked = true;
                lastTurnReason = "Stopped on the stairs to meet " + atLanding.getName()
                        + " at the other end.";

                Encounter.meet(this, atLanding);
                return;
            }
        }

        lastTurnReason = "Completed the planned walk toward " + lastDirection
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
        return RandomGenerator.pick(candidateDirections(allowed));
    }

    /**
     * Returns the allowed directions, without the last direction if it was
     * blocked, so that the next move is not blocked straight away. Also used
     * by the homing strategies.
     *
     * @param allowed the directions of the being's house
     * @return the directions worth trying this turn (never empty)
     */
    public List<Direction> candidateDirections(Direction[] allowed) {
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

    /**
     * Hit by a random event (meteorite or virus, bonus): the being loses all
     * its energy and becomes an obstacle, as if it had run out of EP.
     */
    public void strike() {
        if (!isActive()) {
            return;
        }
        energyPoints = 0;
        becomeObstacle();
        lastTurnReason = "Petrified by a random event.";
    }

    /** The strategy used to go home when tired. */
    public HomingStrategy getHomingStrategy() {
        return homingStrategy;
    }

    /**
     * Changes how this being goes home when tired (Strategy pattern).
     *
     * @param homingStrategy the new strategy, not null
     */
    public void setHomingStrategy(HomingStrategy homingStrategy) {
        if (homingStrategy == null) {
            throw new IllegalArgumentException("homingStrategy must not be null");
        }
        this.homingStrategy = homingStrategy;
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
     * The whole way home that the homing strategy would choose now, start
     * tile first, without moving the being and without drawing any random
     * number. The window draws it for the tired students, so that the
     * direct line and the shortest path can be compared. The route stops
     * early where it is blocked.
     *
     * @param map the map
     * @return the tiles of the route, or an empty list if the being cannot move
     */
    public List<Tile> previewRouteHome(Map map) {
        List<Tile> route = new ArrayList<>();
        if (!isActive() || tile == null || movementDirections == null) {
            return route;
        }
        route.add(tile);
        if (isInOwnSafeZone()) {
            return route;
        }
        int limit = (map.getWidth() + map.getHeight()) * map.getLevels();
        Tile current = tile;
        for (Direction d : homingStrategy.planRoute(this, map, movementDirections, limit)) {
            Tile next = map.getNextTile(current, d);
            if (next == null || !map.canEnter(this, next)) {
                break;
            }
            route.add(next);
            if (next.hasStairs() && !next.getStairs().isBlocked()) {
                next = next.getStairs();
                route.add(next);
            }
            current = next;
            if (map.getSafeZone(getHouse()).contains(next)) {
                break;
            }
        }
        return route;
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
