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
 * <p>
 * Stairs: the search jumps to the other floor when the other end is not
 * blocked. If an active student stands there when the walker arrives, the
 * walk stops on the stairs tile with an encounter (see LivingBeing.walk), so
 * the rest of this plan is not walked that turn, and the next turn plans
 * again. A petrified student at the other end blocks the stairs: the search
 * then treats the stairs tile as an ordinary tile of the current floor.
 */
public class ShortestPathHoming implements HomingStrategy {

    private final HomingStrategy fallback = new DirectHoming();

    @Override
    public List<Direction> planRoute(LivingBeing being, Map map, Direction[] allowed, int steps) {
        Tile start = being.getTile();
        SafeZone home = map.getSafeZone(being.getHouse());

        // For each reached tile: the move that reached it and the tile it came from.
        // A node is a tile of any floor: stairs are edges between two floors.
        int levels = map.getLevels();
        Direction[][][] cameBy = new Direction[levels][map.getHeight()][map.getWidth()];
        Tile[][][] cameFrom = new Tile[levels][map.getHeight()][map.getWidth()];
        boolean[][][] seen = new boolean[levels][map.getHeight()][map.getWidth()];
        Deque<Tile> toVisit = new ArrayDeque<>();
        seen[start.getLevel()][start.getY()][start.getX()] = true;
        toVisit.add(start);

        Tile goal = null;
        while (!toVisit.isEmpty() && goal == null) {
            Tile current = toVisit.poll();
            for (Direction d : allowed) {
                Tile next = map.getNextTile(current, d);
                if (next == null || !map.canEnter(being, next)) {
                    continue;
                }
                // Stepping on stairs leads to the other floor (bonus: 3D world).
                if (next.hasStairs() && !next.getStairs().isBlocked()) {
                    next = next.getStairs();
                }
                if (seen[next.getLevel()][next.getY()][next.getX()]) {
                    continue;
                }
                seen[next.getLevel()][next.getY()][next.getX()] = true;
                cameBy[next.getLevel()][next.getY()][next.getX()] = d;
                cameFrom[next.getLevel()][next.getY()][next.getX()] = current;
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
            path.addFirst(cameBy[tile.getLevel()][tile.getY()][tile.getX()]);
            tile = cameFrom[tile.getLevel()][tile.getY()][tile.getX()];
        }

        return new ArrayList<>(path.subList(0, Math.min(steps, path.size())));
    }

    @Override
    public String getName() {
        return "shortest path";
    }
}
