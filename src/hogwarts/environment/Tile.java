package hogwarts.environment;

import hogwarts.livingBeings.LivingBeing;

/**
 * One box of the Map, identified by its column (x), its row (y) and its
 * floor (level, 0 for the ground floor).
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
    private final int level;
    private boolean hasObstacle;
    private LivingBeing occupant;
    private SafeZone safeZone;
    /** The other end of the stairs on this tile, or null (bonus: 3D world). */
    private Tile stairs;

    /** A tile of the ground floor. */
    public Tile(int x, int y) {
        this(x, y, 0);
    }

    /** A tile of the given floor (0 is the ground floor). */
    public Tile(int x, int y, int level) {
        this.x = x;
        this.y = y;
        this.level = level;
        this.hasObstacle = false;
        this.occupant = null;
        this.safeZone = null;
        this.stairs = null;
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

    /** True if 'other' touches this tile on the same floor, diagonals included (8-neighbourhood). */
    public boolean isNextTo(Tile other) {
        if (other == null || other == this || other.level != level) {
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
    /** The floor of the tile: 0 for the ground floor. */
    public int getLevel() { return level; }
    /** The tile at the other end of the stairs, or null if there are no stairs here. */
    public Tile getStairs() { return stairs; }
    public boolean hasStairs() { return stairs != null; }
    public boolean hasObstacle() { return hasObstacle; }

    /** The SafeZone this tile belongs to, or null. */
    public SafeZone getSafeZone() { return safeZone; }

    // ------------------------------------------------------------------
    // Package-private setters: only the Map modifies tiles
    // ------------------------------------------------------------------
    void setOccupant(LivingBeing occupant) { this.occupant = occupant; }
    void setObstacle(boolean hasObstacle) { this.hasObstacle = hasObstacle; }
    void setSafeZone(SafeZone safeZone) { this.safeZone = safeZone; }
    void setStairs(Tile stairs) { this.stairs = stairs; }

    @Override
    public String toString() {
        // Ground floor tiles keep the 2D notation.
        return level == 0 ? "(" + x + "," + y + ")"
                : "(" + x + "," + y + ", floor " + level + ")";
    }
}
