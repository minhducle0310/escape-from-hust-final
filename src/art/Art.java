import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

// Game artwork comes from assets/art. Small pictures are packed into sprite sheets: one PNG per
// folder plus a text file listing each picture's name, place in the sheet, size and anchor. Large pictures
// (backgrounds) are a PNG of their own with a one-line text file. Animations that run on the clock are stored as a
// timeline: the picture to show on each 1/60 s tick ("@loop name 0,0,1,1,...").
final class Art {
    private static final int TICKS = 60;

    private record Entry(String sheet, int x, int y, int w, int h, int ox, int oy) {}

    // A picture and where its anchor is.
    record Sprite(BufferedImage image, int ox, int oy) {}

    private static final Sprite MISSING = missingSprite();
    private static final Map<String, Sprite> CACHE = new HashMap<>();
    private static final Map<String, Map<String, Entry>> INDEX = new HashMap<>();
    private static final Map<String, BufferedImage> SHEETS = new HashMap<>();
    private static final Map<String, int[]> LOOPS = new HashMap<>();

    private Art() {}

    // A whole picture by name, e.g. "bg/nhap-mon-lap-trinh/far".
    static BufferedImage get(String name) {
        return find(name).image();
    }

    static boolean hasSprite(String name) {
        return entry(name) != null;
    }

    // Draws a picture with its anchor at (x, y).
    static void draw(Graphics2D g, String name, double x, double y) {
        draw(g, find(name), x, y);
    }

    static void draw(Graphics2D g, Sprite s, double x, double y) {
        g.drawImage(s.image(), (int) Math.round(x) - s.ox(), (int) Math.round(y) - s.oy(), null);
    }

    // Draws the whole image to the given rectangle, independent of its sprite anchor.
    static void drawSized(Graphics2D g, String name, int x, int y, int w, int h) {
        if (w > 0 && h > 0) g.drawImage(get(name), x, y, w, h, null);
    }

    static void drawScaled(Graphics2D g, String name, double x, double y, double scale, float alpha) {
        Sprite sprite = find(name);
        Graphics2D image = (Graphics2D) g.create();
        image.translate(x, y);
        image.scale(scale, scale);
        image.setComposite(java.awt.AlphaComposite.SrcOver.derive(alpha));
        draw(image, sprite, 0, 0);
        image.dispose();
    }

    // A picture turned to one of `steps` angles (pictures name-0 .. name-(steps-1)).
    static void drawTurned(Graphics2D g, String name, int steps, int step, double x, double y) {
        draw(g, name + "-" + step, x, y);
    }

    // The picture of a clock animation at time t (seconds).
    static Sprite loop(String name, double t) {
        int[] timeline = LOOPS.computeIfAbsent(name, Art::readLoop);
        int tick = Math.floorMod((int) Math.round(t * TICKS), timeline.length);
        return find(name + "~" + timeline[tick]);
    }

    // A rectangle of one colour (alpha in the top byte), any size: a one-pixel picture stretched.
    static void fill(Graphics2D g, int argb, double x, double y, double w, double h) {
        int iw = (int) w, ih = (int) h;
        if (iw <= 0 || ih <= 0) return;
        String exact = String.format("fill/%08x", argb);
        if (entry(exact) != null) {
            drawFill(g, find(exact), x, y, iw, ih);
            return;
        }
        int a = argb >>> 24;
        if (a == 0) return;
        String opaque = String.format("fill/ff%06x", argb & 0xFFFFFF);
        if (entry(opaque) != null) {
            java.awt.Composite old = g.getComposite();
            float alpha = a / 255f;
            if (old instanceof java.awt.AlphaComposite ac) alpha *= ac.getAlpha();
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
            drawFill(g, find(opaque), x, y, iw, ih);
            g.setComposite(old);
            return;
        }
        drawFill(g, find(exact), x, y, iw, ih);
    }

    private static void drawFill(Graphics2D g, Sprite sprite, double x, double y, int w, int h) {
        if (sprite == MISSING) {
            draw(g, sprite, x + w / 2.0, y + h / 2.0);
            return;
        }
        g.drawImage(sprite.image(), (int) x, (int) y, w, h, null);
    }

