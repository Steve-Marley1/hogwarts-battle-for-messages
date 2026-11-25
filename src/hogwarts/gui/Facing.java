package hogwarts.gui;

import hogwarts.environment.Tile;
import hogwarts.simulation.enums.Direction;

/**
 * The four directions a sprite can face. The sprite strips only exist for
 * these four, so diagonal moves use their horizontal component.
 */
enum Facing {
    DOWN, UP, LEFT, RIGHT;

    /** The facing for a compass direction; null means DOWN. */
    static Facing of(Direction direction) {
        if (direction == null) {
            return DOWN;
        }
        return of(direction.getDx(), direction.getDy());
    }

    /** The facing for a step from one tile to another. */
    static Facing between(Tile from, Tile to) {
        return of(to.getX() - from.getX(), to.getY() - from.getY());
    }

    private static Facing of(int dx, int dy) {
        if (dx < 0) {
            return LEFT;
        }
        if (dx > 0) {
            return RIGHT;
        }
        return dy < 0 ? UP : DOWN;
    }
}
