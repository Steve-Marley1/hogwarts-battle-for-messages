package hogwarts.environment;

import hogwarts.simulation.enums.Direction;
import hogwarts.utils.RandomGenerator;
import hogwarts.livingBeings.House;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.masters.Master;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * The world of the simulation: a rectangle of width x height tiles with
 * one SafeZone in each corner (lab requirement), random obstacles,
 * getNeighbours() (the tiles around a tile: 3 in a corner, 5 on a side, 8
 * elsewhere) and directionToSafeZone() (the way home).
 * <p>
 * Coordinates: x = column (0 on the left), y = row (0 at the top), which
 * matches the dx / dy of the Direction enum (y grows downwards).
 * <p>
 * Corner layout (allies are diagonally opposite, so every SafeZone has an
 * enemy house as its nearest neighbour):
 * <p>
 * GRYFFINDOR ........ SLYTHERIN
 * .                   .
 * RAVENCLAW ......... HUFFLEPUFF
 * <p>
 * Bonus (3D world): the map can have several floors (levels). The
 * SafeZones are on the ground floor (level 0); the upper floors are open
 * fields with obstacles. Stairs link two tiles with the same x and y on
 * two floors one above the other: a student who steps on them comes out
 * on the other floor. With one floor, the map is the original 2D map.
 * <p>
 * NOTE: this class is called Map, like java.util.Map. Inside the package
 * "hogwarts", "Map" always means this class: do not write
 * "import java.util.*;" or "import java.util.Map;" in the project files.
 */
public final class Map {

    /**
     * Smallest accepted side, so that four SafeZones and corridors fit.
     */
    public static final int MIN_SIZE = 10;

    /**
     * Largest number of floors (bonus: 3D world).
     */
    public static final int MAX_LEVELS = 3;

    /**
     * Number of stairs between two floors one above the other.
     */
    public static final int STAIRS_PER_FLOOR = 2;

    /**
     * How many random layouts placeObstacles() tries before giving up.
     */
    private static final int MAX_OBSTACLE_ATTEMPTS = 50;

    /**
     * One line of text explaining the symbols used by render().
     */
    public static final String LEGEND =
            "G H R S = Masters   g h r s = students   xx = petrified   ## = obstacle   :: = SafeZone   .. = free";

    private final int width;
    private final int height;
    private final int levels;
    private final Tile[][][] tiles;        // tiles[level][y][x]
    private final SafeZone[] safeZones;    // indexed by House.ordinal()

    // ------------------------------------------------------------------
    // Constructors
    // ------------------------------------------------------------------

    /**
     * Map with default SafeZones of one fifth of each side (at least 3x3).
     * The four zones then cover about 16% of the map, below the 50%
     * advised by the assignment.
     */
    public Map(int width, int height) {
        this(width, height, 1);
    }

    /**
     * Map with several floors and default SafeZones (bonus: 3D world).
     * The stairs between the floors are placed at random.
     */
    public Map(int width, int height, int levels) {
        this(width, height, Math.max(3, width / 5), Math.max(3, height / 5), levels);
    }

    /**
     * Map with one floor and SafeZones of the given size.
     */
    public Map(int width, int height, int zoneWidth, int zoneHeight) {
        this(width, height, zoneWidth, zoneHeight, 1);
    }

