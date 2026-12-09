import java.awt.Font;
import java.awt.Graphics2D;

// Lays out game text using the same metrics as the baked glyph atlas.
final class LevelText {
    private LevelText() {}

    static void outlined(Graphics2D g, String text, Font font, double cx, double cy, int fill, int outline) {
        g.setFont(font);
        int x = (int) Math.round(cx - g.getFontMetrics().stringWidth(text) / 2.0);
        int y = (int) Math.round(cy + font.getSize() * 0.35);
        outlinedAt(g, text, x, y, fill, outline);
    }

    static void outlinedAt(Graphics2D g, String text, int x, int y, int fill, int outline) {
        drawLayer(g, text, x, y, outline, "outline");
        plain(g, text, x, y, fill);
    }

    static void plain(Graphics2D g, String text, int x, int y, int color) {
        drawLayer(g, text, x, y, color, "fill");
    }

    private static void drawLayer(Graphics2D g, String text, int x, int y, int color, String layer) {
        var metrics = g.getFontMetrics();
        String prefix = String.format("level-font/%d/%s-%06x-", g.getFont().getSize(), layer, color);
        for (int offset = 0; offset < text.length(); ) {
            int cp = text.codePointAt(offset);
            offset += Character.charCount(cp);
            if (!Character.isSpaceChar(cp)) Art.draw(g, prefix + atlasCode(cp), x, y);
            x += metrics.charWidth(cp);
        }
    }

    private static int atlasCode(int cp) {
        if ((cp >= 32 && cp <= 0x17f && Character.isDefined(cp) && !Character.isISOControl(cp))
                || (cp >= 0x1ea0 && cp <= 0x1ef9)) return cp;
        return switch (cp) {
            case 0x0192, 0x01a0, 0x01a1, 0x01af, 0x01b0, 0x03b5, 0x03c0, 0x03c9,
                0x2013, 0x2014, 0x2019, 0x2022, 0x2026, 0x2190, 0x2191, 0x2192, 0x2193,
                0x2212, 0x221a, 0x222a, 0x2665, 0x2713, 0x2717 -> cp;
            default -> '?';
        };
    }
}
