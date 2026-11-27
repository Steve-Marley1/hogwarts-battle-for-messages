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
 *   --help, -h          prints the usage and exits with code 0
 *   --console           runs the text simulation with the original parameters
 *   --delay N           (console) waits N milliseconds after each step
 *   --stats N           plays N games per homing strategy and prints statistics
 *   --seed S            (console, stats) seed of the game, or of the first game
 *   --homing direct|shortest   (console) how tired students go home (default direct)
 *   --events            (console, stats) turn on meteorites and viruses (default off)
 *   --levels N          (console, stats) number of floors, 1 to 3 (default 1)
 */
void main(String[] args) {
    boolean console = false;
    long delayMillis = 0;
    boolean delayGiven = false;
    int statsGames = 0;
    Long seed = null;
    HomingStrategy homing = null;
    boolean events = false;
    boolean eventsGiven = false;
    int levels = 1;
    boolean levelsGiven = false;

    // Help is answered first, wherever it appears.
    for (String arg : args) {
        if (arg.equals("--help") || arg.equals("-h")) {
            printUsage(System.out);
            System.exit(0);
        }
    }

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
            case "--events" -> {
                events = true;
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

/** Prints the accepted arguments to the error stream and ends the program with exit code 2. */
void usage() {
    printUsage(System.err);
    System.exit(2);
}

/** Prints the accepted arguments. */
void printUsage(java.io.PrintStream out) {
    out.println("Usage: java src/Main.java [options]");
    out.println("   or: java -cp out Main [options]   (after: javac -d out $(find src -name \"*.java\"))");
    out.println("  (no argument)        open the window (2D view, 1 floor)");
    out.println("  --help, -h           print this text and exit");
    out.println("  --console            run the text version");
    out.println("  --delay N            with --console: wait N ms after each step (default 0)");
    out.println("  --homing direct|shortest");
    out.println("                       with --console: how tired students go home (default direct)");
    out.println("  --stats N            play N games per homing strategy and print statistics");
    out.println("  --seed S             with --console: seed of the game;");
    out.println("                       with --stats: seed of the first game (default 1)");
    out.println("  --events             with --console or --stats: turn on meteorites and viruses (default off)");
    out.println("  --levels N           with --console or --stats: floors linked by stairs, 1 to 3 (default 1)");
}
