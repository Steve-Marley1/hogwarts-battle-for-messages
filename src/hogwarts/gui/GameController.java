package hogwarts.gui;

import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.Simulation;
import hogwarts.simulation.SimulationResults;
import hogwarts.utils.RandomGenerator;

import javax.swing.JOptionPane;
import javax.swing.Timer;
import java.awt.Component;
import java.util.List;

/**
 * Connects the simulation to the panels: creates games, runs steps, drives
 * the animation timer and shows the result. Everything here runs on the
 * event dispatch thread.
 */
final class GameController implements ControlPanel.Listener {

    private static final int FRAME_MS = 16;
    private static final int MAP_SIZE = 10;

    private final Component parent;
    private final MapPanel mapPanel;
    private final StatusPanel statusPanel;
    private final LogPanel logPanel;
    private final Timer timer = new Timer(FRAME_MS, event -> tick());

    private ControlPanel controlPanel;
    private FloorTabs floorTabs;
    private LegendPanel legend;
    private Simulation simulation;
    private Scene scene;
    private StepAnimator animator;
    private long lastTickNanos;
    private boolean animating;
    private boolean playing;
    private boolean finished;

    GameController(Component parent, MapPanel mapPanel, StatusPanel statusPanel,
                   LogPanel logPanel) {
        this.parent = parent;
        this.mapPanel = mapPanel;
        this.statusPanel = statusPanel;
        this.logPanel = logPanel;
    }

    /**
     * Gives the controller the panels that need the controller first, and
     * shows the view chosen in the control panel (2D by default).
     */
    void attach(ControlPanel controlPanel, FloorTabs floorTabs, LegendPanel legend) {
        this.controlPanel = controlPanel;
        this.floorTabs = floorTabs;
        this.legend = legend;
        mapPanel.setThreeD(controlPanel.isThreeD());
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    @Override
    public void onNewGame() {
        Long seed = readSeed();
        if (seed == null && !controlPanel.getSeedText().isEmpty()) {
            return;
        }
        timer.stop();
        animating = false;
        playing = false;
        finished = false;

        // A blank seed means a really random game, even after a seeded one.
        if (seed != null) {
            RandomGenerator.setSeed(seed);
        } else {
            RandomGenerator.setRandomSeed();
        }

        Simulation game;
        try {
            game = new Simulation(MAP_SIZE, MAP_SIZE,
                    controlPanel.getFloors(),
                    controlPanel.getStudentsPerHouse(),
                    controlPanel.getMaxSteps(),
                    Simulation.DEFAULT_MESSAGES);
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(),
                    "Invalid settings", JOptionPane.ERROR_MESSAGE);
            return;
        }

        game.setHomingStrategy(controlPanel.getHomingStrategy());
        game.setRandomEventsEnabled(controlPanel.isRandomEventsEnabled());

        logPanel.clear();
        simulation = game;
        simulation.displayIntroduction();
        simulation.displayInitialState();

        scene = new Scene(simulation);
        animator = new StepAnimator(scene);
        mapPanel.setScene(scene);
        floorTabs.setLevels(simulation.getMap().getLevels());
        refreshFloorTabs();
        legend.update(scene);
        statusPanel.update(simulation);
        statusPanel.setResult("");
        refreshControls();
    }

    @Override
    public void onStep() {
        step();
    }

    @Override
    public void onViewChanged(boolean threeD) {
        mapPanel.setThreeD(threeD);
        refreshFloorTabs();
    }

    @Override
    public void onTurn(int quarters) {
        mapPanel.turn(quarters);
    }

    @Override
    public void onPlayPause() {
        playing = !playing;
        refreshControls();
        if (playing) {
            step();
        }
    }

    // ------------------------------------------------------------------
    // Stepping and animation
    // ------------------------------------------------------------------

    private void step() {
        if (animating || finished || simulation == null) {
            return;
        }
        simulation.step();
        scene.setShowingRoutes(false);
        animator.start();
        animating = true;
        lastTickNanos = System.nanoTime();
        timer.start();
        refreshControls();
    }

    private void tick() {
        long now = System.nanoTime();
        double millis = Math.min(50, (now - lastTickNanos) / 1_000_000.0);
        lastTickNanos = now;

        animator.tick(millis * controlPanel.getSpeed());
        mapPanel.repaint();

        if (animator.isDone()) {
            endOfStep();
        }
    }

    private void endOfStep() {
        timer.stop();
        animating = false;
        scene.snapToModel();
        scene.setShowingRoutes(true);
        refreshFloorTabs();
        legend.update(scene);
        statusPanel.update(simulation);
        mapPanel.repaint();

        if (simulation.isFinished()) {
            endOfGame();
        } else if (playing) {
            step();
        } else {
            refreshControls();
        }
    }

    private void endOfGame() {
        finished = true;
        playing = false;
        simulation.finish();

        String outcome = describeOutcome(simulation.getResults());
        statusPanel.setResult(outcome);
        logPanel.appendHighlighted("*** " + outcome + " ***");
        refreshControls();
    }

    private static String describeOutcome(SimulationResults results) {
        List<String> winners = results.getWinningHouses();
        if (winners.size() == 1) {
            return "Winner: " + winners.get(0);
        }
        if (winners.size() > 1) {
            return "Draw between: " + String.join(", ", winners);
        }
        List<String> best = results.getHighestScoringHouses();
        if (best.size() == 1) {
            return "Step limit reached. Winner (highest score): " + best.get(0);
        }
        return "Step limit reached. Draw (same highest score): "
                + String.join(", ", best);
    }

    /**
     * The floor tabs belong to the 2D view of a map with several floors;
     * they also show how many students are on each floor.
     */
    private void refreshFloorTabs() {
        int levels = simulation.getMap().getLevels();
        floorTabs.setVisible(levels > 1 && !mapPanel.isThreeD());
        int[] students = new int[levels];
        for (LivingBeing being : simulation.getMobileBeings()) {
            if (being.isActive() && being.getTile() != null) {
                students[being.getTile().getLevel()]++;
            }
        }
        floorTabs.setCounts(students);
    }

    private void refreshControls() {
        controlPanel.setState(animating, finished, playing);
    }

    /** The seed typed by the user, or null if blank or invalid (with a message). */
    private Long readSeed() {
        String text = controlPanel.getSeedText();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(parent,
                    "The seed must be a whole number (or empty): " + text,
                    "Invalid seed", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }
}
