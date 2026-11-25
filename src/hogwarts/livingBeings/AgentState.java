package hogwarts.livingBeings;

/**
 * Life-cycle state of a living being (see the state diagram).
 *   RESTING    = recovering energy inside its own SafeZone (also the
 *                state at creation)
 *   EXPLORING  = EP >= 20%, random moves
 *   GOING_HOME = EP < 20%, moves toward its own SafeZone
 *   PETRIFIED  = EP == 0, the being is now an obstacle (and lost its messages)
 */
public enum AgentState {
    RESTING, EXPLORING, GOING_HOME, PETRIFIED
}
