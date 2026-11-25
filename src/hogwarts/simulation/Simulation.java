
package hogwarts.simulation;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;

import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Coordinates the execution of the Hogwarts simulation.
 *
 * <p>The simulation initializes the world, advances mobile beings one
 * step at a time, and stops when a house master collects all messages
 * or the maximum number of steps is reached.</p>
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

        if (maxSteps < 1) {
            throw new IllegalArgumentException(
                    "maxSteps must be positive.");
        }

        // The Masters and the counters are static: start from a clean world.
        SimulationSetup.resetWorld();

        this.map = new Map(width, height);
        //10% of the eligible tiles will be blocked
        this.map.placeObstacles(0.10);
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
     * Runs the simulation until a master wins or the step limit is reached.
     */
    public void run() {
        displayIntroduction();
        displayInitialState();

        while (!isFinished()) {
            step();
        }

        finish();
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
                    currentStep, being,
                    oldX, oldY, oldEnergy,
                    newX, newY, newEnergy);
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

    public int getMaxSteps() {
        return maxSteps;
    }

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

    public SimulationResults getResults() {
        return results;
    }

}
