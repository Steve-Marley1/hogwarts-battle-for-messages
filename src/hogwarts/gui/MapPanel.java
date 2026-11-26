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
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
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
 * <p>The tile size is computed from the panel size, so the map always
 * fills the available space with square tiles.</p>
 */
final class MapPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int PADDING = 6;

    /** Extra height above the map, in tiles, for the hats of the Masters. */
    private static final double TOP_ROOM = 0.4;
    private static final Color BACKGROUND = new Color(0x20252b);

    /** One thing standing on the map; the view is null for a Master. */
    private record Figure(LivingBeing being, BeingView view, double y) {
    }

    private final transient Sprites sprites;
    private transient Scene scene;

    // Layout of the last paint, also used to find the tile under the mouse.
    private int tileSize = 1;
    private int originX;
    private int originY;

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
        // The figures stand taller than a tile: keep room above the top row.
        tileSize = Math.max(8, (int) Math.min(
                (getWidth() - 2 * PADDING) / (double) map.getWidth(),
                (getHeight() - 2 * PADDING) / (map.getHeight() + TOP_ROOM)));
        originX = (getWidth() - tileSize * map.getWidth()) / 2;
        originY = (getHeight() - tileSize * map.getHeight()) / 2
                + (int) (tileSize * TOP_ROOM / 2);

        drawTerrain(g, map);
        drawZones(g, map);
        drawObstacles(g, map);
        drawRoutesHome(g, map);
        drawFigures(g, map);
        drawEffects(g);
        g.dispose();
    }

    private void drawTerrain(Graphics2D g, Map map) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                int px = originX + x * tileSize;
                int py = originY + y * tileSize;
                boolean inZone = map.getTile(x, y).isInSafeZone();
                BufferedImage image = inZone ? sprites.stone() : sprites.grass();
                if (image != null) {
                    g.drawImage(image, px, py, tileSize, tileSize, null);
                } else {
                    g.setColor(inZone ? new Color(0x8a8078) : new Color(0x3b8a3b));
                    g.fillRect(px, py, tileSize, tileSize);
                }
            }
        }

        g.setColor(new Color(0, 0, 0, 40));
        g.setStroke(new BasicStroke(1f));
        for (int x = 0; x <= map.getWidth(); x++) {
            g.drawLine(originX + x * tileSize, originY,
                    originX + x * tileSize, originY + map.getHeight() * tileSize);
        }
        for (int y = 0; y <= map.getHeight(); y++) {
            g.drawLine(originX, originY + y * tileSize,
                    originX + map.getWidth() * tileSize, originY + y * tileSize);
        }
    }

    private void drawZones(Graphics2D g, Map map) {
        float border = Math.max(3f, tileSize / 16f);
        for (SafeZone zone : map.getSafeZones()) {
            Color colour = HouseColors.of(zone.getOwner());
            int x = originX + zone.getLeft() * tileSize;
            int y = originY + zone.getTop() * tileSize;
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

    private void drawObstacles(Graphics2D g, Map map) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Tile tile = map.getTile(x, y);
                if (tile.hasObstacle() && !scene.getHiddenObstacles().contains(tile)) {
                    paintRock(g, originX + x * tileSize,
                            originY + y * tileSize, tileSize);
                }
            }
        }
    }

    /**
     * Bonus: for each tired student, a dashed line in the colour of its
     * house shows the whole way home chosen by the homing strategy. It ends
     * with a dot in the SafeZone, or with a red cross where the route is
     * blocked (this happens with the direct line, not with the shortest path).
     */
    private void drawRoutesHome(Graphics2D g, Map map) {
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
            int[] xs = new int[route.size()];
            int[] ys = new int[route.size()];
            for (int i = 0; i < route.size(); i++) {
                xs[i] = originX + route.get(i).getX() * tileSize + tileSize / 2;
                ys[i] = originY + route.get(i).getY() * tileSize + tileSize / 2;
            }
            if (xs.length > 1) {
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

            int last = xs.length - 1;
            int r = Math.max(5, tileSize / 8);
            if (map.getSafeZone(being.getHouse()).contains(route.get(last))) {
                g.setColor(HouseColors.of(being.getHouse()));
                g.fill(new Ellipse2D.Double(xs[last] - r, ys[last] - r, 2 * r, 2 * r));
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.5f));
                g.draw(new Ellipse2D.Double(xs[last] - r, ys[last] - r, 2 * r, 2 * r));
            } else {
                g.setColor(new Color(0xd93025));
                g.setStroke(new BasicStroke(width + 1f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.drawLine(xs[last] - r, ys[last] - r, xs[last] + r, ys[last] + r);
                g.drawLine(xs[last] - r, ys[last] + r, xs[last] + r, ys[last] - r);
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
        for (Figure figure : collectFigures(map)) {
            if (figure.view() == null) {
                Tile tile = figure.being().getTile();
                drawFigure(g, figure, tile.getX(), tile.getY());
            } else {
                drawFigure(g, figure, figure.view().getX(), figure.view().getY());
            }
        }
    }

    private void drawFigure(Graphics2D g, Figure figure, double tx, double ty) {
        LivingBeing being = figure.being();
        BeingView view = figure.view();
        boolean master = view == null;
        boolean petrified = !master && view.isPetrified();
        Color house = HouseColors.of(being.getHouse());

        int px = originX + (int) Math.round(tx * tileSize);
        int py = originY + (int) Math.round(ty * tileSize);

        // Shadow
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(px + tileSize * 0.2, py + tileSize * 0.72,
                tileSize * 0.6, tileSize * 0.16));

        BufferedImage image = petrified ? sprites.statue(being.getHouse())
                : currentFrame(being, view);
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

    private BufferedImage currentFrame(LivingBeing being, BeingView view) {
        boolean master = view == null;
        if (master) {
            BufferedImage[] frames = sprites.frames(being.getHouse(), true,
                    Sprites.Clip.WALK_DOWN);
            return frames == null ? null : frames[0];
        }

        Sprites.Clip clip = switch (view.getPose()) {
            case CAST -> Sprites.Clip.CAST;
            case HURT -> Sprites.Clip.HURT;
            default -> Sprites.Clip.walk(view.getFacing());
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
            int x = originX + (int) Math.round(effect.getX() * tileSize);
            int y = originY + (int) Math.round(effect.getY() * tileSize);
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
    // Tooltip
    // ------------------------------------------------------------------

    @Override
    public String getToolTipText(MouseEvent event) {
        int tx = Math.floorDiv(event.getX() - originX, tileSize);
        int ty = Math.floorDiv(event.getY() - originY, tileSize);
        for (Figure figure : collectFigures(scene.getSimulation().getMap())) {
            LivingBeing being = figure.being();
            Tile tile = being.getTile();
            int fx = figure.view() == null ? tile.getX()
                    : (int) Math.round(figure.view().getX());
            int fy = figure.view() == null ? tile.getY()
                    : (int) Math.round(figure.view().getY());
            if (fx == tx && fy == ty) {
                return being.describe();
            }
        }
        return null;
    }
}
