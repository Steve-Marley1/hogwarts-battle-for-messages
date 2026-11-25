
package hogwarts.simulation;

import hogwarts.livingBeings.House;
import hogwarts.livingBeings.masters.Master;
import hogwarts.livingBeings.masters.MasterGryffindor;
import hogwarts.livingBeings.masters.MasterHufflepuff;
import hogwarts.livingBeings.masters.MasterRavenclaw;
import hogwarts.livingBeings.masters.MasterSlytherin;

import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates victory conditions and calculates the final house rankings.
 *
 * <p>The results are based on the scores and collected messages of the
 * four house masters.</p>
 */
public final class SimulationResults {

    private final int totalMessages;
    private final List<MasterEntry> masters;

    /**
     * Creates a results evaluator.
     *
     * @param totalMessages the number of distinct messages required for victory
     * @throws IllegalArgumentException if totalMessages is less than one
     */
    public SimulationResults(int totalMessages) {
        if (totalMessages < 1) {
            throw new IllegalArgumentException(
                    "totalMessages must be positive.");
        }

        this.totalMessages = totalMessages;
        this.masters = List.of(
                new MasterEntry("Gryffindor",
                        MasterGryffindor.getInstance()),
                new MasterEntry("Hufflepuff",
                        MasterHufflepuff.getInstance()),
                new MasterEntry("Ravenclaw",
                        MasterRavenclaw.getInstance()),
                new MasterEntry("Slytherin",
                        MasterSlytherin.getInstance())
        );
    }

    /**
     * Checks whether any house master has collected every distinct message.
     *
     * @return {@code true} if a master has met the victory condition
     */
    public boolean hasWinner() {
        return masters.stream()
                .anyMatch(entry ->
                        entry.master().hasAllMessages(totalMessages));
    }

    /**
     * Returns the score of one house.
     *
     * @param house the house
     * @return the number of distinct messages its master holds
     */
    public int getScore(House house) {
        return masters.get(house.ordinal()).master().getScore();
    }

    /**
     * Returns the number of distinct messages required for victory.
     *
     * @return the total number of messages
     */
    public int getTotalMessages() {
        return totalMessages;
    }

    /**
     * Returns a formatted score line for each house.
     *
     * @return the current scores in house order
     */
    public List<String> getScoreLines() {
        List<String> lines = new ArrayList<>();

        for (MasterEntry entry : masters) {
            lines.add(entry.houseName() + ": "
                    + entry.master().getScore());
        }

        return lines;
    }

    /**
     * Returns the house or houses with the highest score.
     *
     * <p>This method reports the highest-scoring house even if the simulation
     * stopped before any master collected all messages. Call {@link #hasWinner()}
     * separately to determine whether the victory condition was achieved.</p>
     *
     * @return the names of all houses tied for the highest score
     */
    public List<String> getHighestScoringHouses() {
        int bestScore = masters.stream()
                .mapToInt(entry -> entry.master().getScore())
                .max()
                .orElseThrow();

        return masters.stream()
                .filter(entry -> entry.master().getScore() == bestScore)
                .map(MasterEntry::houseName)
                .toList();
    }

    /**
     * Associates a house name with its master.
     *
     * @param houseName the name of the house
     * @param master the corresponding master
     */
    private record MasterEntry(String houseName, Master master) {
    }


    /**
     * Returns the names of the houses whose masters have collected
     * all distinct messages.
     *
     * @return the winning house names, or an empty list if there is no winner
     */
    public List<String> getWinningHouses() {
        return masters.stream()
                .filter(entry ->
                        entry.master().hasAllMessages(totalMessages))
                .map(MasterEntry::houseName)
                .toList();
    }

}
