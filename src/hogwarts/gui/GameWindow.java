package hogwarts.gui;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.util.List;

/**
 * The main window: map, floor tabs and legend on the left, console log on
 * the right, controls on top and the status bar at the bottom.
 */
public final class GameWindow extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String TITLE = "Hogwarts: The Battle for the Messages";

    private GameWindow(Sprites sprites) {
        super(TITLE);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        LogPanel logPanel = new LogPanel();
        ConsoleCapture.install(logPanel::append);

        // The map has no game yet: the controller creates the first one.
        MapPanel mapPanel = new MapPanel(sprites);
        StatusPanel statusPanel = new StatusPanel();

        GameController controller =
                new GameController(this, mapPanel, statusPanel, logPanel);
        ControlPanel controlPanel = new ControlPanel(controller);
        FloorTabs floorTabs = new FloorTabs(mapPanel::setShownLevel);
        LegendPanel legend = new LegendPanel(sprites);
        controller.attach(controlPanel, floorTabs, legend);

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Map"));
        left.add(floorTabs, BorderLayout.NORTH);
        left.add(mapPanel, BorderLayout.CENTER);
        left.add(legend, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, logPanel);
        split.setResizeWeight(0.6);
        split.setContinuousLayout(true);

        add(controlPanel, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(statusPanel, BorderLayout.SOUTH);

        // The first game is built exactly like a click on "New game", with the default settings.
        controller.onNewGame();

        setSize(1300, 840);
        setLocationRelativeTo(null);
        setVisible(true);
        split.setDividerLocation(0.6);
    }

    /**
     * Creates and shows the window. Call it on the event dispatch thread.
     */
    public static void open() {
        Sprites sprites = Sprites.load();
        new GameWindow(sprites);
        reportMissing(sprites.getMissing());
    }

    private static void reportMissing(List<String> missing) {
        if (missing.isEmpty()) {
            return;
        }
        String message = "Could not load this art file:\n" + missing.get(0)
                + (missing.size() > 1
                ? "\n(and " + (missing.size() - 1) + " more)" : "")
                + "\n\nRun the program from the project root so that the assets folder is found.\n"
                + "Coloured circles and flat colours are used instead.";
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                message, "Missing art", JOptionPane.WARNING_MESSAGE));
    }
}
