import hogwarts.gui.GameWindow;
import hogwarts.livingBeings.homing.DirectHoming;
import hogwarts.livingBeings.homing.HomingStrategy;
import hogwarts.livingBeings.homing.ShortestPathHoming;
import hogwarts.simulation.Simulation;
import hogwarts.simulation.SimulationStatistics;
import hogwarts.utils.RandomGenerator;

import javax.swing.SwingUtilities;

/**
 * Entry point. The window is the default mode.
 *   --console           runs the text simulation with the original parameters
 *   --delay N           (console) waits N milliseconds after each step
 *   --stats N           plays N games per homing strategy and prints statistics
 *   --seed S            (console, stats) seed of the game, or of the first game
 *   --homing direct|shortest   (console) how tired students go home
 *   --no-events         (console, stats) no meteorites and no viruses
 *   --levels N          (console, stats) number of floors, 1 to 3 (default 1)
 */
void main(String[] args) {
    boolean console = false;
    long delayMillis = 0;
    boolean delayGiven = false;
    int statsGames = 0;
    Long seed = null;
    HomingStrategy homing = null;
    boolean events = true;
    boolean eventsGiven = false;
    int levels = 1;
    boolean levelsGiven = false;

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
            case "--stats" -> {
                if (i + 1 >= args.length || !args[i + 1].matches("[1-9]\\d{0,5}")) {
                    usage();
                    return;
                }
                statsGames = Integer.parseInt(args[++i]);
            }
            case "--seed" -> {
                if (i + 1 >= args.length || !args[i + 1].matches("-?\\d{1,18}")) {
                    usage();
                    return;
                }
                seed = Long.parseLong(args[++i]);
            }
            case "--homing" -> {
                if (i + 1 >= args.length) {
                    usage();
                    return;
                }
                switch (args[++i]) {
                    case "direct" -> homing = new DirectHoming();
                    case "shortest" -> homing = new ShortestPathHoming();
                    default -> {
                        usage();
                        return;
                    }
                }
            }
            case "--levels" -> {
                if (i + 1 >= args.length || !args[i + 1].matches("[1-3]")) {
                    usage();
                    return;
                }
                levels = Integer.parseInt(args[++i]);
                levelsGiven = true;
            }
            case "--no-events" -> {
                events = false;
                eventsGiven = true;
            }
            default -> {
                usage();
                return;
            }
        }
    }

    boolean stats = statsGames > 0;
    // Each option only makes sense in some modes.
    if ((console && stats)
            || (delayGiven && !console)
            || (homing != null && !console)
            || ((seed != null || eventsGiven || levelsGiven) && !console && !stats)) {
        usage();
        return;
    }

    if (stats) {
        new SimulationStatistics(statsGames, seed != null ? seed : 1, events, levels).run();
        return;
    }

    if (console) {
        if (seed != null) {
            RandomGenerator.setSeed(seed);
        }
        Simulation simulation = new Simulation(10, 10, levels, 1, 7, Simulation.DEFAULT_MESSAGES);
        if (homing != null) {
            simulation.setHomingStrategy(homing);
        }
        simulation.setRandomEventsEnabled(events);
        simulation.run(delayMillis);
        return;
    }

    SwingUtilities.invokeLater(GameWindow::open);
}

/** Prints the accepted arguments and ends the program with exit code 2. */
void usage() {
    System.err.println("Usage: java -cp out Main [--console [options] | --stats N [options]]");
    System.err.println("  (no argument)        open the window");
    System.err.println("  --console            run the text version");
    System.err.println("  --delay N            with --console: wait N ms after each step (default 0)");
    System.err.println("  --homing direct|shortest");
    System.err.println("                       with --console: how tired students go home (default shortest)");
    System.err.println("  --stats N            play N games per homing strategy and print statistics");
    System.err.println("  --seed S             with --console: seed of the game;");
    System.err.println("                       with --stats: seed of the first game (default 1)");
    System.err.println("  --no-events          with --console or --stats: no meteorites, no viruses");
    System.err.println("  --levels N           with --console or --stats: floors linked by stairs, 1 to 3 (default 1)");
    System.exit(2);
}
