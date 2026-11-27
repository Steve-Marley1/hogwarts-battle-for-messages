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
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import java.awt.FlowLayout;

/**
 * The buttons, the speed slider and the settings of the next game.
 * It only reports what the user asks; {@link GameController} acts on it.
 */
final class ControlPanel extends JPanel {

    private static final long serialVersionUID = 1L;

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
    private final JToggleButton view3d = new JToggleButton("3D view", true);
    private final JButton turnLeft = new JButton("Turn left");
    private final JButton turnRight = new JButton("Turn right");
    private final JSpinner students = new JSpinner(new SpinnerNumberModel(3, 1, 8, 1));
    private final JSpinner maxSteps = new JSpinner(new SpinnerNumberModel(100, 1, 1000, 1));
    private final JSpinner floors = new JSpinner(new SpinnerNumberModel(2, 1, Map.MAX_LEVELS, 1));
    private final JTextField seed = new JTextField(8);
    private final JComboBox<String> homing = new JComboBox<>(new String[]{"Shortest path", "Direct"});
    private final JCheckBox events = new JCheckBox("Meteorites & virus", true);

    ControlPanel(Listener listener) {
        // Two rows, so that every setting stays visible in a narrow window.
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JPanel settings = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        settings.setBorder(BorderFactory.createTitledBorder(
                "Next game (click New game to apply)"));

        newGame.addActionListener(event -> listener.onNewGame());
        step.addActionListener(event -> listener.onStep());
        play.addActionListener(event -> listener.onPlayPause());
        speed.addChangeListener(event ->
                speedLabel.setText(String.format("%.2fx", getSpeed())));
        seed.setToolTipText("Leave empty for a random game");
        view3d.setToolTipText("Bonus: isometric 3D view (switch off for the 2D view from above)");
        view3d.addActionListener(event -> {
            turnLeft.setEnabled(view3d.isSelected());
            turnRight.setEnabled(view3d.isSelected());
            listener.onViewChanged(view3d.isSelected());
        });
        turnLeft.addActionListener(event -> listener.onTurn(-1));
        turnRight.addActionListener(event -> listener.onTurn(1));

        actions.add(newGame);
        actions.add(step);
        actions.add(play);
        actions.add(new JLabel("Speed"));
        actions.add(speed);
        actions.add(speedLabel);
        actions.add(new JLabel("   View"));
        actions.add(view3d);
        actions.add(turnLeft);
        actions.add(turnRight);

        settings.add(new JLabel("Students per house"));
        settings.add(students);
        settings.add(new JLabel("Max steps"));
        settings.add(maxSteps);
        settings.add(new JLabel("Seed"));
        settings.add(seed);
        floors.setToolTipText("Bonus (3D world): floors linked by stairs; 1 is the original map");
        settings.add(new JLabel("  Floors"));
        settings.add(floors);
        homing.setToolTipText("How tired students go home (bonus: shortest path on a graph)");
        settings.add(new JLabel("  Way home"));
        settings.add(homing);
        events.setToolTipText("Bonus: a meteorite (5% per step) or a virus (1% per step) may petrify a student");
        settings.add(events);

        add(actions);
        add(settings);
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

    /** The text of the seed field, trimmed (empty for a random game). */
    String getSeedText() {
        return seed.getText().trim();
    }

    /** The homing strategy chosen for the next game. */
    HomingStrategy getHomingStrategy() {
        return homing.getSelectedIndex() == 1 ? new DirectHoming() : new ShortestPathHoming();
    }

    /** The name of the chosen way home, as shown in the list. */
    String getHomingLabel() {
        return (String) homing.getSelectedItem();
    }

    /** True if meteorites and viruses are allowed in the next game. */
    boolean isRandomEventsEnabled() {
        return events.isSelected();
    }
}
