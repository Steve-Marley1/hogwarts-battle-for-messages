package hogwarts.gui;

import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * One tab per floor, above the 2D map (bonus: floors). Only one floor is
 * drawn at a time, so each tab also shows how many students are on its
 * floor. The bar is hidden when the map has one floor.
 */
final class FloorTabs extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient IntConsumer onSelect;
    private final transient List<JToggleButton> tabs = new ArrayList<>();
    private int selected;

    FloorTabs(IntConsumer onSelect) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 2));
        this.onSelect = onSelect;
        setVisible(false);
    }

    /** The floor that is shown, 0 for the ground floor. */
    int getSelected() {
        return selected;
    }

    /**
     * Builds the tabs of a new game and selects the ground floor.
     *
     * @param levels the number of floors of the map
     */
    void setLevels(int levels) {
        removeAll();
        tabs.clear();
        ButtonGroup group = new ButtonGroup();
        for (int z = 0; z < levels; z++) {
            int level = z;
            JToggleButton tab = new JToggleButton(name(z));
            tab.setFocusable(false);
            // The chosen floor is in bold, whatever the look and feel does with the button.
            tab.addItemListener(event -> tab.setFont(tab.getFont().deriveFont(
                    tab.isSelected() ? Font.BOLD : Font.PLAIN)));
            tab.addActionListener(event -> {
                selected = level;
                onSelect.accept(level);
            });
            group.add(tab);
            tabs.add(tab);
            add(tab);
        }
        selected = 0;
        if (!tabs.isEmpty()) {
            tabs.get(0).setSelected(true);
        }
        onSelect.accept(0);
        revalidate();
        repaint();
    }

    /** Shows the number of active students on each floor in the tab names. */
    void setCounts(int[] students) {
        for (int z = 0; z < tabs.size() && z < students.length; z++) {
            tabs.get(z).setText(name(z) + " (" + students[z] + ")");
        }
    }

    private static String name(int level) {
        return level == 0 ? "Ground floor" : "Floor " + level;
    }
}
