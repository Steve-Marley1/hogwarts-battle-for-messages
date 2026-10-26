package hogwarts.livingBeings.alliances;

import hogwarts.livingBeings.LivingBeing;

/** Alliance A (the "good" side): Gryffindor + Hufflepuff. */
public abstract class OrderOfThePhoenix extends LivingBeing {

    protected OrderOfThePhoenix(String name) {
        super(name);
    }

    @Override
    public boolean isAllyOf(LivingBeing other) {
        return other instanceof OrderOfThePhoenix;
    }
}
