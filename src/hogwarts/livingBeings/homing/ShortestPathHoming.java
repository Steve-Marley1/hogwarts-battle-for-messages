package hogwarts.livingBeings.homing;

import hogwarts.environment.Map;
import hogwarts.environment.SafeZone;
import hogwarts.environment.Tile;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.enums.Direction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;

/**
 * Shortest way home (bonus: movements based on a shortest path algorithm).
 * <p>
 * The map is seen as a graph: each tile is a node, and there is an edge from
 * a tile to its neighbour in every direction the student's house may use. So
 * each house has its own graph (straight lines for Gryffindor, diagonals for
 * Slytherin...). A breadth-first search finds the fewest tiles to walk to any
 * tile of the student's SafeZone, going around obstacles, petrified students,
 * Masters and the SafeZones of the other houses. Active students do not
 * block the search: they move, and meeting one on the way is an encounter.
 * <p>
 * The student then walks at most the number of tiles drawn for the turn
 * along this path, so it turns around an obstacle instead of stopping in
 * front of it. If no path exists, the direct rule is used.
 */
public class ShortestPathHoming implements HomingStrategy {

    private final HomingStrategy fallback = new DirectHoming();

    @Override
    public List<Direction> planRoute(LivingBeing being, Map map, Direction[] allowed, int steps) {
        Tile start = being.getTile();
        SafeZone home = map.getSafeZone(being.getHouse());

        // cameBy[y][x] = direction of the last move that reached tile (x, y).
        Direction[][] cameBy = new Direction[map.getHeight()][map.getWidth()];
        boolean[][] seen = new boolean[map.getHeight()][map.getWidth()];
        Deque<Tile> toVisit = new ArrayDeque<>();
        seen[start.getY()][start.getX()] = true;
        toVisit.add(start);

        Tile goal = null;
        while (!toVisit.isEmpty() && goal == null) {
            Tile current = toVisit.poll();
            for (Direction d : allowed) {
                Tile next = map.getNextTile(current, d);
                if (next == null || seen[next.getY()][next.getX()] || !map.canEnter(being, next)) {
                    continue;
                }
                seen[next.getY()][next.getX()] = true;
                cameBy[next.getY()][next.getX()] = d;
                if (home.contains(next)) {
                    goal = next;
                    break;
                }
                toVisit.add(next);
            }
        }

        if (goal == null) {
            return fallback.planRoute(being, map, allowed, steps);
        }

        // Walk back from the goal to the start to rebuild the path.
        LinkedList<Direction> path = new LinkedList<>();
        Tile tile = goal;
        while (tile != start) {
            Direction d = cameBy[tile.getY()][tile.getX()];
            path.addFirst(d);
            tile = map.getTile(tile.getX() - d.getDx(), tile.getY() - d.getDy());
        }

        return new ArrayList<>(path.subList(0, Math.min(steps, path.size())));
    }

    @Override
    public String getName() {
        return "shortest path";
    }
}
