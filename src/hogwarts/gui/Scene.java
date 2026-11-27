package hogwarts.gui;

import hogwarts.environment.Tile;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.Simulation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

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
    /** New obstacles not drawn yet: the meteorite has not landed. */
    private final Set<Tile> hiddenObstacles =
            Collections.newSetFromMap(new IdentityHashMap<>());
    /** Obstacles that a meteorite left in this game, drawn as craters. */
    private final Set<Tile> craters =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean showingRoutes = true;
    private boolean virusSeen;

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
        hiddenObstacles.clear();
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

    /** Obstacles of the model that the map must not draw yet. */
    Set<Tile> getHiddenObstacles() {
        return hiddenObstacles;
    }

    /** The obstacles that a meteorite left, so the map can tell them from the rocks. */
    Set<Tile> getCraters() {
        return craters;
    }

    /** True once a virus has spread in this game (the legend then explains it). */
    boolean isVirusSeen() {
        return virusSeen;
    }

    void setVirusSeen(boolean virusSeen) {
        this.virusSeen = virusSeen;
    }

    /** True when the planned ways home of the tired students are drawn. */
    boolean isShowingRoutes() {
        return showingRoutes;
    }

    /** Routes are hidden while a step is animated, because they are planned from the final positions. */
    void setShowingRoutes(boolean showingRoutes) {
        this.showingRoutes = showingRoutes;
    }
}
