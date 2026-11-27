package hogwarts.gui;

import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;

/**
 * The camera of the 3D view: an isometric projection of the map, which the
 * user can turn by quarter turns.
 *
 * <p>Positions are given in tile units: (0, 0) is the top left corner of the
 * map, (x + 0.5, y + 0.5) the middle of tile (x, y), and z is a height in
 * tile units. The camera first turns the map around its middle, then
 * projects it: one tile becomes a diamond twice as wide as it is high.</p>
 */
final class IsoCamera {

    /** Height of a tile diamond divided by its width. */
    static final double TILT = 0.5;

    /** Screen height of one tile of height, in half diamond widths. */
    static final double HEIGHT = 1.2;

    private int quarterTurns;
    private int mapWidth = 1;
    private int mapHeight = 1;

    // Layout of the last paint.
    private double half = 1;
    private double originX;
    private double originY;

    /** Turns the view by a quarter turn (+1 clockwise, -1 the other way). */
    void turn(int quarters) {
        quarterTurns = Math.floorMod(quarterTurns + quarters, 4);
    }

    int getQuarterTurns() {
        return quarterTurns;
    }

    /**
     * Fits the map in the panel.
     *
     * @param panelWidth  width of the panel, in pixels
     * @param panelHeight height of the panel, in pixels
     * @param width       width of the map, in tiles
     * @param height      height of the map, in tiles
     * @param padding     free space around the map, in pixels
     * @param roomAbove   space above the map, in half diamond widths (for the figures)
     * @param roomBelow   space below the map, in half diamond widths (for the slab)
     */
    void layout(int panelWidth, int panelHeight, int width, int height,
                int padding, double roomAbove, double roomBelow) {
        mapWidth = width;
        mapHeight = height;
        int across = width + height;
        half = Math.max(4, Math.min(
                (panelWidth - 2.0 * padding) / across,
                (panelHeight - 2.0 * padding) / (across * TILT + roomAbove + roomBelow)));

        // Centre the diamond of the whole map.
        int turnedWidth = turnedWidth();
        int turnedHeight = turnedHeight();
        originX = panelWidth / 2.0 - (turnedWidth - turnedHeight) * half / 2;
        double mapScreenHeight = across * half * TILT;
        originY = (panelHeight - mapScreenHeight - (roomAbove + roomBelow) * half) / 2
                + roomAbove * half;
    }

    /** Half the width of a tile diamond, in pixels. */
    double getHalf() {
        return half;
    }

    private int turnedWidth() {
        return quarterTurns % 2 == 0 ? mapWidth : mapHeight;
    }

    private int turnedHeight() {
        return quarterTurns % 2 == 0 ? mapHeight : mapWidth;
    }

    /** The turn of the map, in tile units. */
    private AffineTransform turnTransform() {
        return switch (quarterTurns) {
            case 1 -> new AffineTransform(0, 1, -1, 0, mapHeight, 0);
            case 2 -> new AffineTransform(-1, 0, 0, -1, mapWidth, mapHeight);
            case 3 -> new AffineTransform(0, -1, 1, 0, 0, mapWidth);
            default -> new AffineTransform();
        };
    }

    /** The projection of the turned map onto the screen (ground level). */
    private AffineTransform projection() {
        return new AffineTransform(half, half * TILT, -half, half * TILT,
                originX, originY);
    }

    /** From tile units on the ground to screen pixels. */
    AffineTransform groundTransform() {
        AffineTransform transform = projection();
        transform.concatenate(turnTransform());
        return transform;
    }

    /**
     * Where a point of the map appears on the screen.
     *
     * @param x x position in tile units
     * @param y y position in tile units
     * @param z height in tile units
     * @return the screen position, in pixels
     */
    Point2D.Double toScreen(double x, double y, double z) {
        Point2D.Double point = new Point2D.Double(x, y);
        groundTransform().transform(point, point);
        point.y -= z * HEIGHT * half;
        return point;
    }

    /** The ground point (in tile units) under a screen point, or null. */
    Point2D.Double toGround(double screenX, double screenY) {
        try {
            Point2D.Double point = new Point2D.Double(screenX, screenY);
            groundTransform().inverseTransform(point, point);
            return point;
        } catch (NoninvertibleTransformException e) {
            return null;
        }
    }

    /**
     * The direction a sprite must face on screen for a move it makes on
     * the map. The sprites only have four directions, so each screen
     * diagonal gets one of them.
     */
    Facing onScreen(Facing facing) {
        double dx = switch (facing) {
            case LEFT -> -1;
            case RIGHT -> 1;
            default -> 0;
        };
        double dy = switch (facing) {
            case UP -> -1;
            case DOWN -> 1;
            default -> 0;
        };
        Point2D.Double move = new Point2D.Double(dx, dy);
        groundTransform().deltaTransform(move, move);
        if (move.y >= 0) {
            return move.x >= 0 ? Facing.RIGHT : Facing.DOWN;
        }
        return move.x >= 0 ? Facing.UP : Facing.LEFT;
    }
}
