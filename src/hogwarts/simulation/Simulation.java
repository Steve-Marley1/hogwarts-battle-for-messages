
package hogwarts.simulation;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.homing.HomingStrategy;
import hogwarts.simulation.events.Meteor;
import hogwarts.simulation.events.EventOutcome;
import hogwarts.simulation.events.RandomEvent;
import hogwarts.simulation.events.Virus;
import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Coordinates the execution of the Hogwarts simulation.
 *
 * <p>Lab requirement (discrete time steps): at each step the mobile beings
 * are shuffled with the {@link RandomGenerator}, then each active one gets
 * exactly one polymorphic {@code move()} call, applied immediately. The
 * simulation stops when a house master collects all messages or the maximum
 * number of steps is reached.</p>
 */
public class Simulation {

    /** The messages used by the console mode and proposed by the GUI. */
    public static final List<String> DEFAULT_MESSAGES = List.of(
            "Lumos",
            "Protego",
            "Accio",
            "Expelliarmus",
            "Stupefy",
            "Expecto Patronum",
            "Wingardium Leviosa",
            "Alohomora",
            "Petrificus Totalus",
            "Incendio"
    );

    /** Share of the eligible tiles that are turned into obstacles. */
    private static final double OBSTACLE_RATIO = 0.10;

    private final Map map;
    private final List<LivingBeing> mobileBeings = new ArrayList<>();
    private final int maxSteps;
    private final SimulationResults results;
    private final SimulationPrinter printer;
    private final SimulationIntroduction introduction =
            new SimulationIntroduction();

    /** Individuals that acted during the last step, in acting order. */
    private final List<LivingBeing> lastActingOrder = new ArrayList<>();
    private int currentStep = 0;
    private boolean finished = false;

    /** Events that may happen at the end of each step (bonus). */
    private final List<RandomEvent> randomEvents = List.of(new Meteor(), new Virus());
    private boolean randomEventsEnabled = false;
    /** What the random events did during the last step. */
    private final List<EventOutcome> lastRandomEvents = new ArrayList<>();

    /**
     * Creates and initializes a simulation.
     *
     * @param width            the width of the map
     * @param height           the height of the map
     * @param studentsPerHouse the number of students per house
     * @param maxSteps         the maximum number of simulation steps
     * @param initialMessages  the messages to distribute among students
     * @throws IllegalArgumentException if the configuration is invalid
     */
    public Simulation(
            int width,
            int height,
            int studentsPerHouse,
            int maxSteps,
            List<String> initialMessages) {
        this(width, height, 1, studentsPerHouse, maxSteps, initialMessages);
    }

    /**
     * Creates a simulation on a map with several floors linked by stairs
     * (bonus: 3D world). With one floor, it is the original simulation.
     *
     * @param width            the width of the map
     * @param height           the height of the map
     * @param levels           the number of floors, from 1 to Map.MAX_LEVELS
     * @param studentsPerHouse the number of students in each house
     * @param maxSteps         the maximum number of simulation steps
     * @param initialMessages  the messages to distribute among students
     * @throws IllegalArgumentException if the configuration is invalid
     */
    public Simulation(
            int width,
            int height,
            int levels,
            int studentsPerHouse,
            int maxSteps,
            List<String> initialMessages) {

        if (maxSteps < 1) {
            throw new IllegalArgumentException(
                    "maxSteps must be positive.");
        }

        // The Masters and the counters are static: start from a clean world.
        SimulationSetup.resetWorld();

        this.map = new Map(width, height, levels);
        // About 10% of the eligible tiles become obstacles.
        this.map.placeObstacles(OBSTACLE_RATIO);
        this.maxSteps = maxSteps;

        int totalMessages = SimulationSetup.initialize(
                map,
                mobileBeings,
                studentsPerHouse,
                initialMessages
        );

        this.results = new SimulationResults(totalMessages);
        this.printer = new SimulationPrinter();
    }

    // ------------------------------------------------------------------
    // Running
    // ------------------------------------------------------------------

    /**
     * Runs the simulation until a master wins or the step limit is reached,
     * without any pause between the steps.
     */
    public void run() {
        run(0);
    }

    /**
     * Runs the simulation like {@link #run()}, and waits after each step so
     * that a person can follow the console output (the optional slow-down
     * of the lab).
     *
     * @param delayMillis the pause after each step in milliseconds
     *                    (0 or less means no pause)
     */
    public void run(long delayMillis) {
        displayIntroduction();
        displayInitialState();

        while (!isFinished()) {
            step();
            pause(delayMillis);
        }

        finish();
    }

