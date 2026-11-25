package hogwarts.gui;

import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.Simulation;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/**
 * Everything the map panel draws besides the model itself: one
 * {@link BeingView} per student and the running effects. The animator
 * changes it, the map panel reads it.
 */
final class Scene {

    private final Simulation simulation;
    private final IdentityHashMap<LivingBeing, BeingView> views =
            new IdentityHashMap<>();
    private final List<BeingView> viewList = new ArrayList<>();
    private final List<Effect> effects = new ArrayList<>();

    Scene(Simulation simulation) {
        this.simulation = simulation;
        for (LivingBeing being : simulation.getMobileBeings()) {
            BeingView view = new BeingView(being);
            views.put(being, view);
            viewList.add(view);
        }
        snapToModel();
    }

    /** Draws every student where the model says it is, facing its last move. */
    void snapToModel() {
        for (BeingView view : viewList) {
            view.snapToModel();
            view.faceLastDirection();
        }
        effects.clear();
    }

    Simulation getSimulation() {
        return simulation;
    }

    /** The view of a student, or null for a Master. */
    BeingView viewOf(LivingBeing being) {
        return views.get(being);
    }

    List<BeingView> getViews() {
        return viewList;
    }

    List<Effect> getEffects() {
        return effects;
    }
}
