package hogwarts.gui;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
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
    }

    private final JButton newGame = new JButton("New game");
    private final JButton step = new JButton("Step");
    private final JButton play = new JButton("Play");
    private final JSlider speed = new JSlider(25, 400, 100);
    private final JLabel speedLabel = new JLabel("1.00x");
    private final JSpinner students = new JSpinner(new SpinnerNumberModel(3, 1, 8, 1));
    private final JSpinner maxSteps = new JSpinner(new SpinnerNumberModel(100, 1, 1000, 1));
    private final JTextField seed = new JTextField(8);

    ControlPanel(Listener listener) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 6));

        newGame.addActionListener(event -> listener.onNewGame());
        step.addActionListener(event -> listener.onStep());
        play.addActionListener(event -> listener.onPlayPause());
        speed.addChangeListener(event ->
                speedLabel.setText(String.format("%.2fx", getSpeed())));
        seed.setToolTipText("Leave empty for a random game");

        add(newGame);
        add(step);
        add(play);
        add(new JLabel("Speed"));
        add(speed);
        add(speedLabel);
        add(new JLabel("  Students per house"));
        add(students);
        add(new JLabel("Max steps"));
        add(maxSteps);
        add(new JLabel("Seed"));
        add(seed);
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

    boolean isStepEnabled() {
        return step.isEnabled();
    }

    boolean isPlayEnabled() {
        return play.isEnabled();
    }

    /** Fills the seed field (used by tests). */
    void setSeedText(String text) {
        seed.setText(text);
    }

    /** Sets the speed slider, in percent (25 to 400). */
    void setSpeedPercent(int percent) {
        speed.setValue(percent);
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

    /** The text of the seed field, trimmed (empty for a random game). */
    String getSeedText() {
        return seed.getText().trim();
    }
}