    // A box of any width from a picture of width 2 * cap + 1: the two end caps, the middle column stretched.
    static void stretch(Graphics2D g, String name, int x, int y, int w, int h, int cap) {
        if (w <= 0) return;
        Sprite s = find(name);
        if (s == MISSING) {
            draw(g, s, x + w / 2.0, y + h / 2.0);
            return;
        }
        BufferedImage t = s.image();
        int left = Math.min(cap, w / 2), right = Math.min(cap, w - left);
        g.drawImage(t, x, y, x + left, y + h, 0, 0, left, h, null);
        if (w > left + right) g.drawImage(t, x + left, y, x + w - right, y + h, cap, 0, cap + 1, h, null);
        g.drawImage(t, x + w - right, y, x + w, y + h, cap * 2 + 1 - right, 0, cap * 2 + 1, h, null);
    }

    // The number of steps a full turn is drawn in, for a picture of this radius.
    static int turnSteps(double radius) {
        return Math.max(8, (int) Math.ceil(2 * Math.PI * radius));
    }

    // Which of n steps of a full turn an angle (radians) falls on.
    static int turnStep(double angle, int steps) {
        return Math.floorMod((int) Math.round(angle / (2 * Math.PI) * steps), steps);
    }

    // A plain file name from any label: lower case, no accents, dashes for spaces.
    static String slug(String text) {
        String plain = java.text.Normalizer.normalize(text.replace('đ', 'd').replace('Đ', 'D'), java.text.Normalizer.Form.NFKD)
            .replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
        String slug = plain.replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (slug.isEmpty()) {
            StringBuilder hex = new StringBuilder("u");
            text.codePoints().forEach(c -> hex.append(Integer.toHexString(c)));
            slug = hex.toString();
        }
        return slug;
    }

    private static Sprite find(String name) {
        return CACHE.computeIfAbsent(name, Art::loadSprite);
    }

    private static Sprite loadSprite(String name) {
        Entry e = entry(name);
        if (e == null) {
            System.err.println("No picture art/" + name);
            return MISSING;
        }
        BufferedImage sheet = SHEETS.computeIfAbsent(e.sheet(), k -> GameAssets.load("art/" + k + ".png"));
        return sheet == null ? MISSING : new Sprite(sheet.getSubimage(e.x(), e.y(), e.w(), e.h()), e.ox(), e.oy());
    }

    private static Sprite missingSprite() {
        BufferedImage image = GameAssets.load("art/missing-sprite.png");
        if (image == null) image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        return new Sprite(image, image.getWidth() / 2, image.getHeight() / 2);
    }

    private static Entry entry(String name) {
        Entry e = index(name).get(name);
        if (e != null) return e;
        int slash = name.lastIndexOf('/');
        return index(slash < 0 ? "misc" : name.substring(0, slash)).get(name);
    }

    private static Map<String, Entry> index(String sheet) {
        return INDEX.computeIfAbsent(sheet, s -> {
            Map<String, Entry> m = new LinkedHashMap<>();
            String text = GameAssets.loadText("art/" + s + ".txt");
            if (text == null) return m;
            for (String line : text.split("\n")) {
                String[] f = line.trim().split(" ");
                if (f.length == 7 && !f[0].startsWith("@")) {
                    m.put(f[0], new Entry(s, Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]),
                        Integer.parseInt(f[4]), Integer.parseInt(f[5]), Integer.parseInt(f[6])));
                }
            }
            return m;
        });
    }

    private static int[] readLoop(String name) {
        int slash = name.lastIndexOf('/');
        String text = GameAssets.loadText("art/" + (slash < 0 ? "misc" : name.substring(0, slash)) + ".txt");
        if (text != null) {
            for (String line : text.split("\n")) {
                String[] f = line.trim().split(" ", 3);
                if (f.length == 3 && f[0].equals("@loop") && f[1].equals(name)) {
                    String[] ticks = f[2].split(",");
                    int[] t = new int[ticks.length];
                    for (int i = 0; i < t.length; i++) t[i] = Integer.parseInt(ticks[i]);
                    return t;
                }
            }
        }
        System.err.println("No animation art/" + name);
        return new int[]{0};
    }
}
