package hogwarts.gui;

import hogwarts.simulation.Simulation;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.util.List;

/**
 * The main window: map and legend on the left, console log on the right,
 * controls on top and the status line at the bottom.
 */
public final class GameWindow extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String TITLE = "Hogwarts: The Battle for the Messages";

    private GameWindow(Sprites sprites) {
        super(TITLE);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        LogPanel logPanel = new LogPanel();
        ConsoleCapture.install(logPanel::append);

        // The first game is created with the default settings.
        Simulation first = new Simulation(10, 10, 3, 100, Simulation.DEFAULT_MESSAGES);
        Scene scene = new Scene(first);
        MapPanel mapPanel = new MapPanel(sprites, scene);
        StatusPanel statusPanel = new StatusPanel();

        GameController controller =
                new GameController(this, mapPanel, statusPanel, logPanel);
        ControlPanel controlPanel = new ControlPanel(controller);
        controller.setControlPanel(controlPanel);

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Map"));
        left.add(mapPanel, BorderLayout.CENTER);
        left.add(new LegendPanel(sprites), BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, logPanel);
        split.setResizeWeight(0.6);
        split.setContinuousLayout(true);

        add(controlPanel, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(statusPanel, BorderLayout.SOUTH);

        setSize(1300, 840);
        setLocationRelativeTo(null);
        setVisible(true);
        split.setDividerLocation(0.6);

        // Show the first game exactly like a click on "New game".
        controller.onNewGame();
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
