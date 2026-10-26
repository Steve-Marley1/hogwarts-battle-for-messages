package hogwarts.environment;

import hogwarts.livingBeings.LivingBeing;

/**
 * One box of the Map, identified by its column (x) and row (y).
 *
 * A tile holds at most ONE thing: either an obstacle or one individual
 * (assignment rule). It may also belong to a SafeZone.
 *
 * Encapsulation: the setters are package-private (no "public"), so only the
 * Map (same package) can change what stands on a tile. Code outside the
 * package can only read it.
 */
public class Tile {

    private final int x;
    private final int y;
    private boolean hasObstacle;
    private LivingBeing occupant;
    private SafeZone safeZone;

    public Tile(int x, int y) {
        this.x = x;
        this.y = y;
        this.hasObstacle = false;
        this.occupant = null;
        this.safeZone = null;
    }

    // ------------------------------------------------------------------
    // Queries
    // ------------------------------------------------------------------

    /** The individual standing here, or null. */
    public LivingBeing getOccupant() {
        return occupant;
    }

    /** Nothing at all on this tile: no obstacle and nobody. */
    public boolean isFree() {
        return !hasObstacle && occupant == null;
    }

    /**
     * True if this tile stops a walker like a wall: a real obstacle, or an
     * individual who ran out of energy (PETRIFIED beings become obstacles).
     * An ACTIVE individual does not block: walking into him is a Meeting.
     */
    public boolean isBlocked() {
        return hasObstacle || (occupant != null && !occupant.isActive());
    }

    /** True if 'other' touches this tile, diagonals included (8-neighbourhood). */
    public boolean isNextTo(Tile other) {
        if (other == null || other == this) {
            return false;
        }
        int dx = Math.abs(other.x - x);
        int dy = Math.abs(other.y - y);
        return Math.max(dx, dy) == 1;
    }

    public boolean isInSafeZone() {
        return safeZone != null;
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------
    public int getX() { return x; }
    public int getY() { return y; }
    public boolean hasObstacle() { return hasObstacle; }

    /** The SafeZone this tile belongs to, or null. */
    public SafeZone getSafeZone() { return safeZone; }

    // ------------------------------------------------------------------
    // Package-private setters: only the Map modifies tiles
    // ------------------------------------------------------------------
    void setOccupant(LivingBeing occupant) { this.occupant = occupant; }
    void setObstacle(boolean hasObstacle) { this.hasObstacle = hasObstacle; }
    void setSafeZone(SafeZone safeZone) { this.safeZone = safeZone; }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
