import hogwarts.gui.GameWindow;
import hogwarts.simulation.Simulation;

import javax.swing.SwingUtilities;

/**
 * Entry point. The window is the default mode; "--console" runs the text
 * simulation with the original parameters, and "--delay N" (console only)
 * waits N milliseconds after each step so that a person can follow it.
 */
void main(String[] args) {
    boolean console = false;
    long delayMillis = 0;
    boolean delayGiven = false;

    for (int i = 0; i < args.length; i++) {
        switch (args[i]) {
            case "--console" -> console = true;
            case "--delay" -> {
                if (i + 1 >= args.length || !args[i + 1].matches("\\d{1,9}")) {
                    usage();
                    return;
                }
                delayMillis = Long.parseLong(args[++i]);
                delayGiven = true;
            }
            default -> {
                usage();
                return;
            }
        }
    }

    if (delayGiven && !console) {
        usage();
        return;
    }

    if (console) {
        new Simulation(10, 10, 1, 7, Simulation.DEFAULT_MESSAGES).run(delayMillis);
        return;
    }

    SwingUtilities.invokeLater(GameWindow::open);
}

/** Prints the accepted arguments and ends the program with exit code 2. */
void usage() {
    System.err.println("Usage: java -cp out Main [--console [--delay MILLISECONDS]]");
    System.err.println("  (no argument)  open the window");
    System.err.println("  --console      run the text version");
    System.err.println("  --delay N      with --console: wait N ms after each step (default 0)");
    System.exit(2);
}
