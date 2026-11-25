package hogwarts.gui;

import hogwarts.livingBeings.House;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Loads the sprite strips and the terrain tiles from the assets folder.
 *
 * <p>The folder is searched in this order: {@code ./assets}, the folder
 * next to the compiled classes (the parent of {@code out/}), then the
 * parent of the working directory. A file that cannot be read is listed in
 * {@link #getMissing()} and its image is null; the map then draws a
 * coloured circle instead, so the application never fails on missing
 * art.</p>
 */
final class Sprites {

    /** Width and height of one frame in a strip. */
    static final int FRAME = 64;

    /** The animations used by the GUI (all strips are one row of frames). */
    enum Clip {
        WALK_DOWN("walk-down"),
        WALK_UP("walk-up"),
        WALK_LEFT("walk-left"),
        WALK_RIGHT("walk-right"),
        CAST("cast-down"),
        HURT("hurt");

        private final String suffix;

        Clip(String suffix) {
            this.suffix = suffix;
        }

        /** The walk animation for a facing. */
        static Clip walk(Facing facing) {
            return switch (facing) {
                case DOWN -> WALK_DOWN;
                case UP -> WALK_UP;
                case LEFT -> WALK_LEFT;
                case RIGHT -> WALK_RIGHT;
            };
        }
    }

    /**
     * Where the feet of a character stand inside the 64x64 frame.
     *
     * @param centerX the middle column of the figure
     * @param feetY   the lowest row of the figure
     */
    record Anchor(int centerX, int feetY) {
    }

    private static final Anchor DEFAULT_ANCHOR = new Anchor(32, 62);

    private final HashMap<String, BufferedImage[]> strips = new HashMap<>();
    private final HashMap<String, BufferedImage> statues = new HashMap<>();
    private final HashMap<String, Anchor> anchors = new HashMap<>();
    private final List<String> missing = new ArrayList<>();
    private final List<String> searched = new ArrayList<>();
    private Path assetsDir;
    private BufferedImage grass;
    private BufferedImage stone;
    private BufferedImage rock;

    private Sprites() {
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    /** Finds the assets folder and loads everything it can. */
    static Sprites load() {
        Sprites sprites = new Sprites();
        sprites.assetsDir = sprites.findAssetsDir();

        if (sprites.assetsDir == null) {
            sprites.missing.add("assets/sprites (looked in: "
                    + String.join("; ", sprites.searched) + ")");
        }

        sprites.grass = sprites.readTile("grass.png");
        sprites.stone = sprites.readTile("stone.png");
        sprites.rock = trim(sprites.readTile("rock.png"));

        for (House house : House.values()) {
            for (boolean master : new boolean[]{false, true}) {
                for (Clip clip : Clip.values()) {
                    sprites.strips.put(key(house, master, clip),
                            sprites.readStrip(house, master, clip));
                }
                sprites.anchors.put(key(house, master, null),
                        sprites.measureAnchor(house, master));
            }
        }
        return sprites;
    }

    private Path findAssetsDir() {
        List<Path> candidates = new ArrayList<>();
        candidates.add(Path.of("assets"));
        try {
            Path classes = Path.of(Sprites.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            Path parent = classes.toAbsolutePath().getParent();
            if (parent != null) {
                candidates.add(parent.resolve("assets"));
            }
        } catch (URISyntaxException | RuntimeException e) {
            // No usable code source: the other candidates remain.
        }
        Path parentOfWorkingDir = Path.of("").toAbsolutePath().getParent();
        if (parentOfWorkingDir != null) {
            candidates.add(parentOfWorkingDir.resolve("assets"));
        }

        for (Path candidate : candidates) {
            Path absolute = candidate.toAbsolutePath().normalize();
            searched.add(absolute.toString());
            if (Files.isDirectory(absolute.resolve("sprites"))) {
                return absolute;
            }
        }
        return null;
    }

    private BufferedImage readTile(String name) {
        return readImage(assetsDir == null ? null
                : assetsDir.resolve("tiles").resolve(name));
    }

    private BufferedImage[] readStrip(House house, boolean master, Clip clip) {
        String name = house.name().toLowerCase() + "-"
                + (master ? "master" : "student") + "-" + clip.suffix + ".png";
        BufferedImage strip = readImage(assetsDir == null ? null
                : assetsDir.resolve("sprites").resolve(name));
        if (strip == null) {
            return null;
        }
        int count = strip.getWidth() / FRAME;
        BufferedImage[] frames = new BufferedImage[count];
        for (int i = 0; i < count; i++) {
            frames[i] = strip.getSubimage(i * FRAME, 0, FRAME,
                    Math.min(FRAME, strip.getHeight()));
        }
        return count == 0 ? null : frames;
    }

    private BufferedImage readImage(Path file) {
        if (file == null) {
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(new File(file.toString()));
            if (image == null) {
                missing.add(file + " (not an image)");
            }
            return image;
        } catch (IOException e) {
            missing.add(file.toString());
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Access
    // ------------------------------------------------------------------

    /** The frames of an animation, or null if the strip is missing. */
    BufferedImage[] frames(House house, boolean master, Clip clip) {
        return strips.get(key(house, master, clip));
    }

    /** Where the feet of this character are inside a frame. */
    Anchor anchor(House house, boolean master) {
        return anchors.get(key(house, master, null));
    }

    /**
     * The student standing still in greyscale, used for petrified
     * students. Converted once, then cached. Null if the sprite is missing.
     */
    BufferedImage statue(House house) {
        String key = house.name();
        if (!statues.containsKey(key)) {
            BufferedImage[] walk = frames(house, false, Clip.WALK_DOWN);
            statues.put(key, walk == null ? null : toGrey(walk[0]));
        }
        return statues.get(key);
    }

    BufferedImage grass() {
        return grass;
    }

    BufferedImage stone() {
        return stone;
    }

    /** The rock image, cropped to its visible pixels. */
    BufferedImage rock() {
        return rock;
    }

    /** Paths of the files that could not be loaded. */
    List<String> getMissing() {
        return missing;
    }

    // ------------------------------------------------------------------
    // Image helpers
    // ------------------------------------------------------------------

    private static String key(House house, boolean master, Clip clip) {
        return house + "-" + master + "-" + clip;
    }

    private Anchor measureAnchor(House house, boolean master) {
        BufferedImage[] walk = strips.get(key(house, master, Clip.WALK_DOWN));
        if (walk == null) {
            return DEFAULT_ANCHOR;
        }
        int[] box = visibleBox(walk[0]);
        return box == null ? DEFAULT_ANCHOR
                : new Anchor((box[0] + box[2]) / 2, box[3]);
    }

    /** Smallest box {minX, minY, maxX, maxY} holding the non-transparent pixels. */
    private static int[] visibleBox(BufferedImage image) {
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 10) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < 0 ? null : new int[]{minX, minY, maxX, maxY};
    }

    private static BufferedImage trim(BufferedImage image) {
        if (image == null) {
            return null;
        }
        int[] box = visibleBox(image);
        if (box == null) {
            return image;
        }
        return image.getSubimage(box[0], box[1],
                box[2] - box[0] + 1, box[3] - box[1] + 1);
    }

    private static BufferedImage toGrey(BufferedImage source) {
        BufferedImage grey = new BufferedImage(source.getWidth(),
                source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int argb = source.getRGB(x, y);
                int alpha = argb >>> 24;
                int r = (argb >> 16) & 0xff;
                int g = (argb >> 8) & 0xff;
                int b = argb & 0xff;
                int luma = (int) (0.299 * r + 0.587 * g + 0.114 * b);
                int value = 60 + luma * 2 / 3;
                grey.setRGB(x, y, (alpha << 24) | (value << 16)
                        | (value << 8) | value);
            }
        }
        return grey;
    }
}