    /** Sleeps for the given time; an interruption cancels the pause. */
    private static void pause(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Prints the welcome screen.
     */
    public void displayIntroduction() {
        introduction.display();
    }

    /**
     * Prints the state of the world before the first step.
     */
    public void displayInitialState() {
        printer.displayInitialState(map, mobileBeings, results);
    }

    /**
     * Executes one time step: shuffles the beings, lets every active being
     * move, and prints the step. Does nothing once the simulation is
     * finished.
     */
    public void step() {
        if (isFinished()) {
            return;
        }

        currentStep++;

        RandomGenerator.shuffle(mobileBeings);
        Encounter.clearLog();
        lastActingOrder.clear();

        printer.displayMovementReportHeader(currentStep);

        for (LivingBeing being : mobileBeings) {
            if (!being.isActive()) {
                continue;
            }

            lastActingOrder.add(being);

            int oldX = being.getTile().getX();
            int oldY = being.getTile().getY();
            int oldEnergy = being.getEnergyPoints();

            being.move(map);

            int newX = being.getTile().getX();
            int newY = being.getTile().getY();
            int newEnergy = being.getEnergyPoints();

            printer.displayMovementReport(
                    being,
                    oldX, oldY, oldEnergy,
                    newX, newY, newEnergy);
        }

        // Bonus: meteorites and viruses, after everyone has moved.
        lastRandomEvents.clear();
        if (randomEventsEnabled) {
            for (RandomEvent event : randomEvents) {
                EventOutcome outcome = event.tryToHappen(map, mobileBeings);
                if (outcome != null) {
                    lastRandomEvents.add(outcome);
                }
            }
            printer.displayRandomEvents(currentStep, lastRandomEvents);
        }

        // Print the updated state once, after everyone has acted.
        printer.displayStep(currentStep, map, mobileBeings, results);
    }

    /**
     * True when a master holds every message or the step limit is reached.
     */
    public boolean isFinished() {
        return results.hasWinner() || currentStep >= maxSteps;
    }

    /**
     * Prints the final result and the encounter history, once.
     */
    public void finish() {
        if (finished) {
            return;
        }
        finished = true;
        printer.displayResult(results);
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    /** The number of the last step that was executed (0 before the first). */
    public int getCurrentStep() {
        return currentStep;
    }

    /** The maximum number of steps of this game. */
    public int getMaxSteps() {
        return maxSteps;
    }

    /** The map of this game. */
    public Map getMap() {
        return map;
    }

    /** All the students (read-only view). */
    public List<LivingBeing> getMobileBeings() {
        return Collections.unmodifiableList(mobileBeings);
    }

    /**
     * The individuals that acted during the last step, in the order in which
     * they acted (read-only copy).
     */
    public List<LivingBeing> getLastActingOrder() {
        return Collections.unmodifiableList(new ArrayList<>(lastActingOrder));
    }

    /** The scores and the winner of this game. */
    public SimulationResults getResults() {
        return results;
    }

    // ------------------------------------------------------------------
    // Bonus settings
    // ------------------------------------------------------------------

    /**
     * Turns the random events (meteorites, viruses) on or off. They are on
     * by default.
     */
    public void setRandomEventsEnabled(boolean enabled) {
        this.randomEventsEnabled = enabled;
    }

    /** True if meteorites and viruses can happen. */
    public boolean isRandomEventsEnabled() {
        return randomEventsEnabled;
    }

    /** What the random events did during the last step (read-only copy). */
    public List<EventOutcome> getLastRandomEvents() {
        return List.copyOf(lastRandomEvents);
    }

    /**
     * Gives every student the same way of going home (Strategy pattern).
     * The default is the shortest path.
     *
     * @param strategy the homing strategy
     */
    public void setHomingStrategy(HomingStrategy strategy) {
        for (LivingBeing being : mobileBeings) {
            being.setHomingStrategy(strategy);
        }
    }

    /** The name of the way home used by the students ("shortest path" or "direct"). */
    public String getHomingStrategyName() {
        return mobileBeings.isEmpty() ? "-"
                : mobileBeings.get(0).getHomingStrategy().getName();
    }

    /** Number of students that are petrified (out of energy or hit by an event). */
    public int countPetrified() {
        int count = 0;
        for (LivingBeing being : mobileBeings) {
            if (!being.isActive()) {
                count++;
            }
        }
        return count;
    }
}
