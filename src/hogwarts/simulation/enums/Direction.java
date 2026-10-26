package hogwarts.simulation.enums;

/**
 * The 8 compass directions.
 * ORDER MATTERS: the constants go around the compass clockwise, so
 * ordinal() distance is also "angle" distance (used by LivingBeing to
 * pick the allowed direction closest to a wanted one).
 */
public enum Direction {
    N(0, -1), NE(1, -1), E(1, 0), SE(1, 1), S(0, 1), SW(-1, 1), W(-1, 0), NW(-1, -1);

    private final int dx; // column change (x grows to the right)
    private final int dy; // row change    (y grows downwards)

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public int getDx() { return dx; }
    public int getDy() { return dy; }
}
