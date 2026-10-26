package hogwarts.environment;

import hogwarts.livingBeings.House;
import hogwarts.livingBeings.LivingBeing;

/**
 * The private area of one house, in a corner of the Map.
 *
 * Only the owner house can enter it: for every other individual its outline
 * behaves like a wall of obstacles (see Map.canEnter). That is also why no
 * confrontation can ever happen inside a SafeZone.
 * The Master of the house stands still on 'masterTile'.
 */
public class SafeZone {

    private final House owner;
    private final int left;
    private final int top;
    private final int width;
    private final int height;
    private Tile masterTile;

    /**
     * @param owner  house that owns the zone
     * @param left   column of the zone's left edge
     * @param top    row of the zone's top edge
     * @param width  number of columns
     * @param height number of rows
     */
    public SafeZone(House owner, int left, int top, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("A SafeZone needs a positive size");
        }
        this.owner = owner;
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
    }

    /** True if the tile lies inside this zone's rectangle. */
    public boolean contains(Tile tile) {
        return tile != null
                && tile.getX() >= left && tile.getX() < left + width
                && tile.getY() >= top && tile.getY() < top + height;
    }

    /** Only the individuals of the owner house may enter. */
    public boolean isAccessibleTo(LivingBeing being) {
        return being != null && being.getHouse() == owner;
    }

    /** Number of tiles in the zone. */
    public int getArea() {
        return width * height;
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------
    public House getOwner() { return owner; }
    public int getLeft() { return left; }
    public int getTop() { return top; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }

    /** The tile where the Master stands. */
    public Tile getMasterTile() { return masterTile; }

    /** Set once by the Map when it builds the zone. */
    void setMasterTile(Tile masterTile) {
        if (!contains(masterTile)) {
            throw new IllegalArgumentException("The Master tile must be inside the SafeZone");
        }
        this.masterTile = masterTile;
    }

    @Override
    public String toString() {
        return owner + " SafeZone [" + left + "," + top + " " + width + "x" + height + "]";
    }
}
