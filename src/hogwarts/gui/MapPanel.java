package hogwarts.gui;

import hogwarts.environment.Map;
import hogwarts.environment.SafeZone;
import hogwarts.environment.Tile;
import hogwarts.livingBeings.AgentState;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.masters.Master;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draws the pixel-art map: terrain, SafeZones, obstacles, the four Masters
 * and the students (with badge, energy bar and message counter), then the
 * animation effects on top.
 *
 * <p>Two views are available. The 2D view is seen from above, with square
 * tiles. The 3D view (bonus) is an isometric view that can be turned: the
 * map is a slab, the SafeZones are raised platforms, and the rocks and
 * characters stand upright, the nearest ones drawn last.</p>
 *
 * <p>When the map has several floors (bonus: 3D world), the 2D view shows
 * one floor at a time (the floor tabs choose it) and the 3D view stacks all
 * of them, with ladders between the stairs.</p>
 *
 * <p>The tile size is computed from the panel size, so the map always
 * fills the available space.</p>
 */
final class MapPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int PADDING = 6;

    /** Extra height above the map, in tiles, for the hats of the Masters. */
    private static final double TOP_ROOM = 0.4;
    private static final Color BACKGROUND = new Color(0x242a31);

    /** Pixels per tile of the ground image drawn in the 3D view. */
    private static final int GROUND_PIXELS = 48;
    /** Height of the SafeZone platforms in the 3D view, in tiles. */
    private static final double ZONE_HEIGHT = 0.22;
    /** Thickness of the map slab in the 3D view, in tiles. */
    private static final double SLAB_HEIGHT = 0.4;
    /** Room for the figures above the top floor of the 3D view, in half diamond widths. */
    private static final double FIGURE_ROOM = 2.6;
    /** Room for the figures between two floors of the 3D view, in half diamond widths. */
    private static final double FLOOR_CLEARANCE = 2.0;
    /** Opacity of the SafeZone colour on the ground (out of 255): the 2D view and the 3D view. */
    private static final int ZONE_ALPHA_2D = 85;
    private static final int ZONE_ALPHA_3D = 160;

    /** One thing standing on the map; the view is null for a Master. */
    private record Figure(LivingBeing being, BeingView view, double y) {
    }

    /** Something drawn upright, with its floor and its depth in the 3D view. */
    private record Standing(double level, double depth, Figure figure, Tile rock,
                            Tile ladder, int px, int py, Facing facing) {
    }

    private final transient Sprites sprites;
    /** The game that is shown; null until the controller has built the first one. */
    private transient Scene scene;

    // Layout of the last paint, also used to find the tile under the mouse.
    private int tileSize = 1;
    private int originX;
    private int originY;
    /** The floor shown in the 2D view (0 is the ground floor). */
    private int shownLevel;
    /** Opacity of the SafeZone colour used for the next ground painting. */
    private int zoneAlpha = ZONE_ALPHA_2D;
    /** True while the ground of the 3D view is painted: no text on it, it is projected. */
    private boolean flatGround;

    private final transient IsoCamera camera = new IsoCamera();
    /** The 3D view is off by default: the window starts with the simple 2D game. */
    private boolean threeD;
    private transient List<Standing> lastStanding = List.of();

    MapPanel(Sprites sprites) {
        this.sprites = sprites;
        setPreferredSize(new Dimension(640, 640));
        setMinimumSize(new Dimension(320, 320));
        setBackground(BACKGROUND);
        setToolTipText("");
    }

    /** Shows another game. */
    void setScene(Scene scene) {
        this.scene = scene;
        repaint();
    }

    /** Chooses the floor drawn in the 2D view. */
    void setShownLevel(int level) {
        this.shownLevel = level;
        repaint();
    }

    /** Switches between the 2D view (from above) and the 3D view. */
    void setThreeD(boolean threeD) {
        this.threeD = threeD;
        repaint();
    }

    boolean isThreeD() {
        return threeD;
    }

    /** Turns the 3D view by quarter turns (+1 clockwise). */
    void turn(int quarters) {
        camera.turn(quarters);
        repaint();
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setColor(BACKGROUND);
        g.fillRect(0, 0, getWidth(), getHeight());

        if (scene == null) {
            g.dispose();
            return;
        }
        Map map = scene.getSimulation().getMap();
        if (threeD) {
            paint3D(g, map);
            g.dispose();
            return;
        }
        // One floor at a time. The figures stand taller than a tile: keep
        // room above the top row.
        int level = Math.min(shownLevel, map.getLevels() - 1);
        tileSize = Math.max(8, (int) Math.min(
                (getWidth() - 2 * PADDING) / (double) map.getWidth(),
                (getHeight() - 2 * PADDING) / (map.getHeight() + TOP_ROOM)));
        originX = (getWidth() - tileSize * map.getWidth()) / 2;
        originY = (getHeight() - tileSize * map.getHeight()) / 2
                + (int) (tileSize * TOP_ROOM / 2);

        // A soft shadow and a dark frame lift the board from the background.
        int boardWidth = tileSize * map.getWidth();
        int boardHeight = tileSize * map.getHeight();
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRect(originX + 4, originY + 5, boardWidth + 4, boardHeight + 4);
        g.setColor(new Color(0x12161b));
        g.fillRect(originX - 3, originY - 3, boardWidth + 6, boardHeight + 6);

        drawTerrain(g, map, level);
        if (level == 0) {
            drawZones(g, map);
        }
        drawObstacles(g, map, level);
        drawRoutesHome(g, map, level);
        drawFigures(g, map, level);
        drawEffects(g, level);
        g.dispose();
    }

    /** The screen x of a map x, in the 2D view. */
    private int screenX(double x) {
        return originX + (int) Math.round(x * tileSize);
    }

    /** The screen y of a map y, in the 2D view. */
    private int screenY(double y) {
        return originY + (int) Math.round(y * tileSize);
    }

    private void drawTerrain(Graphics2D g, Map map, int level) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                int px = screenX(x);
                int py = screenY(y);
                Tile tile = map.getTile(x, y, level);
                boolean inZone = tile.isInSafeZone();
                BufferedImage image = inZone ? sprites.stone() : sprites.grass();
                if (image != null) {
                    g.drawImage(image, px, py, tileSize, tileSize, null);
                } else {
                    g.setColor(inZone ? new Color(0x8a8078) : new Color(0x3b8a3b));
                    g.fillRect(px, py, tileSize, tileSize);
                }
                if (tile.hasStairs()) {
                    paintStairs(g, px, py, tileSize,
                            tile.getStairs().getLevel() > tile.getLevel(),
                            flatGround ? null : stairLabel(map, tile));
                }
            }
        }

        int left = screenX(0);
        int top = screenY(0);
        g.setColor(new Color(0, 0, 0, 40));
        g.setStroke(new BasicStroke(1f));
        for (int x = 0; x <= map.getWidth(); x++) {
            g.drawLine(left + x * tileSize, top,
                    left + x * tileSize, top + map.getHeight() * tileSize);
        }
        for (int y = 0; y <= map.getHeight(); y++) {
            g.drawLine(left, top + y * tileSize,
                    left + map.getWidth() * tileSize, top + y * tileSize);
        }
    }

    /**
     * The letter of a pair of stairs: both ends show the same one, so that
     * the two floors can be matched. The pairs are lettered from the ground
     * floor up (A, B, ...), in reading order.
     */
    private static String stairLabel(Map map, Tile tile) {
        Tile lower = tile.getStairs().getLevel() > tile.getLevel() ? tile : tile.getStairs();
        int index = 0;
        for (Tile other : map.getAllTiles()) {
            if (other == lower) {
                break;
            }
            if (other.hasStairs() && other.getStairs().getLevel() > other.getLevel()) {
                index++;
            }
        }
        return String.valueOf((char) ('A' + index % 26));
    }

    /**
     * A pixel-art staircase on a dark plate, with a small arrow for the
     * direction (green up, orange down) and, if the tile is big enough, the
     * letter of the pair of stairs. The stairs rise to the right when they go
     * up and to the left when they go down.
     *
     * @param label the letter of the pair, or null for none
     */
    static void paintStairs(Graphics2D g, int px, int py, int size, boolean up, String label) {
        int inset = Math.max(1, size / 12);
        g.setColor(new Color(0x2a1b10));
        g.fillRect(px + inset, py + inset, size - 2 * inset, size - 2 * inset);

        // A grid of 6 x 6 pixels, scaled with sharp edges.
        int grid = 6;
        int area = size - 4 * inset;
        int left = px + 2 * inset;
        int top = py + 2 * inset;
        for (int c = 0; c < grid; c++) {
            int step = (up ? c : grid - 1 - c) / 2;
            int height = (step + 1) * 2;
            for (int r = 0; r < height; r++) {
                int x0 = left + c * area / grid;
                int x1 = left + (c + 1) * area / grid;
                int y0 = top + (grid - 1 - r) * area / grid;
                int y1 = top + (grid - r) * area / grid;
                g.setColor(r == height - 1 ? new Color(0xe3b27a) : new Color(0x9b6a3a));
                g.fillRect(x0, y0, x1 - x0, y1 - y0);
            }
        }
        g.setColor(new Color(0x5a3a1c));
        g.setStroke(new BasicStroke(1f));
        g.drawRect(px + inset, py + inset, size - 2 * inset - 1, size - 2 * inset - 1);

        // The arrow, in the free corner above the low end of the stairs.
        int a = Math.max(3, size / 7);
        int ax = up ? px + inset + a + 1 : px + size - inset - a - 1;
        int ay = py + inset + a + 2;
        int[] xs = {ax - a, ax + a, ax};
        int[] ys = up ? new int[]{ay + a / 2, ay + a / 2, ay - a / 2 - 1}
                : new int[]{ay - a / 2, ay - a / 2, ay + a / 2 + 1};
        g.setColor(up ? new Color(0x5bd16b) : new Color(0xffa94d));
        g.fillPolygon(xs, ys, 3);

        if (label != null && size >= 30) {
            int d = Math.max(12, size / 4);
            int lx = up ? px + size - inset - d - 1 : px + inset + 1;
            int ly = py + size - inset - d - 1;
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(lx, ly, d, d));
            g.setColor(new Color(0x2a1b10));
            g.setStroke(new BasicStroke(1f));
            g.draw(new Ellipse2D.Double(lx, ly, d, d));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, d - 4)));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(label, lx + (d - metrics.stringWidth(label)) / 2,
                    ly + (d + metrics.getAscent() - metrics.getDescent()) / 2);
        }
    }

    private void drawZones(Graphics2D g, Map map) {
        float border = Math.max(3f, tileSize / 16f);
        for (SafeZone zone : map.getSafeZones()) {
            Color colour = HouseColors.of(zone.getOwner());
            int x = screenX(zone.getLeft());
            int y = screenY(zone.getTop());
            int w = zone.getWidth() * tileSize;
            int h = zone.getHeight() * tileSize;

            g.setColor(new Color(colour.getRed(), colour.getGreen(),
                    colour.getBlue(), zoneAlpha));
            g.fillRect(x, y, w, h);
            g.setColor(colour);
            g.setStroke(new BasicStroke(border));
            g.drawRect(x + (int) (border / 2), y + (int) (border / 2),
                    w - (int) border, h - (int) border);
        }
    }

    private void drawObstacles(Graphics2D g, Map map, int level) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Tile tile = map.getTile(x, y, level);
                if (tile.hasObstacle() && !scene.getHiddenObstacles().contains(tile)) {
                    paintRock(g, screenX(x), screenY(y), tileSize,
                            scene.getCraters().contains(tile));
                }
            }
        }
    }

    /**
     * Bonus: for each tired student, a thin dashed line in the colour of its
     * house shows the whole way home chosen by the homing strategy. It ends
     * with a dot in the SafeZone, or with a red cross where the route is
     * blocked (this happens with the direct line, not with the shortest path).
     * A route that takes stairs is drawn in one piece per floor.
     *
     * @param onlyLevel the floor to draw
     */
    private void drawRoutesHome(Graphics2D g, Map map, int onlyLevel) {
        if (!scene.isShowingRoutes()) {
            return;
        }
        float width = Math.max(2f, tileSize / 22f);
        for (BeingView view : scene.getViews()) {
            LivingBeing being = view.getBeing();
            if (being.getState() != AgentState.GOING_HOME) {
                continue;
            }
            List<Tile> route = being.previewRouteHome(map);
            if (route.isEmpty()) {
                continue;
            }
            Color house = HouseColors.of(being.getHouse());
            Color line = new Color(house.getRed(), house.getGreen(), house.getBlue(), 200);
            // One piece per floor.
            int start = 0;
            for (int i = 1; i <= route.size(); i++) {
                if (i < route.size() && route.get(i).getLevel() == route.get(start).getLevel()) {
                    continue;
                }
                int level = route.get(start).getLevel();
                if (onlyLevel == level && i - start > 1) {
                    int[] xs = new int[i - start];
                    int[] ys = new int[i - start];
                    for (int k = start; k < i; k++) {
                        xs[k - start] = screenX(route.get(k).getX()) + tileSize / 2;
                        ys[k - start] = screenY(route.get(k).getY()) + tileSize / 2;
                    }
                    // A pale casing keeps the line readable on grass of its own colour.
                    g.setStroke(new BasicStroke(width + 2f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g.setColor(new Color(255, 255, 255, 60));
                    g.drawPolyline(xs, ys, xs.length);
                    g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND, 1f,
                            new float[]{width * 2.5f, width * 2.5f}, 0f));
                    g.setColor(line);
                    g.drawPolyline(xs, ys, xs.length);
                }
                start = i;
            }

            Tile end = route.get(route.size() - 1);
            if (onlyLevel != end.getLevel()) {
                continue;
            }
            int ex = screenX(end.getX()) + tileSize / 2;
            int ey = screenY(end.getY()) + tileSize / 2;
            int r = Math.max(4, tileSize / 12);
            if (map.getSafeZone(being.getHouse()).contains(end)) {
                g.setColor(line);
                g.fill(new Ellipse2D.Double(ex - r, ey - r, 2 * r, 2 * r));
                g.setColor(new Color(255, 255, 255, 200));
                g.setStroke(new BasicStroke(1.2f));
                g.draw(new Ellipse2D.Double(ex - r, ey - r, 2 * r, 2 * r));
            } else {
                g.setColor(new Color(0xd93025));
                g.setStroke(new BasicStroke(width + 0.5f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.drawLine(ex - r, ey - r, ex + r, ey + r);
                g.drawLine(ex - r, ey + r, ex + r, ey - r);
            }
        }
    }

    /** Draws the rock sprite (or a grey blob) inside a square of the given size. */
    private void paintRock(Graphics2D g, int px, int py, int size, boolean crater) {
        if (crater) {
            paintCrater(g, px, py, size);
        }
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new Ellipse2D.Double(px + size * 0.12, py + size * 0.62,
                size * 0.76, size * 0.26));
        BufferedImage rock = sprites.rock();
        if (rock == null) {
            g.setColor(new Color(0x77706c));
            g.fill(new Ellipse2D.Double(px + size * 0.15, py + size * 0.25,
                    size * 0.7, size * 0.6));
            g.setColor(new Color(0x39332f));
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(px + size * 0.15, py + size * 0.25,
                    size * 0.7, size * 0.6));
            return;
        }
        double scale = size * 0.8 / Math.max(rock.getWidth(), rock.getHeight());
        int w = (int) Math.round(rock.getWidth() * scale);
        int h = (int) Math.round(rock.getHeight() * scale);
        g.drawImage(rock, px + (size - w) / 2, py + size - h - size / 8, w, h, null);
    }

    /**
     * The scorched ground that a meteorite leaves, inside a square of the
     * given size: a dark patch with a glowing edge and a few embers.
     */
    static void paintCrater(Graphics2D g, int px, int py, int size) {
        double x = px + size * 0.04;
        double y = py + size * 0.38;
        double w = size * 0.92;
        double h = size * 0.52;
        g.setColor(new Color(0x1d120b));
        g.fill(new Ellipse2D.Double(x, y, w, h));
        g.setColor(new Color(0xff7a1a));
        g.setStroke(new BasicStroke(Math.max(1f, size / 24f)));
        g.draw(new Ellipse2D.Double(x, y, w, h));
        g.setColor(new Color(0xffc247));
        double ember = Math.max(1.5, size / 16.0);
        g.fill(new Ellipse2D.Double(x + w * 0.22, y + h * 0.4, ember, ember));
        g.fill(new Ellipse2D.Double(x + w * 0.66, y + h * 0.58, ember, ember));
        g.fill(new Ellipse2D.Double(x + w * 0.48, y + h * 0.22, ember, ember));
    }

    // ------------------------------------------------------------------
    // Masters and students
    // ------------------------------------------------------------------

    private List<Figure> collectFigures(Map map) {
        List<Figure> figures = new ArrayList<>();
        for (SafeZone zone : map.getSafeZones()) {
            Tile tile = zone.getMasterTile();
            if (tile.getOccupant() instanceof Master) {
                figures.add(new Figure(tile.getOccupant(), null, tile.getY()));
            }
        }
        for (BeingView view : scene.getViews()) {
            figures.add(new Figure(view.getBeing(), view, view.getY()));
        }
        figures.sort(Comparator.comparingDouble(Figure::y));
        return figures;
    }

    /** Draws the Masters and students of one floor (2D view). */
    private void drawFigures(Graphics2D g, Map map, int onlyLevel) {
        List<Standing> drawn = new ArrayList<>();
        for (Figure figure : collectFigures(map)) {
            double tx;
            double ty;
            double level;
            if (figure.view() == null) {
                Tile tile = figure.being().getTile();
                tx = tile.getX();
                ty = tile.getY();
                level = tile.getLevel();
            } else {
                tx = figure.view().getX();
                ty = figure.view().getY();
                level = figure.view().getLevel();
            }
            if (Math.round(level) != onlyLevel) {
                continue;
            }
            Facing facing = figure.view() == null ? Facing.DOWN : figure.view().getFacing();
            int px = screenX(tx);
            int py = screenY(ty);
            drawFigure(g, figure, px, py, facing);
            drawn.add(new Standing(level, 0, figure, null, null, px, py, facing));
        }
        lastStanding = drawn;
    }

    /**
     * Draws a figure in the square of side tileSize whose top left corner
     * is (px, py); its feet are near the bottom of the square.
     */
    private void drawFigure(Graphics2D g, Figure figure, int px, int py, Facing facing) {
        LivingBeing being = figure.being();
        BeingView view = figure.view();
        boolean master = view == null;
        boolean petrified = !master && view.isPetrified();
        Color house = HouseColors.of(being.getHouse());

        // Shadow
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(px + tileSize * 0.2, py + tileSize * 0.72,
                tileSize * 0.6, tileSize * 0.16));

        BufferedImage image = petrified ? sprites.statue(being.getHouse())
                : currentFrame(being, view, facing);
        if (image != null) {
            Sprites.Anchor anchor = sprites.anchor(being.getHouse(), master);
            double scale = tileSize / 50.0;
            int size = (int) Math.round(Sprites.FRAME * scale);
            int feetY = py + tileSize - (int) Math.round(tileSize * 0.14);
            g.drawImage(image,
                    px + tileSize / 2 - (int) Math.round(anchor.centerX() * scale),
                    feetY - (int) Math.round((anchor.feetY() + 1) * scale),
                    size, size, null);
        } else {
            paintFallbackCircle(g, px, py, petrified ? Color.GRAY : house);
        }

        int badge = Math.max(12, (int) (tileSize * 0.30));
        if (petrified) {
            paintBadge(g, "X", new Color(0x4a4a4a), Color.WHITE, Color.WHITE,
                    px + 1, py + 1, badge);
        } else if (master) {
            paintBadge(g, "M", new Color(0x222222), Color.WHITE, house,
                    px + 1, py + 1, badge);
            paintMessageCount(g, being.getMessages().size(), px, py);
        } else {
            paintBadge(g, "I", house, HouseColors.textOn(being.getHouse()),
                    Color.WHITE, px + 1, py + 1, badge);
            paintMessageCount(g, being.getMessages().size(), px, py);
            paintEnergyBar(g, being, px, py);
        }
    }

    private BufferedImage currentFrame(LivingBeing being, BeingView view, Facing facing) {
        boolean master = view == null;
        if (master) {
            BufferedImage[] frames = sprites.frames(being.getHouse(), true,
                    Sprites.Clip.WALK_DOWN);
            return frames == null ? null : frames[0];
        }

        Sprites.Clip clip = switch (view.getPose()) {
            case CAST -> Sprites.Clip.CAST;
            case HURT -> Sprites.Clip.HURT;
            default -> Sprites.Clip.walk(facing);
        };
        BufferedImage[] frames = sprites.frames(being.getHouse(), false, clip);
        if (frames == null) {
            return null;
        }
        int index = switch (view.getPose()) {
            case IDLE -> 0;
            case WALK -> (int) (view.getPoseTime() / StepAnimator.walkFrameMillis())
                    % frames.length;
            default -> Math.min(frames.length - 1,
                    (int) (view.getPoseTime() / StepAnimator.actionFrameMillis()));
        };
        return frames[index];
    }

    private void paintFallbackCircle(Graphics2D g, int px, int py, Color colour) {
        double d = tileSize * 0.7;
        Ellipse2D circle = new Ellipse2D.Double(px + (tileSize - d) / 2,
                py + (tileSize - d) / 2, d, d);
        g.setColor(colour);
        g.fill(circle);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(2f));
        g.draw(circle);
    }

    private void paintEnergyBar(Graphics2D g, LivingBeing being, int px, int py) {
        double ratio = (double) being.getEnergyPoints() / being.getMaxEnergyPoints();
        Color colour = ratio > 0.5 ? new Color(0x2fb344)
                : ratio >= 0.2 ? new Color(0xf08c00) : new Color(0xd93025);
        int h = Math.max(4, (int) (tileSize * 0.09));
        int w = (int) (tileSize * 0.7);
        int x = px + (tileSize - w) / 2;
        int y = py + tileSize - h - 2;
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(x - 1, y - 1, w + 2, h + 2);
        g.setColor(colour);
        g.fillRect(x, y, (int) Math.round(w * ratio), h);
    }

    /** A small envelope with the number of messages, in the top right corner. */
    private void paintMessageCount(Graphics2D g, int count, int px, int py) {
        int icon = Math.max(10, (int) (tileSize * 0.22));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, (int) (tileSize * 0.2))));
        FontMetrics metrics = g.getFontMetrics();
        String text = String.valueOf(count);
        int width = icon + 4 + metrics.stringWidth(text) + 4;
        int height = Math.max(icon, metrics.getHeight()) + 2;
        int x = px + tileSize - width - 1;
        int y = py + 1;

        g.setColor(new Color(0, 0, 0, 150));
        g.fill(new RoundRectangle2D.Double(x, y, width, height, 6, 6));
        paintEnvelope(g, x + 2, y + (height - icon * 7 / 10) / 2, icon);
        g.setColor(Color.WHITE);
        g.drawString(text, x + icon + 4, y + (height + metrics.getAscent()
                - metrics.getDescent()) / 2);
    }

    // ------------------------------------------------------------------
    // Shared drawing helpers (the legend uses them too)
    // ------------------------------------------------------------------

    /** A rounded square with one letter. */
    static void paintBadge(Graphics2D g, String letter, Color fill, Color text,
                           Color outline, int x, int y, int size) {
        g.setColor(fill);
        g.fill(new RoundRectangle2D.Double(x, y, size, size, size / 3.0, size / 3.0));
        g.setColor(outline);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new RoundRectangle2D.Double(x, y, size, size, size / 3.0, size / 3.0));
        g.setColor(text);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(8, (int) (size * 0.75))));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(letter, x + (size - metrics.stringWidth(letter)) / 2,
                y + (size + metrics.getAscent() - metrics.getDescent()) / 2);
    }

    /** A small envelope icon; its height is 70% of the width. */
    static void paintEnvelope(Graphics2D g, int x, int y, int width) {
        int height = width * 7 / 10;
        g.setColor(new Color(0xfff4d6));
        g.fillRect(x, y, width, height);
        g.setColor(new Color(0x5a4630));
        g.setStroke(new BasicStroke(1f));
        g.drawRect(x, y, width, height);
        g.drawLine(x, y, x + width / 2, y + height / 2);
        g.drawLine(x + width, y, x + width / 2, y + height / 2);
    }

    // ------------------------------------------------------------------
    // Effects
    // ------------------------------------------------------------------

    /**
     * Draws the running effects. In the 2D view, only those of the shown floor.
     *
     * @param onlyLevel the floor shown in the 2D view (ignored in 3D)
     */
    private void drawEffects(Graphics2D g, int onlyLevel) {
        for (Effect effect : new ArrayList<>(scene.getEffects())) {
            double progress = effect.getProgress();
            int x;
            int y;
            if (!threeD) {
                if (Math.round(effect.getLevel()) != onlyLevel) {
                    continue;
                }
                x = screenX(effect.getX());
                y = screenY(effect.getY());
                if (effect.getKind() == Effect.Kind.METEOR) {
                    paintTarget(g, screenX(effect.getTargetX()), screenY(effect.getTargetY()),
                            1, progress);
                }
            } else if (effect.getKind() == Effect.Kind.METEOR) {
                // In 3D the meteorite falls straight from the sky.
                Point2D.Double target = groundPoint(effect.getTargetX(), effect.getTargetY(),
                        effect.getLevel());
                paintTarget(g, (int) Math.round(target.x), (int) Math.round(target.y),
                        0.5, progress);
                x = (int) Math.round(target.x - (1 - progress) * tileSize * 0.8);
                y = (int) Math.round(target.y - (1 - progress) * tileSize * 5);
            } else {
                // At the height of the body of a standing figure.
                Point2D.Double point = groundPoint(effect.getX(), effect.getY(), effect.getLevel());
                double lift = effect.getKind() == Effect.Kind.BUBBLE ? 0.2 : 0.45;
                x = (int) Math.round(point.x);
                y = (int) Math.round(point.y - tileSize * lift);
            }
            switch (effect.getKind()) {
                case ENVELOPE -> {
                    int width = Math.max(14, (int) (tileSize * 0.4));
                    int lift = (int) (Math.sin(Math.PI * progress) * tileSize * 0.3);
                    paintEnvelope(g, x - width / 2, y - width * 7 / 20 - lift, width);
                }
                case FLASH -> {
                    Color c = effect.getColor();
                    double r = tileSize * (0.3 + 0.5 * progress);
                    g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(),
                            (int) (200 * (1 - progress))));
                    g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
                    g.setColor(new Color(255, 255, 255, (int) (220 * (1 - progress))));
                    g.setStroke(new BasicStroke(2f));
                    g.draw(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
                }
                case BUBBLE -> paintBubble(g, effect.getText(), x,
                        y - (int) (tileSize * 0.85));
                case METEOR -> paintMeteor(g, x, y);
                case VIRUS -> paintVirus(g, x, y, progress);
            }
        }
    }

    /** A red ring on the ground that shows where a meteorite will land; it closes in as it falls. */
    private void paintTarget(Graphics2D g, int x, int y, double squash, double progress) {
        double r = tileSize * (0.55 - 0.25 * progress);
        g.setColor(new Color(217, 48, 37, (int) (120 + 100 * progress)));
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Double(x - r, y - r * squash, 2 * r, 2 * r * squash));
    }

    /** A burning rock with its tail, falling down and slightly to the right. */
    private void paintMeteor(Graphics2D g, int x, int y) {
        double size = tileSize * 0.5;
        double tail = tileSize * 1.4;
        int tx = (int) (x - tail * 0.45);
        int ty = (int) (y - tail);
        g.setStroke(new BasicStroke((float) (size * 0.8), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 150, 30, 110));
        g.drawLine(tx, ty, x, y);
        g.setStroke(new BasicStroke((float) (size * 0.4), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 230, 120, 180));
        g.drawLine((tx + x) / 2, (ty + y) / 2, x, y);
        g.setColor(new Color(0x6b3a1e));
        g.fill(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
        g.setColor(new Color(0xff7a1a));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(x - size / 2, y - size / 2, size, size));
    }

    /** A green cloud of germs that swells and fades. */
    private void paintVirus(Graphics2D g, int x, int y, double progress) {
        double r = tileSize * (0.35 + 0.45 * progress);
        int alpha = (int) (170 * (1 - progress * 0.7));
        g.setColor(new Color(92, 214, 92, alpha));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        g.setColor(new Color(30, 122, 30, Math.min(255, alpha + 60)));
        double germ = tileSize * 0.13;
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + progress * 2;
            double d = r * 0.6;
            g.fill(new Ellipse2D.Double(x + Math.cos(angle) * d - germ / 2,
                    y + Math.sin(angle) * d - germ / 2, germ, germ));
        }
    }

    private void paintBubble(Graphics2D g, String text, int cx, int cy) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, tileSize / 5)));
        FontMetrics metrics = g.getFontMetrics();
        int w = metrics.stringWidth(text) + 10;
        int h = metrics.getHeight() + 4;
        int x = Math.max(2, Math.min(getWidth() - w - 2, cx - w / 2));
        g.setColor(new Color(255, 255, 255, 235));
        g.fill(new RoundRectangle2D.Double(x, cy - h, w, h, 10, 10));
        g.setColor(new Color(0x333333));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new RoundRectangle2D.Double(x, cy - h, w, h, 10, 10));
        g.drawString(text, x + 5, cy - h + 2 + metrics.getAscent());
    }

    // ------------------------------------------------------------------
    // 3D view (bonus)
    // ------------------------------------------------------------------

    /**
     * Paints the isometric view: the slab under the map, the ground (grass,
     * SafeZones and ways home, drawn flat and then projected), the raised
     * SafeZones, then the rocks and characters from the back to the front.
     */
    private void paint3D(Graphics2D g, Map map) {
        int levels = map.getLevels();
        double rise = floorRise(map);
        camera.layout(getWidth(), getHeight(), map.getWidth(), map.getHeight(), PADDING,
                FIGURE_ROOM + (levels - 1) * rise * IsoCamera.HEIGHT,
                SLAB_HEIGHT * IsoCamera.HEIGHT + 0.2);
        // The figures are drawn in a square a bit wider than a diamond.
        tileSize = Math.max(8, (int) Math.round(camera.getHalf() * 1.9));

        // A dark gradient and a soft shadow under the lowest slab.
        g.setPaint(new GradientPaint(0, 0, new Color(0x1a1f25), 0, getHeight(),
                new Color(0x2e353e)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setPaint(null);
        paintShadow(g, map);

        List<Standing> standing = collectStanding(map, rise);
        Color earth = new Color(0x7a5532);
        // From the ground floor up: each floor hides nothing of the ones below.
        for (int z = 0; z < levels; z++) {
            double base = z * rise;
            drawBox(g, 0, 0, map.getWidth(), map.getHeight(), base - SLAB_HEIGHT, base, earth);
            BufferedImage ground = paintGround(map, z);
            drawGroundImage(g, ground, base, null);
            if (z == 0) {
                for (SafeZone zone : map.getSafeZones()) {
                    drawRaisedZone(g, zone, ground);
                }
            }
            drawRim(g, map, base);
            if (levels > 1) {
                drawFloorName(g, map, z, base);
            }
            for (Standing item : standing) {
                if (item.level() == z) {
                    drawStanding(g, item, rise);
                }
            }
        }
        // Students on a ladder, between two floors, come last.
        for (Standing item : standing) {
            if (item.level() != Math.rint(item.level())) {
                drawStanding(g, item, rise);
            }
        }
        lastStanding = standing;
        drawEffects(g, 0);
    }

    /** A faint shadow around and under the lowest slab, so the map does not float. */
    private void paintShadow(Graphics2D g, Map map) {
        double grow = 0.35;
        double w = map.getWidth();
        double h = map.getHeight();
        double z = -SLAB_HEIGHT - 0.12;
        Point2D.Double[] corners = {
                camera.toScreen(-grow, -grow, z), camera.toScreen(w + grow, -grow, z),
                camera.toScreen(w + grow, h + grow, z), camera.toScreen(-grow, h + grow, z)};
        Path2D.Double shadow = new Path2D.Double();
        shadow.moveTo(corners[0].x, corners[0].y);
        for (int i = 1; i < corners.length; i++) {
            shadow.lineTo(corners[i].x, corners[i].y);
        }
        shadow.closePath();
        g.setColor(new Color(0, 0, 0, 80));
        g.fill(shadow);
    }

    /** A light line along the edge of a floor, so that its border is crisp. */
    private void drawRim(Graphics2D g, Map map, double base) {
        Path2D.Double rim = new Path2D.Double();
        double[][] corners = {{0, 0}, {map.getWidth(), 0},
                {map.getWidth(), map.getHeight()}, {0, map.getHeight()}};
        for (int i = 0; i < corners.length; i++) {
            Point2D.Double p = camera.toScreen(corners[i][0], corners[i][1], base);
            if (i == 0) {
                rim.moveTo(p.x, p.y);
            } else {
                rim.lineTo(p.x, p.y);
            }
        }
        rim.closePath();
        g.setColor(new Color(255, 255, 255, 70));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(rim);
    }

    /** The name of a floor on a small label left of its left corner (3D view with several floors). */
    private void drawFloorName(Graphics2D g, Map map, int level, double base) {
        double[][] corners = {{0, 0}, {map.getWidth(), 0},
                {map.getWidth(), map.getHeight()}, {0, map.getHeight()}};
        Point2D.Double left = null;
        for (double[] corner : corners) {
            Point2D.Double p = camera.toScreen(corner[0], corner[1], base);
            if (left == null || p.x < left.x) {
                left = p;
            }
        }
        String name = level == 0 ? "Ground floor" : "Floor " + level;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(11, (int) (camera.getHalf() * 0.6))));
        FontMetrics metrics = g.getFontMetrics();
        int w = metrics.stringWidth(name) + 12;
        int h = metrics.getHeight() + 2;
        // Beside the corner, outside the floor, where it hides nothing.
        int x = (int) Math.max(4, left.x - w - 6);
        int y = (int) left.y - h / 2;
        g.setColor(new Color(0, 0, 0, 150));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 8, 8));
        g.setColor(new Color(0xf0ead6));
        g.drawString(name, x + 6, y + 1 + metrics.getAscent());
    }

    private void drawStanding(Graphics2D g, Standing item, double rise) {
        if (item.ladder() != null) {
            drawLadder(g, item.ladder(), rise);
        } else if (item.rock() != null) {
            paintRock(g, item.px(), item.py(), tileSize * 4 / 5,
                    scene.getCraters().contains(item.rock()));
        } else {
            drawFigure(g, item.figure(), item.px(), item.py(), item.facing());
        }
    }

    /**
     * Height between two floors of the 3D view, in tiles: enough for a
     * floor and its figures to fit under the next floor.
     */
    private static double floorRise(Map map) {
        double floorHeight = (map.getWidth() + map.getHeight()) * IsoCamera.TILT;
        return (floorHeight + FLOOR_CLEARANCE + SLAB_HEIGHT * IsoCamera.HEIGHT + 0.3)
                / IsoCamera.HEIGHT;
    }

    /** Draws a flat ground image on the map at a height, optionally clipped to a rectangle of the map. */
    private void drawGroundImage(Graphics2D g, BufferedImage ground, double height,
                                 Rectangle clip) {
        Graphics2D flat = (Graphics2D) g.create();
        flat.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        flat.translate(0, -height * IsoCamera.HEIGHT * camera.getHalf());
        AffineTransform transform = camera.groundTransform();
        transform.scale(1.0 / GROUND_PIXELS, 1.0 / GROUND_PIXELS);
        flat.transform(transform);
        if (clip != null) {
            flat.clipRect(clip.x * GROUND_PIXELS, clip.y * GROUND_PIXELS,
                    clip.width * GROUND_PIXELS, clip.height * GROUND_PIXELS);
        }
        flat.drawImage(ground, 0, 0, null);
        flat.dispose();
    }

    /** A ladder from stairs up to the floor above. */
    private void drawLadder(Graphics2D g, Tile tile, double rise) {
        double half = camera.getHalf();
        float rail = (float) Math.max(2, half / 8);
        double x = tile.getX() + 0.5;
        double y = tile.getY() + 0.5;
        Point2D.Double bottom = camera.toScreen(x, y, tile.getLevel() * rise);
        Point2D.Double top = camera.toScreen(x, y, (tile.getLevel() + 1) * rise - SLAB_HEIGHT);
        double w = half * 0.3;

        // A faint light around the ladder, then the two rails and the rungs.
        g.setColor(new Color(255, 214, 120, 45));
        g.fill(new Rectangle2D.Double(bottom.x - w * 1.6, top.y, w * 3.2, bottom.y - top.y));
        g.setColor(new Color(0x8b5a2b));
        g.setStroke(new BasicStroke(rail, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(bottom.x - w, bottom.y, top.x - w, top.y));
        g.draw(new Line2D.Double(bottom.x + w, bottom.y, top.x + w, top.y));
        g.setColor(new Color(0xc8935a));
        g.setStroke(new BasicStroke(rail * 0.8f));
        double gap = half * 0.6;
        for (double ry = bottom.y - gap / 2; ry > top.y; ry -= gap) {
            g.draw(new Line2D.Double(bottom.x - w, ry, bottom.x + w, ry));
        }
    }

    /** Draws a floor seen from above (terrain, stairs, SafeZones, ways home) into an image. */
    private BufferedImage paintGround(Map map, int level) {
        BufferedImage image = new BufferedImage(map.getWidth() * GROUND_PIXELS,
                map.getHeight() * GROUND_PIXELS, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        int savedTile = tileSize;
        int savedX = originX;
        int savedY = originY;
        int savedAlpha = zoneAlpha;
        tileSize = GROUND_PIXELS;
        originX = 0;
        originY = 0;
        zoneAlpha = ZONE_ALPHA_3D;
        flatGround = true;
        drawTerrain(g, map, level);
        if (level == 0) {
            drawZones(g, map);
        }
        drawRoutesHome(g, map, level);
        tileSize = savedTile;
        originX = savedX;
        originY = savedY;
        zoneAlpha = savedAlpha;
        flatGround = false;
        g.dispose();
        return image;
    }

    /** A SafeZone as a platform: its walls, then its ground lifted to the top. */
    private void drawRaisedZone(Graphics2D g, SafeZone zone, BufferedImage ground) {
        Color house = HouseColors.of(zone.getOwner());
        drawBox(g, zone.getLeft(), zone.getTop(), zone.getWidth(), zone.getHeight(),
                0, ZONE_HEIGHT, house.darker());

        drawGroundImage(g, ground, ZONE_HEIGHT, new Rectangle(zone.getLeft(),
                zone.getTop(), zone.getWidth(), zone.getHeight()));
    }

    /**
     * Draws the sides of a box that face the camera. The box covers the
     * rectangle (left, top, width, height) of the map, between the heights
     * bottom and top. The sides facing left and right get two shades.
     */
    private void drawBox(Graphics2D g, double left, double top, double width,
                         double height, double bottom, double topHeight, Color colour) {
        double right = left + width;
        double down = top + height;
        // Each side: its two corners and the direction it faces on the map.
        double[][] sides = {
                {left, top, right, top, 0, -1},
                {right, top, right, down, 1, 0},
                {right, down, left, down, 0, 1},
                {left, down, left, top, -1, 0},
        };
        AffineTransform ground = camera.groundTransform();
        for (double[] side : sides) {
            Point2D.Double normal = new Point2D.Double(side[4], side[5]);
            ground.deltaTransform(normal, normal);
            if (normal.y <= 0) {
                continue;
            }
            Point2D.Double a = camera.toScreen(side[0], side[1], topHeight);
            Point2D.Double b = camera.toScreen(side[2], side[3], topHeight);
            Point2D.Double c = camera.toScreen(side[2], side[3], bottom);
            Point2D.Double d = camera.toScreen(side[0], side[1], bottom);
            Path2D.Double face = new Path2D.Double();
            face.moveTo(a.x, a.y);
            face.lineTo(b.x, b.y);
            face.lineTo(c.x, c.y);
            face.lineTo(d.x, d.y);
            face.closePath();
            g.setColor(normal.x < 0 ? colour : colour.darker());
            g.fill(face);
            g.setColor(new Color(0, 0, 0, 90));
            g.setStroke(new BasicStroke(1f));
            g.draw(face);
        }
    }

    /** The height of the ground under a point of a floor, in tiles (3D view). */
    private double heightAt(Map map, double x, double y, double level) {
        double base = level * floorRise(map);
        int tx = (int) Math.floor(x);
        int ty = (int) Math.floor(y);
        if (level != 0 || tx < 0 || ty < 0 || tx >= map.getWidth() || ty >= map.getHeight()) {
            return base;
        }
        return map.getTile(tx, ty).isInSafeZone() ? ZONE_HEIGHT : 0;
    }

    /** The screen point of a map point on a floor, on the ground (platforms included). */
    private Point2D.Double groundPoint(double x, double y, double level) {
        Map map = scene.getSimulation().getMap();
        return camera.toScreen(x, y, heightAt(map, x, y, level));
    }

    /** The rocks and the characters, sorted from the back to the front (3D view). */
    private List<Standing> collectStanding(Map map, double rise) {
        List<Standing> items = new ArrayList<>();
        int rockSize = tileSize * 4 / 5;
        for (Tile tile : map.getAllTiles()) {
            if (tile.hasStairs() && tile.getStairs().getLevel() > tile.getLevel()) {
                double depth = camera.toScreen(tile.getX() + 0.5, tile.getY() + 0.5, 0).y;
                items.add(new Standing(tile.getLevel(), depth, null, null, tile, 0, 0, null));
            }
            if (tile.hasObstacle() && !scene.getHiddenObstacles().contains(tile)) {
                Point2D.Double feet = camera.toScreen(tile.getX() + 0.5, tile.getY() + 0.5,
                        tile.getLevel() * rise);
                double depth = camera.toScreen(tile.getX() + 0.5, tile.getY() + 0.5, 0).y;
                items.add(new Standing(tile.getLevel(), depth, null, tile, null,
                        (int) Math.round(feet.x - rockSize / 2.0),
                        (int) Math.round(feet.y - rockSize * 0.8), null));
            }
        }
        for (Figure figure : collectFigures(map)) {
            double tx;
            double ty;
            double level;
            Facing facing;
            if (figure.view() == null) {
                tx = figure.being().getTile().getX();
                ty = figure.being().getTile().getY();
                level = figure.being().getTile().getLevel();
                facing = Facing.DOWN;
            } else {
                tx = figure.view().getX();
                ty = figure.view().getY();
                level = figure.view().getLevel();
                facing = camera.onScreen(figure.view().getFacing());
            }
            Point2D.Double feet = groundPoint(tx + 0.5, ty + 0.5, level);
            double depth = camera.toScreen(tx + 0.5, ty + 0.5, 0).y;
            items.add(new Standing(level, depth + 0.01, figure, null, null,
                    (int) Math.round(feet.x - tileSize / 2.0),
                    (int) Math.round(feet.y - tileSize * 0.86), facing));
        }
        items.sort(Comparator.comparingDouble(Standing::depth));
        return items;
    }

    // ------------------------------------------------------------------
    // Tooltip
    // ------------------------------------------------------------------

    @Override
    public String getToolTipText(MouseEvent event) {
        // The nearest figure whose picture is under the mouse.
        int above = threeD ? tileSize / 3 : 0;
        for (int i = lastStanding.size() - 1; i >= 0; i--) {
            Standing standing = lastStanding.get(i);
            if (standing.figure() != null
                    && event.getX() >= standing.px() + tileSize / 5
                    && event.getX() <= standing.px() + tileSize * 4 / 5
                    && event.getY() >= standing.py() - above
                    && event.getY() <= standing.py() + tileSize) {
                return standing.figure().being().describe();
            }
        }
        return null;
    }
}
