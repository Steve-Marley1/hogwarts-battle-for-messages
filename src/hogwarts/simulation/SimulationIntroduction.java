
package hogwarts.simulation;

/**
 * Displays the welcome screen and instructions before the simulation starts.
 */
public class SimulationIntroduction {

    public void display() {
        System.out.println();
        System.out.println("==================================================");
        System.out.println("          WELCOME TO HOGWARTS!");
        System.out.println("       THE BATTLE FOR THE MESSAGES");
        System.out.println("==================================================");
        System.out.println();

        System.out.println("Welcome, young witches and wizards!");
        System.out.println("Hogwarts is buzzing with activity, and important");
        System.out.println("messages must find their way back to their houses.");
        System.out.println();

        System.out.println(" FOUR HOUSES, FOUR MASTERS");
        System.out.println("--------------------------------------------------");
        System.out.println(" G  - Gryffindor");
        System.out.println(" H  - Hufflepuff");
        System.out.println(" R  - Ravenclaw");
        System.out.println(" S  - Slytherin");
        System.out.println();

        System.out.println(" HOW TO PLAY");
        System.out.println("--------------------------------------------------");
        System.out.println(" - Students move around the Hogwarts map.");
        System.out.println(" - Students can meet other students and exchange");
        System.out.println("   messages according to the simulation rules.");
        System.out.println(" - Masters remain in their home SafeZones.");
        System.out.println(" - Obstacles block movement.");
        System.out.println(" - Petrified students cannot move.");
        System.out.println(" - The goal is for a master to collect all the");
        System.out.println("   messages distributed at the start.");
        System.out.println();

        System.out.println(" MAP LEGEND");
        System.out.println("--------------------------------------------------");
        System.out.println(" GM, HM, RM, SM = House masters");
        System.out.println(" g1, g2, h1, h2 = Individual students");
        System.out.println(" ## = Obstacle");
        System.out.println(" xx = Petrified student");
        System.out.println(" :: = Empty SafeZone tile");
        System.out.println(" .. = Empty tile");
        System.out.println();

        System.out.println("Who will win the battle for the messages?");
        System.out.println("Let the magic begin!");
        System.out.println("==================================================");
        System.out.println();
    }
}
