
package hogwarts.simulation;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;

import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates the execution of the Hogwarts simulation.
 *
 * <p>The simulation initializes the world, advances mobile beings one
 * step at a time, and stops when a house master collects all messages
 * or the maximum number of steps is reached.</p>
 */
public class Simulation {

    private final Map map;
    private final List<LivingBeing> mobileBeings = new ArrayList<>();
    private final int maxSteps;
    private final SimulationResults results;
    private final SimulationPrinter printer;
    private final SimulationIntroduction introduction =
            new SimulationIntroduction();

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

        // the width and the height should be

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

    /**
     * Runs the simulation until a master wins or the step limit is reached.
     */

    public void run() {
        introduction.display();
        printer.displayInitialState(map, mobileBeings, results);

        for (int step = 1;
             step <= maxSteps && !results.hasWinner();
             step++) {

            RandomGenerator.shuffle(mobileBeings);
            Encounter.clearLog();

            printer.displayMovementReportHeader(step);

            for (LivingBeing being : mobileBeings) {
                if (!being.isActive()) {
                    continue;
                }

                int oldX = being.getTile().getX();
                int oldY = being.getTile().getY();
                int oldEnergy = being.getEnergyPoints();

                being.move(map);

                int newX = being.getTile().getX();
                int newY = being.getTile().getY();
                int newEnergy = being.getEnergyPoints();

                printer.displayMovementReport(
                        step, being,
                        oldX, oldY, oldEnergy,
                        newX, newY, newEnergy);
            }

            // Print the updated state once, after everyone has acted.
            printer.displayStep(step, map, mobileBeings, results);
        }

        printer.displayResult(results);
    }


}
