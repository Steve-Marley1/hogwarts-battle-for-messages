package hogwarts.gui;

import hogwarts.livingBeings.House;
import hogwarts.simulation.Simulation;
import hogwarts.simulation.SimulationResults;
import hogwarts.simulation.events.EventOutcome;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.EnumMap;
import java.util.List;

/**
 * The status line: step counter, one score chip per house in the house
 * colour, and the result once the game is over.
 */
final class StatusPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel stepLabel = new JLabel();
    private final EnumMap<House, JLabel> scoreLabels = new EnumMap<>(House.class);
    private final JLabel resultLabel = new JLabel();
    private final JLabel bonusLabel = new JLabel();
    private final JLabel eventLabel = new JLabel();
    private String lastEvent = "";

    StatusPanel() {
        super(new FlowLayout(FlowLayout.LEFT, 10, 4));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0,
                new Color(0xbbbbbb)));

        stepLabel.setFont(stepLabel.getFont().deriveFont(Font.BOLD, 14f));
        add(stepLabel);

        for (House house : House.values()) {
            JLabel chip = new JLabel();
            chip.setOpaque(true);
            chip.setBackground(HouseColors.of(house));
            chip.setForeground(HouseColors.textOn(house));
            chip.setFont(chip.getFont().deriveFont(Font.BOLD, 13f));
            chip.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            scoreLabels.put(house, chip);
            add(chip);
        }

        resultLabel.setFont(resultLabel.getFont().deriveFont(Font.BOLD, 14f));
        add(resultLabel);

        bonusLabel.setForeground(new Color(0x555555));
        add(bonusLabel);
        eventLabel.setFont(eventLabel.getFont().deriveFont(Font.BOLD));
        eventLabel.setForeground(new Color(0xc2410c));
        add(eventLabel);
    }

    /** Shows the step and the scores of a simulation. */
    void update(Simulation simulation) {
        SimulationResults results = simulation.getResults();
        stepLabel.setText("Step " + simulation.getCurrentStep() + " / "
                + simulation.getMaxSteps());
        for (House house : House.values()) {
            scoreLabels.get(house).setText(HouseColors.nameOf(house) + " "
                    + results.getScore(house) + "/" + results.getTotalMessages());
        }

        // Bonus: the settings of this game and its random events.
        int floors = simulation.getMap().getLevels();
        bonusLabel.setText("|  " + (floors > 1 ? floors + " floors  |  " : "")
                + "Way home: " + simulation.getHomingStrategyName()
                + "  |  Meteorites & virus: "
                + (simulation.isRandomEventsEnabled() ? "on" : "off")
                + "  |  Petrified: " + simulation.countPetrified());
        List<EventOutcome> events = simulation.getLastRandomEvents();
        if (!events.isEmpty()) {
            lastEvent = "Step " + simulation.getCurrentStep() + ": "
                    + events.get(events.size() - 1).description();
        } else if (simulation.getCurrentStep() == 0) {
            lastEvent = "";
        }
        eventLabel.setText(lastEvent.isEmpty() ? "" : "|  " + lastEvent);
    }

    /** Shows the text of the result, or nothing when it is empty. */
    void setResult(String text) {
        resultLabel.setText(text);
    }
}
