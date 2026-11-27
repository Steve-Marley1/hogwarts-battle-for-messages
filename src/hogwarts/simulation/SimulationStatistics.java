package hogwarts.simulation;

import hogwarts.livingBeings.House;
import hogwarts.livingBeings.homing.DirectHoming;
import hogwarts.livingBeings.homing.HomingStrategy;
import hogwarts.livingBeings.homing.ShortestPathHoming;
import hogwarts.utils.RandomGenerator;

import java.io.OutputStream;
import java.io.PrintStream;
import java.util.List;

/**
 * Plays the simulation many times and prints statistics (bonus).
 * <p>
 * Game i uses the seed {@code firstSeed + i}, so the seeds are documented and
 * every game is different, but each game can be replayed. Every homing
 * strategy plays exactly the same seeds, so the same initial configurations
 * (map, obstacles, students, messages): this compares the random-like direct
 * rule and the shortest path fairly.
 * <p>
 * Measured for each strategy: the wins of each house and the draws, the
 * number of distinct messages delivered to the Masters, the number of
 * petrified students, and the step at which a Master collected every message
 * (the collection target), with the number of games that never reached it.
 */
public final class SimulationStatistics {

    /** Settings of each game: the same as the window. */
    public static final int MAP_SIZE = 10;
    public static final int STUDENTS_PER_HOUSE = 3;
    public static final int MAX_STEPS = 100;

    private final int games;
    private final long firstSeed;
    private final boolean randomEvents;
    private final int levels;

    /**
     * Statistics on the original map, with one floor.
     *
     * @param games        the number of games per strategy (at least 1)
     * @param firstSeed    the seed of the first game
     * @param randomEvents true to allow meteorites and viruses
     */
    public SimulationStatistics(int games, long firstSeed, boolean randomEvents) {
        this(games, firstSeed, randomEvents, 1);
    }

    /**
     * @param games        the number of games per strategy (at least 1)
     * @param firstSeed    the seed of the first game
     * @param randomEvents true to allow meteorites and viruses
     * @param levels       the number of floors of the map (bonus: 3D world)
     */
    public SimulationStatistics(int games, long firstSeed, boolean randomEvents, int levels) {
        if (games < 1) {
            throw new IllegalArgumentException("games must be at least 1");
        }
        this.games = games;
        this.firstSeed = firstSeed;
        this.randomEvents = randomEvents;
        this.levels = levels;
    }

    /** Plays every game with each strategy and prints the comparison. */
    public void run() {
        System.out.println("=== STATISTICS ===");
        System.out.println(games + " games per strategy, seeds " + firstSeed
                + " to " + (firstSeed + games - 1) + ", map " + MAP_SIZE + "x" + MAP_SIZE
                + (levels > 1 ? " with " + levels + " floors" : "")
                + ", " + STUDENTS_PER_HOUSE + " students per house, " + MAX_STEPS
                + " steps max, random events " + (randomEvents ? "on" : "off") + ".");
        System.out.println();

        List<HomingStrategy> strategies = List.of(new DirectHoming(), new ShortestPathHoming());
        for (HomingStrategy strategy : strategies) {
            play(strategy).print();
        }
    }

    /** Plays all the games with one strategy, without any console output. */
    private Summary play(HomingStrategy strategy) {
        Summary summary = new Summary(strategy.getName());
        PrintStream console = System.out;
        // The simulation prints every step: silence it while the games run.
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        try {
            for (int i = 0; i < games; i++) {
                RandomGenerator.setSeed(firstSeed + i);
                Simulation game = new Simulation(MAP_SIZE, MAP_SIZE, levels,
                        STUDENTS_PER_HOUSE, MAX_STEPS, Simulation.DEFAULT_MESSAGES);
                game.setHomingStrategy(strategy);
                game.setRandomEventsEnabled(randomEvents);
                while (!game.isFinished()) {
                    game.step();
                }
                summary.add(game);
            }
        } finally {
            System.setOut(console);
        }
        return summary;
    }

    /** Totals of one strategy. */
    private static final class Summary {
        private final String name;
        private final int[] wins = new int[House.values().length];
        private int draws;
        private int games;
        private int targetReached;
        private long stepsToTarget;
        private long bestScores;
        private long allScores;
        private long petrified;

        private Summary(String name) {
            this.name = name;
        }

        private void add(Simulation game) {
            SimulationResults results = game.getResults();
            games++;
            petrified += game.countPetrified();

            int best = 0;
            for (House house : House.values()) {
                int score = results.getScore(house);
                allScores += score;
                best = Math.max(best, score);
            }
            bestScores += best;

            if (results.hasWinner()) {
                targetReached++;
                stepsToTarget += game.getCurrentStep();
            }

            int leaders = 0;
            House leader = null;
            for (House house : House.values()) {
                if (results.getScore(house) == best) {
                    leaders++;
                    leader = house;
                }
            }
            if (leaders == 1) {
                wins[leader.ordinal()]++;
            } else {
                draws++;
            }
        }

        private void print() {
            System.out.println("Strategy: " + name);
            for (House house : House.values()) {
                System.out.printf("  %-11s wins %4d  (%5.1f%%)%n",
                        house, wins[house.ordinal()], 100.0 * wins[house.ordinal()] / games);
            }
            System.out.printf("  %-11s      %4d  (%5.1f%%)%n", "Draws", draws, 100.0 * draws / games);
            System.out.printf("  Distinct messages delivered: %.2f per Master, %.2f for the best Master%n",
                    (double) allScores / (games * House.values().length), (double) bestScores / games);
            System.out.printf("  Petrified students: %.2f per game%n", (double) petrified / games);
            if (targetReached > 0) {
                System.out.printf("  All messages collected: %d of %d games, after %.1f steps on average%n",
                        targetReached, games, (double) stepsToTarget / targetReached);
            } else {
                System.out.printf("  All messages collected: 0 of %d games%n", games);
            }
            System.out.printf("  Unsuccessful games (step limit reached): %d%n", games - targetReached);
            System.out.println();
        }
    }
}
