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
 * them side by side and the 3D view stacks them, with ladders between the
 * stairs.</p>
 *
 * <p>The tile size is computed from the panel size, so the map always
 * fills the available space.</p>
 */
final class MapPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int PADDING = 6;

    /** Extra height above the map, in tiles, for the hats of the Masters. */
    private static final double TOP_ROOM = 0.4;
    private static final Color BACKGROUND = new Color(0x20252b);

    /** Pixels per tile of the ground image drawn in the 3D view. */
    private static final int GROUND_PIXELS = 48;
    /** Height of the SafeZone platforms in the 3D view, in tiles. */
    private static final double ZONE_HEIGHT = 0.22;
    /** Thickness of the map slab in the 3D view, in tiles. */
    private static final double SLAB_HEIGHT = 0.4;
    /** Space between two floors side by side in the 2D view, in tiles. */
    private static final double FLOOR_GAP = 0.6;
    /** Space above the floors of the 2D view for their names, in tiles. */
    private static final double LABEL_ROOM = 0.45;
    /** Room for the figures above a floor of the 3D view, in half diamond widths. */
    private static final double FIGURE_ROOM = 2.6;

    /** One thing standing on the map; the view is null for a Master. */
    private record Figure(LivingBeing being, BeingView view, double y) {
    }

    /** Something drawn upright, with its floor and its depth in the 3D view. */
    private record Standing(double level, double depth, Figure figure, Tile rock,
                            Tile ladder, int px, int py, Facing facing) {
    }

    private final transient Sprites sprites;
    private transient Scene scene;

    // Layout of the last paint, also used to find the tile under the mouse.
    private int tileSize = 1;
    private int originX;
    private int originY;
    /** Horizontal distance between two floors in the 2D view, in pixels. */
    private int levelStride;

    private final transient IsoCamera camera = new IsoCamera();
    private boolean threeD = true;
    private transient List<Standing> lastStanding = List.of();

    MapPanel(Sprites sprites, Scene scene) {
        this.sprites = sprites;
        this.scene = scene;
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

        Map map = scene.getSimulation().getMap();
        if (threeD) {
            paint3D(g, map);
            g.dispose();
            return;
        }
        // The floors stand side by side. The figures stand taller than a
        // tile: keep room above the top row (and for the names of the floors).
        int levels = map.getLevels();
        double across = map.getWidth() * levels + FLOOR_GAP * (levels - 1);
        double labels = levels > 1 ? LABEL_ROOM : 0;
        tileSize = Math.max(8, (int) Math.min(
                (getWidth() - 2 * PADDING) / across,
                (getHeight() - 2 * PADDING) / (map.getHeight() + TOP_ROOM + labels)));
        levelStride = (int) Math.round((map.getWidth() + FLOOR_GAP) * tileSize);
        originX = (getWidth() - (int) Math.round(across * tileSize)) / 2;
        originY = (getHeight() - tileSize * map.getHeight()) / 2
                + (int) (tileSize * (TOP_ROOM + labels) / 2);

        for (int z = 0; z < levels; z++) {
            drawTerrain(g, map, z);
        }
        drawZones(g, map);
        for (int z = 0; z < levels; z++) {
            drawObstacles(g, map, z);
        }
        drawRoutesHome(g, map, -1);
        if (levels > 1) {
            drawFloorNames(g, levels);
        }
        drawFigures(g, map);
        drawEffects(g);
        g.dispose();
    }

    /** The screen x of a map x on a floor, in the 2D view. */
    private int screenX(double x, double level) {
        return originX + (int) Math.round(x * tileSize)
                + (int) Math.round(level) * levelStride;
    }

    /** The screen y of a map y, in the 2D view. */
    private int screenY(double y) {
        return originY + (int) Math.round(y * tileSize);
    }

    private void drawTerrain(Graphics2D g, Map map, int level) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                int px = screenX(x, level);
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
                            tile.getStairs().getLevel() > tile.getLevel());
                }
            }
        }

        int left = screenX(0, level);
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

    /** Wooden steps with an arrow: up to the floor above, or down. */
    private static void paintStairs(Graphics2D g, int px, int py, int size, boolean up) {
        int inset = size / 8;
        int w = size - 2 * inset;
        g.setColor(new Color(0x7a4f2a));
        g.fillRect(px + inset, py + inset, w, w);
        g.setColor(new Color(0xc8935a));
        int steps = 4;
        for (int i = 0; i < steps; i++) {
            int sy = py + inset + i * w / steps;
            int sx = up ? px + inset + i * w / (2 * steps) : px + inset + (steps - 1 - i) * w / (2 * steps);
            g.fillRect(sx, sy + 1, w - (sx - px - inset), w / steps - 2);
        }
        g.setColor(new Color(0x3b2412));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(px + inset, py + inset, w, w);

        // The arrow.
        int cx = px + size / 2;
        int cy = py + size / 2;
        int a = Math.max(4, size / 5);
        int[] xs = {cx - a, cx + a, cx};
        int[] ys = up ? new int[]{cy + a / 2, cy + a / 2, cy - a}
                : new int[]{cy - a / 2, cy - a / 2, cy + a};
        g.setColor(Color.WHITE);
        g.fillPolygon(xs, ys, 3);
        g.setColor(new Color(0x3b2412));
        g.drawPolygon(xs, ys, 3);
    }

    /** The names of the floors, above them (2D view). */
    private void drawFloorNames(Graphics2D g, int levels) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(11, tileSize / 3)));
        FontMetrics metrics = g.getFontMetrics();
        for (int z = 0; z < levels; z++) {
            String name = floorName(z);
            g.setColor(new Color(0xe8e2d0));
            g.drawString(name, screenX(0, z),
                    screenY(0) - (int) (tileSize * TOP_ROOM) - metrics.getDescent());
        }
    }

    private static String floorName(int level) {
        return level == 0 ? "Ground floor" : "Floor " + level;
    }

    private void drawZones(Graphics2D g, Map map) {
        float border = Math.max(3f, tileSize / 16f);
        for (SafeZone zone : map.getSafeZones()) {
            Color colour = HouseColors.of(zone.getOwner());
            int x = screenX(zone.getLeft(), 0);
            int y = screenY(zone.getTop());
            int w = zone.getWidth() * tileSize;
            int h = zone.getHeight() * tileSize;

            g.setColor(new Color(colour.getRed(), colour.getGreen(),
                    colour.getBlue(), 85));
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
                    paintRock(g, screenX(x, level), screenY(y), tileSize);
                }
            }
        }
    }

    /**
     * Bonus: for each tired student, a dashed line in the colour of its
     * house shows the whole way home chosen by the homing strategy. It ends
     * with a dot in the SafeZone, or with a red cross where the route is
     * blocked (this happens with the direct line, not with the shortest path).
     * A route that takes stairs is drawn in one piece per floor.
     *
     * @param onlyLevel the floor to draw, or -1 for every floor
     */
    private void drawRoutesHome(Graphics2D g, Map map, int onlyLevel) {
        if (!scene.isShowingRoutes()) {
            return;
        }
        float width = Math.max(2.5f, tileSize / 14f);
        for (BeingView view : scene.getViews()) {
            LivingBeing being = view.getBeing();
            if (being.getState() != AgentState.GOING_HOME) {
                continue;
            }
            List<Tile> route = being.previewRouteHome(map);
            if (route.isEmpty()) {
                continue;
            }
            // One piece per floor.
            int start = 0;
            for (int i = 1; i <= route.size(); i++) {
                if (i < route.size() && route.get(i).getLevel() == route.get(start).getLevel()) {
                    continue;
                }
                int level = route.get(start).getLevel();
                if ((onlyLevel < 0 || onlyLevel == level) && i - start > 1) {
                    int[] xs = new int[i - start];
                    int[] ys = new int[i - start];
                    for (int k = start; k < i; k++) {
                        xs[k - start] = screenX(route.get(k).getX(), level) + tileSize / 2;
                        ys[k - start] = screenY(route.get(k).getY()) + tileSize / 2;
                    }
                    g.setStroke(new BasicStroke(width + 2.5f, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g.setColor(new Color(0, 0, 0, 120));
                    g.drawPolyline(xs, ys, xs.length);
                    g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND, 1f,
                            new float[]{width * 2.5f, width * 2f}, 0f));
                    g.setColor(HouseColors.of(being.getHouse()));
                    g.drawPolyline(xs, ys, xs.length);
                }
                start = i;
            }

            Tile end = route.get(route.size() - 1);
            if (onlyLevel >= 0 && onlyLevel != end.getLevel()) {
                continue;
            }
            int ex = screenX(end.getX(), end.getLevel()) + tileSize / 2;
            int ey = screenY(end.getY()) + tileSize / 2;
            int r = Math.max(5, tileSize / 8);
            if (map.getSafeZone(being.getHouse()).contains(end)) {
                g.setColor(HouseColors.of(being.getHouse()));
                g.fill(new Ellipse2D.Double(ex - r, ey - r, 2 * r, 2 * r));
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new Ellipse2D.Double(ex - r, ey - r, 2 * r, 2 * r));
            } else {
                g.setColor(new Color(0xd93025));
                g.setStroke(new BasicStroke(width + 1f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.drawLine(ex - r, ey - r, ex + r, ey + r);
                g.drawLine(ex - r, ey + r, ex + r, ey - r);
            }
        }
    }

    /** Draws the rock sprite (or a grey blob) inside a square of the given size. */
    private void paintRock(Graphics2D g, int px, int py, int size) {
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

    private void drawFigures(Graphics2D g, Map map) {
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
            Facing facing = figure.view() == null ? Facing.DOWN : figure.view().getFacing();
            int px = screenX(tx, level);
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

    private void drawEffects(Graphics2D g) {
        for (Effect effect : new ArrayList<>(scene.getEffects())) {
            double progress = effect.getProgress();
            int x;
            int y;
            if (!threeD) {
                x = screenX(effect.getX(), effect.getLevel());
                y = screenY(effect.getY());
            } else if (effect.getKind() == Effect.Kind.METEOR) {
                // In 3D the meteorite falls straight from the sky.
                Point2D.Double target = groundPoint(effect.getTargetX(), effect.getTargetY(),
                        effect.getLevel());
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

        List<Standing> standing = collectStanding(map, rise);
        Color earth = new Color(0x6b4a2b);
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
        drawEffects(g);
    }

    private void drawStanding(Graphics2D g, Standing item, double rise) {
        if (item.ladder() != null) {
            drawLadder(g, item.ladder(), rise);
        } else if (item.rock() != null) {
            paintRock(g, item.px(), item.py(), tileSize * 4 / 5);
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
        return (floorHeight + FIGURE_ROOM + SLAB_HEIGHT * IsoCamera.HEIGHT + 0.3)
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
        int savedStride = levelStride;
        tileSize = GROUND_PIXELS;
        originX = 0;
        originY = 0;
        levelStride = 0;
        drawTerrain(g, map, level);
        if (level == 0) {
            drawZones(g, map);
        }
        drawRoutesHome(g, map, level);
        tileSize = savedTile;
        originX = savedX;
        originY = savedY;
        levelStride = savedStride;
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
