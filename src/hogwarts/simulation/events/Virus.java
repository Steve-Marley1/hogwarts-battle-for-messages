package hogwarts.simulation.events;

import hogwarts.environment.Map;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.utils.RandomGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * A virus reaches one random active student outside the SafeZones (the
 * SafeZones protect from it). The student becomes an obstacle, as if it had
 * no EP left.
 */
public class Virus extends RandomEvent {

    /** Chance of an infection at each step. */
    public static final double DEFAULT_PROBABILITY = 0.01;

    public Virus() {
        super(DEFAULT_PROBABILITY);
    }

    @Override
    protected EventOutcome happen(Map map, List<LivingBeing> students) {
        List<LivingBeing> exposed = new ArrayList<>();
        for (LivingBeing student : students) {
            if (student.isActive() && student.getTile() != null
                    && !student.getTile().isInSafeZone()) {
                exposed.add(student);
            }
        }
        if (exposed.isEmpty()) {
            return null;
        }

        LivingBeing victim = RandomGenerator.pick(exposed);
        victim.strike();
        return new EventOutcome(EventOutcome.Kind.VIRUS, victim.getTile(), victim, false,
                "Virus infects " + victim.getName() + " at " + victim.getTile()
                        + ": petrified, all messages lost");
    }
}
