import hogwarts.gui.GameWindow;
import hogwarts.simulation.Simulation;

import javax.swing.SwingUtilities;

/**
 * Entry point. The window is the default mode; "--console" runs the text
 * simulation with the original parameters.
 */
void main(String[] args) {
    if (args.length > 0 && args[0].equals("--console")) {
        new Simulation(10, 10, 1, 7, Simulation.DEFAULT_MESSAGES).run();
        return;
    }

    SwingUtilities.invokeLater(GameWindow::open);
}
