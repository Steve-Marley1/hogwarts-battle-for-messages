package hogwarts.gui;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * The legend under the map: Master, student, petrified student, rock,
 * SafeZone and the way home of a tired student. The items for the bonus
 * (meteorite crater, virus, stairs) only show when they can be seen in the
 * current game. The items wrap onto a second line in a narrow window.
 */
final class LegendPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int ICON = 18;
    private static final int ROW_HEIGHT = 26;
    private static final int MARGIN = 8;
    private static final int GAP = 16;

    /** Draws the icon of an item with its top left corner at (x, y). */
    private interface IconPainter {
        void paint(Graphics2D g, int x, int y);
    }

    /** One entry of the legend, with the width of its icon. */
    private record Item(String label, int iconWidth, IconPainter painter) {
    }

    private final transient Sprites sprites;
    private boolean showCrater;
    private boolean showVirus;
    private boolean showStairs;
    private int rows = 1;

    LegendPanel(Sprites sprites) {
        this.sprites = sprites;
        setPreferredSize(new Dimension(300, ROW_HEIGHT + 6));
        setMinimumSize(new Dimension(100, ROW_HEIGHT + 6));
    }

    /** Chooses the bonus items to show for the current game. */
    void update(Scene scene) {
        showCrater = !scene.getCraters().isEmpty();
        showVirus = scene.isVirusSeen();
        showStairs = scene.getSimulation().getMap().getLevels() > 1;
        repaint();
    }

    private List<Item> items() {
        List<Item> items = new ArrayList<>();
        items.add(new Item("Master", ICON, (g, x, y) ->
                MapPanel.paintBadge(g, "M", new Color(0x222222), Color.WHITE, Color.GRAY, x, y, ICON)));
        items.add(new Item("Student", ICON, (g, x, y) ->
                MapPanel.paintBadge(g, "I", new Color(0x1f4e9c), Color.WHITE, Color.WHITE, x, y, ICON)));
        items.add(new Item("Petrified", ICON, (g, x, y) ->
                MapPanel.paintBadge(g, "X", new Color(0x4a4a4a), Color.WHITE, Color.WHITE, x, y, ICON)));
        items.add(new Item("Rock", ICON, this::paintRock));
        items.add(new Item("SafeZone (house colour)", ICON, (g, x, y) -> {
            g.setColor(new Color(0x1f4e9c));
            g.fillRect(x, y, ICON, ICON);
            g.setColor(new Color(255, 255, 255, 120));
            g.fillRect(x + 3, y + 3, ICON - 6, ICON - 6);
        }));
        items.add(new Item("Way home (tired)", ICON + 8, (g, x, y) -> {
            g.setColor(new Color(0x1f4e9c));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{5f, 4f}, 0f));
            g.drawLine(x, y + ICON / 2, x + ICON + 8, y + ICON / 2);
        }));
        items.add(new Item("Blocked route", ICON, (g, x, y) -> {
            g.setColor(new Color(0xd93025));
            g.setStroke(new BasicStroke(2.5f));
            g.drawLine(x + 3, y + 3, x + ICON - 3, y + ICON - 3);
            g.drawLine(x + 3, y + ICON - 3, x + ICON - 3, y + 3);
        }));
        if (showCrater) {
            items.add(new Item("Meteorite crater", ICON, (g, x, y) ->
                    MapPanel.paintCrater(g, x, y, ICON)));
        }
        if (showVirus) {
            items.add(new Item("Virus", ICON, (g, x, y) -> {
                g.setColor(new Color(92, 214, 92, 190));
                g.fill(new Ellipse2D.Double(x, y, ICON, ICON));
                g.setColor(new Color(30, 122, 30));
                for (int i = 0; i < 5; i++) {
                    double angle = i * 2 * Math.PI / 5;
                    g.fill(new Ellipse2D.Double(x + ICON / 2.0 + Math.cos(angle) * 5 - 1.5,
                            y + ICON / 2.0 + Math.sin(angle) * 5 - 1.5, 3, 3));
                }
            }));
        }
        if (showStairs) {
            items.add(new Item("Stairs (same letter at both ends)", ICON, (g, x, y) ->
                    MapPanel.paintStairs(g, x, y, ICON, true, "A")));
        }
        return items;
    }

    private void paintRock(Graphics2D g, int x, int y) {
        BufferedImage rock = sprites.rock();
        if (rock != null) {
            g.drawImage(rock, x, y, ICON, ICON * rock.getHeight() / rock.getWidth(), null);
        } else {
            g.setColor(Color.GRAY);
            g.fillOval(x, y, ICON, ICON);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        FontMetrics metrics = g.getFontMetrics();

        int x = MARGIN;
        int row = 0;
        for (Item item : items()) {
            int width = item.iconWidth() + 4 + metrics.stringWidth(item.label());
            if (x > MARGIN && x + width > getWidth() - MARGIN) {
                x = MARGIN;
                row++;
            }
            int y = 3 + row * ROW_HEIGHT + (ROW_HEIGHT - ICON) / 2;
            Graphics2D icon = (Graphics2D) g.create();
            item.painter().paint(icon, x, y);
            icon.dispose();
            g.setColor(Color.DARK_GRAY);
            g.drawString(item.label(), x + item.iconWidth() + 4,
                    y + (ICON + metrics.getAscent() - metrics.getDescent()) / 2);
            x += width + GAP;
        }
        g.dispose();

        // Ask for more height when the items wrap onto another line.
        if (row + 1 != rows) {
            rows = row + 1;
            setPreferredSize(new Dimension(300, rows * ROW_HEIGHT + 6));
            SwingUtilities.invokeLater(this::revalidate);
        }
    }
}
