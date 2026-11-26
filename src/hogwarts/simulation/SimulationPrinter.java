
package hogwarts.simulation;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.houses.Gryffindor;
import hogwarts.livingBeings.houses.Hufflepuff;
import hogwarts.livingBeings.houses.Ravenclaw;
import hogwarts.livingBeings.houses.Slytherin;

import java.util.ArrayList;
import java.util.List;

/**
 * Console display of the simulation (lab requirement: show as much
 * information as possible at each step, including the message transfers).
 * It prints the instance counters of the static attributes, the movement
 * report of each being, the map, the scores and the encounters of the step,
 * then the final result and the encounter history.
 */
public final class SimulationPrinter {

    /** Every encounter so far, kept for the final history. */
    private final List<String> encounterHistory = new ArrayList<>();

    /**
     * Displays the initial state before the simulation starts.
     */
    public void displayInitialState(
            Map map,
            List<LivingBeing> mobileBeings,
            SimulationResults results) {

        System.out.println("=== INITIAL STATE ===");
        System.out.println(map.render());

        displayInstanceCounts();
        displayMobileBeings(mobileBeings);
        displayScores(results);

        System.out.println("Encounters:");
        System.out.println("  None yet.");
    }

    /**
     * Displays the state after one simulation step.
     */
    public void displayStep(
            int step,
            Map map,
            List<LivingBeing> mobileBeings,
            SimulationResults results) {

        System.out.println("\n=== STATE AFTER STEP " + step + " ===");
        System.out.println(map.render());

        displayMobileBeings(mobileBeings);
        displayScores(results);
        displayStepEncounters(step);
    }

    /**
     * Displays the number of instances counted by the static attributes.
     */
    private void displayInstanceCounts() {
        System.out.println("Instances (students and Masters):");
        System.out.println("  Gryffindor: " + Gryffindor.getCount());
        System.out.println("  Hufflepuff: " + Hufflepuff.getCount());
        System.out.println("  Ravenclaw: " + Ravenclaw.getCount());
        System.out.println("  Slytherin: " + Slytherin.getCount());
        System.out.println("  Total: " + LivingBeing.getTotalCount());
    }

    /**
     * Displays the encounters and transfers of this step and adds them to
     * the history.
     */
    private void displayStepEncounters(int step) {
        System.out.println("Encounters:");

        List<String> events = Encounter.getLog();

        if (events.isEmpty()) {
            System.out.println("  None.");
            return;
        }

        for (Object event : events) {
            System.out.println("  " + event);
            encounterHistory.add("Step " + step + ": " + event);
        }
    }

    /**
     * Displays what the random events (meteorites, viruses) did at this
     * step and adds it to the history (bonus).
     *
     * @param step   the step number
     * @param events the descriptions of the events of this step
     */
    public void displayRandomEvents(int step, List<?> events) {
        System.out.println("Random events:");
        if (events.isEmpty()) {
            System.out.println("  None.");
            return;
        }
        for (Object event : events) {
            System.out.println("  " + event);
            encounterHistory.add("Step " + step + ": [event] " + event);
        }
    }

    private void displayMobileBeings(
            List<LivingBeing> mobileBeings) {

        System.out.println("Mobile beings:");

        for (LivingBeing being : mobileBeings) {
            System.out.println("  " + being.describe());
        }
    }

    private void displayScores(SimulationResults results) {
        System.out.println("Scores:");

        for (String scoreLine : results.getScoreLines()) {
            System.out.println("  " + scoreLine);
        }
    }

    /**
     * Displays the complete encounter history once.
     */
    private void displayEncounters() {
        System.out.println("\n=== ENCOUNTER HISTORY ===");

        if (encounterHistory.isEmpty()) {
            System.out.println("  No encounters occurred.");
            return;
        }

        for (String event : encounterHistory) {
            System.out.println("  " + event);
        }
    }

    /** Prints the title of the movement report of a step. */
    public void displayMovementReportHeader(int step) {
        System.out.println(
                "\n=== MOVEMENT REPORT - STEP " + step + " ===");
    }

    /**
     * Prints what one being did during its turn: result, reason, positions,
     * tiles moved, energy and state.
     */
    public void displayMovementReport(
            LivingBeing being,
            int oldX,
            int oldY,
            int oldEnergy,
            int newX,
            int newY,
            int newEnergy) {

        boolean moved = oldX != newX || oldY != newY;

        System.out.println("\n" + being.getName());
        System.out.println(
                "  Result: " + (moved ? "Moved" : "Did not move"));
        System.out.println("  Reason: " + being.getLastTurnReason());

        System.out.printf(
                "  Position: (%d,%d) -> (%d,%d)%n",
                oldX, oldY, newX, newY);

        System.out.printf(
                "  Tiles moved: %d%n",
                being.getLastTurnTilesMoved());

        System.out.printf(
                "  Energy: %d -> %d%n",
                oldEnergy, newEnergy);

        System.out.println("  State: " + being.getState());
    }

    /**
     * Displays the final simulation outcome and encounter history.
     */
    public void displayResult(SimulationResults results) {
        System.out.println("\n=== FINAL RESULT ===");

        List<String> winners = results.getWinningHouses();

        if (!winners.isEmpty()) {
            if (winners.size() == 1) {
                System.out.println("Winner: " + winners.get(0));
            } else {
                System.out.println(
                        "Draw between: " + String.join(", ", winners));
            }
        } else {
            List<String> highestScoringHouses =
                    results.getHighestScoringHouses();

            System.out.println(
                    "Step limit reached: no Master collected all the messages.");

            if (highestScoringHouses.size() == 1) {
                System.out.println(
                        "Winner (highest score): " + highestScoringHouses.get(0));
            } else {
                System.out.println(
                        "Draw (same highest score): "
                                + String.join(", ", highestScoringHouses));
            }
        }

        displayEncounters();
    }
}