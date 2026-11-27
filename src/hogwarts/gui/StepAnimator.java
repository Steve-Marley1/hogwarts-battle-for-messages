package hogwarts.gui;

import hogwarts.environment.Tile;
import hogwarts.livingBeings.LivingBeing;
import hogwarts.simulation.Encounter;
import hogwarts.simulation.EncounterEvent;
import hogwarts.simulation.Simulation;
import hogwarts.simulation.enums.DuelSpell;
import hogwarts.simulation.events.EventOutcome;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * Plays one finished simulation step on the {@link Scene}.
 *
 * <p>The beings animate one after another in the order in which they acted.
 * For each being, the animator walks the sprite along its recorded path and
 * plays each encounter that the being started (union, exchange, duel,
 * delivery) at the point of the path where it happened, then plays the
 * petrification if it happened in this turn.
 * Everything is a queue of small timed stages, advanced by {@link #tick}.</p>
 */
final class StepAnimator {

    /** Time to cross one tile, in milliseconds of animation time. */
    private static final double TILE_MS = 120;
    private static final double WALK_FRAME_MS = 90;
    private static final double ACTION_FRAME_MS = 90;
    private static final double CAST_MS = 650;
    private static final double HURT_MS = 600;
    private static final double LINK_MS = 450;
    private static final double BUBBLE_MS = 500;
    private static final double FALL_MS = 450;
    private static final double IMPACT_MS = 650;

    /** One timed piece of the animation. */
    private record Stage(double duration, Runnable onStart,
                         DoubleConsumer onProgress, Runnable onEnd) {
    }

    private final Scene scene;
    private final Deque<Stage> stages = new ArrayDeque<>();
    private double elapsed;
    private boolean started;

    StepAnimator(Scene scene) {
        this.scene = scene;
    }

    // ------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------

    /**
     * Prepares the animation of the step the simulation has just executed.
     */
    void start() {
        stages.clear();
        started = false;
        elapsed = 0;

        Simulation simulation = scene.getSimulation();
        List<LivingBeing> order = simulation.getLastActingOrder();
        List<EncounterEvent> events = Encounter.getEvents();
        List<EventOutcome> randomEvents = simulation.getLastRandomEvents();

        // A random event only happens at the end of the step: until it is
        // played, its victim is still standing and its crater is not there.
        List<LivingBeing> struck = new ArrayList<>();
        for (EventOutcome outcome : randomEvents) {
            if (outcome.victim() != null) {
                struck.add(outcome.victim());
            }
            if (outcome.newObstacle()) {
                scene.getHiddenObstacles().add(outcome.tile());
            }
        }

        // Beings that did not act already show their final state.
        for (BeingView view : scene.getViews()) {
            if (!order.contains(view.getBeing())) {
                view.snapToModel();
                if (struck.contains(view.getBeing())) {
                    view.setPetrified(false);
                }
            }
        }

        for (LivingBeing being : order) {
            BeingView view = scene.viewOf(being);
            if (view == null) {
                continue;
            }
            // Walk up to each event, play it, then go on walking: an event
            // happens where it happened in the turn, not after the walk.
            List<Tile> path = being.getLastPath();
            int cursor = 0;
            for (EncounterEvent event : events) {
                if (event.a() != being) {
                    continue;
                }
                int index = Math.min(Math.max(event.pathIndex(), cursor),
                        path.size() - 1);
                planWalk(view, path.subList(cursor, index + 1));
                cursor = index;
                planEvent(event);
            }
            planWalk(view, path.subList(cursor, path.size()));
            if (!being.isActive() && !struck.contains(being)) {
                planPetrification(view);
            }
        }

        for (EventOutcome outcome : randomEvents) {
            planRandomEvent(outcome);
        }
    }

    // ------------------------------------------------------------------
    // Random events (bonus)
    // ------------------------------------------------------------------

    /** A meteorite falls (or a virus spreads), then its victim is petrified. */
    private void planRandomEvent(EventOutcome outcome) {
        Tile tile = outcome.tile();
        double x = tile.getX() + 0.5;
        double y = tile.getY() + 0.5;
        boolean meteor = outcome.kind() == EventOutcome.Kind.METEOR;
        LivingBeing victim = outcome.victim();
        int level = tile.getLevel();

        if (meteor) {
            stages.add(effectStage(FALL_MS, () -> List.of(Effect.meteor(x, y).onLevel(level))));
        }

        String label;
        if (victim != null) {
            label = (meteor ? "Meteorite! " : "Virus! ") + victim.getName() + " petrified";
        } else {
            label = outcome.newObstacle() ? "Meteorite! New obstacle" : "Meteorite! No crater";
        }
        stages.add(effectStage(IMPACT_MS, () -> {
            if (outcome.newObstacle()) {
                scene.getHiddenObstacles().remove(tile);
                scene.getCraters().add(tile);
            }
            if (!meteor) {
                scene.setVirusSeen(true);
            }
            Effect impact = meteor ? Effect.flash(x, y, new Color(0xff7a1a))
                    : Effect.virus(x, y);
            return List.of(impact.onLevel(level), Effect.bubble(x, y, label).onLevel(level));
        }));

        BeingView view = victim == null ? null : scene.viewOf(victim);
        if (view != null) {
            planPetrification(view);
        }
    }

    private void planWalk(BeingView view, List<Tile> path) {
        if (path.size() < 2) {
            return;
        }
        int segments = path.size() - 1;
        double duration = segments * TILE_MS;

        stages.add(new Stage(duration,
                () -> view.play(BeingView.Pose.WALK),
                progress -> {
                    double position = progress * segments;
                    int index = Math.min((int) position, segments - 1);
                    double fraction = position - index;
                    Tile from = path.get(index);
                    Tile to = path.get(index + 1);
                    view.setPosition(
                            from.getX() + (to.getX() - from.getX()) * fraction,
                            from.getY() + (to.getY() - from.getY()) * fraction);
                    // On stairs, the student climbs to the other floor.
                    view.setLevel(from.getLevel()
                            + (to.getLevel() - from.getLevel()) * fraction);
                    view.setFacing(Facing.between(from, to));
                    view.setPoseTime(progress * duration);
                },
                () -> {
                    Tile last = path.get(segments);
                    view.setPosition(last.getX(), last.getY());
                    view.setLevel(last.getLevel());
                    view.play(BeingView.Pose.IDLE);
                }));
    }

    private void planEvent(EncounterEvent event) {
        switch (event.type()) {
            case UNION -> planUnion(event);
            case EXCHANGE -> planExchange(event);
            case DUEL -> planDuel(event);
            case NO_DUEL_SAFEZONE -> planBubble(event);
            case DELIVERY -> planDelivery(event);
        }
    }

    // Positions are read when the stage starts, not when it is planned:
    // by then the earlier turns of the step have moved the beings.

    private void planUnion(EncounterEvent event) {
        stages.add(effectStage(LINK_MS, () -> {
            double[] a = centreOf(event.a());
            double[] b = centreOf(event.b());
            return List.of(
                    Effect.flash(a[0], a[1], HouseColors.of(event.a().getHouse())).onLevel(a[2]),
                    Effect.flash(b[0], b[1], HouseColors.of(event.b().getHouse())).onLevel(b[2]));
        }));
    }

    private void planExchange(EncounterEvent event) {
        stages.add(effectStage(LINK_MS, () -> {
            double[] a = centreOf(event.a());
            double[] b = centreOf(event.b());
            return List.of(
                    Effect.envelope(a[0], a[1], b[0], b[1]).onLevel(a[2]),
                    Effect.envelope(b[0], b[1], a[0], a[1]).onLevel(b[2]));
        }));
    }

    private void planDelivery(EncounterEvent event) {
        if (event.b() == null || event.b().getTile() == null) {
            return;
        }
        stages.add(effectStage(LINK_MS, () -> {
            double[] student = centreOf(event.a());
            Tile masterTile = event.b().getTile();
            return List.of(Effect.envelope(student[0], student[1],
                    masterTile.getX() + 0.5, masterTile.getY() + 0.5).onLevel(masterTile.getLevel()));
        }));
    }

    private void planBubble(EncounterEvent event) {
        stages.add(effectStage(BUBBLE_MS, () -> {
            double[] c = centreOf(event.a());
            return List.of(Effect.bubble(c[0], c[1], "SafeZone: no duel").onLevel(c[2]));
        }));
    }

    private void planDuel(EncounterEvent event) {
        BeingView viewA = scene.viewOf(event.a());
        BeingView viewB = scene.viewOf(event.b());
        List<Effect> bubbles = new ArrayList<>();

        // Both cast their spell...
        stages.add(new Stage(CAST_MS,
                () -> {
                    double[] a = centreOf(event.a());
                    double[] b = centreOf(event.b());
                    bubbles.clear();
                    bubbles.add(Effect.bubble(a[0], a[1], spellName(event.spellA())).onLevel(a[2]));
                    bubbles.add(Effect.bubble(b[0], b[1], spellName(event.spellB())).onLevel(b[2]));
                    play(viewA, BeingView.Pose.CAST);
                    play(viewB, BeingView.Pose.CAST);
                    scene.getEffects().addAll(bubbles);
                },
                progress -> {
                    time(viewA, progress * CAST_MS);
                    time(viewB, progress * CAST_MS);
                    for (Effect bubble : bubbles) {
                        bubble.setProgress(progress);
                    }
                },
                () -> {
                    scene.getEffects().removeAll(bubbles);
                    idle(viewA);
                    idle(viewB);
                }));

        // ...then the loser is hurt.
        BeingView loser = scene.viewOf(event.loser());
        if (loser != null) {
            stages.add(new Stage(HURT_MS,
                    () -> loser.play(BeingView.Pose.HURT),
                    progress -> loser.setPoseTime(progress * HURT_MS),
                    () -> idle(loser)));
        }
    }

    private void planPetrification(BeingView view) {
        stages.add(new Stage(HURT_MS,
                () -> view.play(BeingView.Pose.HURT),
                progress -> view.setPoseTime(progress * HURT_MS),
                () -> {
                    view.setPetrified(true);
                    view.play(BeingView.Pose.IDLE);
                }));
    }

    // ------------------------------------------------------------------
    // Helpers for the stages
    // ------------------------------------------------------------------

    /**
     * A stage that creates its effects when it starts (so that positions
     * are current) and removes them when it ends.
     */
    private Stage effectStage(double duration, Supplier<List<Effect>> creator) {
        List<Effect> effects = new ArrayList<>();
        return new Stage(duration,
                () -> {
                    effects.clear();
                    effects.addAll(creator.get());
                    scene.getEffects().addAll(effects);
                },
                progress -> {
                    for (Effect effect : effects) {
                        effect.setProgress(progress);
                    }
                },
                () -> scene.getEffects().removeAll(effects));
    }

    /** The middle of the tile where a being is drawn, in tile units, and its floor. */
    private double[] centreOf(LivingBeing being) {
        BeingView view = scene.viewOf(being);
        if (view != null) {
            return new double[]{view.getX() + 0.5, view.getY() + 0.5, view.getLevel()};
        }
        Tile tile = being.getTile();
        return new double[]{tile.getX() + 0.5, tile.getY() + 0.5, tile.getLevel()};
    }

    private static void play(BeingView view, BeingView.Pose pose) {
        if (view != null) {
            view.play(pose);
        }
    }

    private static void time(BeingView view, double millis) {
        if (view != null) {
            view.setPoseTime(millis);
        }
    }

    private static void idle(BeingView view) {
        if (view != null) {
            view.play(BeingView.Pose.IDLE);
        }
    }

    private static String spellName(DuelSpell spell) {
        if (spell == null) {
            return "?";
        }
        String name = spell.name();
        return name.charAt(0) + name.substring(1).toLowerCase() + "!";
    }

    // ------------------------------------------------------------------
    // Running
    // ------------------------------------------------------------------

    /** True when every stage of the step has been played. */
    boolean isDone() {
        return stages.isEmpty();
    }

    /**
     * Advances the animation.
     *
     * @param millis the animation time to add (already scaled by the speed)
     */
    void tick(double millis) {
        double remaining = millis;
        while (!stages.isEmpty()) {
            Stage stage = stages.peek();
            if (!started) {
                stage.onStart().run();
                started = true;
                elapsed = 0;
            }
            double left = stage.duration() - elapsed;
            if (remaining < left) {
                elapsed += remaining;
                stage.onProgress().accept(elapsed / stage.duration());
                return;
            }
            remaining -= left;
            stage.onProgress().accept(1.0);
            stage.onEnd().run();
            stages.poll();
            started = false;
        }
    }

    /** Frame duration of the walk cycle, used by the map panel. */
    static double walkFrameMillis() {
        return WALK_FRAME_MS;
    }

    /** Frame duration of the cast and hurt animations. */
    static double actionFrameMillis() {
        return ACTION_FRAME_MS;
    }
}
