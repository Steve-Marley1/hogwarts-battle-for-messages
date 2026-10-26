package hogwarts.livingBeings.alliances;

import hogwarts.livingBeings.LivingBeing;

/** Alliance B (the "dark" side): Ravenclaw + Slytherin. */
public abstract class DarkAlliance extends LivingBeing {

    protected DarkAlliance(String name) {
        super(name);
    }

    @Override
    public boolean isAllyOf(LivingBeing other) {
        return other instanceof DarkAlliance;
    }
}
