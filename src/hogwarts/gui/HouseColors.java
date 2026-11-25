package hogwarts.gui;

import hogwarts.livingBeings.House;

import java.awt.Color;

/**
 * The colour and the display name of each house, shared by every panel.
 */
final class HouseColors {

    private static final Color GRYFFINDOR = new Color(0x9b1c1c);
    private static final Color HUFFLEPUFF = new Color(0xe0b000);
    private static final Color RAVENCLAW = new Color(0x1f4e9c);
    private static final Color SLYTHERIN = new Color(0x1a6b34);

    private HouseColors() {
        // Utility class; instances are not needed.
    }

    /** The colour of a house. */
    static Color of(House house) {
        return switch (house) {
            case GRYFFINDOR -> GRYFFINDOR;
            case HUFFLEPUFF -> HUFFLEPUFF;
            case RAVENCLAW -> RAVENCLAW;
            case SLYTHERIN -> SLYTHERIN;
        };
    }

    /** A readable text colour on top of the house colour. */
    static Color textOn(House house) {
        return house == House.HUFFLEPUFF ? Color.BLACK : Color.WHITE;
    }

    /** The name of a house, such as "Gryffindor". */
    static String nameOf(House house) {
        String name = house.name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
