package hogwarts.gui;

import java.awt.Color;

/**
 * A short decoration drawn above the map during an animation: an envelope
 * flying between two points, a coloured flash, or a text bubble.
 * Coordinates are in tile units (0.5 is the middle of a tile).
 */
final class Effect {

    /** The kinds of decoration. */
    enum Kind {
        ENVELOPE, FLASH, BUBBLE, METEOR, VIRUS
    }

    private final Kind kind;
    private final double fromX;
    private final double fromY;
    private final double toX;
    private final double toY;
    private final String text;
    private final Color color;
    private double progress;
    /** The floor where the effect is drawn (bonus: 3D world). */
    private double level;

    private Effect(Kind kind, double fromX, double fromY,
                   double toX, double toY, String text, Color color) {
        this.kind = kind;
        this.fromX = fromX;
        this.fromY = fromY;
        this.toX = toX;
        this.toY = toY;
        this.text = text;
        this.color = color;
    }

    /** An envelope that travels from one point to another. */
    static Effect envelope(double fromX, double fromY, double toX, double toY) {
        return new Effect(Kind.ENVELOPE, fromX, fromY, toX, toY, null, null);
    }

    /** A growing, fading circle of the given colour. */
    static Effect flash(double x, double y, Color color) {
        return new Effect(Kind.FLASH, x, y, x, y, null, color);
    }

    /** A small speech bubble above a point. */
    static Effect bubble(double x, double y, String text) {
        return new Effect(Kind.BUBBLE, x, y, x, y, text, null);
    }

    /** A meteorite that falls from the top of the map onto a point. */
    static Effect meteor(double x, double y) {
        return new Effect(Kind.METEOR, x, -1.5, x, y, null, null);
    }

    /** A green cloud that swells around a point. */
    static Effect virus(double x, double y) {
        return new Effect(Kind.VIRUS, x, y, x, y, null, null);
    }

    /** Puts the effect on a floor and returns it. */
    Effect onLevel(double level) {
        this.level = level;
        return this;
    }

    double getLevel() {
        return level;
    }

    Kind getKind() {
        return kind;
    }

    /** The x position where the effect ends (the target). */
    double getTargetX() {
        return toX;
    }

    /** The y position where the effect ends (the target). */
    double getTargetY() {
        return toY;
    }

    /** The x position at the current progress. */
    double getX() {
        return fromX + (toX - fromX) * progress;
    }

    /** The y position at the current progress. */
    double getY() {
        return fromY + (toY - fromY) * progress;
    }

    String getText() {
        return text;
    }

    Color getColor() {
        return color;
    }

    /** From 0 (start) to 1 (end). */
    double getProgress() {
        return progress;
    }

    void setProgress(double progress) {
        this.progress = progress;
    }
}