    /**
     * Map with SafeZones of the given size and the given number of floors.
     */
    public Map(int width, int height, int zoneWidth, int zoneHeight, int levels) {
        if (levels < 1 || levels > MAX_LEVELS) {
            throw new IllegalArgumentException("The number of floors must be between 1 and " + MAX_LEVELS);
        }
        if (width < MIN_SIZE || height < MIN_SIZE) {
            throw new IllegalArgumentException("The map must be at least " + MIN_SIZE + "x" + MIN_SIZE);
        }
        if (zoneWidth < 2 || zoneHeight < 2) {
            throw new IllegalArgumentException("A SafeZone must be at least 2x2");
        }
        // Leave at least 3 columns / rows between two zones: a free border
        // around each zone plus a corridor in the middle.
        if (2 * zoneWidth + 3 > width || 2 * zoneHeight + 3 > height) {
            throw new IllegalArgumentException("SafeZones too large for this map");
        }
        if (4 * zoneWidth * zoneHeight > (width * height) / 2) {
            throw new IllegalArgumentException("The four SafeZones must cover less than half of the map");
        }

        this.width = width;
        this.height = height;
        this.levels = levels;
        this.tiles = new Tile[levels][height][width];
        for (int z = 0; z < levels; z++) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    tiles[z][y][x] = new Tile(x, y, z);
                }
            }
        }

        this.safeZones = new SafeZone[House.values().length];
        createSafeZones(zoneWidth, zoneHeight);
        if (levels > 1) {
            placeStairs();
        }
    }

    /**
     * Builds the four corner SafeZones; each Master stands on the map corner.
     */
    private void createSafeZones(int zoneWidth, int zoneHeight) {
        int right = width - zoneWidth;
        int bottom = height - zoneHeight;

        Tile[][] ground = tiles[0];
        addSafeZone(new SafeZone(House.GRYFFINDOR, 0, 0, zoneWidth, zoneHeight),
                ground[0][0]);
        addSafeZone(new SafeZone(House.SLYTHERIN, right, 0, zoneWidth, zoneHeight),
                ground[0][width - 1]);
        addSafeZone(new SafeZone(House.RAVENCLAW, 0, bottom, zoneWidth, zoneHeight),
                ground[height - 1][0]);
        addSafeZone(new SafeZone(House.HUFFLEPUFF, right, bottom, zoneWidth, zoneHeight),
                ground[height - 1][width - 1]);
    }

    private void addSafeZone(SafeZone zone, Tile masterTile) {
        safeZones[zone.getOwner().ordinal()] = zone;
        for (int y = zone.getTop(); y < zone.getTop() + zone.getHeight(); y++) {
            for (int x = zone.getLeft(); x < zone.getLeft() + zone.getWidth(); x++) {
                tiles[0][y][x].setSafeZone(zone);
            }
        }
        zone.setMasterTile(masterTile);
    }

    // ------------------------------------------------------------------
    // Stairs (bonus: 3D world)
    // ------------------------------------------------------------------

    /**
     * Places STAIRS_PER_FLOOR stairs between each floor and the one above.
     * Both ends have the same x and y, in the open field (not in or next to
     * a SafeZone), and two stairs never touch each other.
     */
    private void placeStairs() {
        for (int z = 0; z + 1 < levels; z++) {
            List<Tile> candidates = new ArrayList<>();
            for (Tile[] row : tiles[z]) {
                for (Tile tile : row) {
                    if (canHoldStairs(tile) && canHoldStairs(tiles[z + 1][tile.getY()][tile.getX()])) {
                        candidates.add(tile);
                    }
                }
            }
            for (int i = 0; i < STAIRS_PER_FLOOR && !candidates.isEmpty(); i++) {
                Tile bottom = RandomGenerator.pick(candidates);
                Tile top = tiles[z + 1][bottom.getY()][bottom.getX()];
                bottom.setStairs(top);
                top.setStairs(bottom);
                candidates.removeIf(tile -> Math.max(Math.abs(tile.getX() - bottom.getX()),
                        Math.abs(tile.getY() - bottom.getY())) <= 2);
            }
        }
    }

    /** Open field, no stairs on the tile or around it, not under a SafeZone. */
    private boolean canHoldStairs(Tile tile) {
        Tile ground = tiles[0][tile.getY()][tile.getX()];
        if (tile.hasStairs() || ground.isInSafeZone()) {
            return false;
        }
        for (Tile neighbour : getNeighbours(tile)) {
            if (neighbour.hasStairs() || tiles[0][neighbour.getY()][neighbour.getX()].isInSafeZone()) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Obstacles
    // ------------------------------------------------------------------

    /**
     * Randomly turns free tiles into obstacles, each with probability
     * 'chance' (for example 0.10 for about 10% of the open field).
     * <p>
     * Rules that keep the game playable:
     * - never inside a SafeZone, nor on the tiles touching one, so every
     * zone keeps free exits;
     * - the four SafeZones must stay connected by straight (N/E/S/W) paths,
     * so even a rook can reach every area. If a random layout cuts the
     * map, another one is drawn. After MAX_OBSTACLE_ATTEMPTS failures the
     * map is left without obstacles.
     * <p>
     * Call it before placing any individual.
     */
    public void placeObstacles(double chance) {
        if (chance < 0 || chance >= 1) {
            throw new IllegalArgumentException("chance must be in [0, 1)");
        }
        for (int attempt = 0; attempt < MAX_OBSTACLE_ATTEMPTS; attempt++) {
            clearObstacles();
            for (Tile tile : getAllTiles()) {
                if (canHoldObstacle(tile) && RandomGenerator.chance(chance)) {
                    tile.setObstacle(true);
                }
            }
            if (allSafeZonesConnected()) {
                return;
            }
        }
        clearObstacles();
    }

    /** The result of {@link #addObstacle}: added, or why the tile was refused. */
    public enum ObstacleResult {
        ADDED("added"),
        OCCUPIED("the tile is not free"),
        IN_SAFEZONE("in a SafeZone"),
        NEXT_TO_SAFEZONE("next to a SafeZone"),
        ON_STAIRS("on stairs"),
        NEXT_TO_STAIRS("next to stairs"),
        CUTS_MAP("it would cut the map");

        private final String reason;

        ObstacleResult(String reason) {
            this.reason = reason;
        }

        /** A short reason, for the messages of the console. */
        public String getReason() {
            return reason;
        }
    }

    /**
     * Adds one obstacle during the game (bonus: random events such as a
     * meteorite). The obstacle stays until the end of the simulation.
     * It is refused if the tile cannot hold an obstacle (occupied, in or next
     * to a SafeZone, on or next to stairs) or if it would cut a SafeZone off
     * from the open field.
     *
     * @param tile the tile that receives the obstacle
     * @return ADDED, or the reason why the obstacle was refused
     */
    public ObstacleResult addObstacle(Tile tile) {
        if (tile == null) {
            return ObstacleResult.OCCUPIED;
        }
        ObstacleResult check = checkObstacle(tile);
        if (check != ObstacleResult.ADDED) {
            return check;
        }
        tile.setObstacle(true);
        if (!allSafeZonesConnected()) {
            tile.setObstacle(false);
            return ObstacleResult.CUTS_MAP;
        }
        return ObstacleResult.ADDED;
    }

    private void clearObstacles() {
        for (Tile tile : getAllTiles()) {
            tile.setObstacle(false);
        }
    }

    /**
     * Free, outside every SafeZone and not touching one, and not on or
     * next to stairs.
     */
    private boolean canHoldObstacle(Tile tile) {
        return checkObstacle(tile) == ObstacleResult.ADDED;
    }

    /** ADDED if the tile can hold an obstacle (see canHoldObstacle), else the reason it cannot. */
    private ObstacleResult checkObstacle(Tile tile) {
        if (!tile.isFree()) {
            return ObstacleResult.OCCUPIED;
        }
        if (tile.isInSafeZone()) {
            return ObstacleResult.IN_SAFEZONE;
        }
        if (tile.hasStairs()) {
            return ObstacleResult.ON_STAIRS;
        }
        boolean nextToStairs = false;
        for (Tile neighbour : getNeighbours(tile)) {
            if (neighbour.isInSafeZone()) {
                return ObstacleResult.NEXT_TO_SAFEZONE;
            }
            nextToStairs |= neighbour.hasStairs();
        }
        return nextToStairs ? ObstacleResult.NEXT_TO_STAIRS : ObstacleResult.ADDED;
    }

    /**
     * Breadth-first search over the open field (tiles outside the SafeZones
     * and without obstacle), using straight moves and the stairs. Returns
     * true if the field touching each of the four SafeZones is one
     * connected area, and if every stairs can be reached from it.
     */
    private boolean allSafeZonesConnected() {
        boolean[][][] reached = new boolean[levels][height][width];
        Deque<Tile> toVisit = new ArrayDeque<>();

        // Start on the tile just below the Gryffindor zone (top-left corner).
        // It touches the zone, so it is never an obstacle.
        SafeZone gryffindor = getSafeZone(House.GRYFFINDOR);
        Tile start = tiles[0][gryffindor.getTop() + gryffindor.getHeight()][gryffindor.getLeft()];
        reached[0][start.getY()][start.getX()] = true;
        toVisit.add(start);

        Direction[] straight = {Direction.N, Direction.E, Direction.S, Direction.W};
        while (!toVisit.isEmpty()) {
            Tile current = toVisit.poll();
            List<Tile> nexts = new ArrayList<>();
            for (Direction d : straight) {
                nexts.add(getNextTile(current, d));
            }
            nexts.add(current.getStairs());
            for (Tile next : nexts) {
                if (next != null && !reached[next.getLevel()][next.getY()][next.getX()]
                        && !next.hasObstacle() && !next.isInSafeZone()) {
                    reached[next.getLevel()][next.getY()][next.getX()] = true;
                    toVisit.add(next);
                }
            }
        }

        for (SafeZone zone : safeZones) {
            if (!touchesReachedField(zone, reached[0])) {
                return false;
            }
        }
        for (Tile tile : getAllTiles()) {
            if (tile.hasStairs() && !reached[tile.getLevel()][tile.getY()][tile.getX()]) {
                return false;
            }
        }
        return true;
    }

    /**
     * True if a tile of the zone has a straight neighbour in the reached field.
     */
    private boolean touchesReachedField(SafeZone zone, boolean[][] reached) {
        Direction[] straight = {Direction.N, Direction.E, Direction.S, Direction.W};
        for (int y = zone.getTop(); y < zone.getTop() + zone.getHeight(); y++) {
            for (int x = zone.getLeft(); x < zone.getLeft() + zone.getWidth(); x++) {
                for (Direction d : straight) {
                    Tile next = getNextTile(tiles[0][y][x], d);
                    if (next != null && !zone.contains(next) && reached[next.getY()][next.getX()]) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Navigation (used by LivingBeing.takeTurn / walk)
    // ------------------------------------------------------------------

    /**
     * The tile at column x, row y of the ground floor, or null outside the map.
     */
    public Tile getTile(int x, int y) {
        return getTile(x, y, 0);
    }

    /**
     * The tile at column x, row y of a floor, or null outside the map.
     */
    public Tile getTile(int x, int y, int level) {
        if (x < 0 || x >= width || y < 0 || y >= height || level < 0 || level >= levels) {
            return null;
        }
        return tiles[level][y][x];
    }

    /**
     * Every tile of the map, floor by floor, row by row.
     */
    public List<Tile> getAllTiles() {
        List<Tile> all = new ArrayList<>();
        for (Tile[][] floor : tiles) {
            for (Tile[] row : floor) {
                all.addAll(Arrays.asList(row));
            }
        }
        return all;
    }

    /**
     * All the tiles around 'tile', diagonals included:
     * 3 in a corner of the map, 5 on a side, 8 elsewhere.
     */
    public Tile[] getNeighbours(Tile tile) {
        List<Tile> neighbours = new ArrayList<>();
        for (Direction d : Direction.values()) {
            Tile next = getNextTile(tile, d);
            if (next != null) {
                neighbours.add(next);
            }
        }
        return neighbours.toArray(new Tile[0]);
    }

    /**
     * The next tile from 'from' in direction d on the same floor, or null at
     * the border of the map.
     */
    public Tile getNextTile(Tile from, Direction d) {
        if (from == null || d == null) {
            return null;
        }
        return getTile(from.getX() + d.getDx(), from.getY() + d.getDy(), from.getLevel());
    }

    /**
     * The direction a tired individual should take to go home.
     * Outside its SafeZone it heads for the nearest tile of the zone; inside,
     * it heads for its Master. The result is one of the 8 directions; the
     * caller (LivingBeing) then keeps the closest direction its house is
     * allowed to use (rook, bishop...). On an upper floor, it heads for the
     * nearest stairs going down instead.
     */
    public Direction directionToSafeZone(LivingBeing being) {
        Tile from = being.getTile();
        if (from == null) {
            throw new IllegalStateException(being.getName() + " is not on the map");
        }
        SafeZone home = getSafeZone(being.getHouse());

        int targetX;
        int targetY;
        Tile stairsDown = from.getLevel() > 0 ? nearestStairsDown(from) : null;
        if (stairsDown != null) {
            targetX = stairsDown.getX();
            targetY = stairsDown.getY();
        } else if (home.contains(from)) {
            targetX = home.getMasterTile().getX();
            targetY = home.getMasterTile().getY();
        } else {
            targetX = clamp(from.getX(), home.getLeft(), home.getLeft() + home.getWidth() - 1);
            targetY = clamp(from.getY(), home.getTop(), home.getTop() + home.getHeight() - 1);
        }

        int dx = Integer.signum(targetX - from.getX());
        int dy = Integer.signum(targetY - from.getY());
        Direction d = directionOf(dx, dy);
        if (d != null) {
            return d;
        }
        // Already on the target tile: keep going the same way.
        return being.getLastDirection() != null ? being.getLastDirection() : Direction.N;
    }

    /** The stairs going down that are nearest to 'from', on its floor, or null. */
    private Tile nearestStairsDown(Tile from) {
        Tile best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Tile[] row : tiles[from.getLevel()]) {
            for (Tile tile : row) {
                if (tile.hasStairs() && tile.getStairs().getLevel() < from.getLevel()) {
                    int distance = Math.max(Math.abs(tile.getX() - from.getX()),
                            Math.abs(tile.getY() - from.getY()));
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = tile;
                    }
                }
            }
        }
        return best;
    }

    /**
     * True if 'being' may step onto 'tile'. False when:
     * - the tile is outside the map (null),
     * - it is blocked: an obstacle or a petrified individual,
     * - a Master stands on it (Masters never move, they block like obstacles),
     * - it is in the SafeZone of another house: for strangers, the outline
     * of a SafeZone acts like obstacles.
     * An ACTIVE individual on the tile does NOT make it false: walking into
     * him is a Meeting, checked by the caller right after this method.
     */
    public boolean canEnter(LivingBeing being, Tile tile) {
        if (tile == null || tile.isBlocked() || tile.getOccupant() instanceof Master) {
            return false;
        }
        SafeZone zone = tile.getSafeZone();
        return zone == null || zone.isAccessibleTo(being);
    }

    /**
     * Moves 'being' onto tile 'to' and frees the tile it leaves.
     * This is the ONLY way an individual changes tile, so a tile can never
     * hold two individuals.
     */
    public void moveBeing(LivingBeing being, Tile to) {
        if (to == null) {
            throw new IllegalArgumentException("Destination tile is null");
        }
        if (to.hasObstacle() || (to.getOccupant() != null && to.getOccupant() != being)) {
            throw new IllegalStateException("Tile " + to + " is not free");
        }
        Tile from = being.getTile();
        if (from != null) {
            from.setOccupant(null);
        }
        to.setOccupant(being);
        being.setTile(to);
    }

    // ------------------------------------------------------------------
    // Set-up helpers (for the Simulation)
    // ------------------------------------------------------------------

    /**
     * Puts an individual in its own SafeZone at the start of the game:
     * a Master goes on the Master tile (corner of the map), a student on a
     * random free tile of the zone.
     *
     * @return the tile where the individual was placed
     */
    public Tile placeInSafeZone(LivingBeing being) {
        SafeZone home = getSafeZone(being.getHouse());
        Tile target;
        if (being instanceof Master) {
            target = home.getMasterTile();
        } else {
            List<Tile> free = getFreeTiles(home);
            free.remove(home.getMasterTile());
            if (free.isEmpty()) {
                throw new IllegalStateException(home + " is full");
            }
            target = RandomGenerator.pick(free);
        }
        moveBeing(being, target);
        return target;
    }

    /**
     * Free tiles of a SafeZone.
     */
    public List<Tile> getFreeTiles(SafeZone zone) {
        List<Tile> free = new ArrayList<>();
        for (int y = zone.getTop(); y < zone.getTop() + zone.getHeight(); y++) {
            for (int x = zone.getLeft(); x < zone.getLeft() + zone.getWidth(); x++) {
                if (tiles[0][y][x].isFree()) {
                    free.add(tiles[0][y][x]);
                }
            }
        }
        return free;
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------
    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** Number of floors: 1 for the original 2D map (bonus: 3D world). */
    public int getLevels() {
        return levels;
    }

    /**
     * The SafeZone of a house.
     */
    public SafeZone getSafeZone(House house) {
        return safeZones[house.ordinal()];
    }

    /**
     * A copy of the array, so nobody outside can replace a zone.
     */
    public SafeZone[] getSafeZones() {
        return safeZones.clone();
    }

    // ------------------------------------------------------------------
    // Console display
    // ------------------------------------------------------------------

    /**
     * ASCII picture of the map, one character per tile (see LEGEND).
     * Used by the console display at every time step. With several floors,
     * the floors are printed one after the other, from the ground floor up.
     */
    public String render() {
        StringBuilder sb = new StringBuilder();
        String border = "+" + "-".repeat(3 * width + 1) + "+\n";
        for (int z = 0; z < levels; z++) {
            if (levels > 1) {
                sb.append(z == 0 ? "Ground floor (level 0):\n" : "Floor " + z + ":\n");
            }
            sb.append(border);
            for (int y = 0; y < height; y++) {
                sb.append("| ");
                for (int x = 0; x < width; x++) {
                    sb.append(symbolOf(tiles[z][y][x])).append(' ');
                }
                sb.append("|\n");
            }
            sb.append(border);
        }
        sb.append(LEGEND).append("\n");
        if (levels > 1) {
            sb.append(STAIRS_LEGEND).append("\n");
        }
        return sb.toString();
    }

    /**
     * The symbols of the stairs, printed when the map has several floors.
     */
    public static final String STAIRS_LEGEND = "^^ = stairs going up   vv = stairs going down";

    private String symbolOf(Tile tile) {
        if (tile.hasObstacle()) {
            return "##";
        }

        LivingBeing being = tile.getOccupant();

        if (being != null) {
            if (!being.isActive()) {
                return "xx";
            }

            char houseLetter = letterOf(being.getHouse());

            if (being instanceof Master) {
                return "" + houseLetter + "M";
            }

            // Extract the student number from names such as "Gryffindor-3".
            String name = being.getName();
            int separator = name.lastIndexOf('-');

            if (separator != -1 && separator < name.length() - 1) {
                return Character.toLowerCase(houseLetter)
                        + name.substring(separator + 1);
            }

            return Character.toLowerCase(houseLetter) + "?";
        }

        if (tile.hasStairs()) {
            return tile.getStairs().getLevel() > tile.getLevel() ? "^^" : "vv";
        }
        return tile.isInSafeZone() ? "::" : "..";
    }

    /**
     * One capital letter per house, used on the map and in the logs.
     */
    public static char letterOf(House house) {
        return switch (house) {
            case GRYFFINDOR -> 'G';
            case HUFFLEPUFF -> 'H';
            case RAVENCLAW -> 'R';
            case SLYTHERIN -> 'S';
        };
    }

    private static Direction directionOf(int dx, int dy) {
        for (Direction d : Direction.values()) {
            if (d.getDx() == dx && d.getDy() == dy) {
                return d;
            }
        }
        return null; // dx == dy == 0
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public String toString() {
        return render();
    }
}
