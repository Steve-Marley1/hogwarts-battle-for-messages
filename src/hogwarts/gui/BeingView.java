package hogwarts.gui;

import hogwarts.environment.Tile;
import hogwarts.livingBeings.LivingBeing;

/**
 * What the map currently shows for one student: where it is drawn (which
 * can be between two tiles during an animation), which way it faces and
 * which animation it plays. The model already holds the final state of the
 * step, so the view keeps its own copy until the animation catches up.
 */
final class BeingView {

    /** The animation a student is playing. */
    enum Pose {
        IDLE, WALK, CAST, HURT
    }

    private final LivingBeing being;
    private double x;
    private double y;
    /** The floor where the view is drawn; between two floors on stairs. */
    private double level;
    private Facing facing = Facing.DOWN;
    private Pose pose = Pose.IDLE;
    private double poseTime;
    private boolean petrified;

    BeingView(LivingBeing being) {
        this.being = being;
    }

    /** Puts the view on the tile where the model currently stands. */
    void snapToModel() {
        Tile tile = being.getTile();
        if (tile != null) {
            x = tile.getX();
            y = tile.getY();
            level = tile.getLevel();
        }
        petrified = !being.isActive();
        pose = Pose.IDLE;
    }

    /** Faces the last direction the student walked in. */
    void faceLastDirection() {
        facing = Facing.of(being.getLastDirection());
    }

    /** Starts an animation from its first frame. */
    void play(Pose newPose) {
        pose = newPose;
        poseTime = 0;
    }

    LivingBeing getBeing() {
        return being;
    }

    double getX() {
        return x;
    }

    double getY() {
        return y;
    }

    void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    double getLevel() {
        return level;
    }

    void setLevel(double level) {
        this.level = level;
    }

    Facing getFacing() {
        return facing;
    }

    void setFacing(Facing facing) {
        this.facing = facing;
    }

    Pose getPose() {
        return pose;
    }

    double getPoseTime() {
        return poseTime;
    }

    void setPoseTime(double poseTime) {
        this.poseTime = poseTime;
    }

    boolean isPetrified() {
        return petrified;
    }

    void setPetrified(boolean petrified) {
        this.petrified = petrified;
    }
}
