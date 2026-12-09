import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

// Images and fonts loaded once
final class GameAssets {
    // One cell of the hero sheet plus where its body sits inside the 64x128 cell
    record HeroFrame(BufferedImage image, int top, int bottom) {}
    record AimPose(HeroFrame frame, double tipX, double tipY, double anchorY) {}
    private final AimPose[][][] lowerAim = loadSideDownAim();

    static final int HERO_CELL_WIDTH = 64;
    static final int HERO_CELL_HEIGHT = 128;

    private final HeroFrame[][] hero = heroFrames(load("hero/hust-p1.png"));
    final Font pixelFont = loadFont("fonts/fusion-pixel-12px-proportional-latin.ttf");

    HeroFrame heroFrame(int row, int column) {
        if (hero == null || row >= hero.length || column >= hero[row].length) {
            return null;
        }
        return hero[row][column];
    }

    private final HeroFrame[][] raisedAim = heroFrames(load("hero/raised-aim.png"));
    private final HeroFrame[][] sideRun = heroFrames(load("hero/side-run.png"));
    // Airborne shooting combines the jumping legs with the aiming torso.
    private final java.util.Map<Integer, HeroFrame> shooting = new java.util.HashMap<>();

    HeroFrame sideRunFrame(int stride) {
        return sideRun == null ? heroFrame(2, stride) : sideRun[0][stride];
    }

    // Eight columns: planted, six strides, airborne. Each direction has three recoil rows.
    private static AimPose[][][] loadSideDownAim() {
        HeroFrame[][] frames = heroFrames(load("hero/side-down-aim.png"));
        AimPose[][][] poses = new AimPose[8][3][3];
        if (frames == null) return poses;
        for (int row = 0; row < 9; row++) {
            for (int stance = 0; stance < 8; stance++) {
                HeroFrame frame = frames[row][stance];
                poses[stance][row / 3][row % 3] = registerFingertip(frame,
                    stance == 7 ? 94.5 : RunAim.FLOOR);
            }
        }
        return poses;
    }

    private static AimPose registerFingertip(HeroFrame frame, double anchorY) {
        // This highlight in the sheet marks the exact pixel where the projectile starts.
        for (int y = frame.top(); y <= frame.bottom(); y++) {
            for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                if (frame.image().getRGB(x, y) == 0xffffc6a4) return new AimPose(frame, x, y, anchorY);
            }
        }
        throw new IllegalStateException("Missing fingertip in side-down-aim.png");
    }

    AimPose lowerAimPose(int stance, int direction, int recoil) {
        return lowerAim[stance][direction][recoil];
    }

    HeroFrame raisedAimFrame(int column, boolean vertical, int recoil) {
        return raisedAim == null ? null : raisedAim[(vertical ? 3 : 0) + recoil][column];
    }

    HeroFrame shootingFrame(int legRow, int legColumn, int torsoRow, int torsoColumn) {
        if (hero == null) return null;
        int key = ((legRow * 16 + legColumn) * 16 + torsoRow) * 16 + torsoColumn;
        // Legs of one frame with the arm and torso of another, made once and kept as a picture.
        return shooting.computeIfAbsent(key, k -> {
            BufferedImage image = Art.get(String.format("hero/shoot-%d-%d-%d-%d", legRow, legColumn, torsoRow, torsoColumn));
            int top = HERO_CELL_HEIGHT, bottom = -1;
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++)
                    if ((image.getRGB(x, y) >>> 24) != 0) { top = Math.min(top, y); bottom = Math.max(bottom, y); }
            return new HeroFrame(image, top, bottom);
        });
    }

    private static HeroFrame[][] heroFrames(BufferedImage sheet) {
        if (sheet == null) {
            return null;
        }
        int rows = sheet.getHeight() / HERO_CELL_HEIGHT;
        int columns = sheet.getWidth() / HERO_CELL_WIDTH;
        HeroFrame[][] frames = new HeroFrame[rows][columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                BufferedImage cell = sheet.getSubimage(column * HERO_CELL_WIDTH, row * HERO_CELL_HEIGHT,
                    HERO_CELL_WIDTH, HERO_CELL_HEIGHT);
                int top = HERO_CELL_HEIGHT, bottom = -1;
                for (int y = 0; y < HERO_CELL_HEIGHT; y++) {
                    for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                        if ((cell.getRGB(x, y) >>> 24) != 0) {
                            top = Math.min(top, y);
                            bottom = Math.max(bottom, y);
                        }
                    }
                }
                frames[row][column] = new HeroFrame(cell, top, bottom);
            }
        }
        return frames;
    }

    // The assets folder: next to where the game was started, or else above the compiled classes
    // (an IDE may start it from another folder).
    private static final Path ASSETS = findAssets();

    private static Path findAssets() {
        if (java.nio.file.Files.isDirectory(Path.of("assets"))) return Path.of("assets");
        try {
            Path dir = Path.of(GameAssets.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            for (; dir != null; dir = dir.getParent()) {
                if (java.nio.file.Files.isDirectory(dir.resolve("assets"))) return dir.resolve("assets");
            }
        } catch (Exception ignored) {
            // fall back to the working folder
        }
        return Path.of("assets");
    }

    static java.io.InputStream open(String file) throws IOException {
        java.io.InputStream in = GameAssets.class.getResourceAsStream("/assets/" + file);
        return in != null ? in : java.nio.file.Files.newInputStream(ASSETS.resolve(file));
    }

    static BufferedImage load(String file) {
        Path path = ASSETS.resolve(file);
        try (java.io.InputStream in = open(file)) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                throw new IOException("Unsupported image format");
            }
            return image;
        } catch (IOException exception) {
            System.err.println("Could not load image " + path + " (" + exception.getMessage() + ")");
            return null;
        }
    }

    // A text file under assets, or null when there is none.
    static String loadText(String file) {
        try (java.io.InputStream in = GameAssets.class.getResourceAsStream("/assets/" + file)) {
            if (in != null) return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // fall through to the folder
        }
        Path path = ASSETS.resolve(file);
        try {
            return java.nio.file.Files.exists(path) ? java.nio.file.Files.readString(path, java.nio.charset.StandardCharsets.UTF_8) : null;
        } catch (IOException e) {
            return null;
        }
    }

    static Font loadFont(String file) {
        Path path = ASSETS.resolve(file);
        try (java.io.InputStream in = open(file)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException exception) {
            System.err.println("Could not load font " + path + " (" + exception.getMessage() + ")");
            return new Font(Font.SANS_SERIF, Font.BOLD, 12);
        }
    }
}
