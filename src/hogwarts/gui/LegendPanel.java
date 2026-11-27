package hogwarts.gui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * A one-line legend under the map: Master, student, petrified student,
 * obstacle, SafeZone and the way home of a tired student.
 */
final class LegendPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int ICON = 18;

    private final transient Sprites sprites;

    LegendPanel(Sprites sprites) {
        this.sprites = sprites;
        setPreferredSize(new Dimension(300, 30));
        setMinimumSize(new Dimension(100, 30));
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
        int y = (getHeight() - ICON) / 2;
        int x = 8;

        MapPanel.paintBadge(g, "M", new Color(0x222222), Color.WHITE, Color.GRAY, x, y, ICON);
        x = text(g, "Master", x + ICON + 4, y);

        MapPanel.paintBadge(g, "I", new Color(0x1f4e9c), Color.WHITE, Color.WHITE, x, y, ICON);
        x = text(g, "Student", x + ICON + 4, y);

        MapPanel.paintBadge(g, "X", new Color(0x4a4a4a), Color.WHITE, Color.WHITE, x, y, ICON);
        x = text(g, "Petrified", x + ICON + 4, y);

        BufferedImage rock = sprites.rock();
        if (rock != null) {
            g.drawImage(rock, x, y, ICON, ICON * rock.getHeight() / rock.getWidth(), null);
        } else {
            g.setColor(Color.GRAY);
            g.fillOval(x, y, ICON, ICON);
        }
        x = text(g, "Rock", x + ICON + 4, y);

        g.setColor(new Color(0x1f4e9c));
        g.fillRect(x, y, ICON, ICON);
        g.setColor(new Color(255, 255, 255, 120));
        g.fillRect(x + 3, y + 3, ICON - 6, ICON - 6);
        x = text(g, "SafeZone (house colour)", x + ICON + 4, y);

        g.setColor(new Color(0x1f4e9c));
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{6f, 4f}, 0f));
        g.drawLine(x, y + ICON / 2, x + ICON + 8, y + ICON / 2);
        x = text(g, "Way home (tired)", x + ICON + 12, y);

        g.setColor(new Color(0xd93025));
        g.setStroke(new BasicStroke(2.5f));
        g.drawLine(x + 3, y + 3, x + ICON - 3, y + ICON - 3);
        g.drawLine(x + 3, y + ICON - 3, x + ICON - 3, y + 3);
        text(g, "Route blocked", x + ICON + 4, y);
        g.dispose();
    }

    /** Draws a label and returns the x position of the next item. */
    private int text(Graphics2D g, String label, int x, int y) {
        g.setColor(Color.DARK_GRAY);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(label, x, y + (ICON + metrics.getAscent() - metrics.getDescent()) / 2);
        return x + metrics.stringWidth(label) + 14;
    }
}
