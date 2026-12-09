import java.awt.Graphics2D;

// Small pixel bitmaps for maths symbols used by shots, cards and the HUD
final class Glyphs {
    static final String[] PLUS = {
        "..#..",
        "..#..",
        "#####",
        "..#..",
        "..#.."};
    static final String[] TIMES = {
        "#...#",
        ".#.#.",
        "..#..",
        ".#.#.",
        "#...#"};
    static final String[] INTEGRAL = {
        "..##",
        ".#..",
        ".#..",
        ".#..",
        ".#..",
        ".#..",
        "..#.",
        "##.."};
    static final String[] PI = {
        "#######",
        ".#...#.",
        ".#...#.",
        ".#...#.",
        "#....#."};
    static final String[] EQUALS = {
        "#####",
        ".....",
        "#####"};
    private Glyphs() {}

    private static String name(String[] glyph) {
        if (glyph == PLUS) return "plus";
        if (glyph == TIMES) return "times";
        if (glyph == INTEGRAL) return "integral";
        if (glyph == PI) return "pi";
        if (glyph == EQUALS) return "equals";
        return "glyph" + java.util.Arrays.hashCode(glyph);
    }

    // The glyph as a sprite, its top-left at the rounded left and top edges.
    static void draw(Graphics2D g, String[] glyph, double cx, double cy, double px, int fill, int outline) {
        int w = glyph[0].length(), h = glyph.length;
        int lx = (int) Math.round(cx - w * px / 2), ty = (int) Math.round(cy - h * px / 2);
        String key = String.format("glyph/%s-%s-%06x-%s", name(glyph), px == Math.rint(px) ? String.valueOf((int) px) : String.valueOf(px),
            fill & 0xFFFFFF, outline < 0 ? "none" : String.format("%06x", outline & 0xFFFFFF));
        Art.draw(g, key, lx, ty);
    }
}
