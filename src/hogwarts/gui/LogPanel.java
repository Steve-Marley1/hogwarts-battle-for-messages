package hogwarts.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * Shows the console text. {@link ConsoleCapture} feeds it, so the window
 * displays exactly what the console version prints. The text is trimmed to
 * the last part when it gets too long.
 */
final class LogPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int MAX_CHARS = 200_000;
    private static final int KEEP_CHARS = 150_000;

    private final JTextArea area = new JTextArea();
    private final JCheckBox showMap = new JCheckBox("Show ASCII map in log", true);

    LogPanel() {
        super(new BorderLayout());
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setLineWrap(false);

        JButton clear = new JButton("Clear");
        clear.addActionListener(event -> area.setText(""));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        bar.add(clear);
        bar.add(showMap);

        setBorder(BorderFactory.createTitledBorder("Console log"));
        add(new JScrollPane(area), BorderLayout.CENTER);
        add(bar, BorderLayout.SOUTH);
        setMinimumSize(new Dimension(200, 200));
        setPreferredSize(new Dimension(520, 640));
    }

    /**
     * Adds text to the log. May be called from any thread.
     */
    void append(String text) {
        SwingUtilities.invokeLater(() -> appendNow(text, false));
    }

    /**
     * Adds a line that stands out (for example the winner). May be called
     * from any thread.
     */
    void appendHighlighted(String text) {
        SwingUtilities.invokeLater(() -> appendNow(text + "\n", true));
    }

    /** Empties the log. May be called from any thread. */
    void clear() {
        SwingUtilities.invokeLater(() -> area.setText(""));
    }

    private void appendNow(String text, boolean highlight) {
        if (!showMap.isSelected() && isMapLine(text)) {
            return;
        }
        int start = area.getDocument().getLength();
        area.append(text);

        if (highlight) {
            try {
                area.getHighlighter().addHighlight(start,
                        area.getDocument().getLength(),
                        new DefaultHighlighter.DefaultHighlightPainter(
                                new Color(0xffe066)));
            } catch (BadLocationException e) {
                // The text was just added: cannot happen.
            }
        }

        trim();
        area.setCaretPosition(area.getDocument().getLength());
    }

    private void trim() {
        int length = area.getDocument().getLength();
        if (length <= MAX_CHARS) {
            return;
        }
        try {
            int cut = length - KEEP_CHARS;
            int lineEnd = area.getLineEndOffset(area.getLineOfOffset(cut));
            area.getDocument().remove(0, lineEnd);
        } catch (BadLocationException e) {
            area.setText("");
        }
    }

    /** True for the lines of the ASCII map frame and its legend. */
    private boolean isMapLine(String line) {
        String text = line.stripTrailing();
        boolean frame = text.startsWith("+-") && text.endsWith("-+");
        boolean row = text.startsWith("| ") && text.endsWith(" |");
        return frame || row || text.startsWith("G H R S = Masters");
    }
}
