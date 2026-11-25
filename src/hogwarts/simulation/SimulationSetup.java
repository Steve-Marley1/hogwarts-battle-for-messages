
package hogwarts.simulation;

import hogwarts.environment.Map;
import hogwarts.environment.SafeZone;
import hogwarts.livingBeings.House;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.livingBeings.houses.Gryffindor;
import hogwarts.livingBeings.houses.Hufflepuff;
import hogwarts.livingBeings.houses.Ravenclaw;
import hogwarts.livingBeings.houses.Slytherin;
import hogwarts.livingBeings.masters.Master;
import hogwarts.livingBeings.masters.MasterGryffindor;
import hogwarts.livingBeings.masters.MasterHufflepuff;
import hogwarts.livingBeings.masters.MasterRavenclaw;
import hogwarts.livingBeings.masters.MasterSlytherin;
import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Initializes the entities and starting messages for a simulation.
 *
 * <p>Places the four house masters in their safe zones, creates the
 * requested number of students per house, and distributes distinct
 * initial messages among the students.</p>
 */
public final class SimulationSetup {

    private SimulationSetup() {
        // Utility class; instances are not needed.
    }

    /**
     * Puts the static state back to a clean start, so that several games
     * can run one after the other in the same JVM (the GUI "New game").
     *
     * <p>The four Masters are singletons: they are created here if needed,
     * then their messages and their tile (which belongs to the previous
     * map) are cleared. The instance counters restart at the number of
     * Masters, one per house, because those objects stay alive. The
     * encounter statistics and log are emptied. Called once, by the
     * Simulation constructor.</p>
     */
    public static void resetWorld() {
        Master[] masters = {
                MasterGryffindor.getInstance(),
                MasterHufflepuff.getInstance(),
                MasterRavenclaw.getInstance(),
                MasterSlytherin.getInstance()
        };

        for (Master master : masters) {
            master.resetForNewGame();
        }

        LivingBeing.resetTotalCount(masters.length);
        Gryffindor.resetCount(1);
        Hufflepuff.resetCount(1);
        Ravenclaw.resetCount(1);
        Slytherin.resetCount(1);
        Encounter.resetStatistics();
    }

    /**
     * Initializes the simulation's masters, students, and messages.
     *
     * @param map              the map on which entities will be placed
     * @param mobileBeings     the list that will hold the created students
     * @param studentsPerHouse the number of students to create per house
     * @param initialMessages  the messages to distribute
     * @return the number of distinct messages that must be collected
     * @throws IllegalArgumentException if an argument is invalid
     */
    public static int initialize(
            Map map,
            List<LivingBeing> mobileBeings,
            int studentsPerHouse,
            List<String> initialMessages) {

        if (map == null) {
            throw new IllegalArgumentException("Map cannot be null.");
        }
        if (mobileBeings == null) {
            throw new IllegalArgumentException(
                    "Mobile beings list cannot be null.");
        }
        if (studentsPerHouse < 1) {
            throw new IllegalArgumentException(
                    "There must be at least one student per house.");
        }
        if (initialMessages == null || initialMessages.isEmpty()) {
            throw new IllegalArgumentException(
                    "Provide at least one initial message.");
        }

        Set<String> distinctMessages =
                new LinkedHashSet<>(initialMessages);

        if (distinctMessages.contains(null)) {
            throw new IllegalArgumentException(
                    "Messages cannot be null.");
        }

        SafeZone referenceZone = map.getSafeZone(House.GRYFFINDOR);

        int maxStudentsPerHouse =
                referenceZone.getWidth() * referenceZone.getHeight() - 1;

        if (studentsPerHouse > maxStudentsPerHouse) {
            throw new IllegalArgumentException(
                    "Too many students per house. Maximum for this map: "
                            + maxStudentsPerHouse
            );
        }

        placeMasters(map);
        createStudents(map, mobileBeings, studentsPerHouse);
        distributeMessages(mobileBeings, distinctMessages);

        return distinctMessages.size();
    }

    /**
     * Places all four house masters in their designated safe zones.
     *
     * @param map the map on which the masters will be placed
     */
    private static void placeMasters(Map map) {
        map.placeInSafeZone(MasterGryffindor.getInstance());
        map.placeInSafeZone(MasterHufflepuff.getInstance());
        map.placeInSafeZone(MasterRavenclaw.getInstance());
        map.placeInSafeZone(MasterSlytherin.getInstance());
    }

    /**
     * Creates and places students for every Hogwarts house.
     *
     * @param map              the map on which students will be placed
     * @param mobileBeings     the list to which students will be added
     * @param studentsPerHouse the number of students per house
     */
    private static void createStudents(
            Map map,
            List<LivingBeing> mobileBeings,
            int studentsPerHouse) {

        for (House house : House.values()) {
            for (int i = 1; i <= studentsPerHouse; i++) {
                LivingBeing student = createStudent(house, i);

                mobileBeings.add(student);
                map.placeInSafeZone(student);
            }
        }
    }

    /**
     * Creates a student belonging to the specified house.
     *
     * @param house  the student's house
     * @param number the student's number within that house
     * @return the newly created student
     */
    private static LivingBeing createStudent(House house, int number) {
        return switch (house) {
            case GRYFFINDOR -> new Gryffindor("Gryffindor-" + number);
            case HUFFLEPUFF -> new Hufflepuff("Hufflepuff-" + number);
            case RAVENCLAW -> new Ravenclaw("Ravenclaw-" + number);
            case SLYTHERIN -> new Slytherin("Slytherin-" + number);
        };
    }


    /**
     * Distributes distinct messages among randomly ordered students.
     *
     * <p>Each message is assigned to one student. Shuffling the students
     * first randomizes the assignment while ensuring that no message
     * is distributed more than once.</p>
     *
     * @param mobileBeings the students receiving messages
     * @param messages     the distinct messages to distribute
     */
    private static void distributeMessages(
            List<LivingBeing> mobileBeings,
            Set<String> messages) {

        if (mobileBeings.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one student is required.");
        }

        List<LivingBeing> shuffledStudents =
                new ArrayList<>(mobileBeings);

        RandomGenerator.shuffle(shuffledStudents);

        int studentIndex = 0;

        for (String message : messages) {
            LivingBeing student = shuffledStudents.get(
                    studentIndex % shuffledStudents.size());

            student.getMessages().add(message);
            studentIndex++;
        }
    }

}
