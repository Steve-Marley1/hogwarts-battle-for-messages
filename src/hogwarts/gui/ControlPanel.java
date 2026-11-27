package hogwarts.gui;

import hogwarts.environment.Map;
import hogwarts.livingBeings.homing.DirectHoming;
import hogwarts.livingBeings.homing.HomingStrategy;
import hogwarts.livingBeings.homing.ShortestPathHoming;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;

/**
 * The controls: the buttons and the speed slider, the settings of the next
 * game, and a separate "Bonus" group for the optional extras (way home,
 * meteorites and virus, floors and the 3D view). By default the window shows
 * the simple game: the 2D view and one floor.
 * It only reports what the user asks; {@link GameController} acts on it.
 */
final class ControlPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Space between the controls of a row, in pixels. */
    private static final int GAP = 8;

    /** What the user can ask for. */
    interface Listener {
        void onNewGame();

        void onStep();

        void onPlayPause();

        /** The user switched between the 2D and the 3D view. */
        void onViewChanged(boolean threeD);

        /** The user turned the 3D view (+1 clockwise, -1 the other way). */
        void onTurn(int quarters);
    }

    private final JButton newGame = new JButton("New game");
    private final JButton step = new JButton("Step");
    private final JButton play = new JButton("Play");
    private final JSlider speed = new JSlider(25, 400, 100);
    private final JLabel speedLabel = new JLabel("1.00x");
    private final JSpinner students = new JSpinner(new SpinnerNumberModel(3, 1, 8, 1));
    private final JSpinner maxSteps = new JSpinner(new SpinnerNumberModel(100, 1, 1000, 1));
    private final JTextField seed = new JTextField(8);

    // Bonus: every option starts off (direct way home, no events, one floor,
    // 2D view), so the window first shows the base game of the lab.
    private final JComboBox<String> homing = new JComboBox<>(new String[]{"Direct", "Shortest path"});
    private final JCheckBox events = new JCheckBox("Meteorites & virus", false);
    private final JSpinner floors = new JSpinner(new SpinnerNumberModel(1, 1, Map.MAX_LEVELS, 1));
    private final JCheckBox view3d = new JCheckBox("3D view", false);
    private final JButton turnLeft = new JButton("Turn left");
    private final JButton turnRight = new JButton("Turn right");

    ControlPanel(Listener listener) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        newGame.addActionListener(event -> listener.onNewGame());
        step.addActionListener(event -> listener.onStep());
        play.addActionListener(event -> listener.onPlayPause());
        speed.addChangeListener(event ->
                speedLabel.setText(String.format("%.2fx", getSpeed())));
        speed.setPreferredSize(new Dimension(110, speed.getPreferredSize().height));
        speedLabel.setPreferredSize(new Dimension(44, speedLabel.getPreferredSize().height));
        seed.setToolTipText("Leave empty for a random game; the same seed gives the same game");

        view3d.setToolTipText("Bonus: show the map as an isometric 3D view (off: the plain 2D view from above)");
        view3d.addActionListener(event -> {
            showTurnButtons();
            listener.onViewChanged(view3d.isSelected());
        });
        turnLeft.addActionListener(event -> listener.onTurn(-1));
        turnRight.addActionListener(event -> listener.onTurn(1));
        showTurnButtons();

        // First row: the basic controls, then the settings of the next game.
        JPanel basic = group("Play");
        basic.add(newGame);
        basic.add(step);
        basic.add(play);
        basic.add(new JLabel("Speed"));
        basic.add(speed);
        basic.add(speedLabel);

        JPanel settings = group("Next game (applied by New game)");
        settings.add(new JLabel("Students per house"));
        settings.add(students);
        settings.add(new JLabel("Max steps"));
        settings.add(maxSteps);
        settings.add(new JLabel("Seed"));
        settings.add(seed);

        JPanel firstRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        firstRow.add(basic);
        firstRow.add(settings);

        // Second row: the bonus options, clearly apart from the rest.
        homing.setToolTipText("How tired students go home: shortest path around obstacles (bonus), or the original straight line");
        events.setToolTipText("Bonus: a meteorite (5% per step) or a virus (1% per step) may petrify a student");
        floors.setToolTipText("Bonus: floors linked by stairs, from 1 to " + Map.MAX_LEVELS
                + ". 1 is the original map");

        JPanel bonus = group("Bonus (optional extras)");
        bonus.add(new JLabel("Way home"));
        bonus.add(homing);
        bonus.add(events);
        bonus.add(new JLabel("Floors"));
        bonus.add(floors);
        JLabel note = new JLabel("(applied by New game)");
        note.setForeground(new Color(0x666666));
        bonus.add(note);
        bonus.add(new JLabel("|"));
        bonus.add(view3d);
        bonus.add(turnLeft);
        bonus.add(turnRight);

        JPanel secondRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        secondRow.add(bonus);

        add(firstRow);
        add(secondRow);
    }

    /** A titled group of controls with the same spacing everywhere. */
    private static JPanel group(String title) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, 3));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(2, 4, 2, 4),
                BorderFactory.createTitledBorder(title)));
        return panel;
    }

    /** The turn buttons only make sense in the 3D view, so they only show there. */
    private void showTurnButtons() {
        turnLeft.setVisible(view3d.isSelected());
        turnRight.setVisible(view3d.isSelected());
    }

    /**
     * Enables the buttons that make sense in the current state.
     *
     * @param animating true while a step is being animated
     * @param finished  true once the game is over
     * @param playing   true while Play is on
     */
    void setState(boolean animating, boolean finished, boolean playing) {
        step.setEnabled(!animating && !finished && !playing);
        play.setEnabled(!finished);
        play.setText(playing ? "Pause" : "Play");
    }

    /** Animation speed factor, from 0.25 to 4. */
    double getSpeed() {
        return speed.getValue() / 100.0;
    }

    int getStudentsPerHouse() {
        return (Integer) students.getValue();
    }

    int getMaxSteps() {
        return (Integer) maxSteps.getValue();
    }

    /** Number of floors of the next game (bonus: 3D world). */
    int getFloors() {
        return (Integer) floors.getValue();
    }

    /** True if the 3D view is switched on (off by default). */
    boolean isThreeD() {
        return view3d.isSelected();
    }

    /** The text of the seed field, trimmed (empty for a random game). */
    String getSeedText() {
        return seed.getText().trim();
    }

    /** The homing strategy chosen for the next game. */
    HomingStrategy getHomingStrategy() {
        return homing.getSelectedIndex() == 1 ? new ShortestPathHoming() : new DirectHoming();
    }

    /** True if meteorites and viruses are allowed in the next game. */
    boolean isRandomEventsEnabled() {
        return events.isSelected();
    }
}
